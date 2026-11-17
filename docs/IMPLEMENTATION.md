# Galaxy Watch6 implementation decisions

- Target: Samsung Galaxy Watch6, round Wear OS display.
- UI: Kotlin and Wear Compose Material 3, following docs/FLOW.md and the exported designs.
- Exercise data: Health Services ExerciseClient in a foreground service, with capability checks before requesting running/hiking, heart rate, distance, speed, and location.
- Header time: current local time, not exercise elapsed time.
- Heart-rate zones: user-configurable maximum HR. Boundaries at 60%, 70%, 80%, and 90%; below 60% is displayed as zone 1, and 90% or above as zone 5. Maximum HR must be configured before showing a calculated zone. No inferred personal maximum from mockup samples.
- Live metrics: unavailable readings display a dash; sample values belong only in previews.
- Back at selection: close the activity.
- Back while recording: pause the exercise and show the pause screen.
- Stop on the pause screen: open the finish confirmation prompt (end.png). Replace the placeholder pause symbol with a stop icon.
- Confirm finish: end the exercise, then show the completion screen (confirmEnd.png).
- Resume: resume the exercise and return to recording.
- Back from finish confirmation: return to paused state; do not end the exercise.
- Shared activity screens: use the selected sport icon.
- Back-key hold: Samsung documents it as the Wallet/Pay shortcut. Do not depend on receiving this event; the stop control remains the reliable finish path. Physical-device verification is required before promising a five-second hardware shortcut.
- Route display, phone synchronization, and saved activity history are deferred per FLOW.md. Completion must not claim that an activity has been saved or uploaded.

## Verification

Build the debug APK, exercise selection/start/pause/resume/finish navigation, verify missing-permission and sensor-unavailable states, and inspect small/large round previews. Live GPS, heart rate, background operation, and hardware-key behavior require a connected Galaxy Watch6.
