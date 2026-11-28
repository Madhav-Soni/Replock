# RepLock — Development Rules & Architecture Guidelines

These instructions are mandatory for all AI assistants working on this repository.

---

## 1. Package Structure & Rules
- Base package: `com.replock.app`.
- Package by feature (`core`, `exercise`, `session`, `credits`, `personalization`, `blocker`, `workout`, `home`, `settings`, `navigation`, `updater`).
- Dependency rule: `ui -> domain <- data`. `core` depends on nothing in the app.
- Exercise package is pure Kotlin (no Android framework imports except `exercise/ui/ExerciseStyle.kt`).
- 1 public class per file, matching filename.
- Tests mirror main in `android/app/src/test/java/com/replock/app/.../<ClassName>Test.kt`, NEVER in `src/main`.

---

## 2. In-App Updater & Network
- RepLock uses an in-app update mechanism checking GitHub Releases.
- Do not remove `INTERNET` permission from `AndroidManifest.xml`.
- Browser fallback handles APK installation when `REQUEST_INSTALL_PACKAGES` is omitted.

---

## 3. Verification Commands
- Always run `./scripts/check.sh` from the repository root to verify:
  1. No misplaced tests in `src/main`.
  2. No folder/package mismatches.
  3. `INTERNET` permission count.
  4. Unit test suite passes 100%.
