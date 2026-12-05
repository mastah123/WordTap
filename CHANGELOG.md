# Changelog

All notable changes to this project are documented here.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versioning: bug fix = patch, new feature = minor, breaking change = major.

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
