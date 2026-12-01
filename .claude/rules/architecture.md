# Architecture Guidelines: MVI & Clean Architecture (Feature-Based)

## Package Structure
Code is organized **by feature first, then by layer**. Never add top-level `data/`, `domain/` or `presentation/` packages.

```
com.pisa.app/
├── App.kt                      # Shared entry point, Koin bootstrap
├── core/                       # Cross-cutting infrastructure, no feature logic
│   ├── config/                 # AppConfig (BuildKonfig values) + ConfigModule
│   ├── database/               # AppDatabase (Room) + DatabaseModule
│   ├── di/                     # AppModule aggregate, PisaKoinApplication, expect PlatformModule
│   ├── navigation/             # LeaveGuard: lets a screen hold back navigation from the app shell
│   ├── network/                # Shared HttpClient (NetworkModule)
│   ├── sharedui/               # UI components used by several features (e.g. Markdown text, editor toolbar); no feature logic
│   ├── sync/                   # SyncStatus and shared sync primitives
│   └── util/                   # Small helpers, e.g. suspendRunCatching
├── navigation/                 # App shell: bottom navigation (TopLevelDestination) + NavHost
└── feature/
    └── <feature>/
        ├── data/
        │   ├── local/          # Room entity, DAO, <Feature>LocalDataSource
        │   ├── remote/         # DTOs, <Feature>RemoteDataSource (Ktor)
        │   ├── mapper/         # Entity <-> DTO <-> domain mapping
        │   └── repository/     # OfflineFirst<Feature>Repository
        ├── domain/
        │   ├── model/          # Domain models (no Room/serialization annotations)
        │   ├── repository/     # <Feature>Repository interface
        │   └── usecase/        # One use case per business action
        ├── presentation/       # ViewModel, UiState, Action, Screen composables
        │   └── navigation/     # @Serializable routes + NavGraphBuilder.<feature>Graph()
        └── di/                 # <Feature>Module (Koin)
```

- Tests mirror the production package (e.g. `commonTest/.../feature/greeting/presentation/`).
- Platform-specific code (`androidMain`, `iosMain`, `wasmJsMain`) follows the same package layout.

## Feature Boundaries
- A feature must **not** import from another feature's `data/` or `presentation/` packages.
- If features need to share something, move it to `core/` (infrastructure, or `core/sharedui/` for UI components) or expose it via a `domain/` interface.
- `core/` must never depend on `feature/` — the only exceptions are the aggregation points `core/di/AppModule.kt` (feature modules) and `core/database/AppDatabase.kt` (feature entities and DAOs).
- `navigation/` is the app shell and may use every feature's `presentation/navigation/` package (routes, graph builders). Features never navigate to another feature directly; they expose lambdas (e.g. `onOpenQuestion`) and the shell wires them.

## Layer Responsibilities (within a feature)
- **Presentation (`presentation/`):** ViewModels, UI State, UI Actions, Screen composables. Exposes a single `StateFlow<UiState>`.
- **Domain (`domain/`):** Pure Kotlin. Domain models, repository **interfaces**, and use cases executing a single business action (`operator fun invoke(...)`). No Android, Ktor, Room or serialization imports. Never references entities or DTOs.
- **Data (`data/`):** Repository implementations, local/remote data sources, Room entities and DAOs, DTOs, and mappers.

## Repository & Data Sources
- Dependency direction: `ViewModel → UseCase → Repository (domain interface) → LocalDataSource / RemoteDataSource`.
- Each data source is an **interface** plus one implementation (`Room<Feature>LocalDataSource`, `Ktor<Feature>RemoteDataSource`), so repositories are tested with fakes.
- Only the repository combines data sources. ViewModels and use cases never touch DAOs, `HttpClient` or data sources directly.
- Mapping lives in `data/mapper/` as extension functions (`toDomain()`, `toEntity()`, `toDto()`). Entities and DTOs never leave the data layer.
- Repository methods that can fail return `Result<T>`. Wrap them with `suspendRunCatching` (`core/util/`), never plain `runCatching`, which swallows `CancellationException`.

## Offline-First & Sync
- **The local Room database is the single source of truth.** The UI only observes `Flow`s from the local data source. Remote responses are written to the DB, never returned straight to the UI.
- **Reads:** `observe…(): Flow<…>` from local. Initial load and refresh call `sync()`, which updates the DB, and the flow re-emits.
- **Writes:** save locally first with `SyncStatus.PENDING`, then try `sync()`. A failed sync is not a failed save, because the change stays queued.
- **`sync()` order:** (1) push all `PENDING` rows, marking each `SYNCED` only if it is unchanged since the push (conditional `UPDATE … WHERE message = :pushed AND syncStatus = PENDING`); (2) pull the remote state with `upsertIfNotPending`, so unpushed local edits are never overwritten.
- **Conflicts:** last write wins, and local pending changes win over pulled data until they are pushed. Document per feature if a different policy is needed.
- **UI state:** keep showing cached data when a sync fails. Show the sync error *next to* the data (and "pending sync" when `isSynced == false`). Only show a full error screen when nothing is cached.
- Background or periodic sync (WorkManager / BGTaskScheduler) is not implemented yet. When added, it calls the repositories' `sync()` and must not contain sync logic itself.

## Persistence (Room 3 KMP)
- Room 3 (`androidx.room3`) on all targets: `BundledSQLiteDriver` on Android/iOS/desktop, `WebWorkerSQLiteDriver` (OPFS) on web.
- One `AppDatabase` in `core/database/`. Register new entities and DAOs there and bump `version` with a migration (or `@AutoMigration`). Never use destructive migration in production.
- Exported schemas in `composeApp/schemas/` are committed. Never edit them by hand.
- The platform-specific `RoomDatabase.Builder<AppDatabase>` (file path + driver) comes from `PlatformModule`. `DatabaseModule` builds it.
- DAOs: `suspend` functions or `Flow` return types only (Room 3 requirement). Use `@Transaction` for read-modify-write. Persist enums such as `SyncStatus` as their name.
- Entities carry a `syncStatus: SyncStatus` column when the data syncs with the backend.

## ViewModel & UDF Pattern
- Expose state via:
  ```kotlin
  private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
  val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()
  ```
- Use `viewModelScope` with structured concurrency.
- One-off events (e.g. show snackbar, navigate) must either be modeled into the UI state or handled via a dedicated `Channel` consumed as a hot flow.

## Dependency Injection (Koin Annotations)
- Koin definitions are declared with annotations (`org.koin.core.annotation.*`) and generated by the Koin Compiler Plugin (`io.insert-koin.compiler.plugin`). Don't write DSL modules (`module { }`, `singleOf`, …) in production code.
- Each feature defines exactly one module class in `feature/<feature>/di/`: `@Module @ComponentScan("com.pisa.app.feature.<feature>") class <Feature>Module`.
- Annotate data-layer implementations with `@Single` and ViewModels with `@KoinViewModel`. Implemented interfaces (e.g. `QuestionRepository`) are bound automatically; don't add `binds` for them.
- The domain layer stays free of Koin: declare use cases as `@Factory` functions in the feature module (`@Factory fun fooUseCase(repository: FooRepository): FooUseCase = FooUseCase(repository)`).
- Values that need construction code (DAOs, `HttpClient`, `AppDatabase`, `AppConfig`) are `@Single` functions in a module class, e.g. `@Single fun fooDao(database: AppDatabase): FooDao = database.fooDao()`.
- Register every module in `AppModule` (`core/di/AppModule.kt`) via `@Module(includes = [...])`. `PisaKoinApplication` (`@KoinApplication`) is the entry point; `App` starts it with `koinConfiguration<PisaKoinApplication>()`.
- Shared infrastructure (e.g. `HttpClient`, `AppDatabase`) lives in `core/` modules. Platform bindings (Ktor engine, Room builder) come from `@Module expect class PlatformModule` with one `actual` module per target. Android-only Koin setup (`androidContext`) is passed to `App(platformKoinDeclaration = …)`.
- Define modules in `commonMain` (except the `PlatformModule` actuals). Prefer constructor injection.
- The plugin checks the graph at compile time: a missing dependency fails the build (`KOIN-D001`). `KoinGraphTest` (`desktopTest`) additionally starts the real graph.

## Configuration (API Endpoints, Environment Values)
- Never hardcode hosts, URLs or environment values in code. Define them as BuildKonfig fields in `composeApp/build.gradle.kts`.
- Value lookup order: env var (`api.baseUrl` → `API_BASE_URL`) > `local.properties` (gitignored) > `gradle.properties` (committed, non-secret defaults).
- Flavors: `-Pbuildkonfig.flavor=dev|prod`; flavor-specific keys use a suffix (`api.baseUrl.prod`).
- Access values only through the injected `AppConfig` (`core/config/`), never `BuildKonfig` directly.
- API clients use paths relative to the base URL (`httpClient.get("greeting")`); the shared `HttpClient` sets it via `defaultRequest`.
- Never store real secrets this way — everything compiled into the client is extractable. Secrets belong on a backend.

## Adding a New Feature
1. Create `feature/<name>/{data/{local,remote,mapper,repository},domain/{model,repository,usecase},presentation,di}` in `commonMain`.
2. Add the entity and DAO, then register both in `AppDatabase` (bump `version` and add a migration if the DB already shipped).
3. Implement the local/remote data sources and `OfflineFirst<Name>Repository` following the sync rules above.
4. Add `<Name>Module` in `feature/<name>/di/` and include it in `AppModule`.
5. Add tests under `commonTest/.../feature/<name>/` and DAO tests under `desktopTest/` (see `testing.md`).
