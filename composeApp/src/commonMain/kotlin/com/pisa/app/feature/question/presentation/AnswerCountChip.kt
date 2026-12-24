package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pisa.app.resources.Res
import com.pisa.app.resources.question_list_answer_count
import org.jetbrains.compose.resources.pluralStringResource

/** Pill with the number of published answers of a question, next to [PointsChip] in the question list. */
@Composable
internal fun AnswerCountChip(count: Int, modifier: Modifier = Modifier) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer, modifier = modifier) {
        Text(
            text = pluralStringResource(Res.plurals.question_list_answer_count, count, count),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
