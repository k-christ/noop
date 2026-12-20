# FAQ

## Which straps does it support?

WHOOP 4.0 and WHOOP 5.0/MG. Nothing else: no Oura, Polar, Garmin, Fitbit or
generic Bluetooth heart-rate straps.

## Which platforms?

Android only (Android 8.0 / API 26+). There is no iPhone, Mac or watch app in
this fork.

## Can I import my history?

Yes, one format: the official **WHOOP CSV export** (the four-CSV bundle from
app.whoop.com → Data Management), zipped or loose. Data Sources → Import.
Other exports (Apple Health, Health Connect, Oura, Garmin, Fitbit, Xiaomi,
GPX/TCX/FIT imports) are not supported.

## Why is my resting heart rate lower than the WHOOP app's?

They are different statistics over the same night, and the gap is expected.

`poop` shows the **lowest sustained level** during your in-bed window (the
minimum of the night's 5-minute non-overlapping bin means), which rejects
single-beat dips while capturing the night's true floor. The WHOOP app's figure
sits closer to the **whole-night average**, naturally a few bpm higher. Typical
gaps are 5–8 bpm.

The strap log prints both sides:

```
rhr day=2026-07-16 floor=44 nightMean=50 inBedSamples=30247
```

`floor` is what the app shows; `nightMean` is closer to the WHOOP app's number.

## Why is my HRV different from the WHOOP app's?

HRV comes from the R-R intervals the strap banks overnight, and small
differences in which beats are accepted move the number. A large difference
(roughly double) is worth reporting: it usually means the R-R stream is
over-covered. The strap log carries:

```
hrv diag day=2026-07-16 rmssd=52ms sdnn=98ms coverage=2.54 collapsedCov=1.99 dupBeats=62
```

`coverage` above 1.0 means more R-R data arrived than wall-clock allows, which
points at duplicated beats.

## Does my data ever leave my device?

No, unless you export it yourself. There is no account, no cloud sync, no
telemetry and no crash reporting. The app runs no servers.

The one network call is the update check: it reads a public version number from
GitHub releases, sends nothing about you, and never installs anything. It is on
by default and can be switched off in Settings. Exports (WHOOP CSV, raw sensor
CSV, GPX/FIT, logs) leave only when you share them.

## Which numbers are measured, and which are estimated?

Measured from the strap: heart rate, R-R intervals, resting HR, skin
temperature, respiratory rate, SpO₂ raw signals, sleep duration and stages,
motion and step counters (5/MG).

On-device estimates, not clinical measures: Charge (recovery), Effort (strain),
Rest (sleep performance), Stress, Fitness Age, Vitality, and the steps estimate
for a WHOOP 4.0. [ANALYTICS.md](ANALYTICS.md) documents each formula.

## Why does a score say "Calibrating"?

Baseline-relative scores need history before they mean anything. Charge needs
several nights of HRV before it can tell a high night from a low one, so it
shows a countdown instead of a number. Tapping **Recalibrate baseline** restarts
that countdown and discards the nights already banked.

## Why do steps show "est."?

A WHOOP 4.0 does not transmit steps. The app estimates them from the strap's
motion, calibrated against days the strap itself counted steps. A 5/MG reports
its own count. Settings → Profile → Steps calibration lets you set the
coefficient by hand.

## Is it a medical device?

No. It is not a medical device and makes no diagnostic claim. Values are raw
readings or locally-computed estimates, for personal and informational use
only.

## Is it affiliated with WHOOP?

No. It is an independent interoperability project for hardware you own.
"WHOOP" is their trademark, used only to name the strap. Using it may breach
WHOOP's Terms of Service.

## Where do I report a bug?

<https://github.com/k-christ/noop/issues> with your app version, Android
version, strap model and a strap log (Settings → Strap → Share strap log).
