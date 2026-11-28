# RepLock Architecture

RepLock is an Android application that locks distracting apps behind physical exercise. Screen time is earned rep-by-rep and second-by-second using on-device computer vision pose detection.

---

## 1. Architectural Principles

1. **Package by feature, layered internally**:
   Features are organized into distinct modules (`exercise`, `session`, `credits`, `personalization`, `blocker`, `workout`, `home`, `settings`, `navigation`).
   Each feature contains internal layers (`domain`, `data`, `ui`, `service`).

2. **Clean Dependency Rule**:
   ```
   UI Layer  ──>  Domain Layer  <──  Data Layer
   ```
   - `domain` contains pure business logic and interfaces; it has zero dependencies on Android UI or database frameworks.
   - `ui` depends on `domain` (and ViewModel).
   - `data` implements repository and storage interfaces defined by `domain`.
   - `core` depends on nothing else in the app.
   - Feature UIs never directly import another feature's UI.

3. **Pure Kotlin Exercise Logic**:
   All detectors in `exercise/` are written in pure Kotlin without `android.*` dependencies. All geometric transformations operate on normalized landmark points. The only exception is `exercise/ui/ExerciseStyle.kt` which provides Compose styling and color accents.

4. **Storage behind Interfaces**:
   State and persistence abstractions (`BlocklistStorage`, `AppLimitsStorage`, `BaselineStorage`, `TimeProvider`) decouple pure business logic from `SharedPreferences` and system APIs, enabling deterministic, unit-testable code.

5. **Single Class Per File**:
   Every public top-level class, interface, and object resides in its own source file where `filename == classname`.

---

## 2. Package Map

```
com.replock.app/
├── MainActivity.kt                  // Single Activity entry point
├── navigation/                      // Screen destinations and cross-screen transitions
├── core/
│   ├── time/                        // TimeProvider abstraction (wall, elapsed, boot count)
│   ├── pose/                        // LandmarkPoint, JointAngles, ExponentialSmoother, CameraFrame
│   ├── camera/                      // CameraX CameraPreview, SkeletonOverlay
│   ├── audio/                       // RepAudioPlayer (audio cues & TTS speech)
│   ├── format/                      // Time and duration formatting
│   └── designsystem/                // Rl theme tokens, AppColors, Buttons, Chips, ProgressRing
├── exercise/                        // Pure Kotlin exercise detectors
│   ├── model/                       // ExerciseType, RepPhase, RepEvent, ExerciseDetector
│   ├── squat/                       // FullBodySquatDetector, CloseUpSquatDetector
│   ├── pushup/                      // PushUpDetector
│   ├── plank/                       // PlankDetector
│   ├── wallsit/                     // WallSitDetector
│   ├── lunge/                       // LungeDetector
│   ├── jumpingjack/                 // JumpingJackDetector
│   └── ui/                          // ExerciseStyle (accents, emojis)
├── session/                         // SessionStateMachine, FeedMonitor, SessionSignals
├── credits/
│   ├── domain/                      // CreditConfig, RewardCalculator, LedgerEntryType
│   └── data/                        // CreditRepository, Room DB, LedgerDao, SessionDao
├── personalization/
│   ├── domain/                      // BaselineStore, BaselineRule, BaselineDefaults
│   └── data/                        // SharedPrefsBaselineStorage
├── blocker/
│   ├── domain/                      // UsageMeter, BlocklistStore, AppLimitsStore, NeverBlockList
│   ├── data/                        // SharedPrefsBlocklistStorage, SharedPrefsAppLimitsStorage
│   ├── service/                     // BlockerAccessibilityService
│   └── ui/                          // BlockerScreen, BlockerViewModel, BlockerUiState
├── workout/ui/                      // WorkoutScreen, WorkoutViewModel, WorkoutUiState
├── home/ui/                         // TodayScreen, TodayViewModel, HistoryScreen, HistoryViewModel
├── settings/ui/                     // SettingsScreen, SettingsViewModel, Sub-screens
└── updater/                         // AppUpdateManager, UpdateDialog (browser fallback)
```

---

## 3. Data & Control Flows

### Workout & Detection Flow
```
CameraX (ImageAnalysis)
       │
       ▼
PoseLandmarkerHelper (MediaPipe Tasks Vision)
       │ List<LandmarkPoint> (33 landmarks)
       ▼
ExerciseDetector (e.g. FullBodySquatDetector / PushUpDetector)
       │ RepEvent (Validated / Rejected / StateChanged)
       ▼
SessionStateMachine (Validates feed health, body visibility, stillness)
       │ SessionEvent (Activated / RepCounted / Ended)
       ▼
WorkoutViewModel
       │
       ├─► RepAudioPlayer (Beeps & Speech synthesizer)
       └─► CreditRepository (Persists earned credits in Room database)
```

### App Blocker & Screen Time Metering Flow
```
Android OS Accessibility Event (TYPE_WINDOW_STATE_CHANGED)
       │
       ▼
BlockerAccessibilityService
       │ Checks current foreground package
       ▼
NeverBlockList Check (Settings, Phone, Launcher, Emergency always permitted)
       │
       ▼
AppLimitsStore (Consumes daily free allowance first)
       │ Free time depleted
       ▼
UsageMeter (Accrues active foreground usage)
       │ Flushes pending seconds
       ▼
CreditRepository (Deducts seconds from earned credit balance)
       │ Balance drops to 0
       ▼
BlockerAccessibilityService sends Intent.ACTION_MAIN (Go to Home screen)
```

---

## 4. Time Verification & Anti-Tampering

The app relies on `TimeProvider` (`AndroidTimeProvider` in production):
- **Wall Clock Time**: `System.currentTimeMillis()` for calendar-day boundaries and daily usage resets.
- **Monotonic Time**: `SystemClock.elapsedRealtime()` to guarantee non-decreasing intervals for active workout sessions and credit depletion regardless of user system time tampering.
- **Boot Counter**: `Settings.Global.BOOT_COUNT` to detect device reboots and prevent artificial clock rolling.
