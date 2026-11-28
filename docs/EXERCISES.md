# RepLock Exercise Detection Reference

RepLock supports 6 exercise types. Every detector implements `ExerciseDetector`, running completely on-device without network calls.

---

## 1. Full-Body Squat (`FullBodySquatDetector`)

- **Camera setup**: Phone propped up 2–3 meters away; shoulders, hips, knees, and ankles must be in view.
- **Angle Tracking**:
  - Calculates internal knee angle via `JointAngles.calculateAngle(hip, knee, ankle)` for left and right legs.
  - Calculates hip angle via `JointAngles.calculateAngle(shoulder, hip, knee)`.
  - Smoothed using `ExponentialSmoother`.
- **Rep Progression**:
  1. `STANDING`: Knees extended (> 160°).
  2. `DESCENDING`: Knee angle drops below 140°.
  3. `BOTTOM`: Knee angle reaches <= 100° (or hip drops below knee level).
  4. `ASCENDING`: Knee angle rises with hysteresis past 110°.
  5. `STANDING`: Rep complete when angle returns to >= 160°.
- **Rejection Conditions**:
  - `TOO_FAST`: Total rep duration < 800 ms.
  - `TOO_SLOW`: Rep duration > 8000 ms.
  - `HALF_REP`: User descends but reverses upward before hitting depth.
  - `ASYMMETRIC_DEPTH`: Significant disparity between left and right knee depths.
  - `FEET_OFF_FLOOR`: Jump detection during squat phase.

---

## 2. Close-Up Squat (`CloseUpSquatDetector`)

- **Camera setup**: Phone on a desk or counter; user standing close where only torso and hips are visible (legs out of frame).
- **Metric**:
  - Normalized hip vertical drop relative to standing baseline, normalized by torso length:
    $$\text{dropRatio} = \frac{\text{currentHipY} - \text{baselineHipY}}{\text{torsoLength}}$$
- **Rep Progression**:
  - `STANDING`: Baseline calibration over the first 5 frames.
  - `DESCENDING`: Drop exceeds `0.18` torso lengths.
  - `BOTTOM`: Drop reaches at least `0.45` torso lengths.
  - `ASCENDING`: Rebound upward past `ascendHysteresis`.
  - `STANDING`: Returns within `0.10` torso lengths of baseline.
- **Anti-Cheat Guards**:
  - `SCALE_CHANGED`: Torso length relative to calibrated standing must remain between `0.55` and `1.45`. Bending toward the camera invalidates the rep.

---

## 3. Push-Up (`PushUpDetector`)

- **Camera setup**: Phone on the floor propped up, facing the user in plank/push-up position.
- **Landmarks Required**: Nose, left shoulder, right shoulder, left wrist, right wrist.
- **Metric**:
  - Vertical displacement of nose and shoulders relative to shoulder width:
    $$\text{noseDropRatio} = \frac{\text{noseY} - \text{baseNoseY}}{\text{baseWidth}}$$
- **Anti-Nodding Protection**:
  - The detector requires shoulder drop to be at least `50%` of nose drop:
    $$\text{shoulderDrop} \ge 0.50 \times \text{noseDrop}$$
  - Head nodding alone will fail with `HEAD_NOD_ONLY`.
- **Rep Thresholds**:
  - Bottom threshold: `0.40` shoulder widths.
  - Top threshold: `0.08` shoulder widths.

---

## 4. Plank (`PlankDetector`)

- **Exercise Type**: Timed hold (rewarded in 5-second units).
- **Camera setup**: Phone on floor facing front in plank posture.
- **Hold Criteria**:
  - Shoulders must stay within `0.30` shoulder widths of the starting calibration height.
  - Nose must stay within `0.40` shoulder widths.
  - Shoulder width scale must remain within `0.75` to `1.35` (prevents creeping toward phone).
- **Break Tolerance**:
  - Posture break under `1500 ms` is tolerated without penalty.
  - Prolonged break (> 1500 ms) resets current 5-second unit accumulation (already earned units are locked in).

---

## 5. Wall Sit (`WallSitDetector`)

- **Exercise Type**: Timed hold (rewarded in 5-second units).
- **Camera setup**: Side or 45-degree angle showing shoulders, hips, and knees.
- **Metric**:
  - Hip height relative to knee height measured in torso lengths:
    $$\text{gap} = \frac{\text{kneeY} - \text{hipY}}{\text{torsoLength}}$$
- **Hold Criteria**:
  - Hip must stay within `0.30` torso lengths above knees and no more than `0.40` torso lengths below knees (sitting on floor rejected).

---

## 6. Lunge (`LungeDetector`)

- **Camera setup**: Full body or hips to knees visible.
- **Metric**:
  - Hips drop >= `0.35` torso lengths.
  - Knee height disparity: at bottom position, one knee must be at least `0.20` torso lengths higher than the other.
- **Anti-Squat Protection**:
  - If both knees remain level during descent, rep is rejected with `LUNGE_KNEES_LEVEL` (squats do not earn lunge credit).

---

## 7. Jumping Jack (`JumpingJackDetector`)

- **Camera setup**: Full body visible with room above head.
- **State Progression**:
  - `CLOSED`: Feet within `0.9` shoulder widths; wrists below shoulder line by at least `0.3` shoulder widths.
  - `OPEN`: Feet spread >= `1.3` shoulder widths; wrists elevated above nose level.
- **Rejection**:
  - Arms moving without legs (`LEGS_NOT_WIDE_ENOUGH`).
  - Legs jumping without arms overhead (`ARMS_NOT_HIGH_ENOUGH`).
