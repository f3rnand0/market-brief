# AGENTS.md — market-brief

## Project guidance

- For product scope and intended behavior, read `docs/PRD.md`.
- Before changing runtime behavior, data flow, or package boundaries, read
  `docs/ARCHITECTURE.md` for the current implementation and its limitations.
- When naming domain concepts or writing about them, follow `docs/GLOSSARY.md`.
- Keep implemented behavior separate from requirements and planned work. Update
  the relevant document whenever a change makes it inaccurate.

## Build and style

`./gradlew build` runs `ktlintCheck`, so a style violation fails the build.
Fix violations with `./gradlew ktlintFormat` rather than hand-wrapping. Style
lives in `.editorconfig` (`ktlint_code_style = intellij_idea`, 120 columns);
limit formatting changes to files needed to pass the check.

## Dependency upgrades

Preserve these tested compatibility constraints when upgrading dependencies:

- **Gradle ↔ Kotlin plugin**: the Kotlin plugin sets a minimum Gradle version.
  Upgrade the two together against the Kotlin–Gradle compatibility matrix.
  Verified combination: Gradle 9.8.2 + Kotlin 2.4.21 on JVM 25.
- **`kotlinx-serialization-json`**: coupled to the Kotlin compiler; bump in
  lockstep with the Kotlin plugin.
- **LangChain4j**: align all `langchain4j*` modules via the `langchain4j-bom`.
  Verified: 1.23.0 (`langchain4j-core` + `langchain4j-open-ai`).
- **kaml**: YAML decoding for runtime config. Verified: 0.104.0 with
  kotlinx-serialization 1.12.0.
- **Ktor**: keep every module on the single `ktorVersion` constant.
- **Direct dependencies**: declare the libraries the source imports directly
  (coroutines, SLF4J) instead of relying on transitive versions. Verified:
  `kotlinx-coroutines-core` 1.11.0, `slf4j-api` 2.0.19.
- **ktlint**: the `1.8.0` engine parses with its own bundled Kotlin compiler,
  not the project's. A Kotlin language upgrade that the engine can't parse
  fails the build with a parse error, not a style error — bump ktlint with the
  Kotlin plugin.

## Kotlin naming

Name classes and interfaces with noun phrases. Name collaborators with agent
nouns — `MarketDataFetcher`, `JsonReportStore`, `RssNewsSource` — and put the
action in their methods: `snapshot()`, `fetch()`, `extract()`. Name use cases
with the action they perform, such as `GenerateDailyReport`.

`*Data` names a record (a Kotlin `data class`), not a collaborator.

## Comments and KDoc

Use comments for constraints, rationale, and gotchas that code cannot express.
Use KDoc for caller-visible contracts the signature cannot express, such as
failure semantics. Names, types, and structure should explain ordinary
behavior.

Before finishing, review every comment you added or changed. Remove comments
when a clearer name, type, or assertion can express the intent.
