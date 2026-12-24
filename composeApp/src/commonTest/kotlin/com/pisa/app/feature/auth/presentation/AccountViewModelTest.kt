package com.pisa.app.feature.auth.presentation

import com.pisa.app.feature.auth.domain.entity.AuthError
import com.pisa.app.feature.auth.domain.entity.AuthException
import com.pisa.app.feature.auth.domain.entity.DisplayNameNeedsConnectionException
import com.pisa.app.feature.auth.domain.entity.DisplayNameTakenException
import com.pisa.app.feature.auth.domain.entity.Profile
import com.pisa.app.feature.auth.domain.entity.SignUpResult
import com.pisa.app.feature.auth.domain.entity.User
import com.pisa.app.feature.auth.domain.usecase.ObserveProfileUseCase
import com.pisa.app.feature.auth.domain.usecase.ObserveUserUseCase
import com.pisa.app.feature.auth.domain.usecase.SaveProfileUseCase
import com.pisa.app.feature.auth.domain.usecase.SignInUseCase
import com.pisa.app.feature.auth.domain.usecase.SignOutUseCase
import com.pisa.app.feature.auth.domain.usecase.SignUpUseCase
import com.pisa.app.feature.auth.fake.FakeAuthRepository
import com.pisa.app.feature.auth.fake.FakeProfileRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository = FakeAuthRepository()
    private val profiles = FakeProfileRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AccountViewModel(
        observeUser = ObserveUserUseCase(repository),
        observeProfile = ObserveProfileUseCase(profiles),
        signIn = SignInUseCase(repository),
        signUp = SignUpUseCase(repository),
        signOut = SignOutUseCase(repository),
        saveProfile = SaveProfileUseCase(profiles),
    )

    private fun signedInWithProfile(profile: Profile) {
        repository.user.value = User(id = "user-1", email = "nils@example.com")
        profiles.profile.value = profile
    }

    private fun AccountViewModel.enter(email: String = "nils@example.com", password: String = "geheim") {
        onAction(AccountAction.EmailChanged(email))
        onAction(AccountAction.PasswordChanged(password))
    }

    @Test
    fun `starts signed out with an empty form`() = runTest(testDispatcher) {
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(AccountUiState(), viewModel.uiState.value)
    }

    @Test
    fun `shows the user when already signed in`() = runTest(testDispatcher) {
        repository.user.value = User(id = "user-1", email = "nils@example.com")

        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(AccountUiState(isSignedIn = true, userEmail = "nils@example.com"), viewModel.uiState.value)
    }

    @Test
    fun `sign in with valid credentials shows the signed-in user and forgets the password`() = runTest(testDispatcher) {
        // Given
        val viewModel = viewModel()
        viewModel.enter()

        // When
        viewModel.onAction(AccountAction.Submit)
        advanceUntilIdle()

        // Then
        assertEquals(listOf("nils@example.com" to "geheim"), repository.signIns)
        val state = viewModel.uiState.value
        assertTrue(state.isSignedIn)
        assertEquals("nils@example.com", state.userEmail)
        assertEquals("", state.password)
        assertFalse(state.isBusy)
        assertNull(state.error)
    }

    @Test
    fun `is busy while signing in`() = runTest(testDispatcher) {
        // Given
        val gate = CompletableDeferred<Unit>()
        repository.signInGate = gate
        val viewModel = viewModel()
        viewModel.enter()

        // When
        viewModel.onAction(AccountAction.Submit)
        runCurrent()

        // Then
        assertTrue(viewModel.uiState.value.isBusy)
        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isBusy)
    }

    @Test
    fun `wrong credentials show the reason and keep the form`() = runTest(testDispatcher) {
        // Given
        repository.signInResult = Result.failure(AuthException(AuthError.INVALID_CREDENTIALS))
        val viewModel = viewModel()
        viewModel.enter()

        // When
        viewModel.onAction(AccountAction.Submit)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(AuthError.INVALID_CREDENTIALS, state.error)
        assertEquals("nils@example.com", state.email)
        assertFalse(state.isSignedIn)
        assertFalse(state.isBusy)
    }

    @Test
    fun `an unknown failure such as no connection shows the generic error`() = runTest(testDispatcher) {
        repository.signInResult = Result.failure(IllegalStateException("offline"))
        val viewModel = viewModel()
        viewModel.enter()

        viewModel.onAction(AccountAction.Submit)
        advanceUntilIdle()

        assertEquals(AuthError.UNKNOWN, viewModel.uiState.value.error)
    }

    @Test
    fun `submitting an empty form is rejected without a request`() = runTest(testDispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(AccountAction.Submit)
        advanceUntilIdle()

        assertEquals(AuthError.INVALID_INPUT, viewModel.uiState.value.error)
        assertTrue(repository.signIns.isEmpty())
    }

    @Test
    fun `editing a field clears the error`() = runTest(testDispatcher) {
        repository.signInResult = Result.failure(AuthException(AuthError.INVALID_CREDENTIALS))
        val viewModel = viewModel()
        viewModel.enter()
        viewModel.onAction(AccountAction.Submit)
        advanceUntilIdle()

        viewModel.onAction(AccountAction.PasswordChanged("anders"))

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `toggling switches between sign in and sign up`() = runTest(testDispatcher) {
        val viewModel = viewModel()

        viewModel.onAction(AccountAction.ToggleMode)
        assertEquals(AccountMode.SIGN_UP, viewModel.uiState.value.mode)

        viewModel.onAction(AccountAction.ToggleMode)
        assertEquals(AccountMode.SIGN_IN, viewModel.uiState.value.mode)
    }

    @Test
    fun `sign up that needs confirmation asks to confirm the email and returns to sign in`() = runTest(testDispatcher) {
        // Given
        repository.signUpResult = Result.success(SignUpResult.CONFIRMATION_REQUIRED)
        val viewModel = viewModel()
        viewModel.onAction(AccountAction.ToggleMode)
        viewModel.enter()

        // When
        viewModel.onAction(AccountAction.Submit)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(listOf("nils@example.com" to "geheim"), repository.signUps)
        assertTrue(state.confirmationPending)
        assertEquals(AccountMode.SIGN_IN, state.mode)
        assertFalse(state.isSignedIn)
        assertEquals("", state.password)
    }

    @Test
    fun `sign up that signs in right away shows the user`() = runTest(testDispatcher) {
        val viewModel = viewModel()
        viewModel.onAction(AccountAction.ToggleMode)
        viewModel.enter()

        viewModel.onAction(AccountAction.Submit)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSignedIn)
    }

    @Test
    fun `sign up with an email that is taken shows the reason`() = runTest(testDispatcher) {
        repository.signUpResult = Result.failure(AuthException(AuthError.EMAIL_TAKEN))
        val viewModel = viewModel()
        viewModel.onAction(AccountAction.ToggleMode)
        viewModel.enter()

        viewModel.onAction(AccountAction.Submit)
        advanceUntilIdle()

        assertEquals(AuthError.EMAIL_TAKEN, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.confirmationPending)
    }

    @Test
    fun `sign out shows the form again`() = runTest(testDispatcher) {
        // Given
        repository.user.value = User(id = "user-1", email = "nils@example.com")
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(AccountAction.SignOut)
        advanceUntilIdle()

        // Then
        assertEquals(1, repository.signOutCalls)
        assertFalse(viewModel.uiState.value.isSignedIn)
        assertNull(viewModel.uiState.value.userEmail)
    }

    // --- Profile ---

    @Test
    fun `shows the saved profile in the form`() = runTest(testDispatcher) {
        // Given
        signedInWithProfile(Profile(displayName = "Nils", publishAnswersByDefault = true, isSynced = true))

        // When
        val viewModel = viewModel()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals("Nils", state.displayNameInput)
        assertTrue(state.publishByDefaultInput)
        assertFalse(state.hasProfileChanges)
    }

    @Test
    fun `saving the profile stores the name and the default and shows it as not yet synced`() = runTest(testDispatcher) {
        // Given
        signedInWithProfile(Profile.Empty)
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(AccountAction.DisplayNameChanged("  Nils "))
        viewModel.onAction(AccountAction.PublishByDefaultChanged(true))
        assertTrue(viewModel.uiState.value.hasProfileChanges)
        viewModel.onAction(AccountAction.SaveProfile)
        advanceUntilIdle()

        // Then: the use case trims the name
        assertEquals(listOf<Pair<String?, Boolean>>("Nils" to true), profiles.saved)
        val state = viewModel.uiState.value
        assertFalse(state.hasProfileChanges)
        assertFalse(state.isProfileSynced)
        assertFalse(state.isSavingProfile)
        assertNull(state.profileError)
    }

    @Test
    fun `a too short display name is rejected without saving`() = runTest(testDispatcher) {
        // Given
        signedInWithProfile(Profile.Empty)
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(AccountAction.DisplayNameChanged("N"))
        viewModel.onAction(AccountAction.SaveProfile)
        advanceUntilIdle()

        // Then
        assertEquals(ProfileError.INVALID_DISPLAY_NAME, viewModel.uiState.value.profileError)
        assertTrue(profiles.saved.isEmpty())
    }

    @Test
    fun `a failed profile save shows the error and keeps the input`() = runTest(testDispatcher) {
        // Given
        signedInWithProfile(Profile.Empty)
        profiles.saveResult = Result.failure(IllegalStateException("disk full"))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(AccountAction.DisplayNameChanged("Nils"))
        viewModel.onAction(AccountAction.SaveProfile)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(ProfileError.SAVE_FAILED, state.profileError)
        assertEquals("Nils", state.displayNameInput)
    }

    @Test
    fun `a display name that is taken is reported at the name`() = runTest(testDispatcher) {
        // Given
        signedInWithProfile(Profile.Empty)
        profiles.saveResult = Result.failure(DisplayNameTakenException())
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(AccountAction.DisplayNameChanged("Nils"))
        viewModel.onAction(AccountAction.SaveProfile)
        advanceUntilIdle()

        // Then
        assertEquals(ProfileError.DISPLAY_NAME_TAKEN, viewModel.uiState.value.profileError)
        assertEquals("Nils", viewModel.uiState.value.displayNameInput)
    }

    @Test
    fun `changing the name offline asks for a connection`() = runTest(testDispatcher) {
        // Given
        signedInWithProfile(Profile.Empty)
        profiles.saveResult = Result.failure(DisplayNameNeedsConnectionException(IllegalStateException("offline")))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(AccountAction.DisplayNameChanged("Nils"))
        viewModel.onAction(AccountAction.SaveProfile)
        advanceUntilIdle()

        // Then
        assertEquals(ProfileError.DISPLAY_NAME_NEEDS_CONNECTION, viewModel.uiState.value.profileError)
    }

    @Test
    fun `editing the profile clears the error`() = runTest(testDispatcher) {
        // Given
        signedInWithProfile(Profile.Empty)
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(AccountAction.DisplayNameChanged("N"))
        viewModel.onAction(AccountAction.SaveProfile)
        advanceUntilIdle()

        // When
        viewModel.onAction(AccountAction.DisplayNameChanged("Ni"))

        // Then
        assertNull(viewModel.uiState.value.profileError)
    }

    @Test
    fun `nothing is saved without changes`() = runTest(testDispatcher) {
        // Given
        signedInWithProfile(Profile(displayName = "Nils", publishAnswersByDefault = false, isSynced = true))
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        viewModel.onAction(AccountAction.SaveProfile)
        advanceUntilIdle()

        // Then
        assertTrue(profiles.saved.isEmpty())
    }

    @Test
    fun `a synced profile does not overwrite what the user is typing`() = runTest(testDispatcher) {
        // Given
        signedInWithProfile(Profile.Empty)
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onAction(AccountAction.DisplayNameChanged("Nils"))

        // When: a sync brings another name from a different device
        profiles.profile.value = Profile(displayName = "Anni", publishAnswersByDefault = false, isSynced = true)
        advanceUntilIdle()

        // Then
        assertEquals("Nils", viewModel.uiState.value.displayNameInput)
        assertEquals("Anni", viewModel.uiState.value.savedDisplayName)
    }

    @Test
    fun `a synced profile fills an untouched form`() = runTest(testDispatcher) {
        // Given
        signedInWithProfile(Profile.Empty)
        val viewModel = viewModel()
        advanceUntilIdle()

        // When
        profiles.profile.value = Profile(displayName = "Anni", publishAnswersByDefault = true, isSynced = true)
        advanceUntilIdle()

        // Then
        assertEquals("Anni", viewModel.uiState.value.displayNameInput)
        assertTrue(viewModel.uiState.value.publishByDefaultInput)
    }
}
