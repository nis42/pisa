package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import com.mohamedrejeb.richeditor.ui.material3.OutlinedRichTextEditor
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.core.navigation.LeaveGuard
import com.pisa.app.resources.Res
import com.pisa.app.resources.answer_format_bold
import com.pisa.app.resources.answer_format_bullet_list
import com.pisa.app.resources.answer_format_italic
import com.pisa.app.resources.answer_format_numbered_list
import com.pisa.app.resources.answer_label
import com.pisa.app.resources.answer_leave_cancel
import com.pisa.app.resources.answer_leave_discard
import com.pisa.app.resources.answer_leave_save
import com.pisa.app.resources.answer_leave_text
import com.pisa.app.resources.answer_leave_title
import com.pisa.app.resources.answer_not_synced
import com.pisa.app.resources.answer_save
import com.pisa.app.resources.answer_save_error
import com.pisa.app.resources.answer_unsaved
import com.pisa.app.resources.ic_arrow_back
import com.pisa.app.resources.ic_format_bold
import com.pisa.app.resources.ic_format_italic
import com.pisa.app.resources.ic_format_list_bulleted
import com.pisa.app.resources.ic_format_list_numbered
import com.pisa.app.resources.navigation_back
import com.pisa.app.resources.question_detail_load_error
import com.pisa.app.resources.question_detail_not_found
import com.pisa.app.resources.question_detail_points
import com.pisa.app.resources.question_detail_title
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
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
            editor.setAnswerMarkdown(state.answer)
            isEditorFilled = true
        }
    }
    // annotatedString changes with every text or formatting edit, so this re-exports only then.
    val draftMarkdown = remember(editor.annotatedString) { normalizeAnswerMarkdown(editor.toAnswerMarkdown()) }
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
        LeaveDialog(
            canDiscard = !state.isSaving,
            onSave = {
                showLeaveDialog = false
                onAction(QuestionDetailAction.SaveAnswer(draftMarkdown, leaveAfterwards = true))
            },
            onDiscard = {
                showLeaveDialog = false
                // Returning to this screen after a tab switch restores the editor, so drop the draft there.
                editor.setAnswerMarkdown(state.answer)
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
            )
        },
    ) { innerPadding ->
        val question = state.question
        when {
            state.isLoading -> CenteredBox(Modifier.padding(innerPadding)) { CircularProgressIndicator() }
            question == null && state.loadFailed -> CenteredBox(Modifier.padding(innerPadding)) {
                Text(stringResource(Res.string.question_detail_load_error))
            }
            question == null -> CenteredBox(Modifier.padding(innerPadding)) {
                Text(stringResource(Res.string.question_detail_not_found, state.questionNumber))
            }
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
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

@Composable
private fun CenteredBox(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun QuestionText(question: QuestionUiModel) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PointsChip(text = stringResource(Res.string.question_detail_points, question.points))
            Text(text = question.text, style = MaterialTheme.typography.titleLarge)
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
            FormattingToolbar(editor = editor)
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

/** The formatting that survives as Markdown: bold, italic, bullet and numbered lists. */
@Composable
private fun FormattingToolbar(editor: RichTextState) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        FormatToggle(
            icon = Res.drawable.ic_format_bold,
            label = Res.string.answer_format_bold,
            checked = editor.currentSpanStyle.fontWeight == FontWeight.Bold,
            onToggle = { editor.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold)) },
        )
        FormatToggle(
            icon = Res.drawable.ic_format_italic,
            label = Res.string.answer_format_italic,
            checked = editor.currentSpanStyle.fontStyle == FontStyle.Italic,
            onToggle = { editor.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic)) },
        )
        FormatToggle(
            icon = Res.drawable.ic_format_list_bulleted,
            label = Res.string.answer_format_bullet_list,
            checked = editor.isUnorderedList,
            onToggle = { editor.toggleUnorderedList() },
        )
        FormatToggle(
            icon = Res.drawable.ic_format_list_numbered,
            label = Res.string.answer_format_numbered_list,
            checked = editor.isOrderedList,
            onToggle = { editor.toggleOrderedList() },
        )
    }
}

/**
 * Not focusable: taking focus from the editor would collapse its selection, so the formatting could
 * no longer be applied to the selected text.
 */
@Composable
private fun FormatToggle(icon: DrawableResource, label: StringResource, checked: Boolean, onToggle: () -> Unit) {
    IconToggleButton(
        checked = checked,
        onCheckedChange = { onToggle() },
        modifier = Modifier.focusProperties { canFocus = false },
    ) {
        Icon(painter = painterResource(icon), contentDescription = stringResource(label))
    }
}

@Composable
private fun LeaveDialog(canDiscard: Boolean, onSave: () -> Unit, onDiscard: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(Res.string.answer_leave_title)) },
        text = { Text(stringResource(Res.string.answer_leave_text)) },
        confirmButton = {
            TextButton(onClick = onSave) { Text(stringResource(Res.string.answer_leave_save)) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onCancel) { Text(stringResource(Res.string.answer_leave_cancel)) }
                // A save still running can't be taken back, so there's nothing to discard until it is done.
                TextButton(onClick = onDiscard, enabled = canDiscard) { Text(stringResource(Res.string.answer_leave_discard)) }
            }
        },
    )
}
