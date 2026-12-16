# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

A small Quarkus HTTP server that lists `.txt` markdown files from a configurable directory and renders them as HTML. The static `index.html` (under `src/main/resources/META-INF/resources/`) is the frontend; it calls the REST API to browse and view recipes.

## Build & Run

- Dev mode (hot reload, port 4711): `./gradlew quarkusDev`
- Build runnable app: `./gradlew build` — produces `build/quarkus-app/quarkus-run.jar`
- Run built jar: `java -jar build/quarkus-app/quarkus-run.jar` (run from `build/quarkus-app/` so the external `config/application.properties` is picked up)
- Deployment helper scripts: `scripts/start-server.sh`, `scripts/stop-server.sh` (expect a `quarkus-app/` directory next to them)

Tests: `./gradlew test` (single test: `./gradlew test --tests "FQCN.method"`). `@QuarkusTest`s use the `%test` profile, which reads fixtures from `src/test/resources/recipes` with git disabled.

Android app: a separate Gradle build in `android/` (own wrapper, Android Studio's JDK); commands and structure are in `android/README.md`. Its `domain/RecipeParser` mirrors the metadata and heading rules of the server's `RecipeParser`, so change both together.

## Configuration

All keys live under the `recipes.*` prefix and are mapped by `config/RecipesConfig` (`@ConfigMapping`): `recipes.path`, optional `recipes.git.{remote,branch,username,token}`, and `recipes.sync.{interval,manual-cooldown}`. See the README for details. The dev value is in `src/main/resources/application.properties`; the deployment pattern overrides it via an external `config/application.properties` placed next to `quarkus-run.jar`.

## Architecture

Layers under `net.tfassbender`:

- `rest/RecipesResource` — `/recipes` (list), `/recipes/search?q=` (ingredient search) `/recipes/{name}` (rendered HTML, returned as `text/plain` because the frontend inserts it as a string) and `/recipes/{name}/raw` (the unchanged file, parsed by the Android app).
- `rest/SyncResource` — `GET /sync` (status: `gitEnabled`, `lastSuccess`, `lastError`), `POST /sync` (manual pull, globally rate limited → `429` with `Retry-After`).
- `rest/ImagesResource` — `GET /images/{path}` serves recipe images via `service/ImageService`, which resolves the path inside `<recipes.path>/images` (real-path containment check, extension whitelist without SVG; anything else → 404).
- `rest/ExceptionMappers` — maps domain exceptions to status codes (`RecipeNotFoundException` → 404, `PullCooldownException` → 429, `SyncFailedException` → 500).
- `sync/SyncService` — syncs on startup, via `@Scheduled`, and on manual request; serialized by a lock. A sync = `GitRepositoryClient.update()` (clone-if-missing, else fetch + hard reset + clean) followed by `RecipesService.rebuildIndex()`. On failure the old index is kept and the error recorded in `SyncStatus`.
- `sync/PullCooldown` — lock-free global cooldown (`AtomicReference<Instant>`, injectable `Clock` for tests).
- `service/RecipesService` — holds an immutable `RecipeIndex` (one `IndexedRecipe` per file: summary, pre-rendered HTML, raw content, `## Zutaten` text) behind a `volatile` field, swapped atomically on rebuild. Lookups go by name through the index only, so there is no file-system access per request. Filenames are exposed without the `.txt` extension.
- `service/RecipeParser` — metadata comment lines at the top of the file in any order (`<!-- tags: #a #b -->`, `<!-- image: path/relative/to/images.jpg | optional caption -->`, one image per line, parsed by `service/RecipeImage`), title (first `# ` heading) and ingredient section (`## Zutaten` up to the next level 1/2 heading) extraction.
- `service/IngredientSearch` — scores recipes by distinct query ingredients found among the ingredient section's words; `#tag` terms split results into "has all tags" and "missing tags".
- `service/IngredientTerm` — matching rules per term: light German stemming (strip one of -ern/-en/-er/-es/-e/-n/-s) on both sides, compound matching (word stem ends with term stem, only for stems of 3+ letters to avoid "ei" → "klein"), and `*` wildcards (`hack*` prefix, `*öl` suffix, `*x*` contains).
- `markdown/RecipesMarkdownFormatter` — Flexmark with the Tables extension and `ESCAPE_HTML`, so raw HTML in recipes is rendered as text.
- `META-INF/resources/.well-known/assetlinks.json` — lets Android open recipe links in the app (`com.tfassbender.recipes`, release signing key).

Recipe files are expected to be `.txt` containing markdown.
