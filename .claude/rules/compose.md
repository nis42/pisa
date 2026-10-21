# Jetpack & Compose Multiplatform Guidelines

## State Hoisting & API Design
- Top-level screen Composable collects state:
  ```kotlin
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  FeatureScreen(state = state, onAction = viewModel::onAction)
  ```
- Sub-Composables must only accept immutable state models and action lambdas `(Event) -> Unit`.

## Performance & Stability
- Annotate UI models with `@Immutable` or `@Stable` if they contain collections or external types.
- Avoid allocating objects inside Composable bodies without `remember`.
- Use `derivedStateOf` when state changes frequently (e.g. scroll offsets, text filtering).

## Navigation
- Use Jetpack Type-Safe Navigation:
  ```kotlin
  @Serializable data class UserProfileRoute(val userId: String)
  ```
- Avoid passing complex serializable objects across routes; pass unique IDs and load state in the destination ViewModel.
