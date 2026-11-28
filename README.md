# RepLock

**RepLock** locks your distracting mobile apps behind physical exercise. Earn your screen time rep-by-rep and second-by-second using on-device computer vision.

---

## Features

- **6 Exercise Detectors**:
  - **Squats**: Full-body knee angle tracking & close-up torso scaling.
  - **Push-ups**: Anti-nodding protection requiring dual shoulder-nose drop.
  - **Planks**: Continuous stability check; pays per 5-second hold units.
  - **Wall Sits**: Thigh-to-knee alignment hold metering.
  - **Lunges**: Asymmetric knee height verification.
  - **Jumping Jacks**: Coordinated arm-overhead and leg-spread cadence.
- **Fair Credit Economy**:
  - Personal baseline max keeps workouts balanced: a full max set earns equal screen time for beginners and athletes.
  - Daily free allowances per app.
  - Monotonic time tracking protects against clock manipulation.
- **Privacy First**:
  - 100% on-device MediaPipe pose detection.
  - Camera frames are never stored, saved, or uploaded.
  - Accessibility service reads only window state events; never reads user screen content.
- **Material / Modern UI**:
  - Dynamic Today dashboard, workout HUD with skeleton overlay, audio beeps & spoken rep counting, and full dark/light theme support.

---

## Architecture & Project Structure

RepLock is structured into modular feature packages with strict architectural layering (`ui -> domain <- data`):

```
com.replock.app/
├── core/             // Pose estimation, joint math, audio, camera, design system
├── exercise/         // Pure Kotlin exercise detection engines
├── session/          // Session state machine, camera feed health monitoring
├── credits/          // Credit ledger repository, Room entities, reward calculator
├── personalization/  // User exercise baseline store with cooling-off protection
├── blocker/          // Accessibility service, usage metering, blocklist stores
├── workout/          // Camera workout screen, HUD, and debug panels
├── home/             // Today screen, History screen, splash screen
├── settings/         // App limit preferences, theme toggle, profile
├── navigation/       // Screen definitions and animated transitions
└── updater/          // In-app update checker via GitHub Releases
```

For in-depth documentation:
- [Architecture Guide](file:///Users/madhav/Desktop/RepLock/docs/ARCHITECTURE.md)
- [Exercise Detectors & Algorithms](file:///Users/madhav/Desktop/RepLock/docs/EXERCISES.md)
- [Threat Model & Anti-Cheating](file:///Users/madhav/Desktop/RepLock/docs/THREAT_MODEL.md)
- [Privacy & Permissions](file:///Users/madhav/Desktop/RepLock/docs/PRIVACY.md)
- [Device Setup (MIUI / Android 13+)](file:///Users/madhav/Desktop/RepLock/docs/SETUP_PHONE.md)

---

## Building and Testing

Prerequisites: Android SDK 34, JDK 17.

```bash
# Run all unit tests and verify package integrity
./scripts/check.sh

# Build debug APK
cd android && ./gradlew assembleDebug
```

---

## License

MIT License. See [LICENSE](file:///Users/madhav/Desktop/RepLock/LICENSE).
