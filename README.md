# Ariel Gaming Mode

**Ariel Gaming Mode** is a modern, non-root Android gaming utility and performance dashboard built with **Kotlin** and **Jetpack Compose (Material 3)**. It combines real-time device telemetry with official Android system tools via **Shizuku** — without requiring root access or modifying APK binaries.

## Key Features
- **Live Telemetry & FPS Benchmark** — Real-time FPS, 1% low, frame time, RAM, CPU, power, and battery temperature monitoring with session recording and history analytics.
- **Gaming Mode & Per-Game Control** — Applies Android Game Mode (`cmd game mode`), custom per-game resolution downscale (`cmd game set --downscale`), and graphics API / FPS cap presets.
- **Dex2OAT & ART Compiler** — Run `speed`, `speed-profile`, `everything`, `space`, background `bg-dexopt-job`, reset DEXOPT, and forced recompile (`-f`) on target apps.
- **Safe RAM Cleaner & App Freezer** — Protects critical system components (SystemUI, launcher, keyboard, Shizuku, telephony/Wi-Fi, Ariel, and the target game) while supporting `am kill-all`, `pm trim-caches 999G` + `sync`, and app suspend/disable.
- **Universal Config Manager & Log Viewer** — Built-in presets, INI editor, graphic patches, safe SAF `.zip` importer, Shizuku folder **auto-scan**, persistent custom path support, and game crash log reader (primarily for Unreal Engine games).
- **CVar Reference Library** — Curated 65+ Unreal Engine 3/4/5 CVar explanations, trade-offs, and safe recommendations.
- **FrameGen (RecordSafe)** — Screen-recording-safe configuration hub with quick multiplier presets and Flow/Shader tuning options.
- **App Manager & QuickShell** — Manage installed/system/disabled apps with batch freeze/thaw actions and run shell commands via Shizuku ADB or limited local shell.
- **Smart Cooling & Floating HUD** — Thermal-aware alerts, customizable transparent overlay HUD, and restore snapshots for system settings.

## Requirements
- Android 7.0+ (API 24+); `cmd game` interventions require **Android 12+ (API 31+)**.
- **Shizuku** (via Wireless Debugging / ADB) for privileged non-root commands. The app still provides local telemetry, benchmark history, CVar reference, and local shell without Shizuku.

## Transparency & Safety Notes
- **Non-root only**: Kernel-level controls (CPU governor/clock locks, `/proc/sys/vm/drop_caches`) are not accessible without root and are honestly reported in the UI.
- **Third-party ToS notice**: System-level features (Game Mode, CMD Downscale, Dex2OAT, RAM/Cache cleaner, App Freezer) use standard Android commands. Modifying local game config files (e.g., `Engine.ini`) or using GPU spoofing flags may conflict with some online games' Terms of Service — use at your own discretion.

## Tech Stack
- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3
- **Architecture**: MVVM, StateFlow, Kotlin Coroutines
- **Local Storage**: Room Database & Jetpack DataStore
- **Privileged Bridge**: Shizuku API (AIDL UserService)
