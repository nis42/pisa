package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material3.OutlinedRichTextEditor
import com.pisa.app.core.sharedui.MarkdownFormattingToolbar
import com.pisa.app.core.sharedui.UnsavedChangesDialog
import com.pisa.app.core.sharedui.normalizeMarkdownText
import com.pisa.app.core.sharedui.setMarkdownText
import com.pisa.app.core.sharedui.toMarkdownText
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.core.designsystem.theme.question
import com.pisa.app.core.navigation.LeaveGuard
import com.pisa.app.core.platform.isTouchFirstPlatform
import com.pisa.app.resources.Res
import com.pisa.app.resources.answer_label
import com.pisa.app.resources.answer_not_synced
import com.pisa.app.resources.answer_save
import com.pisa.app.resources.answer_save_error
import com.pisa.app.resources.answer_unsaved
import com.pisa.app.resources.ic_arrow_back
import com.pisa.app.resources.ic_refresh
import com.pisa.app.resources.navigation_back
import com.pisa.app.resources.question_detail_load_error
import com.pisa.app.resources.question_detail_not_found
import com.pisa.app.resources.question_detail_points
import com.pisa.app.resources.question_detail_refresh
import com.pisa.app.resources.question_detail_refresh_error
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
 * The answer being edited lives in a [RichTextState] (saved across configuration changes); it starts
 * from the saved answer and is handed to the ViewModel as Markdown on save. Leaving with unsaved
 * changes (back arrow, system back or bottom navigation) asks whether to save them.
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
    val editor = rememberRichTextState()
    var isEditorFilled by rememberSaveable { mutableStateOf(false) }
    // Fill the editor once; later answer emissions (e.g. after saving) must not replace the draft.
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading && !isEditorFilled) {
            editor.setMarkdownText(state.answer)
            isEditorFilled = true
        }
    }
    // annotatedString changes with every text or formatting edit, so this re-exports only then.
    val draftMarkdown = remember(editor.annotatedString) { normalizeMarkdownText(editor.toMarkdownText()) }
    val hasUnsavedChanges = remember(draftMarkdown, state.answer, state.isLoading, isEditorFilled) {
        isEditorFilled && state.hasUnsavedChanges(draftMarkdown)
    }

    var showLeaveDialog by rememberSaveable { mutableStateOf(false) }
    // Where the bottom navigation wants to go once the user has decided. Without it, deciding closes this
    // screen. It is lost on configuration changes, so then the screen closes instead of switching tabs.
    var afterLeaving by remember { mutableStateOf<(() -> Unit)?>(null) }
    val requestLeave = { if (hasUnsavedChanges) showLeaveDialog = true else onNavigateUp() }
    // A tab switch keeps this screen on the tab's back stack, the same as without unsaved changes.
    val leave = {
        val proceed = afterLeaving
        afterLeaving = null
        if (proceed != null) proceed() else onNavigateUp()
    }
    DisposableEffect(leaveGuard, hasUnsavedChanges) {
        val interceptor: (() -> Unit) -> Unit = { proceed ->
            afterLeaving = proceed
            showLeaveDialog = true
        }
        if (hasUnsavedChanges) leaveGuard.intercept(interceptor)
        onDispose { leaveGuard.release(interceptor) }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = hasUnsavedChanges,
        onBackCompleted = {
            afterLeaving = null
            showLeaveDialog = true
        },
    )
    LaunchedEffect(state.closeScreen) {
        if (state.closeScreen) {
            // After a tab switch this screen comes back with the same ViewModel, and must not close again.
            onAction(QuestionDetailAction.CloseScreenHandled)
            leave()
        }
    }

    if (showLeaveDialog) {
        UnsavedChangesDialog(
            canDiscard = !state.isSaving,
            onSave = {
                showLeaveDialog = false
                onAction(QuestionDetailAction.SaveAnswer(draftMarkdown, leaveAfterwards = true))
            },
            onDiscard = {
                showLeaveDialog = false
                // Returning to this screen after a tab switch restores the editor, so drop the draft there.
                editor.setMarkdownText(state.answer)
                leave()
            },
            onCancel = {
                showLeaveDialog = false
                afterLeaving = null
            },
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.question_detail_title, state.questionNumber)) },
                colors = glassTopAppBarColors(),
                navigationIcon = {
                    IconButton(
                        onClick = {
                            afterLeaving = null
                            requestLeave()
                        },
                    ) {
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
        val question = state.question
        RefreshContainer(
            pullToRefresh = isTouchFirstPlatform,
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(QuestionDetailAction.Refresh) },
            modifier = Modifier.padding(innerPadding),
        ) {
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
                    QuestionText(question = question)
                    AnswerEditor(
                        editor = editor,
                        state = state,
                        hasUnsavedChanges = hasUnsavedChanges,
                        onSave = { onAction(QuestionDetailAction.SaveAnswer(draftMarkdown)) },
                    )
                }
            }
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

@Composable
private fun QuestionText(question: QuestionUiModel) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PointsChip(text = stringResource(Res.string.question_detail_points, question.points))
            Text(text = question.text, style = MaterialTheme.typography.question)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnswerEditor(
    editor: RichTextState,
    state: QuestionDetailUiState,
    hasUnsavedChanges: Boolean,
    onSave: () -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MarkdownFormattingToolbar(editor = editor)
            OutlinedRichTextEditor(
                state = editor,
                label = { Text(stringResource(Res.string.answer_label)) },
                minLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val status = when {
                    hasUnsavedChanges -> stringResource(Res.string.answer_unsaved)
                    !state.isAnswerSynced -> stringResource(Res.string.answer_not_synced)
                    else -> null
                }
                Text(
                    text = status.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = onSave, enabled = hasUnsavedChanges && !state.isSaving) {
                    Text(stringResource(Res.string.answer_save))
                }
            }
            if (state.saveFailed) ErrorText(stringResource(Res.string.answer_save_error))
            if (state.loadFailed) ErrorText(stringResource(Res.string.question_detail_load_error))
            if (state.refreshFailed) ErrorText(stringResource(Res.string.question_detail_refresh_error))
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}
