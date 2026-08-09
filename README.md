# Plainer

A home-screen launcher for aftermarket Android head units — the cheap double-DIN
units that ship with a stock launcher nobody enjoys using at 70 mph.

One landscape screen, split down the middle: a live map on the left, whatever is
playing on the right, and a dock of large round buttons underneath.

![Plainer home screen](docs/screenshots/home.png)


## What it does

- **Now playing, from any app.** Reads the active media session, so Spotify, a
  local player, YouTube Music or the Bluetooth AVRCP bridge all show up the same
  way: artwork, title, artist, seek bar and transport controls. When more than
  one app is playing, the dropdown at the top switches between them.
- **Map without Google.** Tiles come from OpenStreetMap via osmdroid and location
  from the platform `LocationManager`, so the map works on units that ship
  without Google Play Services. Shows current position, speed, and hands searches
  off to whichever navigation app is installed.
- **A dock you can rearrange.** Seven slots, defaulting to settings, phone, media,
  navigation, equalizer, all-apps and play/pause. Long-press any slot to point it
  at an installed app instead; long-press the clock to reach settings no matter
  how you have mangled the dock.
- **App drawer** with search, plus long-press for app info, uninstall, or pinning
  to the dock.
- **Volume** on a vertical slider tied to the music stream, in sync with the
  hardware knob and steering-wheel buttons.
- **Driving-oriented defaults**: dark only, big touch targets, screen kept awake,
  system bars hidden, 24-hour clock — all switchable in settings.

### App drawer and settings

| | |
| --- | --- |
| ![App drawer](docs/screenshots/app-drawer.png) | ![Settings](docs/screenshots/settings.png) |

Before permissions are granted, both panels say so and offer the fix rather than
sitting empty:

![First run, before permissions](docs/screenshots/home-no-media-access.png)

These are real renders of the shipping composables at 1024x600 — the resolution
of the most common aftermarket double-DIN panel — produced by
[`ScreenshotTest`](app/src/test/java/app/plainer/screenshots/ScreenshotTest.kt)
and refreshed with:

```bash
./gradlew testDebugUnitTest    # writes app/build/screenshots/*.png
```

Sample track metadata and app icons are stand-ins; map tiles are absent because
osmdroid fetches them over the network, which the offline renderer does not do.

## Installing

Grab an APK from the CI artifacts (or build one, below) and sideload it:

```bash
adb connect 192.168.1.x:5555      # most head units expose ADB over Wi-Fi
adb install -r app-release.apk
```

Then make it the home screen: press the unit's Home button and pick Plainer as
the default, or open **Plainer → Settings → Default launcher**.

Two permissions do real work and are worth granting on first run:

| Permission | Why | Where |
| --- | --- | --- |
| Notification access | The only way Android hands out media-session control | Settings → Media controls → Grant |
| Location | Puts the car on the map and shows speed | Settings → Location → Grant |

Everything degrades gracefully: no notification access means the media panel
shows a prompt instead of artwork, no location means the map still pans and
zooms, just without a marker.

## Building

Needs JDK 17+ and the Android SDK (platform 34, build-tools 34.0.0).

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease      # ~1.5 MB, minified and shrunk
./gradlew testDebugUnitTest
```

`assembleRelease` signs with the debug key unless you point it at your own:

```bash
export PLAINER_KEYSTORE=/path/to/plainer.jks
export PLAINER_KEYSTORE_PASSWORD=… PLAINER_KEY_ALIAS=… PLAINER_KEY_PASSWORD=…
./gradlew assembleRelease
```

GitHub Actions builds both variants on every push and uploads them as artifacts.

## Compatibility

`minSdk 21`, `targetSdk 34`, landscape. That covers essentially every aftermarket
unit in circulation, from the old MTCD boards on Android 5 to current Android 13
units. There is no dependency on Google Play Services anywhere in the app.

## How it is put together

Kotlin and Jetpack Compose, one module, no DI framework — a hand-wired
[`AppContainer`](app/src/main/java/app/plainer/AppContainer.kt) owns five
repositories and the UI collects their `StateFlow`s.

| Piece | File |
| --- | --- |
| Media sessions → now playing | [`media/MediaSessionRepository.kt`](app/src/main/java/app/plainer/media/MediaSessionRepository.kt) |
| Notification listener (media access) | [`media/PlainerNotificationListener.kt`](app/src/main/java/app/plainer/media/PlainerNotificationListener.kt) |
| Installed apps and icons | [`apps/AppRepository.kt`](app/src/main/java/app/plainer/apps/AppRepository.kt) |
| GPS without Play Services | [`location/LocationRepository.kt`](app/src/main/java/app/plainer/location/LocationRepository.kt) |
| Preferences (DataStore) | [`settings/SettingsRepository.kt`](app/src/main/java/app/plainer/settings/SettingsRepository.kt) |
| Outbound intents, defensively | [`system/Launchers.kt`](app/src/main/java/app/plainer/system/Launchers.kt) |
| Screens | [`ui/`](app/src/main/java/app/plainer/ui) |

A few decisions worth knowing about:

- **osmdroid over Google Maps.** No API key, no Play Services, and tiles cache to
  internal storage so no storage permission is needed either.
- **`LocationManager` over the fused provider.** Same reason.
- **Every intent is wrapped.** Head-unit ROMs are wildly inconsistent; a missing
  dialer or equalizer activity produces a toast, never a crash.
- **Position is extrapolated.** `PlaybackState` only publishes a position sample,
  so the seek bar projects from it using the reported playback speed.

Map data © OpenStreetMap contributors, [ODbL](https://www.openstreetmap.org/copyright).
