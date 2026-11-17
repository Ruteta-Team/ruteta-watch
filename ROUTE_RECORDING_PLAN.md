# Route recording and phone transfer plan

## Requirements

- Record the route during an active exercise.
- Exclude movement while paused from the route, distance, and pace.
- Transfer the completed activity to the companion phone app when the activity ends.
- Retain recordings locally until the phone confirms successful storage.

## Recording on the watch

Extend `ExerciseService` to collect location data alongside the existing exercise metrics. Prefer Health Services location updates so the existing exercise session owns GPS usage. Confirm location support and update behavior before deciding whether a separate location provider is necessary.

Persist an activity with a unique ID and timestamped route points in a local database. Store latitude, longitude, and available altitude and accuracy information. Keep persistence outside the UI so navigation, ambient mode, or a process restart does not erase the recording.

Reject invalid coordinates, duplicate points, and clearly inaccurate fixes. Define accuracy thresholds during implementation. Preserve gaps rather than drawing misleading lines across missing GPS data.

## Pause and resume

- Stop accepting route points when Health Services confirms the exercise is paused.
- Exclude paused movement from recorded distance and pace calculations.
- Display no current pace (`—`) while paused.
- On resume, create a new route segment.
- Never connect segments across pauses or calculate pace using points on opposite sides of a pause.
- Use measurement timestamps and confirmed pause/resume boundaries to handle batched or delayed updates correctly.

Calculate average pace from active exercise time divided by active distance. Confirm that Health Services distance excludes paused movement; if it does not, implement active-distance accounting explicitly.

## Finishing an activity

1. Confirm exercise completion and persist the final available data.
2. Finalize the activity and its route segments locally.
3. Mark it as pending transfer.
4. Queue transfer to the companion phone app.

Keep interrupted recordings recoverable. Recording completion must not depend on phone connectivity.

## Phone transfer

Use the Wear OS Data Layer between the watch and companion phone app. Select the appropriate transfer API and payload format during implementation, accounting for route size and disconnected devices.

- Include the activity ID in every transfer.
- Retry pending transfers when the phone becomes available.
- Make phone storage idempotent: repeated transfers of an activity ID must not create duplicate activities.
- Send an acknowledgment only after the phone has durably saved the complete activity.
- Mark the transfer complete only after receiving that acknowledgment.
- Retain the watch copy until acknowledgment; define a separate retention policy before deleting local activity data.

## Activity payload

- Unique activity ID and payload schema version.
- Sport and start/end timestamps.
- Active exercise duration and active distance.
- Pause boundaries and route segments.
- Timestamped route points, including available altitude and accuracy.
- Optional heart-rate samples; decide whether to retain and transfer these during implementation.

## Implementation sequence

1. Confirm whether the companion phone app exists and identify its project.
2. Confirm Health Services location capabilities, timestamps, and paused-distance behavior.
3. Define the persistent activity, segment, and point models.
4. Implement collection, filtering, persistence, and interruption recovery.
5. Implement pause boundaries and active-only pace/distance accounting.
6. Implement finalization and the persistent transfer queue.
7. Implement phone storage, acknowledgment, and retry handling.
8. Add phone-side route viewing or GPX export as a later feature.

## Validation criteria

- Moving while paused adds no route points or active distance and does not affect pace.
- Resuming creates a separate segment with no line across paused movement.
- Delayed or batched location updates respect pause boundaries.
- GPS loss creates a gap rather than an invented route connection.
- A process restart preserves saved points and allows recovery.
- Finishing while disconnected leaves an activity pending transfer.
- Reconnection transfers the activity successfully.
- Repeated transfers produce one phone activity.
- Watch data remains available until durable phone storage is acknowledged.

## Open decisions

- Location accuracy thresholds and handling of long GPS gaps.
- Whether heart-rate samples are retained and transferred.
- Transfer payload format and API selection.
- Local retention policy after acknowledgment.
- Companion phone app location, application identity, and signing setup.
