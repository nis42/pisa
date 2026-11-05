# Kotlin Multiplatform (KMP) & iOS Interoperability

## Source Sets Separation
- `commonMain`: 100% platform-agnostic business logic, domain models, and shared UI.
- `androidMain`: Android-specific implementations (e.g. context-dependent helpers). The Android app itself (`MainActivity`, manifest, `applicationId`, `targetSdk`) is the `:androidApp` module, because AGP 9 doesn't allow an Android application in a Kotlin Multiplatform module.
- `iosMain`: Kotlin/Native code interfacing with iOS frameworks via Objective-C/Swift interop.
- `desktopMain`: JVM desktop (Compose Desktop) implementations, e.g. the Swing entry point and JVM Ktor engine.
- `wasmJsMain`: Web implementations. Room uses `WebWorkerSQLiteDriver` with the SQLite WASM worker in `composeApp/web-worker/`. OPFS requires the COOP/COEP headers from `webpack.config.d/sqlite-opfs.js`, and production hosting must send them too.
- iOS targets are `iosArm64` and `iosSimulatorArm64` only. Don't re-add `iosX64`: Room 3 doesn't support it.

## Expect / Actual Usage
- Keep `expect` declarations minimal. Prefer interfaces in `commonMain` and inject platform implementations via Koin instead of heavy `expect/actual` classes.
- For `expect` functions, keep parameter and return types strictly common.

## Swift Interoperability
- Flows exposed to iOS must be consumable via SKIE or converted to async sequences / completion handlers.
- Use explicit types on public declarations in `shared` modules (avoid relying on inferred return types for public APIs).
