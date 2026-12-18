# LIGHT-Zenith ⚡ (Apex & OMNI Core Edition)

> **The Ultimate Non-Root Optimization & Plugin Engine** designed exclusively for the LIGHT Ecosystem. Built for extreme gaming performance, advanced thermal protection, and seamless Shizuku/AxManager toolsets.

---

## 🎨 Theme & UI Architecture
* **Color Palette (MT Manager Hybrid Dark):** 
  - Primary Base: `#1E1E2E` (Deep Dark Theme)
  - Accent / Glow: `#7C3AED` (Zenith Purple) & `#10B981` (Emerald Status)
  - Card & Surfaces: `#252538` with Subtle Glassmorphism borders (`#3F3F50`)
* **Icons & Assets:** Native Android system icon style merged with high-contrast Material icons.

---

## 🚀 Core Features (160+ Functions)

### 🎮 1. Gaming & Performance (`Zenith Game Mode`)
- **Game Booster & Match Hz:** Automatic high refresh rate locking per game profile.
- **Resolution & FPS Scaler:** Custom display scaling without modifying DPI permanently.
- **Graphic Path & ANGLE Driver:** Optimized Vulkan/OpenGL/ANGLE pipeline selection.
- **Zenith Thermal Shield:** Proactive thermal load reduction before throttling hits.
- **RAM Squeezer:** Deep memory flushing prior to match launch.
- **Stutter & Lag Detector:** Real-time frame-drop anticipation.
- **Zenith Fluidity:** Advanced frame generation (Off/Auto/Light) for Android 14+.
- **Game Vision 2.0:** 6 display presets (Balanced, Competitive, Vivid, Dark Vision, Cool Battery, True Color).
- **FPS Overlay (Zenith HUD):** Floating crystal bubble with real-time FPS, Hz, temp, RAM, and ping monitor.

### 🧠 2. AI & Neural Engine (`Zenith AI Core`)
- **Neural Polling:** 5-second polling loop monitoring temperature, battery, FPS, and RAM.
- **Predictive AI:** On-device machine learning predicting thermal spikes and frame drops 30 seconds prior.
- **Touch Calibration AI:** Dynamic touch sensitivity calibration.

### 📱 3. System Optimization (`Light System Suite`)
- **Optimized Doze:** Lightweight background task limits and system audio tuning.
- **Adaptive Hz:** High refresh rate on interaction, low on idle.
- **Process Freezer:** Freeze background apps during gaming sessions.
- **Google & WebView Slimmer:** Reduce background resource usage.

### 🌐 4. Network & Connectivity (`Zenith Net-Matrix`)
- **Match Network:** Wi-Fi 5/6 GHz priority and ping/packet-loss stabilization.
- **Zero-Telemetry Firewall:** Local zero-routing firewall blocking unwanted background traffic per app.
- **Bluetooth No-Lag:** Low-latency audio codec optimizer.

---

## 🔌 Plugins & Gelo Modules Support
LIGHT-Zenith natively supports dynamic loading of AxManager plugins and KernelSU/Magisk modules:
1. **Frost Guard v3.3.1** — Smart rootless thermal control & graphs.
2. **Zenith GPU Engine v2.3.3** — Non-root GPU optimizer & scheduler.
3. **Android Resource Flow v7.0.0** — Universal fluidity & ADB optimizer.
4. **Apex Performance v3.3** — Safe system package manager (Debloater) with whitelist protection.

---

## 📥 Download & Build
- **Signed APK:** unduh dari [GitHub Releases](https://github.com/LIGHTKRUSHER/LIGHT-Zenith/releases).
- **Build lokal (debug):** `./gradlew assembleDebug` (butuh JDK 17 + Android SDK 35).
- **Build release bertanda tangan:** otomatis lewat workflow `.github/workflows/release.yml` saat tag `v*` di-push.

---

## 📦 Repository Structure
- `app/` — Source aplikasi Android (Kotlin, layout, drawable, values).
- `docs/` — Full technical documentation & specs.
- `modules/` — Configuration templates for AxManager & Shizuku plugins.
- `.github/workflows/` — CI build & signed release pipeline.

© 2026 LIGHTKRUSHER / LIGHT-Zenith. All rights reserved.
