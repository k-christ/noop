# Analytics

The analytics live in `com.noop.analytics` (`android/app/src/main/java/com/noop/analytics`).
Entry points are pure and deterministic over their inputs: no I/O, no global state,
no network. Persistence and BLE are wired in elsewhere (`IntelligenceEngine`, `AppViewModel`).

This document describes the three daily scores and the engines behind them. Every
number is an **approximation** from a consumer strap, built on published methods; none is
a reproduction of WHOOP's proprietary scores, and none is medical advice.

## The three daily scores

| Score | Question | Engine |
|---|---|---|
| **Charge** (recovery) | How recovered am I? | `RecoveryScorer` |
| **Effort** (strain) | How hard did my heart work? | `StrainScorer` |
| **Rest** (sleep performance) | How restorative was my sleep? | `AnalyticsEngine` sleep composite |

All three are 0–100 and carry a confidence tier (`ScoreConfidence`: Solid / Building /
Calibrating). A score that cannot be computed honestly is absent rather than fabricated.

## HRV analyzer

`HrvAnalyzer.kt` implements the Task Force (1996) definitions over R-R/NN intervals in ms:

```
RMSSD = sqrt( (1/(N-1)) · Σ (NN[i+1] − NN[i])² )
SDNN  = sample standard deviation of NN (ddof = 1)
pNN50 = 100 · (count of |ΔNN| > 50 ms) / (N − 1)
```

`cleanRR` is deterministic:

1. **Range filter**: keep `[300, 2000]` ms (~200–30 bpm).
2. **Ectopic rejection (Malik 1989)**: drop a beat deviating > 20% from the local median of
   a 5-beat centred window.
3. **Sufficiency gate**: at least 20 clean intervals, else an empty result.

This substitutes Malik's classical rule for the Kubios/Lipponen–Tarvainen classifier used in
offline research; it does not model missed/extra-beat insertion. Frequency-domain HRV is not
computed on-device, so parasympathetic tone is RMSSD-only.

## Charge (recovery)

`RecoveryScorer.kt` is a z-score + logistic composite led by HRV against your personal
baseline:

| Driver | Direction | Weight |
|---|---|---|
| HRV vs baseline | higher → more | 0.55 |
| Resting HR vs baseline | lower → more | 0.20 |
| Rest score | higher → more | 0.15 |
| Respiration vs baseline | lower → more | 0.05 |
| Skin-temperature deviation | further from baseline → less | 0.05 |

Each driver is a robust z-score `z = (value − mean) / (1.253 · spread)` against the personal
EWMA baseline (the 1.253 converts mean absolute deviation to a Gaussian σ). "Lower is better"
drivers invert the sign. Missing terms are dropped and the weights renormalised. The weighted
mean z is squashed:

```
score = 100 / (1 + exp(−1.6 · (z + 0.20)))
```

so `z = 0` anchors near 58%, the population-average recovery. Bands: red `< 34`,
yellow `34…67`, green `≥ 67`.

Until the HRV baseline has enough nights (`BaselineState.usable == false`), the score is
null and the UI says **Calibrating** rather than inventing a number.

## Effort (strain)

`StrainScorer.kt` turns heart rate into cardiovascular load:

1. **Heart-rate reserve** (Karvonen): `HRR = HRmax − RHR`.
2. **Intensity**: `%HRR = (HR − RHR) / HRR × 100`, clamped 0–100.
3. **TRIMP**, by one of two methods:
   - **Edwards-style 5-zone sum (default)**: zone weight 1–5 at the
     `50/60/70/80/90 %HRR` cut-offs × duration. It is *Edwards-style*, not Edwards:
     Edwards defines zones on `%HRmax`; this pipeline is built on `%HRR` and keeps that.
   - **Banister exponential**: `duration × x × a × e^(b·x)`, with `x = %HRR/100` and
     the sex-selected pair `a=0.64, b=1.92` (men) / `a=0.86, b=1.67` (women).
4. **Log compression**:

```
Effort = 100 · ln(TRIMP + 1) / ln(7201)
```

`7201` is the Edwards ceiling (`5 × 1440` minutes) so a perfect day maps to 100.

Extras:

- **Movement floor**: a long walk with little cardio still registers, from step/active-kcal load.
- **HRmax**: the observed 99.5th percentile once ≥ 600 samples exist, floored by
  Tanaka (2001) `208 − 0.7 · age`; age-based when no data.
- **Guards**: at least 600 HR samples, and `HRmax > RHR`.
- **Imported WHOOP Day Strain** (0–21) is rescaled by `100/21` at import so everything stored
  under `strain` is on the 0–100 Effort axis; CSV export converts back.

## Sleep detection and staging

`SleepStager.kt` (V1) and the default V2 detect in-bed sessions from gravity, HR, R-R and
respiration, then produce a 30-second hypnogram `{wake, light, deep, rem}` that feeds Rest.

**Detection spine.** Movement is the L2 magnitude of gravity change; "still" means a delta
below 0.01 g, and a 15-minute rolling window calls its centre sleep when ≥ 70% of samples are
still. Runs break on a class change or a > 20-minute gap, short runs are absorbed, a run must
last ≥ 60 minutes, and is HR-confirmed against `1.05 ×` the day's median HR (or ±30% when the
gravity evidence shows a still, unchanged posture). A citable te Lindert 30-second
Cole–Kripke index is computed as a cross-check for onset/final wake.

**Features per 30-second epoch** over a rolling 5-minute window: mean HR, Walch
difference-of-Gaussians HR variability (σ 120 s vs 600 s), RMSSD/SDNN from cleaned R-R, and
respiration rate + variability from the 1 Hz resp channel.

**Classification** uses session-relative percentiles of those features: wake = sustained
motion AND activated cardiac (or no HR to veto); deep = still AND high RMSSD AND low HR AND
regular respiration; REM = still AND activated cardiac AND irregular respiration; light =
everything else.

**Post-processing**: 5-epoch median smoothing, no REM in the first 15 minutes, no deep after
the first third of the night, pre-onset/post-wake forced to wake, then merged into segments.

**Honest limits.** These stages are approximations, not PSG-validated. Light/deep separation
is the weakest link, and deep minutes are the least reliable output. The EEG-free literature
scores an easier 3-class task at roughly 72% agreement; no 4-class ceiling is quoted because
no cited work measured one.

**Motion-corroborated wake (default ON).** Elevated HR alone is not wake. On a
motion-quiescent epoch with unchanged posture, V2 clamps the wake-promoting cardiac term to
≤ 0 (wake-suppressing evidence is kept), and HR-led detection widens its sleep band from
×1.05 to ×1.30 when a run is deeply motion-quiescent. Genuine motion still drives wake.

**Per-session resting HR / HRV.** Resting HR is the minimum of 5-minute non-overlapping bin
means ("lowest sustained"), with a bin needing ≥ 5 samples and a mean ≥ 25 bpm to win; HRV
tumbles the same 5-minute grid over cleaned R-R. Window endpoints are closed at both ends.

## Rest composite

`AnalyticsEngine` assembles `sleep_performance` (0–100) from four components:

| Component | Weight |
|---|---|
| Duration vs personal sleep need | 0.50 |
| Efficiency (asleep / in-bed) | 0.20 |
| Restorative share ((deep + REM) / asleep) | 0.20 |
| Consistency (sleep/wake regularity) | 0.10 |

Personal need starts at 8 h and is refined by your recent average. Charge's "Rest quality"
driver reads this composite (`/100`).

## Baselines

`Baselines.kt` keeps per-metric personal baselines (`hrv`, `resting_hr`, `resp`,
`skin_temp`).

**Winsorized EWMA (production):**

- `λ = 1 − 0.5^(1/halfLife)`; centre half-life 14 nights, spread 21.
- Sanity gate per metric (`minVal…maxVal`): out-of-range values are skipped.
- Hard outlier rejection at `5 ×` spread once seeded.
- Winsor clamp to `±3 ×` spread for the centre; the spread tracks the unclamped deviation.

**Trailing-window mean/SD** is the simpler auditable path: mean and sample SD over the last
30 valid nights, with a per-metric spread floor.

Status: `calibrating` (< 4 nights), `provisional` (4–13), `trusted` (≥ 14), `stale` (no
update for > 14 nights). `deviation()` returns a robust z, a signed delta, a ratio and an
`inNormalRange` flag (`|z| ≤ 1`).

## Workouts and calories

`WorkoutDetector` finds bouts in stored HR + gravity. `Calories` estimates bout and day
energy from HR, profile and HRmax. Detected bouts enrich overlapping real workouts; they no
longer publish generic `detected` rows, and the opt-in Today card only saves after the user
confirms.

## Orchestration

`AnalyticsEngine.analyzeDay` (pure) runs, in order:

1. Sleep detection → sessions ending on the day.
2. Daily sleep aggregates (efficiency, stage minutes, disturbances).
3. Daily resting HR (lowest session) and HRV (in-bed weighted).
4. Rest composite → `sleep_performance`.
5. Charge → `recovery`.
6. Effort → `strain`.
7. Workout detection.

`IntelligenceEngine` is the impure orchestrator: it runs every ~15 minutes while connected
and on demand, persists computed rows under the `"<strapId>-noop"` source, and merges them
under imported WHOOP rows. The dashboard reads `WhoopRepository.daysMergedFlow`.

## Conventions

- **Approximate by design.** Transparent approximations of published methods, not WHOOP's
  scores, not a medical device.
- **Deterministic.** Same inputs → same outputs; no randomness or wall-clock in the maths.
- **Robust statistics.** EWMA mean-absolute-deviation z-scores, 5-minute bin minima for
  resting HR, median smoothing for stages.
- **Cold-start honesty.** No number is better than a fabricated one.
