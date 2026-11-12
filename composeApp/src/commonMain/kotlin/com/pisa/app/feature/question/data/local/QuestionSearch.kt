package com.pisa.app.feature.question.data.local

/** Escape character used in the DAO's `LIKE … ESCAPE` clause. */
internal const val LIKE_ESCAPE: Char = '\\'

/**
 * Turns a user search query into the argument for [QuestionDao.pagingSource]: trimmed, case-folded
 * like [QuestionDto.searchText], and with `LIKE` wildcards (`%`, `_`) and the escape character
 * escaped, so they match literally. A blank query yields `""`, which matches every question.
 */
internal fun String.toSearchPattern(): String = buildString {
    for (char in this@toSearchPattern.trim().toSearchText()) {
        if (char == '%' || char == '_' || char == LIKE_ESCAPE) append(LIKE_ESCAPE)
        append(char)
    }
}
