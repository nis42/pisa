# Architecture Guidelines: MVI & Clean Architecture

## Layer Responsibilities
- **Presentation (`ui/`):** ViewModels, UI State, UI Events. Exposes a single `StateFlow<UiState>`.
- **Domain (`domain/`):** Pure Kotlin. Use cases / interactors executing a single business action (`operator fun invoke(...)`). No Android or Ktor imports.
- **Data (`data/`):** Repositories, DAOs, API clients, DTOs, and domain mappers.

## ViewModel & UDF Pattern
- Expose state via:
  ```kotlin
  private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
  val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()
  ```
- Use `viewModelScope` with structured concurrency.
- One-off events (e.g. show snackbar, navigate) must either be modeled into the UI state or handled via a dedicated `Channel` consumed as a hot flow.

## Dependency Injection (Koin)
- Define modules in `commonMain` using `val sharedModule = module { ... }`.
- Prefer constructor injection. Use `singleOf(::RepositoryImpl) { bind<Repository>() }` and `viewModelOf(::FeatureViewModel)`.
