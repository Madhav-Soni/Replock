# Phone Setup & Troubleshooting Guide

Because RepLock relies on an Accessibility Service to monitor and meter foreground app usage, certain Android manufacturers (notably Xiaomi/MIUI/HyperOS, OnePlus/OxygenOS, Samsung/OneUI) enforce aggressive background restrictions.

---

## 1. Sideloaded APK: Restricted Settings (Android 13+)

On Android 13 and newer, sideloaded applications have Accessibility Service toggles greyed out with the message:
> *"Restricted setting: For your security, this setting is currently unavailable."*

### How to Enable:
1. Open phone **Settings** ➔ **Apps** ➔ **Manage apps** (or **App info**).
2. Find and tap **RepLock**.
3. Tap the **three-dots menu** (⋮) in the top-right corner.
4. Select **Allow restricted settings**.
5. Authenticate with fingerprint or PIN.
6. Return to **Accessibility** settings and toggle **RepLock Blocker** ON.

---

## 2. Xiaomi / MIUI / HyperOS Specific Setup

1. **Autostart**:
   - Go to **Settings** ➔ **Apps** ➔ **Permissions** ➔ **Autostart**.
   - Enable **RepLock**.
2. **Battery Saver**:
   - Go to **Settings** ➔ **Apps** ➔ **Manage apps** ➔ **RepLock** ➔ **Battery saver**.
   - Change from *MIUI Battery Saver (recommended)* to **No restrictions**.
3. **Lock in Recent Apps**:
   - Open Recent Apps overview.
   - Long-press the **RepLock** window card and tap the **Lock** icon to prevent the system cleaner from killing it.

---

## 3. Play Protect Warnings

When building debug APKs or updating outside Google Play, Google Play Protect may display a prompt. RepLock does not request `REQUEST_INSTALL_PACKAGES` to avoid being flagged as malware. When updates are downloaded, they open directly in your trusted browser for installation.
