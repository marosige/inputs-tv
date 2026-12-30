# Inputs for developers

## Build and run

A normal Android Gradle project (Kotlin, Jetpack Compose for TV). With a JDK 17+:

```sh
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest    # unit tests
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

CI runs the unit tests on every push.

## Demo mode

The emulator has no HDMI inputs. To try the UI with sample devices (Apple TV, PlayStation 5, Steam
Deck and an empty port), turn on **Settings → Demo mode** (at the bottom), or:

```sh
adb shell am start -n me.marosi.inputs/.MainActivity --ez demo true
```

In demo mode, choosing an input only shows a toast (except “TV home screen”, which really opens).

## How it works

- **Inputs** come from `TvInputManager.getTvInputList()`. HDMI-CEC devices appear as child inputs
  of an HDMI port; their labels (`loadLabel` / `loadCustomLabel`) are matched against
  [`DeviceCatalog`](../app/src/main/java/me/marosi/inputs/catalog/DeviceCatalog.kt) by
  [`DeviceMatcher`](../app/src/main/java/me/marosi/inputs/catalog/DeviceMatcher.kt). Connection
  state comes from `getInputState`.
- **Switching** sends `ACTION_VIEW` with `TvContract.buildChannelUriForPassthroughInput(inputId)`,
  which the TV's Live TV / input app handles. If that fails, the TV's input app is opened directly.
- **TV home screen.** The stock launcher is added after the inputs as one more source
  (`TvHomeSource`, `SourceKind.TV_HOME`), hidden until the user turns it on. From there it's treated
  like any other input: it can be renamed, reordered and be the automatic selection. It's left out
  when there's no other home app.
- **Remote buttons.** [`HomeButtonService`](../app/src/main/java/me/marosi/inputs/service/HomeButtonService.kt)
  is an accessibility service with key filtering. It handles `KEYCODE_HOME` (short press opens
  Inputs, long press the stock home) and `KEYCODE_TV_INPUT` (opens Inputs, or goes through when
  Inputs is already in front). It can also bring Inputs back when the stock home appears or the TV
  wakes. `cmd package set-home-activity` works on some TVs, but on Google TV the stock launcher
  keeps priority, hence the service. Setup steps are in [AI_SETUP.md](AI_SETUP.md).
- **Photo backgrounds** ([`DailyPhotoRepository`](../app/src/main/java/me/marosi/inputs/data/DailyPhotoRepository.kt)):
  Bing's image archive JSON, Wikipedia's featured feed (Wikimedia Commons picture of the day, only
  landscape ones), Google Earth View images from `gstatic.com/prettyearth` (the IDs are bundled in
  `res/raw/earth_view_ids.txt`), and NASA APOD scraped from `science.nasa.gov/apod` because the
  api.nasa.gov endpoint is unreliable. Each source is fetched at most once a day, scaled to
  1920×1080 and cached on disk.
- **Update check** ([`UpdateChecker`](../app/src/main/java/me/marosi/inputs/data/UpdateChecker.kt)):
  the latest GitHub release's tag is compared with `versionName`. Tag releases like `v1.1`.
- **Settings** are one JSON DataStore (`LauncherSettings`); unknown keys and values fall back to
  the defaults.

## Testing on a real TV

- Keys sent with `adb shell input keyevent` don't reach accessibility services, so the Home and
  Source buttons can only be tested with the real remote.
- Don't `am force-stop` the app on the TV: Android turns the accessibility service off. Update with
  `adb install -r`.
