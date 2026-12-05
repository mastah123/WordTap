# WordTap

![version](https://img.shields.io/badge/version-0.1.0-blue) ![platform](https://img.shields.io/badge/platform-Android%2011%2B-green) ![license](https://img.shields.io/badge/license-MIT-lightgrey)

An on-screen macro for Android that finds words and elements on screen and taps them. It reads menu items, 3-dot options and labelled icons through the Android Accessibility API.

## Screenshots

<!-- Add screenshots here -->
| Macro list | Editor | Floating stop button |
|---|---|---|
| _coming soon_ | _coming soon_ | _coming soon_ |

## Features (v0.1.0)
- Find a word by exact or partial match (visible text or content description) and tap it
- Multi-step macros, stored on-device
- Floating draggable STOP button while a macro runs
- Per-step timeout and stop-on-not-found

## Roadmap
| Version | Focus |
|---|---|
| 0.2 | Draw-box recording, OCR fallback, real tap per step, step editor |
| 0.3 | Auto-scroll until found, screen-settle detection, repeat N times, run history |
| 0.4 | Background learning (word region, scroll distance, timing) |
| 0.5 | Icon matching, Quick Settings tile, export/import, volume-down backup stop |
| 0.6 | Voice-activated macros |

## Setup
1. Install the APK (see Actions artifacts or Releases).
2. Open WordTap, tap **Accessibility**, and enable **WordTap**.
3. On sideloaded installs, if the switch is greyed out: **App info** > three-dot menu > **Allow restricted settings**, then try again.
4. Create a macro, press **Run**, switch to your target app. A 3 s countdown starts, then the red STOP button appears.

## Permissions
- **Accessibility service**: reads on-screen text and performs taps. This is the only permission. The STOP button uses an accessibility overlay, so no "draw over other apps" permission is needed.

## Privacy
Everything stays on the device. WordTap does not use the network and only stores the macros you create.

## Build
CI builds with GitHub Actions (`.github/workflows/build.yml`) using JDK 17 and Gradle 8.9. Locally, open the project in Android Studio. For signed releases, add the secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` and run the **Signed release** workflow. Never commit keystores.

## Limitations
Some apps hide their content from accessibility services or block automation. Use WordTap responsibly and follow each app's terms; automated actions can get accounts flagged.

## License
MIT. See [LICENSE](LICENSE). Testing checklist: [docs/TESTING.md](docs/TESTING.md).
