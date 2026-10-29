package com.pisa.app.feature.question.fake

import com.pisa.app.feature.question.data.bundled.QuestionBundledDataSource
import com.pisa.app.feature.question.data.bundled.QuestionCatalogJson

class FakeQuestionBundledDataSource(
    var catalog: QuestionCatalogJson,
    /** When set, [load] throws it, e.g. to simulate a corrupt resource. */
    var error: Exception? = null,
) : QuestionBundledDataSource {
    override suspend fun load(): QuestionCatalogJson = error?.let { throw it } ?: catalog
}
