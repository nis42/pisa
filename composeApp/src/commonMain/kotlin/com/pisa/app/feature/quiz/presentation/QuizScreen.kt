package com.pisa.app.feature.quiz.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.mohamedrejeb.richeditor.model.RichTextState
import com.pisa.app.core.designsystem.component.GlassBackground
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.core.navigation.LeaveGuard
import com.pisa.app.core.sharedui.MarkdownFormattingToolbar
import com.pisa.app.core.sharedui.MarkdownTextEditor
import com.pisa.app.core.sharedui.rememberMarkdownSourceMode
import com.pisa.app.core.sharedui.MarkdownText
import com.pisa.app.core.sharedui.UnsavedChangesDialog
import com.pisa.app.core.sharedui.normalizeMarkdownText
import com.pisa.app.core.sharedui.setMarkdownText
import com.pisa.app.core.sharedui.toMarkdownText
import com.pisa.app.core.designsystem.theme.PisaTheme
import com.pisa.app.core.designsystem.theme.question
import com.pisa.app.feature.quiz.domain.entity.QuizRating
import com.pisa.app.resources.Res
import com.pisa.app.resources.ic_arrow_back
import com.pisa.app.resources.ic_arrow_forward
import com.pisa.app.resources.ic_edit
import com.pisa.app.resources.navigation_back
import com.pisa.app.resources.quiz_back
import com.pisa.app.resources.quiz_card_position
import com.pisa.app.resources.quiz_empty
import com.pisa.app.resources.quiz_error
import com.pisa.app.resources.quiz_error_unknown
import com.pisa.app.resources.quiz_finished_summary
import com.pisa.app.resources.quiz_finished_title
import com.pisa.app.resources.quiz_next
import com.pisa.app.resources.quiz_no_answer
import com.pisa.app.resources.quiz_points
import com.pisa.app.resources.quiz_previous
import com.pisa.app.resources.quiz_question_number
import com.pisa.app.resources.quiz_rated_count
import com.pisa.app.resources.quiz_rating_bad
import com.pisa.app.resources.quiz_rating_good
import com.pisa.app.resources.quiz_rating_perfect
import com.pisa.app.resources.quiz_restart
import com.pisa.app.resources.quiz_retry
import com.pisa.app.resources.quiz_tap_to_flip
import com.pisa.app.resources.quiz_tap_to_flip_back
import com.pisa.app.resources.quiz_title
import com.pisa.app.resources.quiz_answer_placeholder
import com.pisa.app.resources.quiz_cancel_edit
import com.pisa.app.resources.quiz_edit_answer
import com.pisa.app.resources.quiz_save_answer
import com.pisa.app.resources.quiz_save_error
import com.pisa.app.resources.quiz_write_answer
import com.pisa.app.resources.quiz_your_answer
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

/** Screen entry point: the only composable that knows the ViewModel. */
@Composable
fun QuizRoot(
    onNavigateUp: () -> Unit,
    leaveGuard: LeaveGuard,
    modifier: Modifier = Modifier,
    viewModel: QuizViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    QuizScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateUp = onNavigateUp,
        leaveGuard = leaveGuard,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    state: QuizUiState,
    onAction: (QuizAction) -> Unit,
    onNavigateUp: () -> Unit,
    leaveGuard: LeaveGuard,
    modifier: Modifier = Modifier,
) {
    val inProgress = state as? QuizUiState.InProgress
    val isEditing = inProgress?.isEditing == true
    // The draft of the answer being edited: a new one per edit, saveable, so it survives rotation and
    // tab switches while the ViewModel still is in editing mode.
    val editor: RichTextState? = if (inProgress != null && inProgress.isEditing) {
        key(inProgress.current.number) {
            rememberSaveable(saver = RichTextState.Saver) {
                RichTextState().apply { setMarkdownText(inProgress.current.answer.orEmpty()) }
            }
        }
    } else {
        null
    }
    // annotatedString changes with every text or formatting edit, so this re-exports only then.
    val draftMarkdown = editor?.let { remember(it, it.annotatedString) { normalizeMarkdownText(it.toMarkdownText()) } }
    val savedAnswer = inProgress?.current?.answer
    val savedMarkdown = remember(savedAnswer) { normalizeMarkdownText(savedAnswer.orEmpty()) }
    val hasUnsavedChanges = draftMarkdown != null && draftMarkdown != savedMarkdown

    // Navigation from outside (the bottom bar) waits for the user's decision about unsaved changes.
    var showLeaveDialog by remember { mutableStateOf(false) }
    var afterLeaving by remember { mutableStateOf<(() -> Unit)?>(null) }
    DisposableEffect(leaveGuard, hasUnsavedChanges) {
        val interceptor: (() -> Unit) -> Unit = { proceed ->
            afterLeaving = proceed
            showLeaveDialog = true
        }
        if (hasUnsavedChanges) leaveGuard.intercept(interceptor)
        onDispose { leaveGuard.release(interceptor) }
    }
    // "Save" in the dialog leaves once the answer is stored; if saving fails, the user stays.
    val saveFailed = inProgress?.saveFailed == true
    LaunchedEffect(isEditing, saveFailed) {
        val proceed = afterLeaving ?: return@LaunchedEffect
        if (!isEditing) {
            afterLeaving = null
            proceed()
        } else if (saveFailed) {
            afterLeaving = null
        }
    }
    if (showLeaveDialog && editor != null) {
        UnsavedChangesDialog(
            canDiscard = inProgress?.isSaving != true,
            onSave = {
                showLeaveDialog = false
                onAction(QuizAction.SaveAnswer(draftMarkdown.orEmpty()))
            },
            onDiscard = {
                showLeaveDialog = false
                val proceed = afterLeaving
                afterLeaving = null
                onAction(QuizAction.CancelEdit)
                proceed?.invoke()
            },
            onCancel = {
                showLeaveDialog = false
                afterLeaving = null
            },
        )
    }

    // While an answer is edited, back (system or top bar) closes the editor instead of the quiz.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isEditing,
        onBackCompleted = { onAction(QuizAction.CancelEdit) },
    )
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.quiz_title)) },
                navigationIcon = {
                    IconButton(onClick = { if (isEditing) onAction(QuizAction.CancelEdit) else onNavigateUp() }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_arrow_back),
                            contentDescription = stringResource(Res.string.navigation_back),
                        )
                    }
                },
                colors = glassTopAppBarColors(),
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
            when (state) {
                QuizUiState.Loading -> CircularProgressIndicator()
                QuizUiState.Empty -> Text(stringResource(Res.string.quiz_empty), modifier = Modifier.padding(16.dp))
                is QuizUiState.Error -> Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = state.message?.let { stringResource(Res.string.quiz_error, it) }
                            ?: stringResource(Res.string.quiz_error_unknown),
                        textAlign = TextAlign.Center,
                    )
                    Button(onClick = { onAction(QuizAction.Restart) }) { Text(stringResource(Res.string.quiz_retry)) }
                }
                is QuizUiState.InProgress -> QuizInProgress(state = state, editor = editor, onAction = onAction)
                is QuizUiState.Finished -> QuizFinished(
                    state = state,
                    onRestart = { onAction(QuizAction.Restart) },
                    onNavigateUp = onNavigateUp,
                )
            }
        }
    }
}

@Composable
private fun QuizInProgress(state: QuizUiState.InProgress, editor: RichTextState?, onAction: (QuizAction) -> Unit) {
    // imePadding: the card shrinks above the keyboard while the answer is edited.
    Column(
        modifier = Modifier.fillMaxSize().imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // While editing, the card gets all the room: progress, rating and card navigation are hidden.
        if (!state.isEditing) QuizProgress(state = state)
        CardStack(state = state, editor = editor, onAction = onAction, modifier = Modifier.weight(1f).fillMaxWidth())
        if (!state.isEditing) {
            // Fixed height, so the stack doesn't jump when the rating buttons appear.
            Box(modifier = Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                if (state.isFlipped) {
                    RatingButtons(selected = state.currentRating, onRate = { onAction(QuizAction.Rate(it)) })
                } else {
                    Text(
                        text = stringResource(Res.string.quiz_tap_to_flip),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            CardNavigation(state = state, onAction = onAction)
        }
    }
}

/** Progress counts rated cards, not the position (that is shown below the stack). */
@Composable
private fun QuizProgress(state: QuizUiState.InProgress) {
    Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LinearProgressIndicator(
                progress = { state.ratings.size / state.cards.size.toFloat() },
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(Res.string.quiz_rated_count, state.ratings.size, state.cards.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
}

/**
 * The top card plus up to two cards behind it, each a bit smaller and lower, so the stack shows how many
 * cards are left. The top card slides in the direction of travel when the current card changes.
 */
@Composable
private fun CardStack(
    state: QuizUiState.InProgress,
    editor: RichTextState?,
    onAction: (QuizAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardsBehind = (state.cards.lastIndex - state.currentIndex).coerceAtMost(MAX_CARDS_BEHIND)
    Box(modifier = modifier) {
        for (depth in cardsBehind downTo 1) {
            GlassCard(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = STACK_OFFSET * MAX_CARDS_BEHIND)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleX = 1f - depth * 0.05f
                        scaleY = 1f - depth * 0.05f
                        translationY = (STACK_OFFSET * depth).toPx()
                        alpha = 1f - depth * 0.3f
                        // Offscreen, so the mask below only cuts this card, not what is behind it.
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        // The top card is translucent: keep only the strip that sticks out below it
                        // (in this card's unscaled coordinates) and fade out everything above.
                        val visibleEnd = size.height - (STACK_OFFSET * depth).toPx() / (1f - depth * 0.05f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black),
                                startY = visibleEnd - STACK_FADE.toPx(),
                                endY = visibleEnd,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {}
        }
        // Each card keeps the side it was on while it slides out; flipping or editing the shown card
        // (same index) updates it in place without a transition.
        AnimatedContent(
            targetState = TopCard(
                index = state.currentIndex,
                isFlipped = state.isFlipped,
                back = BackSide(isEditing = state.isEditing, isSaving = state.isSaving, saveFailed = state.saveFailed),
            ),
            contentKey = { it.index },
            transitionSpec = {
                val direction = if (targetState.index > initialState.index) 1 else -1
                (slideInHorizontally { it * direction } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it * direction } + fadeOut())
            },
            modifier = Modifier.fillMaxSize().padding(bottom = STACK_OFFSET * MAX_CARDS_BEHIND),
        ) { top ->
            val card = state.cards[top.index]
            FlipCard(
                card = card,
                isFlipped = top.isFlipped,
                rating = state.ratings[card.number],
                back = top.back,
                editor = editor.takeIf { top.back.isEditing },
                onAction = onAction,
                onFlip = { onAction(QuizAction.Flip) },
                onSwipe = { forward -> onAction(if (forward) QuizAction.Next else QuizAction.Previous) },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** A card that turns over around its vertical axis when tapped and can be swiped to the next or previous card. */
@Composable
private fun FlipCard(
    card: QuizCardUiModel,
    isFlipped: Boolean,
    rating: QuizRating?,
    back: BackSide,
    editor: RichTextState?,
    onAction: (QuizAction) -> Unit,
    onFlip: () -> Unit,
    onSwipe: (forward: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    // While the answer is edited, taps and drags belong to the editor, not to flipping or swiping.
    val gesturesEnabled = !back.isEditing
    val rotation by animateFloatAsState(targetValue = if (isFlipped) 180f else 0f, animationSpec = tween(400))
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { SWIPE_THRESHOLD.toPx() }
    var dragX by remember { mutableFloatStateOf(0f) }
    val currentOnSwipe by rememberUpdatedState(onSwipe)

    GlassCard(
        onClick = if (gesturesEnabled) onFlip else null,
        modifier = modifier
            .pointerInput(gesturesEnabled) {
                if (!gesturesEnabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (abs(dragX) > swipeThresholdPx) currentOnSwipe(dragX < 0)
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        dragX += amount
                    },
                )
            }
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density.density
                // The card follows the finger a little, so a swipe feels connected.
                translationX = dragX / 3f
            },
    ) {
        if (rotation <= 90f) {
            CardFront(card = card, rating = rating)
        } else {
            // Counter-rotate the back so its content isn't mirrored.
            Box(modifier = Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                CardBack(card = card, rating = rating, back = back, editor = editor, onAction = onAction)
            }
        }
    }
}

@Composable
private fun CardFront(card: QuizCardUiModel, rating: QuizRating?) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        CardHeader(card = card, rating = rating)
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = card.question,
            style = MaterialTheme.typography.question,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.weight(1f))
    }
}

/** What the card at [index] shows when it is on top: which side, and the editing state of its answer. */
@Immutable
private data class TopCard(val index: Int, val isFlipped: Boolean, val back: BackSide)

/** The state of editing the own answer on the answer side of a card. */
@Immutable
private data class BackSide(
    val isEditing: Boolean,
    val isSaving: Boolean,
    val saveFailed: Boolean,
)

@Composable
private fun CardBack(
    card: QuizCardUiModel,
    rating: QuizRating?,
    back: BackSide,
    editor: RichTextState?,
    onAction: (QuizAction) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CardHeader(card = card, rating = rating)
        Text(
            text = stringResource(Res.string.quiz_your_answer),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        if (back.isEditing && editor != null) {
            CardAnswerEditor(
                editor = editor,
                isSaving = back.isSaving,
                saveFailed = back.saveFailed,
                onCancel = { onAction(QuizAction.CancelEdit) },
                onSave = { onAction(QuizAction.SaveAnswer(it)) },
                modifier = Modifier.weight(1f),
            )
        } else {
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (card.answer != null) {
                    MarkdownText(markdown = card.answer, style = MaterialTheme.typography.bodyLarge)
                } else {
                    HintText(stringResource(Res.string.quiz_no_answer))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.quiz_tap_to_flip_back),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onAction(QuizAction.EditAnswer) }) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_edit),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        stringResource(
                            if (card.answer != null) Res.string.quiz_edit_answer else Res.string.quiz_write_answer,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun HintText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        fontStyle = FontStyle.Italic,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Edits the own answer right on the card; [editor] holds the draft until it is saved or discarded. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardAnswerEditor(
    editor: RichTextState,
    isSaving: Boolean,
    saveFailed: Boolean,
    onCancel: () -> Unit,
    onSave: (markdown: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        var markdownSource by rememberMarkdownSourceMode()
        MarkdownFormattingToolbar(
            editor = editor,
            markdownSource = markdownSource,
            onMarkdownSourceChange = { markdownSource = it },
            modifier = Modifier.fillMaxWidth(),
        )
        MarkdownTextEditor(
            editor = editor,
            markdownSource = markdownSource,
            placeholder = { Text(stringResource(Res.string.quiz_answer_placeholder)) },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
        if (saveFailed) {
            Text(
                text = stringResource(Res.string.quiz_save_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            TextButton(onClick = onCancel, enabled = !isSaving) {
                Text(stringResource(Res.string.quiz_cancel_edit))
            }
            Button(onClick = { onSave(editor.toMarkdownText()) }, enabled = !isSaving) {
                Text(stringResource(Res.string.quiz_save_answer))
            }
        }
    }
}

/** Question number, points and, once rated, a dot in the rating's color. */
@Composable
private fun CardHeader(card: QuizCardUiModel, rating: QuizRating?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.quiz_question_number, card.number),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.weight(1f))
        if (rating != null) RatingDot(rating = rating)
        Text(
            text = stringResource(Res.string.quiz_points, card.points),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RatingButtons(selected: QuizRating?, onRate: (QuizRating) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        QuizRating.entries.forEach { rating ->
            // Tinted glass: a translucent wash of the rating's color with a colored outline and label.
            // Re-rating a card shows what it was rated before with a stronger tint and outline.
            val isSelected = rating == selected
            Button(
                onClick = { onRate(rating) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = rating.color.copy(alpha = if (isSelected) 0.45f else 0.2f),
                    contentColor = rating.color,
                ),
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, rating.color.copy(alpha = if (isSelected) 1f else 0.6f)),
            ) {
                Text(stringResource(rating.label))
            }
        }
    }
}

@Composable
private fun CardNavigation(state: QuizUiState.InProgress, onAction: (QuizAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { onAction(QuizAction.Previous) }, enabled = state.hasPrevious) {
            Icon(
                painter = painterResource(Res.drawable.ic_arrow_back),
                contentDescription = stringResource(Res.string.quiz_previous),
            )
        }
        Text(
            text = stringResource(Res.string.quiz_card_position, state.currentIndex + 1, state.cards.size),
            style = MaterialTheme.typography.bodyMedium,
        )
        IconButton(onClick = { onAction(QuizAction.Next) }, enabled = state.hasNext) {
            Icon(
                painter = painterResource(Res.drawable.ic_arrow_forward),
                contentDescription = stringResource(Res.string.quiz_next),
            )
        }
    }
}

@Composable
private fun QuizFinished(state: QuizUiState.Finished, onRestart: () -> Unit, onNavigateUp: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(Res.string.quiz_finished_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(Res.string.quiz_finished_summary, state.total),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                QuizRating.entries.reversed().forEach { rating ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RatingDot(rating = rating)
                        Text(text = stringResource(rating.label), modifier = Modifier.weight(1f))
                        Text(text = (state.counts[rating] ?: 0).toString(), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.quiz_restart))
        }
        OutlinedButton(onClick = onNavigateUp, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.quiz_back))
        }
    }
}

@Composable
private fun RatingDot(rating: QuizRating) {
    Box(modifier = Modifier.size(12.dp).background(rating.color, CircleShape))
}

private val QuizRating.color: Color
    get() = when (this) {
        QuizRating.BAD -> Color(0xFFE53935)
        QuizRating.GOOD -> Color(0xFFFDD835)
        QuizRating.PERFECT -> Color(0xFF43A047)
    }

private val QuizRating.label: StringResource
    get() = when (this) {
        QuizRating.BAD -> Res.string.quiz_rating_bad
        QuizRating.GOOD -> Res.string.quiz_rating_good
        QuizRating.PERFECT -> Res.string.quiz_rating_perfect
    }

private const val MAX_CARDS_BEHIND = 2
private val STACK_OFFSET = 12.dp
private val STACK_FADE = 8.dp
private val SWIPE_THRESHOLD = 72.dp

@Preview(widthDp = 400, heightDp = 720)
@Composable
private fun QuizScreenPreview() {
    PisaTheme {
        GlassBackground {
            QuizScreen(
                state = QuizUiState.InProgress(
                    cards = listOf(
                        QuizCardUiModel(number = 12, question = "Was ist ein Myzel?", points = 2, answer = "Das **Pilzgeflecht**."),
                        QuizCardUiModel(number = 3, question = "Nennen Sie drei Lamellenpilze.", points = 3, answer = null),
                        QuizCardUiModel(number = 7, question = "Was ist eine Volva?", points = 2, answer = null),
                    ),
                    ratings = mapOf(12 to QuizRating.GOOD),
                ),
                onAction = {},
                onNavigateUp = {},
                leaveGuard = LeaveGuard(),
            )
        }
    }
}
