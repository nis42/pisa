package com.pisa.app.core.auth

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSessionStore(initial: AuthSession? = null) : SessionStore {
    val session = MutableStateFlow(initial)

    override fun observe(): Flow<AuthSession?> = session

    override suspend fun get(): AuthSession? = session.value

    override suspend fun save(session: AuthSession) {
        this.session.value = session
    }

    override suspend fun clear() {
        session.value = null
    }
}

/** A JWT-shaped token whose payload carries [exp] (epoch seconds); header and signature are dummies. */
fun fakeJwt(exp: Long): String {
    val payload = """{"exp":$exp}""".encodeToByteArray()
    val encoded = kotlin.io.encoding.Base64.UrlSafe
        .withPadding(kotlin.io.encoding.Base64.PaddingOption.ABSENT)
        .encode(payload)
    return "header.$encoded.signature"
}
