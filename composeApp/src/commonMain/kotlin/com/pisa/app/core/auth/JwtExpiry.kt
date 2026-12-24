package com.pisa.app.core.auth

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

private val jwtBase64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

/** The payload of this JWT, or `null` if the token isn't a readable JWT. The signature is not checked. */
@OptIn(ExperimentalEncodingApi::class)
private fun String.jwtPayload(): JsonObject? = try {
    val payload = split('.').getOrNull(1)
    payload?.let { Json.parseToJsonElement(jwtBase64.decode(it).decodeToString()).jsonObject }
} catch (_: IllegalArgumentException) {
    null
}

/**
 * The `exp` claim (epoch seconds) of this JWT, or `null` if the token isn't a readable JWT. Only
 * used to decide when to refresh; the signature is not checked (the server does that).
 */
internal fun String.jwtExpiresAtEpochSeconds(): Long? = jwtPayload()?.get("exp")?.jsonPrimitive?.longOrNull

/**
 * The user's role from the `app_metadata.role` claim (e.g. `moderator`, `admin`), or `null` for a normal
 * user. Only decides what the app shows; the backend checks the role itself on every request. A changed
 * role arrives with the next token refresh.
 */
val AuthSession.appRole: String?
    get() = try {
        accessToken.jwtPayload()?.get("app_metadata")?.jsonObject?.get("role")?.jsonPrimitive?.contentOrNull
    } catch (_: IllegalArgumentException) {
        null
    }
