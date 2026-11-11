package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.pisa.app.core.designsystem.component.GlassBackground
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.core.designsystem.theme.PisaTheme
import com.pisa.app.resources.Res
import com.pisa.app.resources.question_list_empty
import com.pisa.app.resources.question_list_points
import com.pisa.app.resources.question_list_retry
import com.pisa.app.resources.question_list_sync_error
import com.pisa.app.resources.question_list_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Screen entry point: the only composable that knows the ViewModel.
 *
 * @param onOpenQuestion navigates to the detail of the question with the given number.
 */
@Composable
fun QuestionListRoot(
    onOpenQuestion: (number: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuestionListViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val questions = viewModel.questions.collectAsLazyPagingItems()

    QuestionListScreen(
        state = state,
        questions = questions,
        onAction = viewModel::onAction,
        onOpenQuestion = onOpenQuestion,
        modifier = modifier,
    )
}

/**
 * Leaf/reusable composable: only state, the paged items and an action lambda, no ViewModel reference
 * (see Universal Hard Constraint #1).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionListScreen(
    state: QuestionListUiState,
    questions: LazyPagingItems<QuestionUiModel>,
    onAction: (QuestionListAction) -> Unit,
    onOpenQuestion: (number: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEmpty = questions.itemCount == 0
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(title = { Text(stringResource(Res.string.question_list_title)) }, colors = glassTopAppBarColors())
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
            when {
                // Nothing stored yet: initial import or initial failure.
                isEmpty && state.syncError != null -> SyncError(reason = state.syncError, onAction = onAction)
                isEmpty && state.isSyncing -> CircularProgressIndicator()
                isEmpty -> Text(stringResource(Res.string.question_list_empty))
                else -> Column(modifier = Modifier.fillMaxSize()) {
                    if (state.syncError != null) SyncError(reason = state.syncError, onAction = onAction)
                    QuestionList(questions = questions, onOpenQuestion = onOpenQuestion)
                }
            }
        }
    }
}

@Composable
private fun QuestionList(questions: LazyPagingItems<QuestionUiModel>, onOpenQuestion: (number: Int) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(count = questions.itemCount, key = questions.itemKey { it.number }) { index ->
            // Null while the page holding this item is still loading: keep its place with an empty card.
            val question = questions[index]
            if (question != null) {
                QuestionItem(question = question, onClick = { onOpenQuestion(question.number) })
            } else {
                QuestionItemPlaceholder()
            }
        }
    }
}

@Composable
private fun QuestionItem(question: QuestionUiModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    GlassCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            NumberBadge(
                number = question.number,
                modifier = Modifier.align(Alignment.TopStart),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, end = 16.dp, bottom = 16.dp, start = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PointsChip(text = stringResource(Res.string.question_list_points, question.points))
                }
                Text(text = question.text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

/** A short and a long question on the glass background, as they appear in the list. */
@Preview(widthDp = 400, heightDp = 360)
@Composable
private fun QuestionItemPreview() {
    PisaTheme {
        GlassBackground {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                QuestionItem(
                    question = QuestionUiModel(number = 1, text = "Was ist ein Myzel?", points = 2),
                    onClick = {},
                )
                QuestionItem(
                    question = QuestionUiModel(
                        number = 12,
                        text = "Nennen Sie jeweils eine Pilzart mit deutlich erkennbaren Resten einer " +
                            "Gesamthülle, Teilhülle, Gesamt- und Teilhülle sowie eine Art ohne Hüllreste.",
                        points = 4,
                    ),
                    onClick = {},
                )
            }
        }
    }
}

/** Empty card with the height of a typical [QuestionItem] (header and two lines), shown while its page loads. */
@Composable
private fun QuestionItemPlaceholder() {
    GlassCard(modifier = Modifier.fillMaxWidth().height(136.dp)) {}
}

/** The question number on a primary-to-tertiary gradient badge attached directly to the top-left corner. */
@Composable
private fun NumberBadge(number: Int, modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    val gradient = remember(colorScheme) { Brush.linearGradient(listOf(colorScheme.primary.copy(alpha = .5f), colorScheme.tertiary.copy(alpha = .5f))) }
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 0.dp, bottomEnd = 16.dp, bottomStart = 0.dp)
    Box(
        modifier = modifier
            .background(gradient, shape)
            .size(44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = number.toString(), style = MaterialTheme.typography.titleMedium, color = colorScheme.onPrimary)
    }
}

@Composable
private fun SyncError(reason: String, onAction: (QuestionListAction) -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = stringResource(Res.string.question_list_sync_error, reason))
            Button(onClick = { onAction(QuestionListAction.Retry) }) {
                Text(stringResource(Res.string.question_list_retry))
            }
        }
    }
}
