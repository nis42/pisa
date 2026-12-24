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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.pisa.app.core.designsystem.component.FastScrollbar
import com.pisa.app.core.designsystem.component.GlassBackground
import com.pisa.app.core.designsystem.component.GlassCard
import com.pisa.app.core.designsystem.component.glassTopAppBarColors
import com.pisa.app.core.designsystem.theme.PisaTheme
import com.pisa.app.resources.Res
import com.pisa.app.resources.ic_arrow_back
import com.pisa.app.resources.ic_close
import com.pisa.app.resources.ic_search
import com.pisa.app.resources.navigation_back
import com.pisa.app.resources.question_list_empty
import com.pisa.app.resources.question_list_points
import com.pisa.app.resources.question_list_retry
import com.pisa.app.resources.question_list_search_action
import com.pisa.app.resources.question_list_search_clear
import com.pisa.app.resources.question_list_search_close
import com.pisa.app.resources.question_list_search_hint
import com.pisa.app.resources.question_list_search_no_results
import com.pisa.app.resources.question_list_sync_error
import com.pisa.app.resources.question_list_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Screen entry point: the only composable that knows the ViewModel.
 *
 * @param onOpenQuestion navigates to the detail of the question with the given number.
 * @param onNavigateUp leaves the list again.
 */
@Composable
fun QuestionListRoot(
    onOpenQuestion: (number: Int) -> Unit,
    onNavigateUp: () -> Unit,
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
        onNavigateUp = onNavigateUp,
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
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEmpty = questions.itemCount == 0
    // A filtered list says nothing about what is cached, so an empty result is "no hits", not "nothing stored".
    val isFiltering = state.isSearchActive && state.searchQuery.isNotBlank()

    // System back closes the search (and clears the filter) before it leaves the screen.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.isSearchActive,
        onBackCompleted = { onAction(QuestionListAction.SetSearchActive(false)) },
    )

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        topBar = {
            QuestionListTopBar(state = state, onAction = onAction, onNavigateUp = onNavigateUp)
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
            when {
                isEmpty && isFiltering -> Column(modifier = Modifier.fillMaxSize()) {
                    if (state.syncError != null) SyncError(reason = state.syncError, onAction = onAction)
                    // While the filtered page loads, show nothing rather than a premature "no hits".
                    if (questions.loadState.refresh !is LoadState.Loading) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.question_list_search_no_results, state.searchQuery.trim()))
                        }
                    }
                }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuestionListTopBar(
    state: QuestionListUiState,
    onAction: (QuestionListAction) -> Unit,
    onNavigateUp: () -> Unit,
) {
    if (state.isSearchActive) {
        // The field owns its text so every keystroke shows up synchronously; the asynchronously
        // collected ui state would lag behind and drop characters or move the cursor while typing.
        var query by rememberSaveable { mutableStateOf(state.searchQuery) }
        val updateQuery = { text: String ->
            query = text
            onAction(QuestionListAction.UpdateSearchQuery(text))
        }
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
        TopAppBar(
            title = {
                TextField(
                    value = query,
                    onValueChange = updateQuery,
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.question_list_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
            },
            navigationIcon = {
                IconButton(onClick = { onAction(QuestionListAction.SetSearchActive(false)) }) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_arrow_back),
                        contentDescription = stringResource(Res.string.question_list_search_close),
                    )
                }
            },
            actions = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { updateQuery("") }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_close),
                            contentDescription = stringResource(Res.string.question_list_search_clear),
                        )
                    }
                }
            },
            colors = glassTopAppBarColors(),
        )
    } else {
        TopAppBar(
            title = { Text(stringResource(Res.string.question_list_title)) },
            navigationIcon = {
                IconButton(onClick = onNavigateUp) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_arrow_back),
                        contentDescription = stringResource(Res.string.navigation_back),
                    )
                }
            },
            actions = {
                IconButton(onClick = { onAction(QuestionListAction.SetSearchActive(true)) }) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_search),
                        contentDescription = stringResource(Res.string.question_list_search_action),
                    )
                }
            },
            colors = glassTopAppBarColors(),
        )
    }
}

@Composable
private fun QuestionList(questions: LazyPagingItems<QuestionUiModel>, onOpenQuestion: (number: Int) -> Unit) {
    val lazyListState = rememberLazyListState()
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = lazyListState,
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
        FastScrollbar(
            state = lazyListState,
            totalItemsCount = questions.itemCount,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (question.publishedAnswerCount > 0) AnswerCountChip(count = question.publishedAnswerCount)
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
