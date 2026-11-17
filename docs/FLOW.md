# Ruteta Watch — App flow

This document describes all ten PNG exports in `docs/designs/`. Visible text is preserved in Catalan. Screenshots establish appearance and available controls; they do not establish prototype connections. Navigation marked **inferred** is a proposed interpretation of the labels and icons. Behavior marked **not specified** is not defined by the exports.

## Visual language

- Black screen backgrounds with white or warm off-white primary text.
- Purple activity icons, metric labels, and primary actions.
- Dark gray selection buttons; dark blue-gray secondary pause controls.
- Large rounded or circular controls suited to a watch display.
- Running and hiking use distinct purple person icons.
- Active recording has curved text at the top and a segmented heart-rate zone indicator around the sides and bottom.
- No map is visible in any provided export; the recording variants are grouped under `nomap/`.
- No system clock, battery, or connectivity indicators are shown outside the recording header.

## 1. Activity selection

![Activity selection](designs/selection.png)

- **Purpose:** choose the sport for a new activity.
- **Visible heading:** `ruteta · nova activitat`.
- **Visible controls:** two stacked, wide, dark gray pill buttons:
  - `carrera`, with a purple running icon.
  - `excursió`, with a purple hiking icon.
- **Data displayed:** the two available activity types; no recorded metrics.
- **Buttons and destinations — inferred:** either selection stores the chosen activity type and opens the Start screen.
- **Gestures:** button taps are suggested by the controls; no swipe or long-press interaction is specified.
- **Back behavior:** back button on watch closes the app. made for a galaxy watch6.
- **Loading, empty, error, and success states:** none shown.

## 2. Start activity

![Start activity](designs/start.png)

- **Purpose:** allow the user to start the selected activity.
- **Visible controls:** a large purple pill labeled `iniciar activitat` in the center, and a small dark gray pill containing a left chevron near the bottom.
- **Data displayed:** no metrics or selected sport label are visible.
- **Buttons and destinations — inferred:**
  - `iniciar activitat` starts recording and opens the active recording screen.
  - Left chevron returns to Activity selection.
- **Gestures:** taps on the two controls; no other gesture is specified.
- **Back behavior — inferred:** return to Activity selection without starting a recording.
- **Loading, permission, GPS readiness, countdown, and error states:** not shown.

## 3. Active recording — no map

- **Purpose:** display current pace, distance, heart rate, and heart-rate zone during an activity.
- **Layout:** two central metric columns, a curved header above them, and five rounded arc segments around the sides and lower edge.
- **Metric labels:** `ritme` and `distancia`, both purple.
- **Example pace:** `4:48`, with `min/km` beneath it.
- **Example distance:** `21,8`, with `km` beneath it. Preserve the displayed decimal comma.
- **Header:** `zona N · 9:30 · [heart rate]`, followed by a red heart symbol.
- **Time meaning:** the images show `9:30` but do not identify it as elapsed time or time of day.
- **Heart-rate meaning:** the heart symbol suggests a heart-rate measurement; no `bpm` unit is printed in the exports.
- **Zone indicator:** one of five segments is highlighted; the other four stay dark gray. The highlighted segment moves from the left side clockwise along the bottom to the right side as the zone increases.
- **Visible controls:** none. No pause, finish, map, or navigation button is visible on these screens.
- **Gestures and destinations:** the action that opens Pause or Finish is not specified. Do not assume that tapping the metrics, swiping, or pressing a hardware button has a particular effect.
- **Back behavior:** confirmEnd menu should show pressing back button 5 secs. pause menu should open pressing once back button.
- **Missing-data states:** no unavailable GPS, missing heart-rate reading, loading indicator, or error message is shown.

### Zone variants

These are five visual states of the same recording layout. Pace, distance, and `9:30` remain the same in every export.

| State | Header example | Highlighted segment | Highlight color |
| --- | --- | --- | --- |
| Zone 1 | `zona 1 · 9:30 · 112` + heart | Left side | Pale off-white/pink |
| Zone 2 | `zona 2 · 9:30 · 136` + heart | Lower left | Light peach |
| Zone 3 | `zona 3 · 9:30 · 159` + heart | Bottom center | Salmon |
| Zone 4 | `zona 4 · 9:30 · 178` + heart | Lower right | Orange/coral |
| Zone 5 | `zona 5 · 9:30 · 186` + heart | Right side | Red/pink |

#### Zone 1

![Recording in heart-rate zone 1](designs/nomap/zone1.png)

#### Zone 2

![Recording in heart-rate zone 2](designs/nomap/zone2.png)

#### Zone 3

![Recording in heart-rate zone 3](designs/nomap/zone3.png)

#### Zone 4

![Recording in heart-rate zone 4](designs/nomap/zone4.png)

#### Zone 5

![Recording in heart-rate zone 5](designs/nomap/zone5.png)

**Not specified:** zone thresholds, maximum/resting heart rate, personalization, averaging, and what to display before the first sensor reading. The example readings do not define the zone boundaries.

## 4. Paused activity

![Paused activity](designs/pause.png)

- **Purpose:** indicate that the activity is paused and offer a resume action.
- **Visible elements:** a purple hiking icon, the centered text `activitat pausada`, and two controls side by side.
- **Left control:** a dark blue-gray rounded square with a light pause icon (two vertical bars).
- **Right control:** a purple circle with a light play triangle.
- **Data displayed:** paused status; no pace, distance, duration, or heart rate.
- **Buttons and destinations:**
  - Play → resume recording and return to Active recording (**inferred**).
  - Pause icon → should go to confirmEnd menu. missing stop icon.
- **Activity icon:** hiking and running have the same activity pages on the watch.
- **Gestures:** control taps are suggested; no swipe or long-press action is specified.
- **Back behavior:** not specified.
- **Loading, error, and success states:** none shown.

## 5. Finish activity prompt

![Finish activity prompt](designs/end.png)

- **Purpose:** ask whether the user wants to finish the activity.
- **Visible elements:** a purple hiking icon, `finalitzar activitat?`, a dark pause control and purple checkmark control side by side, plus a wide purple play control below.
- **Layout:** this export is taller than the other screens. A white scroll indicator is visible at the right edge, suggesting vertically scrollable content; it should not be assumed that all controls fit simultaneously on every watch.
- **Data displayed:** only the finish question; no activity totals.
- **Buttons and destinations:**
  - Checkmark → confirm finishing and open Activity finished (**inferred**).
  - Bottom play button → resume the activity and return to Active recording (**inferred**).
  - Pause icon → open pause menu.
- **Gestures:** vertical scrolling is suggested by the indicator; the trigger for entering this screen is not shown.
- **Back behavior:** not specified; the exports do not establish whether back returns to Paused activity or Active recording.
- **Loading, saving failure, and discard states:** none shown.

## 6. Activity finished

![Activity finished](designs/confirmEnd.png)

- **Purpose:** acknowledge that the activity has finished.
- **Visible elements:** a purple outlined heart above the text `activitat finalitzada`, plus a broad purple bottom button with a light checkmark.
- **Data displayed:** completion status only. No duration, distance, calories, route, or summary details are shown.
- **Button and destination — inferred:** the checkmark acknowledges completion and returns to Activity selection.
- **Saving semantics:** the screen confirms completion visually; it does not establish whether the activity is saved locally, uploaded, or synchronized to a phone.
- **Gestures:** tap the checkmark; no other gesture is specified.
- **Back behavior:** not specified.
- **Success state:** this is the supplied completion state. No save-in-progress or save-error variant is supplied.

## Proposed navigation sequence

The following sequence is inferred from labels and controls, not confirmed Figma prototype wiring:

1. Activity selection → choose `carrera` or `excursió` → Start activity.
2. Start activity → `iniciar activitat` → Active recording.
3. Active recording updates between zone states as heart rate changes; zone changes are state updates, not separate navigation destinations.
4. Active recording → Paused activity - short press on back button (galaxy watch6).
5. Paused activity → play → Active recording.
6. Enter Finish activity prompt - long press on back button (galaxy watch6)..
7. Finish activity prompt → play → Active recording, or checkmark → Activity finished.
8. Activity finished → checkmark → Activity selection.

## Activity recording requirements

- **Known project purpose:** record GPS position and heart rate to form a sports activity, as described in the project README.
- **Start recording:** `iniciar activitat` is the visible start action. The timing of permission requests, sensor setup, and recording start is not specified.
- **GPS permission and unavailable signal:** no permission explanation, denied-permission state, acquisition indicator, or missing-signal treatment is shown.
- **Heart-rate permission and unavailable sensor:** no permission explanation, denied-permission state, unsupported-device state, or missing-reading treatment is shown.
- **Pause and resume:** a paused screen and play actions are supplied. Whether GPS points, heart-rate samples, elapsed time, and distance accumulation stop during pause is not specified.
- **Finish and save:** a finish prompt and completion acknowledgement are supplied. Storage and synchronization behavior are not specified.
- **Cancel or discard:** no discard button or discard confirmation is supplied. The Start screen back button appears to cancel starting, not discard an existing recording.
- **Behavior when leaving the screen:** background recording, screen-off behavior, ambient mode, interruption recovery, and process-death recovery are not specified.

## Data and integrations

- **Activity types:** `carrera` and `excursió`.
- **Visible recording fields:** pace in min/km, distance in km, zone number, a time value, and a heart-rate value. those all will need to be sensor readings
- **Sample data:** pace `4:48 min/km`; distance `21,8 km`; time `9:30`; zone/heart-rate pairs `1/112`, `2/136`, `3/159`, `4/178`, and `5/186`. - zones, time of day, and pace are samples. 9:30 should be current time.
- **GPS data:** position recording is stated in the project README, but no coordinates, route visualization, altitude, or accuracy display is supplied. - future revision
- **APIs or phone companion connection:** future revision
- **Local storage requirements:** future revision
- 
## Decisions still needed before implementing the complete behavior

- The gesture or control that opens Pause and Finish from Active recording.
- What the pause-icon controls do on the Paused and Finish screens.
- Whether `9:30` means elapsed time or time of day, and its formatting rules.
- Heart-rate zone calculation and behavior when sensor data is unavailable.
- Permission, GPS acquisition, pause sampling, background recording, saving, synchronization, and recovery behavior.
- System back behavior for recording, pause, finish, and completion. -
- Whether the hiking icons change to running icons for `carrera` . - icons will change
