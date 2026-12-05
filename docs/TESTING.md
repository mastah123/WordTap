# Manual testing checklist

Device: Android 11 or newer. Test version: see `app/build.gradle.kts`.

## Setup
- [ ] Install the APK. App opens and shows "Accessibility service: OFF".
- [ ] "Accessibility" button opens system Accessibility settings.
- [ ] "App info" button opens WordTap app info (use it for "Allow restricted settings" on sideloaded installs).
- [ ] After enabling the service, returning to the app shows "ON".

## Macros
- [ ] New macro: name + one step saves and appears in the list.
- [ ] Typing a word and pressing Save without "Add step" still saves that step.
- [ ] Multi-step macro shows steps as `a → b → c`.
- [ ] Edit changes persist after closing and reopening the app.
- [ ] Delete asks for confirmation and removes the macro.
- [ ] Save is disabled when the name or steps are empty.

## Running
- [ ] Run is disabled while the service is OFF.
- [ ] Run minimizes WordTap, shows a 3 s countdown, then the red STOP button appears.
- [ ] Exact mode taps "Report" but not "Report a problem". Partial mode taps both.
- [ ] A 3-dot button with the label "More options" is found by its label.
- [ ] Multi-step macro taps each step in order (e.g. open a menu, then tap an item in it).
- [ ] Missing word: run stops after the timeout and a toast explains which word was not found.
- [ ] STOP button: one tap cancels immediately, during the countdown and mid-run.
- [ ] STOP button can be dragged and does not trigger when dragged.
- [ ] STOP button disappears when the run ends.
- [ ] Starting a second run while one is active is refused.
- [ ] Opening WordTap afterwards shows the last run status.
