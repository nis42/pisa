package com.pisa.app.feature.question.data.mapper

import com.pisa.app.feature.question.data.bundled.QuestionJson
import com.pisa.app.feature.question.data.local.QuestionDto
import com.pisa.app.feature.question.data.remote.QuestionRemoteDto
import com.pisa.app.feature.question.domain.entity.Question

fun QuestionDto.toEntity(): Question = Question(number = number, text = text, points = points)

fun Question.toDto(): QuestionDto = QuestionDto(number = number, text = text, points = points)

fun QuestionJson.toDto(): QuestionDto = QuestionDto(number = number, text = text, points = points)

fun QuestionRemoteDto.toDto(): QuestionDto = QuestionDto(number = number, text = text, points = points)
