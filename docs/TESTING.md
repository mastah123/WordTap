# Manual testing checklist

Device: Android 11 or newer. Test version: see `app/build.gradle.kts`.

## Setup
- [ ] Install the APK. App opens and shows "Accessibility service: OFF".
- [ ] "Accessibility" button opens system Accessibility settings.
- [ ] "App info" button opens WordTap app info (use it for "Allow restricted settings" on sideloaded installs).
- [ ] After enabling the service, returning to the app shows "ON".
- [ ] "Record macro" and Run/Record on cards are blocked while the service is OFF.

## Recording
- [ ] Record macro > name > Start: app minimizes and the panel appears.
- [ ] Panel can be dragged by its text.
- [ ] Draw box on a button with a label: panel shows `Detected: "..." (text on screen)`.
- [ ] A tap (no drag) on the drawing screen returns to the panel without a step.
- [ ] Draw box on text inside an image or a custom-drawn view: shows "(read from the image)".
- [ ] Draw box on an icon with no text: "No text found... saved as a tap at this spot".
- [ ] "Match" toggle switches Exact/Partial. "Ask before tap" toggle switches ON/OFF.
- [ ] Boxing a clock or counter shows the "changing text" warning.
- [ ] **Tap**: the element is really tapped, the next screen appears, and the panel says "verified".
- [ ] A tap that does not change the screen says "the screen did not change".
- [ ] **Save only** saves the step without tapping.
- [ ] **Redraw** returns to box drawing.
- [ ] **Undo** removes the last step and presses Back after a real tap.
- [ ] **Done** saves the macro. Opening WordTap shows it immediately.
- [ ] **Cancel** discards everything.
- [ ] Record on a saved macro appends steps to it.

## Editing
- [ ] Edit opens the full-screen editor. Back button and Cancel leave without saving.
- [ ] Steps show mode, wait time, stop/skip, ask-before-tap and verified/unverified.
- [ ] Up, Down, Copy and Delete work and persist after Save.
- [ ] Step editor: change word, Exact/Partial/Position (Position only for recorded steps), wait time, stop/skip, ask-before-tap.
- [ ] "Add step manually" adds a step. Save is disabled with no name or no steps.
- [ ] Macros made with v0.1.0 still load.

## Running
- [ ] Run minimizes WordTap, shows a 3 s countdown, then the red STOP button appears.
- [ ] Exact mode taps "Report" but not "Report a problem". Partial mode taps both.
- [ ] A 3-dot button with the label "More options" is found by its label.
- [ ] Multi-step macro taps each step in order and waits for each next screen.
- [ ] With the same word on screen twice, the one nearest the recorded spot is tapped.
- [ ] A word that only exists inside an image is found through OCR (about 1 to 2 s slower).
- [ ] Position step taps the recorded spot.
- [ ] "Ask before tap" shows the prompt. Tap continues, Skip step skips it, STOP ends the run.
- [ ] Missing word with "stop": the run ends after the wait time and a toast names the word.
- [ ] Missing word with "skip": the run continues with the next step.
- [ ] STOP button: one tap cancels immediately, during the countdown, mid-run and during a prompt.
- [ ] STOP button can be dragged and does not trigger when dragged.
- [ ] Starting a run during a recording (or the reverse) is refused.
- [ ] Opening WordTap afterwards shows the last run status.
