package com.pisa.app.feature.question.data.local

import kotlin.test.Test
import kotlin.test.assertEquals

class QuestionSearchTest {

    @Test
    fun `toSearchPattern trims and case-folds including umlauts`() {
        assertEquals("änderung", "  Änderung ".toSearchPattern())
    }

    @Test
    fun `toSearchPattern escapes like wildcards and the escape character`() {
        assertEquals("50\\% a\\_b c\\\\d", "50% a_b c\\d".toSearchPattern())
    }

    @Test
    fun `toSearchPattern turns a blank query into an empty pattern`() {
        assertEquals("", "   ".toSearchPattern())
    }

    @Test
    fun `searchText of a question is its case-folded text`() {
        assertEquals(
            "über die hüllreste",
            QuestionDto(number = 1, text = "Über die Hüllreste", points = 1).searchText,
        )
    }
}
