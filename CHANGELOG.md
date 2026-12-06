# Changelog

All notable changes to this project are documented here.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versioning: bug fix = patch, new feature = minor, breaking change = major.

## [0.6.1] - 2026-12-03

### Fixed
- Build error in the macro list screen: the quick-launch state was used before it was declared.

### Changed
- README: added a download button that links to the latest release.

## [0.6.0] - 2026-12-03

### Added
- Voice commands. Give a macro a voice phrase in its editor and say it to start the macro.
  - Push-to-talk through a "WordTap Voice" Quick Settings tile or the "Speak a command" button.
  - Optional hands-free mode: say a wake word first ("wordtap auto report"). It runs as a foreground service with a visible notification. While a macro runs, only "stop" is accepted.
  - Speech is matched on whole phrases with a small tolerance for recognition slips. Phrases that match equally well run nothing.
  - "Run this macro?" prompt before a voice command starts anything (can be turned off).
  - Offline recognition by default. A "Require on-device" switch controls whether the phone's speech service may be used.
- Release pipeline: pushing a version tag builds a signed APK and publishes a GitHub Release with notes from this changelog and a checksum file. The tag must match the app version.
- The build workflow now also compiles the release variant.

### Changed
- README rewritten as a project overview.
- New permissions, all for voice only: microphone, foreground service (microphone) and notifications.
- Lint no longer stops the build on warnings.

## [0.5.0] - 2026-12-03

### Added
- Icon matching: a box with no text is saved as an image and found again on screen, near its usual spot first, then everywhere. Works with brightness changes and scrolling. Faint or flat images are refused and saved as a position tap instead.
- Quick Settings tile: runs your quick-launch macro, or stops the running one. The shade closes before the macro starts.
- Floating GO button (optional, in Settings): tap runs the quick-launch macro, long-press opens a menu of all macros. During a run it becomes the red STOP button in the same place.
- Quick-launch switch in the macro editor.
- Backup stop: press volume-down twice to stop a running macro (the volume does not change during a run).
- Export and import of all macros (with icon images) to a JSON file. Imports never overwrite, replace unsafe ids and clamp values.
- Settings screen.
- New match mode "Icon" in the step editor.

### Changed
- The accessibility service now also requests key-event filtering (for the volume stop) and describes it in its description.
- Recording a box with no text now offers Icon image or Position.

## [0.4.0] - 2026-12-03

### Added
- Background learning, on by default, fully on-device. It learns where each word usually appears, how many scrolls it takes to reach it, and how long the screen takes to load.
- Hints are shortcuts only: the word is always found and confirmed on screen before tapping.
  - Region hint: OCR reads the usual area first, and with several matches the one nearest the usual place wins.
  - Scroll hint: scrolls quickly to just before the usual spot, then searches normally.
  - Timing hint: if screens have been loading slowly, the wait is extended automatically (up to 3 times your setting, never shorter).
- Learns only from verified successes (word found, tapped, next screen appeared) in runs that finish. Failed and stopped runs teach nothing.
- Rolling window of the latest 20 successes per step. A hint that fails twice in a row is dropped and relearned, which also adapts to app updates that move things.
- Separate learning per app, screen size and font size.
- Learning screen: shows what was learned in plain words, an on/off switch, and reset per macro or for everything.
- Every step now has a stable id so learning survives edits and restarts.

### Changed
- The step check after a tap now reports whether the step was verified.

## [0.3.0] - 2026-12-03

### Added
- Auto-scroll: when a word is not on screen, WordTap scrolls down, then up, until it appears. It stops at the end of the list, when a scroll no longer changes the screen, or at a per-step scroll limit (15 by default).
- Repeat a macro N times with a pause between runs (set in the macro editor).
- Run history: the last 50 runs with success or failure per step, how each target was found, scrolls used and time taken. Open it from the History button.
- Live status shows the current run (x of N) and scroll progress.
- Per-step "Scroll to find it" switch and scroll limit.

### Changed
- Existing steps now scroll to find missing words. Turn it off per step in the step editor.
- Screen-settle detection also drives scrolling, with a faster check between pages.
- OCR is checked on every page while scrolling.

## [0.2.0] - 2026-12-03

### Added
- Recording: floating panel with Draw box, Tap, Save only, Redraw, Undo, Done and Cancel. Draw a box around the target, check what was detected, then tap for real.
- Detection of the boxed content: accessibility text first, then on-device OCR (ML Kit, Latin scripts) when the screen exposes no text.
- Position steps for icons with no text: the macro taps the recorded spot.
- Real tap during recording with verification: a step gets a "verified" badge when the screen changed. A fingerprint of the new screen is saved and used to confirm the step landed during playback.
- Warning when the boxed text looks like it changes by itself (timers, counters).
- OCR fallback during playback when a word is not in the accessibility tree.
- Recorded box is a hint: with several matches, the one nearest the recorded spot is chosen.
- Full-screen macro editor: rename, add, edit, move up/down, copy and delete steps.
- Per-step settings: wait time, stop or skip when not found, and "ask before tapping" (confirmation prompt during playback).
- "Record" on a saved macro appends more steps to it.
- Screen-settle detection after each tap instead of a fixed delay.

### Changed
- Playback waits for the recorded next screen (up to 4 s) before moving on.
- Macros are re-read from disk when the app resumes, so recordings made by the service appear immediately. Existing macros load unchanged.
- The accessibility service now also requests the screenshot capability (no extra permission prompt).

### Removed
- The old single-screen macro dialog, replaced by the full-screen editor.

## [0.1.0] - 2026-12-03

### Added
- Accessibility-based detection of on-screen words (visible text and content descriptions, so labels like "More options" work).
- Exact and partial word matching (case-insensitive).
- Tap action: clicks the nearest clickable element, with a gesture tap fallback.
- Floating, draggable STOP button shown while a macro runs. One tap cancels the run immediately.
- Macro list with create, edit, delete and run. Multi-step macros are stored on-device as JSON.
- Per-step timeout (5 s default) and stop-on-not-found behavior.
- GitHub Actions workflows: debug build with unit tests, and a manual signed-release build using GitHub Secrets.
- README, manual testing checklist, MIT license.
