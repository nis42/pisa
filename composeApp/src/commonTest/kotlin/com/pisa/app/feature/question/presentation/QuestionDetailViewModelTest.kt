package com.pisa.app.feature.question.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.pisa.app.feature.auth.domain.entity.Profile
import com.pisa.app.feature.auth.domain.usecase.ObserveProfileUseCase
import com.pisa.app.feature.auth.fake.FakeProfileRepository
import com.pisa.app.feature.question.domain.entity.Answer
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.feature.question.domain.entity.MyReport
import com.pisa.app.feature.question.domain.entity.PublishedAnswer
import com.pisa.app.feature.question.domain.entity.Question
import com.pisa.app.feature.question.domain.entity.ReportLimitReachedException
import com.pisa.app.feature.question.domain.entity.ReportReason
import com.pisa.app.feature.question.domain.usecase.ObserveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.ObservePublishedAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.ObserveQuestionUseCase
import com.pisa.app.feature.question.domain.usecase.ReportAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.SaveAnswerUseCase
import com.pisa.app.feature.question.domain.usecase.SyncAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SyncPublishedAnswersUseCase
import com.pisa.app.feature.question.domain.usecase.SyncQuestionsUseCase
import com.pisa.app.feature.question.fake.FakeAnswerRepository
import com.pisa.app.feature.question.fake.FakeQuestionRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class QuestionDetailViewModelTest {

    // Shared with runTest(...) so viewModelScope (Dispatchers.Main) and the test body use one scheduler.
    private val testDispatcher = StandardTestDispatcher()

    private val question = Question(number = 1, text = "Erste Frage", points = 3)
    private val questions = FakeQuestionRepository(initial = listOf(question))
    private val answers = FakeAnswerRepository()
    private val profiles = FakeProfileRepository()

    private val namedProfile = Profile(displayName = "Nils", publishAnswersByDefault = false, isSynced = true)

    private fun answer(
        text: String = "Notiz",
        status: AnswerStatus = AnswerStatus.PRIVATE,
        rejectionReason: String? = null,
    ) = Answer(
        questionNumber = 1,
        text = text,
        updatedAt = Instant.fromEpochMilliseconds(0),
        isSynced = true,
        status = status,
        rejectionReason = rejectionReason,
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Navigation puts the route's arguments into the SavedStateHandle under their property names. */
    private fun viewModel(number: Int = 1) = QuestionDetailViewModel(
        savedStateHandle = SavedStateHandle(mapOf("number" to number)),
        observeQuestion = ObserveQuestionUseCase(questions),
        observeAnswer = ObserveAnswerUseCase(answers),
        observeProfile = ObserveProfileUseCase(profiles),
        observePublishedAnswers = ObservePublishedAnswersUseCase(answers),
        saveAnswer = SaveAnswerUseCase(answers, profiles),
        syncQuestions = SyncQuestionsUseCase(questions),
        syncAnswers = SyncAnswersUseCase(answers),
        syncPublishedAnswers = SyncPublishedAnswersUseCase(answers),
        reportAnswer = ReportAnswerUseCase(answers),
    )

    // --- Reporting ---

    @Test
    fun `reporting an answer sends it and confirms it`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.ReportAnswer("user-2", ReportReason.WRONG_OR_DANGEROUS, " giftig "))
        advanceUntilIdle()

        // Then: the use case trims the comment
        assertEquals(listOf(Triple(1, "user-2", ReportReason.WRONG_OR_DANGEROUS)), answers.reports)
        assertEquals(listOf<String?>("giftig"), answers.reportComments)
        assertEquals(ReportOutcome.SENT, viewModel.uiState.value.reportOutcome)
        assertFalse(viewModel.uiState.value.isReporting)
    }

    @Test
    fun `an answer the user reported is shown marked with the report`() = runTest(testDispatcher) {
        // Given
        answers.publishedAnswers.value = mapOf(
            1 to listOf(
                PublishedAnswer(
                    questionNumber = 1,
                    authorId = "user-2",
                    authorName = "Anni",
                    text = "Antwort",
                    updatedAt = Instant.fromEpochMilliseconds(0),
                    myReport = MyReport(reason = ReportReason.SPAM, comment = "Werbung"),
                ),
            ),
        )

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then: still listed, with the report
        val answer = viewModel.uiState.value.publishedAnswers.single()
        assertTrue(answer.isReportedByMe)
        assertEquals(ReportReason.SPAM, answer.myReportReason)
        assertEquals("Werbung", answer.myReportComment)
    }

    @Test
    fun `too many reports today are reported as such`() = runTest(testDispatcher) {
        // Given
        answers.reportResult = Result.failure(ReportLimitReachedException())
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.ReportAnswer("user-2", ReportReason.SPAM, ""))
        advanceUntilIdle()

        // Then
        assertEquals(ReportOutcome.LIMIT_REACHED, viewModel.uiState.value.reportOutcome)
    }

    @Test
    fun `a failed report is shown and can be confirmed`() = runTest(testDispatcher) {
        // Given
        answers.reportResult = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.ReportAnswer("user-2", ReportReason.OTHER, ""))
        advanceUntilIdle()
        assertEquals(ReportOutcome.FAILED, viewModel.uiState.value.reportOutcome)

        // When
        viewModel.onAction(QuestionDetailAction.ReportOutcomeShown)

        // Then
        assertNull(viewModel.uiState.value.reportOutcome)
    }

    @Test
    fun `refresh syncs the questions and the answers and the published answers`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then: once on start, once for the refresh
        assertEquals(1, questions.syncCalls)
        assertEquals(1, answers.syncCalls)
        assertEquals(listOf(1, 1), answers.syncedPublished)
        assertEquals(false, viewModel.uiState.value.isRefreshing)
        assertEquals(false, viewModel.uiState.value.refreshFailed)
    }

    @Test
    fun `is refreshing while the sync runs`() = runTest(testDispatcher) {
        // Given
        val gate = CompletableDeferred<Unit>()
        questions.syncGate = gate
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.isRefreshing)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(false, viewModel.uiState.value.isRefreshing)
    }

    @Test
    fun `a refresh that is already running is not started twice`() = runTest(testDispatcher) {
        // Given
        val gate = CompletableDeferred<Unit>()
        questions.syncGate = gate
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.Refresh)
        viewModel.onAction(QuestionDetailAction.Refresh)
        gate.complete(Unit)
        advanceUntilIdle()

        // Then
        assertEquals(1, questions.syncCalls)
    }

    @Test
    fun `a failed question sync is reported and keeps the shown question`() = runTest(testDispatcher) {
        // Given
        questions.syncResult = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.refreshFailed)
        assertEquals(false, viewModel.uiState.value.isRefreshing)
        assertEquals(question.toUiModel(), viewModel.uiState.value.question)
    }

    @Test
    fun `a failed answer sync alone is not reported as a refresh failure`() = runTest(testDispatcher) {
        // Given: unsynced answers are marked as pending where they are shown
        answers.syncResult = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then
        assertEquals(false, viewModel.uiState.value.refreshFailed)
    }

    @Test
    fun `a later successful refresh clears the failure`() = runTest(testDispatcher) {
        // Given
        questions.syncResult = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // When
        questions.syncResult = Result.success(Unit)
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then
        assertEquals(false, viewModel.uiState.value.refreshFailed)
    }

    @Test
    fun `starts loading the question from the route`() {
        // When
        val viewModel = viewModel(number = 1)

        // Then
        assertEquals(QuestionDetailUiState(questionNumber = 1), viewModel.uiState.value)
    }

    @Test
    fun `shows the question without an answer`() = runTest(testDispatcher) {
        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertEquals(
            QuestionDetailUiState(questionNumber = 1, isLoading = false, question = question.toUiModel()),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `shows the stored answer and whether it is synced`() = runTest(testDispatcher) {
        // Given
        answers.answers.value = mapOf(
            1 to Answer(questionNumber = 1, text = "Notiz", updatedAt = Instant.fromEpochMilliseconds(0), isSynced = false),
        )

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals("Notiz", state.answer)
        assertEquals(false, state.isAnswerSynced)
    }

    @Test
    fun `reports an unknown question as not found`() = runTest(testDispatcher) {
        // When
        val viewModel = viewModel(number = 99)
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.isNotFound)
    }

    @Test
    fun `saving stores the answer and shows it as saved but not synced`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        answers.saveGate = gate

        viewModel.uiState.test {
            assertEquals(false, awaitItem().isSaving)

            // When
            viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))

            // Then
            assertEquals(true, awaitItem().isSaving)
            gate.complete(Unit)
            advanceUntilIdle()
            val saved = expectMostRecentItem()
            assertEquals(false, saved.isSaving)
            assertEquals("Fliegenpilz", saved.answer)
            assertEquals(false, saved.isAnswerSynced)
            assertEquals(false, saved.saveFailed)
        }
        assertEquals(listOf(1 to "Fliegenpilz"), answers.saved)
    }

    @Test
    fun `save and leave closes the screen once the answer is saved`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz", leaveAfterwards = true))
        advanceUntilIdle()

        // Then
        assertEquals(listOf(1 to "Fliegenpilz"), answers.saved)
        assertEquals(true, viewModel.uiState.value.closeScreen)
    }

    @Test
    fun `a handled close request does not close the screen again`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz", leaveAfterwards = true))
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.CloseScreenHandled)

        // Then
        assertEquals(false, viewModel.uiState.value.closeScreen)
    }

    @Test
    fun `save and leave keeps the screen open when saving fails`() = runTest(testDispatcher) {
        // Given
        answers.saveResult = Result.failure(IllegalStateException("disk full"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz", leaveAfterwards = true))
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(false, state.closeScreen)
        assertEquals(true, state.saveFailed)
    }

    @Test
    fun `shows the error when saving fails`() = runTest(testDispatcher) {
        // Given
        answers.saveResult = Result.failure(IllegalStateException("disk full"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(true, state.saveFailed)
        assertEquals(false, state.isSaving)
        assertEquals("", state.answer)
    }

    @Test
    fun `a new save clears the previous save failure`() = runTest(testDispatcher) {
        // Given
        answers.saveResult = Result.failure(IllegalStateException("disk full"))
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))
        advanceUntilIdle()

        // When
        answers.saveResult = Result.success(Unit)
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))
        advanceUntilIdle()

        // Then
        assertEquals(false, viewModel.uiState.value.saveFailed)
    }

    @Test
    fun `overlapping saves run in order and the last text stays`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        answers.saveGate = gate

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("erste"))
        viewModel.onAction(QuestionDetailAction.SaveAnswer("zweite"))
        advanceUntilIdle()

        // Then
        assertEquals(listOf(1 to "erste"), answers.saved)
        assertEquals(true, viewModel.uiState.value.isSaving)

        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(1 to "erste", 1 to "zweite"), answers.saved)
        assertEquals("zweite", viewModel.uiState.value.answer)
        assertEquals(false, viewModel.uiState.value.isSaving)
    }

    @Test
    fun `a plain save finishing later does not undo save and leave`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("erste", leaveAfterwards = true))
        viewModel.onAction(QuestionDetailAction.SaveAnswer("zweite"))
        advanceUntilIdle()

        // Then
        assertEquals(true, viewModel.uiState.value.closeScreen)
    }

    @Test
    fun `reports a failing read instead of loading forever`() = runTest(testDispatcher) {
        // Given
        answers.observeError = IllegalStateException("database unavailable")

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(false, state.isLoading)
        assertEquals(true, state.loadFailed)
        assertEquals(false, state.isNotFound)
    }

    @Test
    fun `a draft that only differs by trailing whitespace has no unsaved changes`() {
        // Given
        val state = QuestionDetailUiState(questionNumber = 1, isLoading = false, answer = "Hallo", isEditing = true)

        // Then
        assertEquals(false, state.hasUnsavedChanges("Hallo "))
        assertEquals(false, state.hasUnsavedChanges("Hallo\n\n"))
        assertEquals(true, state.hasUnsavedChanges("Hallo Welt"))
    }

    @Test
    fun `a restored draft has no unsaved changes while the answer is still loading`() {
        // Given
        val state = QuestionDetailUiState(questionNumber = 1, isLoading = true, isEditing = true)

        // Then
        assertEquals(false, state.hasUnsavedChanges("Notiz"))
    }

    @Test
    fun `there are no unsaved changes outside the editor`() {
        // Given
        val state = QuestionDetailUiState(questionNumber = 1, isLoading = false, answer = "Hallo")

        // Then
        assertEquals(false, state.hasUnsavedChanges("Hallo Welt"))
    }

    // --- View and edit mode ---

    @Test
    fun `the own answer starts in view mode and can be edited and cancelled`() = runTest(testDispatcher) {
        // Given
        answers.answers.value = mapOf(1 to answer())
        val viewModel = viewModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.hasAnswer)
        assertFalse(viewModel.uiState.value.isEditing)

        // When / Then
        viewModel.onAction(QuestionDetailAction.StartEditing)
        assertTrue(viewModel.uiState.value.isEditing)
        viewModel.onAction(QuestionDetailAction.CancelEditing)
        assertFalse(viewModel.uiState.value.isEditing)
        assertTrue(answers.saved.isEmpty())
    }

    @Test
    fun `without an answer there is nothing to show yet`() = runTest(testDispatcher) {
        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then: the screen offers to write one
        assertFalse(viewModel.uiState.value.hasAnswer)
        assertFalse(viewModel.uiState.value.isEditing)
    }

    @Test
    fun `a successful save leaves the editor`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.StartEditing)

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertFalse(state.isEditing)
        assertTrue(state.hasAnswer)
        assertEquals("Fliegenpilz", state.answer)
    }

    @Test
    fun `a failed save stays in the editor`() = runTest(testDispatcher) {
        // Given
        answers.saveResult = Result.failure(IllegalStateException("disk full"))
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.StartEditing)

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz"))
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.isEditing)
        assertTrue(viewModel.uiState.value.saveFailed)
    }

    // --- Publication status ---

    @Test
    fun `shows the status and the rejection reason of the own answer`() = runTest(testDispatcher) {
        // Given
        answers.answers.value = mapOf(1 to answer(status = AnswerStatus.REJECTED, rejectionReason = "Zu ungenau"))

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(AnswerStatus.REJECTED, state.answerStatus)
        assertEquals("Zu ungenau", state.rejectionReason)
    }

    @Test
    fun `shows that the approved version stays online while a revision is reviewed`() = runTest(testDispatcher) {
        // Given
        answers.answers.value = mapOf(1 to answer(text = "Neu", status = AnswerStatus.IN_REVIEW).copy(publishedText = "Alt"))

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.hasOlderPublishedVersion)
    }

    @Test
    fun `signed out the answer cannot be published`() = runTest(testDispatcher) {
        // Given
        answers.answers.value = mapOf(1 to answer())

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertFalse(state.isSignedIn)
        assertFalse(state.canPublish)
    }

    @Test
    fun `without a display name the answer cannot be published`() = runTest(testDispatcher) {
        // Given
        profiles.profile.value = Profile.Empty

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.isSignedIn)
        assertFalse(state.canPublish)
    }

    @Test
    fun `saving with publish submits the answer for review`() = runTest(testDispatcher) {
        // Given
        profiles.profile.value = namedProfile
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.StartEditing)

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz", publish = true))
        advanceUntilIdle()

        // Then
        assertEquals(listOf(true), answers.savedPublish)
        val state = viewModel.uiState.value
        assertEquals(AnswerStatus.IN_REVIEW, state.answerStatus)
        assertFalse(state.isEditing)
        assertFalse(state.saveFailed)
    }

    @Test
    fun `saving without publish makes a published answer private`() = runTest(testDispatcher) {
        // Given
        answers.answers.value = mapOf(1 to answer(status = AnswerStatus.PUBLISHED))
        profiles.profile.value = namedProfile
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Notiz", publish = false))
        advanceUntilIdle()

        // Then
        assertEquals(listOf(false), answers.savedPublish)
        assertEquals(AnswerStatus.PRIVATE, viewModel.uiState.value.answerStatus)
    }

    @Test
    fun `publishing without a display name fails and stays in the editor`() = runTest(testDispatcher) {
        // Given
        profiles.profile.value = Profile.Empty
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(QuestionDetailAction.StartEditing)

        // When
        viewModel.onAction(QuestionDetailAction.SaveAnswer("Fliegenpilz", publish = true))
        advanceUntilIdle()

        // Then
        assertTrue(answers.saved.isEmpty())
        assertTrue(viewModel.uiState.value.saveFailed)
        assertTrue(viewModel.uiState.value.isEditing)
    }

    @Test
    fun `the editor starts with the publish default for a new answer`() = runTest(testDispatcher) {
        // Given
        profiles.profile.value = namedProfile.copy(publishAnswersByDefault = true)

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertTrue(viewModel.uiState.value.initialPublish)
    }

    @Test
    fun `the publish default needs a display name`() = runTest(testDispatcher) {
        // Given
        profiles.profile.value = Profile(displayName = null, publishAnswersByDefault = true, isSynced = true)

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertFalse(viewModel.uiState.value.initialPublish)
    }

    @Test
    fun `the editor starts with the saved choice for an existing answer`() {
        // Given
        val inReview = QuestionDetailUiState(questionNumber = 1, hasAnswer = true, answerStatus = AnswerStatus.IN_REVIEW)
        val private = QuestionDetailUiState(questionNumber = 1, hasAnswer = true, publishByDefault = true, displayName = "Nils")

        // Then
        assertTrue(inReview.initialPublish)
        assertFalse(private.initialPublish)
    }

    @Test
    fun `changing only the publish choice is an unsaved change`() {
        // Given
        val state = QuestionDetailUiState(questionNumber = 1, isLoading = false, isEditing = true, hasAnswer = true, answer = "Notiz")

        // Then
        assertFalse(state.hasUnsavedChanges("Notiz", draftPublish = false))
        assertTrue(state.hasUnsavedChanges("Notiz", draftPublish = true))
    }

    // --- Other users' published answers ---

    @Test
    fun `pulls and shows the published answers of other users`() = runTest(testDispatcher) {
        // Given
        answers.publishedAnswers.value = mapOf(
            1 to listOf(
                PublishedAnswer(1, authorId = "user-2", authorName = "Anni", text = "Antwort", updatedAt = Instant.fromEpochMilliseconds(0)),
            ),
        )

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        assertEquals(listOf(1), answers.syncedPublished)
        assertEquals(
            listOf(PublishedAnswerUiModel(authorId = "user-2", authorName = "Anni", text = "Antwort")),
            viewModel.uiState.value.publishedAnswers,
        )
        assertFalse(viewModel.uiState.value.publishedAnswersFailed)
    }

    @Test
    fun `a failed pull keeps the cached published answers and reports the failure`() = runTest(testDispatcher) {
        // Given
        answers.syncPublishedResult = Result.failure(IllegalStateException("offline"))
        answers.publishedAnswers.value = mapOf(
            1 to listOf(
                PublishedAnswer(1, authorId = "user-2", authorName = "Anni", text = "Antwort", updatedAt = Instant.fromEpochMilliseconds(0)),
            ),
        )

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.publishedAnswersFailed)
        assertEquals(1, state.publishedAnswers.size)
        assertFalse(state.refreshFailed)
    }

    @Test
    fun `a successful refresh clears the published answers failure`() = runTest(testDispatcher) {
        // Given
        answers.syncPublishedResult = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        answers.syncPublishedResult = Result.success(Unit)
        viewModel.onAction(QuestionDetailAction.Refresh)
        advanceUntilIdle()

        // Then
        assertFalse(viewModel.uiState.value.publishedAnswersFailed)
    }
}
