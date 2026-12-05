# WordTap

![version](https://img.shields.io/badge/version-0.5.0-blue) ![platform](https://img.shields.io/badge/platform-Android%2011%2B-green) ![license](https://img.shields.io/badge/license-MIT-lightgrey)

An on-screen macro for Android that finds words and elements on screen and taps them. It reads menu items, 3-dot options and labelled icons through the Android Accessibility API.

## Screenshots

<!-- Add screenshots here -->
| Macro list | Editor | Floating stop button |
|---|---|---|
| _coming soon_ | _coming soon_ | _coming soon_ |

## Features (v0.5.0)
- Record macros: draw a box, see what was detected, tap for real, verify the screen changed
- Detects text via accessibility, with on-device OCR as a fallback; position taps for text-free icons
- Auto-scroll until the word is found, with end-of-list and scroll-limit stops
- Repeat a macro N times with a pause between runs
- Run history with success or failure per step
- Background learning of word position, scroll distance and load times (on-device, can be paused or reset)
- Icon matching for targets with no text (image match, with position fallback)
- Quick Settings tile and optional floating GO button for one-tap launch; volume-down twice as a backup stop
- Export and import of macros as a JSON file
- Step editor: reorder, copy, delete, wait time, scroll, skip-or-stop, ask-before-tap
- Floating draggable STOP button while a macro runs
- Everything stored on-device

## Roadmap
| Version | Focus |
|---|---|
| 0.2 | Done: recording, OCR fallback, verified taps, step editor |
| 0.3 | Done: auto-scroll, repeat N times, run history |
| 0.4 | Done: background learning |
| 0.5 | Done: icon matching, tile, GO button, export/import, volume stop |
| 0.6 | Voice-activated macros |

## Setup
1. Install the APK (see Actions artifacts or Releases).
2. Open WordTap, tap **Accessibility**, and enable **WordTap**.
3. On sideloaded installs, if the switch is greyed out: **App info** > three-dot menu > **Allow restricted settings**, then try again.
4. Tap **Record macro**, name it, and WordTap minimizes. Open the screen you need and use the recording panel: **Draw box** around the target, check the detected text, then **Tap**. Repeat for each step, then **Done**.
5. Press **Run** on the macro, switch to your target app. A 3 s countdown starts, then the red STOP button appears.

## Permissions
- **Accessibility service**: reads on-screen text, takes screenshots for OCR and icon matching, performs taps, and watches the volume-down key for the backup stop. This is the only permission. The STOP button uses an accessibility overlay, so no "draw over other apps" permission is needed.

## Privacy
Everything stays on the device. WordTap does not use the network and only stores the macros you create.

## Build
CI builds with GitHub Actions (`.github/workflows/build.yml`) using JDK 17 and Gradle 8.9. Locally, open the project in Android Studio. For signed releases, add the secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` and run the **Signed release** workflow. Never commit keystores.

## Limitations
- Icon matching needs a clear, high-contrast image. It does not handle resized or rotated icons (a different screen size or icon size needs a new recording).
- Quick Settings tile: add it yourself from the edit button of your Quick Settings panel.
- Learning only starts after 3 verified runs of a step, and never uses data from failed or stopped runs.
- Screens with no accessibility text cannot be verified, so they are not learned from.
- Auto-scroll uses the largest scrollable list on screen. Horizontal carousels and nested lists may need a separate step.
- OCR reads Latin scripts only for now. Apps that block screenshots (secure windows) cannot be read by OCR; accessibility text still works.
- Undo during recording presses Back, which does not always reverse a tap.
Some apps hide their content from accessibility services or block automation. Use WordTap responsibly and follow each app's terms; automated actions can get accounts flagged.

## License
MIT. See [LICENSE](LICENSE). Testing checklist: [docs/TESTING.md](docs/TESTING.md).
