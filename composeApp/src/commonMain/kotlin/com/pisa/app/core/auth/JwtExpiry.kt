package com.pisa.app.core.auth

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private val jwtBase64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

/**
 * The `exp` claim (epoch seconds) of this JWT, or `null` if the token isn't a readable JWT. Only
 * used to decide when to refresh; the signature is not checked (the server does that).
 */
@OptIn(ExperimentalEncodingApi::class)
internal fun String.jwtExpiresAtEpochSeconds(): Long? = try {
    val payload = split('.').getOrNull(1) ?: return null
    val json = jwtBase64.decode(payload).decodeToString()
    Json.parseToJsonElement(json).jsonObject["exp"]?.jsonPrimitive?.longOrNull
} catch (_: IllegalArgumentException) {
    null
}
