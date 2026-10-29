package com.pisa.app.feature.question.data.bundled

import com.pisa.app.resources.Res
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/** The question catalog shipped with the app; seeds the local database. */
interface QuestionBundledDataSource {
    suspend fun load(): QuestionCatalogJson
}

@Single
class ResourceQuestionBundledDataSource : QuestionBundledDataSource {
    override suspend fun load(): QuestionCatalogJson =
        parseQuestionCatalog(Res.readBytes(QUESTIONS_FILE).decodeToString())

    companion object {
        const val QUESTIONS_FILE: String = "files/questions.json"
    }
}

private val catalogJson = Json { ignoreUnknownKeys = true }

fun parseQuestionCatalog(json: String): QuestionCatalogJson = catalogJson.decodeFromString(json)
