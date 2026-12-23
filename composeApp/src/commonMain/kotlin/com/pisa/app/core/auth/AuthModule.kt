package com.pisa.app.core.auth

import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Module

/**
 * Bindings of the shared session infrastructure (the user-facing auth feature lives in `feature/auth`).
 * The platform-specific [SecretStore] comes from `PlatformModule`.
 */
@Module
@ComponentScan("com.pisa.app.core.auth")
class AuthModule
