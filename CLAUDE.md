# Project Overview
Production-grade Kotlin Multiplatform (KMP) app targeting Android and iOS.

# Essential Commands
- Android Build: `./gradlew :androidApp:assembleDebug`
- Desktop Run: `./gradlew :composeApp:run` | Hot Reload: `./gradlew :composeApp:hotRunDesktop --auto` | Desktop Package: `./gradlew :composeApp:packageDistributionForCurrentOS`
- Run All Unit Tests: `./gradlew :composeApp:allTests :composeApp:testAndroidHostTest`
- Run Specific Test: `./gradlew :composeApp:desktopTest --tests "<FullClassName>"`
- Lint Check: `./gradlew lintDebug`

# Architecture & Tech Stack (Summary)
- Language: Kotlin 2.x
- UI: Jetpack Compose (Android) & Compose Multiplatform (iOS)
- Architecture: Unidirectional Data Flow (MVI) + Clean Architecture
- DI: Koin Annotations (Koin Compiler Plugin) | Persistence: Room 3 KMP (offline-first) | Network: Ktor Client
- Toolchain: Kotlin 2.4.21, KSP 2.3.13, AGP 9.5.1, Gradle 9.8.2. Gradle needs JDK 17/21 (not 25).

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
4. Do NOT run tests after individual changes. Tests run only right before a commit (see Git Workflow). Compiling to check a change is fine.

# Git Workflow
- Whenever you create a new source file (Kotlin, Gradle/KTS, resources, Room schemas, web worker files, rules), immediately stage it with `git add <path>`.
- Stage only files you created. Never use `git add -A` / `git add .`, and never stage build output or gitignored files (e.g. `local.properties`, `build/`).
- Staging is not committing: only commit when explicitly asked.
- The repository is public: commits must not contain email addresses. Author and committer are `<name> <>`
  (`git config user.email ""`), and commit messages and PR descriptions get no `Co-Authored-By` trailers or other
  addresses. `.githooks/` enforces this; activate it once per clone with `git config core.hooksPath .githooks`.
- Merge pull requests locally, never with GitHub's merge button or `gh pr merge`: GitHub would put `noreply@github.com`
  and the account's commit address into the merge commit, and the hooks can't stop that. Instead:
  `git checkout develop && git pull --ff-only && git merge --no-ff <branch> -m "Merge pull request #<n> from <owner>/<branch>"`,
  then `git push origin develop`; GitHub marks the PR as merged. Delete the branch afterwards.
- Before every commit, run all unit tests (`./gradlew :composeApp:allTests :composeApp:testAndroidHostTest`).
  - All green: commit.
  - Any failure: do NOT commit. Report the failing tests with their output and fix them (or ask) first.
