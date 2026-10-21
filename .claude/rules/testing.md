# Testing Standards

## Stack
- Framework: `kotlin.test`, Kotest Assertions (optional)
- Concurrency: `kotlinx-coroutines-test` (`runTest`, `StandardTestDispatcher`)
- Flow Testing: `app.cash.turbine:turbine`
- Mocking: `io.mockk:mockk` (Android unit tests) or fake implementations for pure KMP.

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
