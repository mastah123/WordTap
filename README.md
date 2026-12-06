# WordTap

**Screen macros for Android that read what is on screen, then tap it for you.**

![Version](https://img.shields.io/badge/version-0.6.1-blue)
![Android](https://img.shields.io/badge/Android-11%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4)
![License](https://img.shields.io/badge/license-MIT-lightgrey)

[![Download the latest APK](https://img.shields.io/badge/Download-latest%20APK-3DDC84?style=for-the-badge&logo=android&logoColor=white)](../../releases/latest)

Signed builds are on the [Releases page](../../releases). Every push to `master` also uploads a debug APK to the Actions tab.

WordTap records a sequence of taps as macros that find their targets by what they say or look like, not by fixed screen coordinates. A macro that taps "More options", then "Report" keeps working when the menu moves, the list scrolls or the app is slow to load. Everything runs on the device.

## Highlights

**Record by drawing a box**
- Draw a box around a target, check what WordTap detected, and tap it for real. The step is marked verified when the screen changes.
- Targets are found through the accessibility tree first, then on-device OCR, then icon image matching, with a recorded position as the last resort.

**Playback that adapts**
- Auto-scroll finds words below or above the fold, and stops at the end of the list or a scroll limit.
- Waits for the screen to settle, checks that each step landed on the expected screen, and applies per-step timeouts, skip-or-stop rules and ask-before-tap prompts.
- Repeat a macro N times, with a run history that shows success or failure per step.

**Learns quietly in the background**
- Remembers where a word usually appears, how many scrolls it takes and how long screens load. Hints only shorten the search, and the target is always confirmed on screen first.
- Learns only from verified successes of finished runs, and drops a hint after two misses in a row. Can be paused or reset.

**Start it your way**
- Quick Settings tile, an optional floating GO button, voice commands (push-to-talk or a wake word), or the app itself.

**Built to be stopped**
- A draggable STOP button, volume-down twice, and "stop" by voice all end a run immediately.

**Portable**
- Export and import macros, including icon images, as a JSON file.

## How it works

```mermaid
flowchart LR
    App[Compose app] --> Store[(Macros, history and learning as JSON)]
    App --> Service
    Tile[Quick Settings tiles] --> Service
    Button[GO and STOP buttons] --> Service
    Voice[Voice commands] --> Service

    subgraph Service[Accessibility service]
        Runner[Macro runner] --> Finder[Target finder]
        Finder --> Tree[Accessibility tree]
        Finder --> OCR[On-device OCR]
        Finder --> Icon[Icon matcher]
        Runner --> Scroll[Scroller]
        Runner --> Tap[Tapper]
        Runner --> Learn[Learning hints]
    end
```

For each step the runner works through the same ladder: wait briefly for the word, scroll to look for it if allowed, then tap and wait for the next screen. Learned hints reorder the search (look in the usual place first, scroll straight to the usual spot) but never skip the check that the target is really there.

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.0, coroutines |
| UI | Jetpack Compose, Material 3 |
| Automation | Android AccessibilityService (tree reading, gestures, screenshots) |
| Text recognition | ML Kit text recognition, bundled model, no network |
| Icon matching | Own coarse-to-fine grayscale matcher (no native libraries) |
| Voice | Android SpeechRecognizer, offline model preferred |
| Storage | JSON files and preferences in app-private storage |
| Build | Gradle 8.9, Android Gradle Plugin 8.5, GitHub Actions |
| Targets | minSdk 30 (Android 11), targetSdk 34 |

## Project structure

```
app/src/main/java/com/wordtap/app/
  model/     Macro, Step, run records, learning data
  data/      JSON storage, export and import, icon files, settings
  engine/    Target finding, OCR, icon matching, scrolling, macro runner, learning rules
  service/   Accessibility service, overlays, recording, tile, quick launch
  voice/     Voice matching, push-to-talk, hands-free service
  ui/        Compose screens: macros, editor, history, learning, settings
app/src/test/   Unit tests for the pure logic
docs/TESTING.md  Manual test checklist
.github/workflows/  Build and release pipelines
```

## Getting started

**Requirements:** Android 11 or newer, and JDK 17 plus Android Studio (or Gradle 8.9) to build.

1. **Download** the latest APK with the button above, or build it yourself. CI builds a debug APK on every push to `master`, and tagged releases publish a signed APK.
2. **Install** it and open WordTap.
3. **Enable the service:** tap **Accessibility**, then turn on **WordTap**. For sideloaded installs, if the switch is greyed out, open **App info**, use the three-dot menu and choose **Allow restricted settings**, then try again.
4. **Record a macro:** tap **Record macro**, name it, open the screen you need, then use the panel: **Draw box**, check the detection, **Tap**, repeat, and **Done**.
5. **Run it** from the macro card, the Quick Settings tile or the GO button. A three-second countdown lets you switch to the target app.

## Voice commands

Give a macro a voice phrase in its editor, for example "auto report".

- **Push-to-talk:** tap the **WordTap Voice** tile (or **Speak a command** in the app) and say the phrase.
- **Hands-free (optional):** turn on the wake word in Settings, then say it before the phrase: "wordtap auto report". The microphone stays on in a foreground service with a visible notification. While a macro runs, only "stop" is accepted.
- **Safety:** by default WordTap asks "Run this macro?" before a voice command starts anything.
- **Privacy:** recognition uses the phone's offline speech model when "Require on-device" is on (Android 12 or newer, offline language installed). Turn it off to also allow the phone's speech service, which may send audio to its provider.

## Permissions and privacy

| Permission | Why | Required |
|---|---|---|
| Accessibility service | Read on-screen text, tap, scroll, take screenshots for OCR and icon matching, watch the volume-down key | Yes |
| Microphone | Voice commands | Only for voice |
| Foreground service (microphone) and notifications | Hands-free listening | Only for hands-free |

- The app does not request the INTERNET permission.
- Macros, run history, learned hints and icon images stay in app-private storage. Learning stores positions, scroll counts and timings, not screen text.
- Export files contain your macros and icon images. Import only files you trust, since a macro can tap things on your screen.
- Some apps hide their content from accessibility services or block screenshots. Automating apps can also break their terms of service or get accounts flagged, so use it responsibly.

## Quality

- Unit tests cover text matching, icon matching, screen signatures, learning rules, voice matching, JSON storage, history, and export and import safety. CI runs them on every push.
- `docs/TESTING.md` is a manual checklist for the parts that need a device: recording, playback, scrolling, overlays, voice and the tile.

## Build and release

- **Build** (`.github/workflows/build.yml`): unit tests, debug APK and an unsigned release compile on every push and pull request.
- **Release** (`.github/workflows/release.yml`): builds a signed APK, runs the tests, and on a version tag publishes a GitHub Release with release notes taken from `CHANGELOG.md` and a SHA-256 checksum file.
- **Secrets:** add `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` under *Settings > Secrets and variables > Actions*. Never commit a keystore.

To cut a release: bump `versionCode` and `versionName` in `app/build.gradle.kts`, add the version to `CHANGELOG.md`, commit, then push a matching tag.

```bash
git tag v0.6.1
git push origin v0.6.1
```

The workflow stops if the tag does not match `versionName`.

## Limitations

- OCR reads Latin scripts only.
- Icon matching needs a clear, high-contrast image and does not handle resized or rotated icons.
- Auto-scroll uses the largest scrollable list on screen. Horizontal carousels and nested lists may need their own step.
- Screens with no accessibility text cannot be verified, so they are not learned from.
- Offline voice needs Android 12 or newer.
- Hands-free listening uses battery and is not restarted by the system after a reboot until the app is opened.

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for every version, from the first tap engine (0.1) to voice commands (0.6).

## License

MIT. See [LICENSE](LICENSE).
