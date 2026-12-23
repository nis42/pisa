package com.pisa.app.feature.question.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.pisa.app.feature.question.domain.entity.AnswerStatus
import com.pisa.app.resources.Res
import com.pisa.app.resources.answer_status_in_review
import com.pisa.app.resources.answer_status_private
import com.pisa.app.resources.answer_status_published
import com.pisa.app.resources.answer_status_rejected
import org.jetbrains.compose.resources.stringResource

/** Pill showing who can see the own answer, in the style of [PointsChip]. */
@Composable
internal fun AnswerStatusBadge(status: AnswerStatus, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container: Color, content: Color) = when (status) {
        AnswerStatus.PRIVATE -> colors.surfaceVariant to colors.onSurfaceVariant
        AnswerStatus.IN_REVIEW -> colors.tertiaryContainer to colors.onTertiaryContainer
        AnswerStatus.REJECTED -> colors.errorContainer to colors.onErrorContainer
        AnswerStatus.PUBLISHED -> colors.primaryContainer to colors.onPrimaryContainer
    }
    Surface(shape = CircleShape, color = container, contentColor = content, modifier = modifier) {
        Text(
            text = stringResource(status.label()),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

private fun AnswerStatus.label() = when (this) {
    AnswerStatus.PRIVATE -> Res.string.answer_status_private
    AnswerStatus.IN_REVIEW -> Res.string.answer_status_in_review
    AnswerStatus.REJECTED -> Res.string.answer_status_rejected
    AnswerStatus.PUBLISHED -> Res.string.answer_status_published
}
