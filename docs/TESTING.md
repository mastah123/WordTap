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

## Auto-scroll
- [ ] Word below the fold in a long list: after about 2.5 s the screen scrolls down and the word is tapped.
- [ ] Word above the current position: the macro scrolls down to the end, then back up, and finds it.
- [ ] Word that does not exist: the scrolling stops at the end of the list (or at the scroll limit) and the step fails with "not found after N scrolls".
- [ ] Status card shows "scrolling x/N" while it searches.
- [ ] Switching "Scroll to find it" off makes the step fail after its wait time with no scrolling.
- [ ] Max scrolls limits the search (try 2).
- [ ] A word that exists only inside an image is found by OCR while scrolling.
- [ ] A screen that loads slowly (word appears after 2 s) is tapped without scrolling.

## Repeat
- [ ] Repeat 3 times with a 2 s pause: the macro runs three times, status shows "run x/3".
- [ ] Repeat 1 behaves like before.
- [ ] STOP during a pause ends all remaining repeats.
- [ ] A failing step with "stop" ends all repeats. With "skip" the next repeat still runs.
- [ ] Card shows "Repeats N times". Values persist after reopening the app.

## History
- [ ] Every run (finished, failed or stopped) appears in History with its time and duration.
- [ ] Tapping a run shows one line per step: tapped, skipped, not found, tap failed or skipped by you.
- [ ] Lines show how it was found (accessibility, OCR, position) and the number of scrolls.
- [ ] Repeated runs show "Run x" in the lines.
- [ ] History keeps only the latest 50 runs. Clear removes all after confirming.

## Learning
- [ ] Learning screen opens from the top bar. Switch is ON by default.
- [ ] After 1 to 2 successful runs, the entry says "Learning: x of 3 runs".
- [ ] After 3 or more successful runs it shows a plain-words line, such as where the word usually is, scroll count and load time.
- [ ] A run that fails or is stopped adds nothing to the learning screen.
- [ ] A step that needs scrolling (3 or more scrolls) starts scrolling sooner on later runs and still taps the right word.
- [ ] After a hint exists, move the target (different list order) and run twice: the hint is dropped after the second miss and the entry says "Learning" again.
- [ ] With the switch OFF, runs behave as before and nothing is added or used.
- [ ] Changing the font size or rotating the phone creates a separate entry.
- [ ] "Reset" on a macro removes only that macro's entries. "Reset all learning" asks first and clears everything.
- [ ] Editing a step (reorder, change wait time) keeps its learning. Copying a step starts fresh.
- [ ] Learned hints never cause a tap on the wrong word: with the word missing, the run still fails with "not found".

## Icon matching
- [ ] Draw a box around an icon with no text (for example a heart or a share icon). The panel says "saved as an icon image" and offers Match: Icon image / Position.
- [ ] Tap records the step. Playback taps the same icon.
- [ ] The icon is found after the screen is scrolled, and in dark vs light brightness changes of the same theme.
- [ ] With the same icon twice on screen, the one nearest the recorded spot is tapped.
- [ ] A very faint or flat box says it will be saved as a position tap.
- [ ] Step editor shows Match = Icon. The Icon button is greyed out for steps that have no image.
- [ ] Copying an icon step keeps the icon working. Deleting a macro removes its icon files.
- [ ] A missing icon on screen fails with "not found" and never taps another place.

## Quick launch
- [ ] In a macro's editor, the quick-launch switch marks it. The card shows "Quick-launch macro". Only one macro is quick-launch at a time.
- [ ] Add the WordTap tile to Quick Settings. Its subtitle shows the macro name.
- [ ] Tapping the tile closes the shade and runs the macro after the countdown.
- [ ] Tapping the tile during a run stops it. With no quick-launch macro, a message explains.
- [ ] Settings > Floating GO button: the blue GO button appears when idle, can be dragged, and hides during recording.
- [ ] GO tap runs the quick-launch macro (or opens the menu if none is chosen). Long-press opens the macro menu. Picking a macro runs it. Close closes it.
- [ ] During a run, the red STOP button appears where GO was.
- [ ] Turning the GO switch off removes the button immediately.

## Volume stop
- [ ] While a macro runs, pressing volume-down twice quickly stops it and shows "Stopped". The volume level does not change.
- [ ] When no macro is running, volume-down works normally.
- [ ] With the setting off, volume-down never stops a run.

## Export and import
- [ ] Export macros saves a JSON file where you choose.
- [ ] Import on a fresh install restores macros, including icon steps that still match.
- [ ] Importing the same file again adds copies named "(imported)" and changes nothing else.
- [ ] A non-WordTap file shows "Not a WordTap export file".
- [ ] The import confirmation shows the number of macros and the trust warning.

## Voice
- [ ] In a macro's editor, set a voice phrase such as "auto report". The card shows `Voice: "auto report"`.
- [ ] "Speak a command" opens the listening card, asks for the microphone on first use, and minimizes WordTap.
- [ ] Saying the phrase shows "Run ...?" over the target app. Run starts the macro after the countdown. Cancel does nothing.
- [ ] With "Ask before running" off, the macro starts straight away.
- [ ] The "WordTap Voice" tile closes the shade and listens. Saying something unrelated shows "No macro matches ...".
- [ ] Two macros with the same phrase run neither and say they are ambiguous.
- [ ] A phrase with one small slip (for example a plural) still matches. A very short phrase must be exact.
- [ ] "Require on-device" ON on a phone without an offline model shows a clear message and does not listen.
- [ ] Hands-free: turning it on asks for the microphone (and notifications on Android 13+), shows the listening notification and listens.
- [ ] Saying only the wake word does nothing. "wordtap <phrase>" starts the macro (after the prompt if enabled). Speech without the wake word is ignored.
- [ ] While a macro runs, "wordtap stop" stops it. Other phrases are ignored.
- [ ] The notification's Stop action ends listening and turns the switch off.
- [ ] Changing the wake word works after restarting hands-free.

## Release pipeline
- [ ] A push to `master` builds, runs the unit tests and uploads the debug APK.
- [ ] Without the four signing secrets, the Release workflow fails early with the name of the missing secret.
- [ ] A tag that does not match `versionName` fails the Release workflow.
- [ ] A matching tag publishes a GitHub Release with `WordTap-vX.Y.Z.apk`, `SHA256SUMS.txt` and the changelog section as notes.
- [ ] The signed APK installs over a debug build only after uninstalling it (different signing key).
