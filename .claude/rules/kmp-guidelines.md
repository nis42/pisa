# Kotlin Multiplatform (KMP) & iOS Interoperability

## Source Sets Separation
- `commonMain`: 100% platform-agnostic business logic, domain models, and shared UI.
- `androidMain`: Android-specific implementations (e.g. context-dependent helpers).
- `iosMain`: Kotlin/Native code interfacing with iOS frameworks via Objective-C/Swift interop.

## Expect / Actual Usage
- Keep `expect` declarations minimal. Prefer interfaces in `commonMain` and inject platform implementations via Koin instead of heavy `expect/actual` classes.
- For `expect` functions, keep parameter and return types strictly common.

## Swift Interoperability
- Flows exposed to iOS must be consumable via SKIE or converted to async sequences / completion handlers.
- Use explicit types on public declarations in `shared` modules (avoid relying on inferred return types for public APIs).
