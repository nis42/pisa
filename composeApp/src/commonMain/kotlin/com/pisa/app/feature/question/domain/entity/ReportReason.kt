package com.pisa.app.feature.question.domain.entity

/** Why a user reports another user's published answer. */
enum class ReportReason {
    /** Offensive, insulting or otherwise unacceptable. */
    INAPPROPRIATE,

    /** Wrong in a way that could be dangerous (e.g. a poisonous mushroom described as edible). */
    WRONG_OR_DANGEROUS,

    /** Advertising or unrelated content. */
    SPAM,

    OTHER,
}

/** The user reported too many answers within a day (the backend allows 20). */
class ReportLimitReachedException : IllegalStateException("too many reports today")

/** The longest comment a report can have. */
const val REPORT_COMMENT_MAX_LENGTH: Int = 500
