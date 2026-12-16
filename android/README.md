# Rezepte – Android app

The native Android client of the recipe server: recipe list with tag filter, recipes with scalable and tickable
ingredients, ingredient search, random recipe and links to recipes. The agreed design is in `../doc/mockups`.

This is a **separate Gradle build** (not part of the server's build): open `android/` in Android Studio. Kotlin,
Compose + Material 3, minSdk 31, targetSdk 36. German only, dark only.

## Commands

Run from `android/` (with Android Studio's JDK, e.g. `JAVA_HOME="C:/Program Files/Android/Android Studio/jbr"`):

```sh
./gradlew installDebug           # debug app (…recipes.debug, "Rezepte (Debug)") on the emulator / device
./gradlew testDebugUnitTest      # unit tests (+ the integration test if a server runs on localhost:4711)
./gradlew lintDebug
./gradlew assembleRelease        # app/build/outputs/apk/release/app-release.apk
```

The debug app talks to the local server (`./gradlew quarkusDev` in the repo root). The emulator reaches it at
`http://10.0.2.2:4711/` (the default). On a real device run `adb reverse tcp:4711 tcp:4711` and build with
`-PdevApiBaseUrl=http://localhost:4711/`. Plain HTTP only works for these local hosts in debug builds.

Integration test against another server: `./gradlew testDebugUnitTest -Drecipes.it.baseUrl=http://localhost:4733/`.

## Structure

`com.tfassbender.recipes`:

- `domain/` – plain Kotlin, unit-tested:
  - `RecipeParser` turns a raw recipe file into title, tags, images, ingredients and steps (commonmark-java). The
    metadata and heading rules mirror the server's `RecipeParser`; keep both in step.
  - `Amounts` scales amounts ("1/2 TL", "1-2", "1 Dose (400g)"), `ServingsParser` finds the number of portions.
  - `RecipeFilter` (tags, search, sorting), `RecipeLink` (`https://<host>/#/recipe/<name>`).
- `data/` – `RecipesApi` (OkHttp), `RecipeRepository` (in memory only, no offline storage), `Settings` (DataStore:
  favorites, keep screen on, last ingredient search and random filter).
- `ui/` – one package per page, `common/`, `theme/`. `Navigation.kt` is the whole navigation: a tab, an open recipe, an
  open image. `AppRoot` places them: one page at a time on phones, list and recipe side by side from 840 dp width.
- `AppContainer` – manual dependency injection.

Behavior worth knowing:

- Every paragraph of "Zubereitung" is a numbered step; if there is only one paragraph, each line is.
- Amounts are changed by portions if the text above the ingredients names exactly one number ("~4 Portionen"),
  otherwise by a factor. Ticks and changed amounts last until the app is closed.
- Ingredient matching happens on the server (`/recipes/search`), also for the filter of the random recipe.

## Recipe links

Links are shared in the website's format. Android opens them in the app if the server's
`/.well-known/assetlinks.json` (`../src/main/resources/META-INF/resources/`) names the package and the fingerprint of
the signing key. This is checked when the app is installed, so **deploy the server first**. Android ignores the part
after `#`, so the site's start page opens the app as well.

The debug app isn't verified. To test a link: `adb shell am start -a android.intent.action.VIEW -d
'https://<host>/#/recipe/<name>' com.tfassbender.recipes.debug`. To check the release app: `adb shell pm
get-app-links com.tfassbender.recipes`.

## Release

1. The server address is `siteHost` in `gradle.properties`. The server must support `GET /recipes/{name}/raw`.
2. Signing: `signing/` (gitignored, the repo is public) contains the keystore and `keystore.properties` with
   `storeFile`, `storePassword`, `keyAlias` and `keyPassword`. It is the shared key of the owner's other apps. Every
   update must be signed with the same key; a new key also needs a new fingerprint in `assetlinks.json`.
3. Raise `appVersion` in `app/build.gradle.kts` (versionCode is derived from it), then `./gradlew assembleRelease`.

Fonts: Figtree and Bricolage Grotesque (SIL Open Font License, see `licenses/`).
