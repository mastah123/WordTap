# Changelog

All notable changes to this project are documented here.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versioning: bug fix = patch, new feature = minor, breaking change = major.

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
