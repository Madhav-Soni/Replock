# RepLock Threat Model & Security Considerations

RepLock uses physical exercise as the unlock currency for phone usage. Because users face strong incentives to bypass screen-time blockers, this document specifies what attacks the system mitigates and what attacks are out of scope.

---

## 1. Threats Mitigated

| Threat | Attack Vector | Mitigation in RepLock |
|---|---|---|
| **Static Photo / Looping Feed** | Pointing camera at a printed picture or video loop | `FeedMonitor` tracks landmark variance. Identical coordinates across 20 frames triggers `FEED_LOST`. |
| **Phone Shaking / Moving** | Waving the phone instead of doing reps | `SessionSignals.phoneStill` uses pose frame optical stability checks. Session halts with `PHONE_MOVING`. |
| **Partial Reps / Cheating Range of Motion** | Shallow squats, bending waist without knee flexion | Joint angle calculation requires knee flexion past 100° and standing recovery > 160°; close-up checks torso length invariance. |
| **Head Nodding for Push-ups** | Moving only neck up and down while on the floor | `PushUpDetector` mandates shoulder descent >= 50% of nose descent; emits `HEAD_NOD_ONLY` if violated. |
| **Squatting to Earn Lunge Credit** | Performing squats when lunge is selected | `LungeDetector` verifies knee vertical delta >= 0.20 torso lengths at peak depth (`LUNGE_KNEES_LEVEL`). |
| **System Clock Rollback** | Setting device date/time backwards to restore credits or bypass cooling-off | `CreditRepository` enforces non-decreasing monotonic timestamps (`SystemClock.elapsedRealtime()`) and checks `Settings.Global.BOOT_COUNT`. |
| **Un-blocking Apps In the Moment of Weakness** | Removing an app from the blocklist when credits run out | `BlocklistStore` implements a mandatory cooling-off period (default 24 hours in production) before removal takes effect. |
| **Under-reporting Fitness Max to Inflate Rep Value** | Self-reporting an artificially low max (e.g. 5 push-ups) to earn 60s/rep | `RewardCalculator` enforces a strict reward cap per unit. Lowering max requires cooling-off; performing higher automatically ratchets baseline up. |

---

## 2. Threats Out of Scope (Android OS Boundaries)

1. **Accessibility Service Disabling**:
   Android does not permit third-party non-MDM applications to prevent users from opening Android Settings and turning off Accessibility Services. RepLock protects system components with `NeverBlockList` to ensure users cannot brick their devices or block emergency calls, dialers, or launchers.

2. **App Uninstallation / Force Stop**:
   Users can uninstall RepLock via system package management. RepLock targets self-discipline and habitual friction rather than enterprise device lock-out.

3. **Root / ADB Shell**:
   A rooted device can inspect or edit `replock.db` or clear app data via ADB.
