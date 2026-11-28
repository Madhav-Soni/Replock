# RepLock Privacy & Permissions

RepLock is designed with a strict privacy-first, on-device architecture.

---

## 1. Zero Video or Image Transmission

- All computer vision analysis is processed locally using Google MediaPipe Pose Landmarker Lite running directly on device CPU/GPU.
- Camera frames are streamed into memory as ephemeral buffers (`ImageProxy`), converted to normalized landmark coordinates, and immediately discarded.
- No video, image, or audio is ever recorded, encoded, stored to disk, or transmitted over any network connection.

---

## 2. Permissions Used

| Permission | Purpose | Why Required |
|---|---|---|
| `android.permission.CAMERA` | Live pose tracking | Required to calculate joint angles and count exercise repetitions in real time. |
| `android.permission.INTERNET` | In-app update checks | Used solely by `AppUpdateManager` to check GitHub Releases API (`version.json`) for available app updates. |
| `BIND_ACCESSIBILITY_SERVICE` | Application blocking | Required for `BlockerAccessibilityService` to observe `TYPE_WINDOW_STATE_CHANGED` events to identify when blocked apps enter foreground. Screen contents are NEVER inspected. |

---

## 3. Data Storage

- All workout logs, credit transactions, daily limits, and baseline records are stored locally in the app's private sandbox (`RepLockDatabase` via Room and SharedPreferences).
- Data does not leave the device. Uninstalling the app completely removes all stored data.
