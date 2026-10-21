# Project Overview
Production-grade Kotlin Multiplatform (KMP) app targeting Android and iOS.

# Essential Commands
- Android Build: `./gradlew assembleDebug`
- Run All Unit Tests: `./gradlew testDebugUnitTest :shared:allTests`
- Run Specific Test: `./gradlew :shared:testDebugUnitTest --tests "<FullClassName>"`
- Lint Check: `./gradlew lintDebug`

# Architecture & Tech Stack (Summary)
- Language: Kotlin 2.x
- UI: Jetpack Compose (Android) & Compose Multiplatform (iOS)
- Architecture: Unidirectional Data Flow (MVI) + Clean Architecture
- DI: Koin | Persistence: Room KMP | Network: Ktor Client

# Domain-Specific Guidelines (READ BEFORE CODING)
Before implementing or modifying code, you MUST inspect the corresponding guide:
- Architecture, State & DI: Read `.claude/rules/architecture.md`
- UI, Compose & Performance: Read `.claude/rules/compose.md`
- Multiplatform & Swift Interop: Read `.claude/rules/kmp-guidelines.md`
- Unit Tests & Assertions: Read `.claude/rules/testing.md`

# Universal Hard Constraints (No-Gos)
1. NEVER pass a ViewModel into a reusable/leaf Composable.
2. NEVER import `android.*` inside the `commonMain` source set.
3. NEVER use `GlobalScope` or blocking `runBlocking` in production code.
4. When fixing compilation or test errors, ALWAYS execute the specific Gradle test task to verify the fix before reporting completion.
