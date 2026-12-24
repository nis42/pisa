package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.core.navigation.LeaveGuard
import com.pisa.app.core.platform.isTouchFirstPlatform
import com.pisa.app.resources.Res
import com.pisa.app.resources.answer_write
import com.pisa.app.resources.ic_arrow_back
import com.pisa.app.resources.ic_refresh
import com.pisa.app.resources.navigation_back
import com.pisa.app.resources.question_detail_load_error
import com.pisa.app.resources.question_detail_not_found
import com.pisa.app.resources.question_detail_refresh
import com.pisa.app.resources.question_detail_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Screen entry point: the only composable that knows the ViewModel.
 *
 * @param onNavigateUp returns to the previous screen (top app bar back button).
 * @param leaveGuard asks before navigation from outside this screen drops unsaved changes.
 */
@Composable
fun QuestionDetailRoot(
    onNavigateUp: () -> Unit,
    leaveGuard: LeaveGuard,
    modifier: Modifier = Modifier,
    viewModel: QuestionDetailViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    QuestionDetailScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateUp = onNavigateUp,
        leaveGuard = leaveGuard,
        modifier = modifier,
    )
}

/**
 * The question, then the user's own answer, then other users' published answers.
 *
 * The own answer is shown read-only ([OwnAnswerCard]); [QuestionDetailUiState.isEditing] swaps in the editor
 * ([AnswerEditorCard]) working on an [AnswerDraft]. Leaving with unsaved changes asks first
 * ([LeaveConfirmation]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionDetailScreen(
    state: QuestionDetailUiState,
    onAction: (QuestionDetailAction) -> Unit,
    onNavigateUp: () -> Unit,
    leaveGuard: LeaveGuard,
    modifier: Modifier = Modifier,
) {
    val draft = rememberAnswerDraft(state)
    val leaveConfirmation = rememberLeaveConfirmation(
        hasUnsavedChanges = draft.hasUnsavedChanges,
        closeScreen = state.closeScreen,
        leaveGuard = leaveGuard,
        onNavigateUp = onNavigateUp,
        onCloseScreenHandled = { onAction(QuestionDetailAction.CloseScreenHandled) },
    )
    LeaveConfirmationDialog(
        confirmation = leaveConfirmation,
        canDiscard = !state.isSaving,
        onSaveAndLeave = {
            onAction(QuestionDetailAction.SaveAnswer(draft.markdown, draft.publish, leaveAfterwards = true))
        },
        // Returning to this screen after a tab switch shows the saved answer, not the dropped draft.
        onDiscard = { onAction(QuestionDetailAction.CancelEditing) },
    )

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.question_detail_title, state.questionNumber)) },
                colors = glassTopAppBarColors(),
                navigationIcon = {
                    IconButton(onClick = leaveConfirmation::requestLeave) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = stringResource(Res.string.navigation_back),
                        )
                    }
                },
                actions = {
                    // Touch screens pull to refresh instead; see RefreshContainer below.
                    if (!isTouchFirstPlatform) {
                        ReloadButton(isRefreshing = state.isRefreshing, onClick = { onAction(QuestionDetailAction.Refresh) })
                    }
                },
            )
        },
    ) { innerPadding ->
        RefreshContainer(
            pullToRefresh = isTouchFirstPlatform,
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(QuestionDetailAction.Refresh) },
            modifier = Modifier.padding(innerPadding),
        ) {
            QuestionDetailContent(state = state, draft = draft, onAction = onAction)
        }
    }
}

@Composable
private fun QuestionDetailContent(
    state: QuestionDetailUiState,
    draft: AnswerDraft,
    onAction: (QuestionDetailAction) -> Unit,
) {
    val question = state.question
    when {
        state.isLoading -> CenteredBox { CircularProgressIndicator() }
        question == null && state.loadFailed -> CenteredBox {
            Text(stringResource(Res.string.question_detail_load_error))
        }
        question == null -> CenteredBox {
            Text(stringResource(Res.string.question_detail_not_found, state.questionNumber))
        }
        else -> Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            QuestionCard(question = question)
            when {
                state.isEditing -> AnswerEditorCard(
                    draft = draft,
                    state = state,
                    onSave = { onAction(QuestionDetailAction.SaveAnswer(draft.markdown, draft.publish)) },
                    onCancel = { onAction(QuestionDetailAction.CancelEditing) },
                )
                state.hasAnswer -> OwnAnswerCard(state = state, onEdit = { onAction(QuestionDetailAction.StartEditing) })
                else -> Button(
                    onClick = { onAction(QuestionDetailAction.StartEditing) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(Res.string.answer_write))
                }
            }
            StatusErrors(state = state)
            PublishedAnswersSection(
                answers = state.publishedAnswers,
                loadFailed = state.publishedAnswersFailed,
                canReport = state.isSignedIn,
                isReporting = state.isReporting,
                reportOutcome = state.reportOutcome,
                onReport = { authorId, reason, comment ->
                    onAction(QuestionDetailAction.ReportAnswer(authorId, reason, comment))
                },
                onReportOutcomeShown = { onAction(QuestionDetailAction.ReportOutcomeShown) },
            )
        }
    }
}

/**
 * Wraps the content in pull-to-refresh on touch platforms. The content must scroll vertically for the
 * gesture to start; elsewhere (desktop, web) it is just a box, and the reload button does the job.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshContainer(
    pullToRefresh: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (pullToRefresh) {
        PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = modifier) { content() }
    } else {
        Box(modifier = modifier) { content() }
    }
}

/** Reload icon for the top app bar; shows a small spinner and ignores clicks while refreshing. */
@Composable
private fun ReloadButton(isRefreshing: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = !isRefreshing) {
        if (isRefreshing) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Icon(
                painter = painterResource(Res.drawable.ic_refresh),
                contentDescription = stringResource(Res.string.question_detail_refresh),
            )
        }
    }
}

@Composable
private fun CenteredBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // Scrollable (if only by a little) so that pull-to-refresh also works on these placeholder states.
    Box(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) { content() }
}
