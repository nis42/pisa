# Testing Standards

## Stack
- Framework: `kotlin.test`, Kotest Assertions (optional)
- Concurrency: `kotlinx-coroutines-test` (`runTest`, `StandardTestDispatcher`)
- Flow Testing: `app.cash.turbine:turbine`
- Mocking: fake implementations (KMP). MockK isn't set up; add it to the `androidHostTest` source set only when an Android-only test needs it.

## Rules & Structure
1. Every Use Case and ViewModel must have automated test coverage.
2. Structure tests using Given-When-Then or Arrange-Act-Assert.
3. Test Flow emissions using Turbine:
   ```kotlin
   viewModel.uiState.test {
       assertEquals(DetailUiState.Loading, awaitItem())
       viewModel.onAction(DetailAction.LoadData)
       assertEquals(DetailUiState.Success(data), awaitItem())
       cancelAndIgnoreRemainingEvents()
   }
   ```
4. Never use `Thread.sleep()`; always control virtual time via `advanceUntilIdle()` or test dispatchers.
5. Test names must not contain `()`, `.`, `:` or other characters that Kotlin/Native rejects. Use plain words and `-`.

## Data Layer Tests
- **Repositories:** test with fake data sources in `commonTest/.../feature/<name>/fake/` (`Fake<Name>LocalDataSource`, `Fake<Name>RemoteDataSource`). The local fake must mirror the DAO's sync semantics (pending rows win, conditional `markSynced`).
- **Offline-first cases to cover:** pull into local; failure keeps cached data; offline write stays `PENDING`; pending is pushed before pull; pulls never overwrite pending.
- **ViewModels and use cases:** use a `Fake<Name>Repository`.
- **Remote data sources:** use Ktor `MockEngine` with `createHttpClient(engine, AppConfig(...))` and assert method, URL and body.
- **DAOs / Room SQL:** test against a real in-memory database in `desktopTest` (JVM):
  ```kotlin
  Room.inMemoryDatabaseBuilder<AppDatabase>().setDriver(BundledSQLiteDriver()).build()
  ```
