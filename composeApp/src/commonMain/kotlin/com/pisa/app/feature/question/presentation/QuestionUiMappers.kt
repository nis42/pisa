package com.pisa.app.feature.question.presentation

import com.pisa.app.feature.question.domain.entity.Question

fun Question.toUiModel(): QuestionUiModel = QuestionUiModel(number = number, text = text, points = points)
