package com.pisa.app.feature.question.data.bundled

import kotlin.test.Test
import kotlin.test.assertEquals

class QuestionCatalogParserTest {

    @Test
    fun `parses version and questions and ignores unknown keys`() {
        // Given
        val json = """
            {
              "version": 3,
              "comment": "ignored",
              "questions": [
                { "number": 1, "text": "Erste Frage", "points": 3, "category": "ignored" }
              ]
            }
        """.trimIndent()

        // When
        val catalog = parseQuestionCatalog(json)

        // Then
        assertEquals(
            QuestionCatalogJson(
                version = 3,
                questions = listOf(QuestionJson(number = 1, text = "Erste Frage", points = 3)),
            ),
            catalog,
        )
    }
}
