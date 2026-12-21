# Features

What the Android app includes. Everything is on-device; nothing needs an
account.

## Strap and connection

- Pair, bond and reconnect to a **WHOOP 4.0** or **WHOOP 5.0/MG** over
  Bluetooth LE.
- Live heart rate, battery, worn/contact state and connection diagnostics.
- Historical offload (backfill) of the strap's stored data, with safe-trim
  semantics.
- Keep-alive foreground service for overnight sync; optional background
  connection.
- Strap management: clock, restart, haptics/buzz, alarm, config reads, and the
  Test Centre command probes.
- Multiple WHOOP straps can be registered; one is active at a time.

## Today and scores

- Charge (recovery), Effort (strain) and Rest (sleep performance) rings with an
  explainable breakdown and "what shaped it" contributors.
- Readiness word (Push / Maintain / Rest) from the readiness engine.
- Key-metric tiles: Charge, Effort, Rest, HRV, resting HR, respiratory rate,
  SpO₂, skin temperature, steps, calories, weight.
- "Your cards" dashboard, customisable order and visibility.
- Provenance badges saying which source produced a number.
- Carried-over scores from the previous scored night while today is still
  unscored, and honest "calibrating" states otherwise.

## Live

- Real-time HR with a zoomable window.
- Recording indicator and session capture.
- Workout sessions: start/stop, GPS route, live stats, end summary.
- Spot HRV reading and guided breathing.
- Broadcast heart rate as a standard BLE HR peripheral (0x180D) for gym kit.

## Sleep

- Automatic sleep detection, staging and main-sleep selection.
- Sleep detail with stages, efficiency, HRV/HR curve, disturbances and a
  hypnogram.
- Naps detection and editing.
- Manual sleep edits and deletion.
- Sleep need, debt and consistency.

## Stress and mind

- Daytime stress curve with a personal baseline lens.
- Stress details and breathing suggestions.
- Journal check-ins and insights into what moves your scores.
- Mood check-in.

## Health

- Vitals overview and per-metric detail with readings tables.
- SpO₂, skin temperature, respiratory rate, resting HR, HRV.
- Fitness age and vitality.
- Illness watch signals.
- Blood-oxygen candidate handling (clearly marked as an estimate).

## Workouts and activity

- Manual workout entry and editing.
- Auto-detected workout suggestions (opt-in; never saved without confirmation).
- Workout merge, re-label, dismiss and delete.
- Route tracking and GPX / FIT export.
- Steps: the strap's counted steps where available, otherwise the motion-based estimate (calibratable).
- Calories from HR.

## Trends, insights and reports

- Trends, Explore (metric explorer), Compare (overlay + correlation).
- Insights hub with ranked drivers.
- Exportable trends report.

## Tools

- Breathe / breathwork protocols.
- Intervals.
- Coupled view.
- Rhythm view.

## Automations and notifications

- Smart alarm (strap alarm + guaranteed phone alarm).
- Wind-down reminders.
- Wrist alerts for calls and selected apps (notification access).
- Ongoing strap notification with today's scores.
- Post-workout summaries, low battery, and other scheduled reports.

## Widgets

- Today widget (Charge + live HR + battery).
- Compact widget.
- Heart-rate widget with a 3-hour trace.
- Stress widget.

## Data

- **WHOOP CSV import** (the official export, zipped or loose) and **WHOOP CSV
  export**.
- Raw-sensor CSV export (diagnostics).
- GPX/FIT route export.
- Test Centre diagnostics, log export and the ground-truth collector.

## Settings and onboarding

- Guided onboarding, terms gate, permissions explained at the step that needs them.
- Units (metric/imperial), effort scale, clock format, temperature display.
- Appearance: Light / Dark / System, one accent preset, quiet motion.
- Searchable Settings index and More page; developer tools behind Developer mode.
- Language selection.
- Profile (age, weight, height, sex, HR max), steps calibration.
- Experimental toggles, power saving, notifications, privacy/terms, about.
