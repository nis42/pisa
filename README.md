# pisa

**Die App für Pilzsachverständige** – a learning app for people preparing for the mushroom expert
(Pilzsachverständige) exam. Browse the official question catalog, write and keep your own answers,
and test yourself with quizzes.

## Screenshots

<p>
  <img src="docs/screenshots/screenshot01.png" alt="Quiz: question side of a card" width="320">
  <img src="docs/screenshots/screenshot02.png" alt="Quiz: answer side with self-rating" width="320">
</p>

## Features

- **Question catalog** with search and fast scroll
- **Own answers** per question, written in a rich text (Markdown) editor; stored offline-first and synced with the backend
- **Quiz**: 10 random questions as stacked flip cards. Rate your own answer (Schlecht / Gut / Perfekt) and see a summary at the end
- Runs on **Android, iOS, desktop and web**

## Tech stack

- Kotlin Multiplatform + Compose Multiplatform (Android, iOS, desktop, wasm)
- MVI + Clean Architecture, organised by feature
- Koin Annotations, Room 3 (offline-first), Ktor Client

## Getting started

Gradle needs JDK 17 or 21.

| Task | Command |
| --- | --- |
| Android build | `./gradlew :androidApp:assembleDebug` |
| Desktop run | `./gradlew :composeApp:run` |
| Desktop hot reload | `./gradlew :composeApp:hotRunDesktop --auto` |
| All unit tests | `./gradlew :composeApp:allTests :composeApp:testAndroidHostTest` |
| Lint | `./gradlew lintDebug` |

Architecture and coding guidelines are in [`.claude/rules/`](.claude/rules/).
