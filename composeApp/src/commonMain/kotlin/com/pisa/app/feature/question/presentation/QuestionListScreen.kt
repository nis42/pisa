package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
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
        topBar = { TopAppBar(title = { Text(stringResource(Res.string.question_list_title)) }) },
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
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp)) {
        items(count = questions.itemCount, key = questions.itemKey { it.number }) { index ->
            // Null while the page holding this item is still loading.
            val question = questions[index]
            if (question != null) QuestionItem(question = question, onClick = { onOpenQuestion(question.number) })
            HorizontalDivider()
        }
    }
}

@Composable
private fun QuestionItem(question: QuestionUiModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text = "${question.number}.", style = MaterialTheme.typography.titleMedium)
        Text(text = question.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(text = stringResource(Res.string.question_list_points, question.points), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun SyncError(reason: String, onAction: (QuestionListAction) -> Unit) {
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
