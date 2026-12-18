# LIGHT-Zenith ⚡

> **The Ultimate Non-Root Optimization & Plugin Engine** inspired by VOID ADB and MT Manager architecture. Built for high performance, thermal control, and advanced Shizuku/AxManager toolsets.

---

## 🎨 Theme & UI Architecture
* **Color Palette (Merge MT Manager & VOID):** 
  - Primary Base: `#1E1E2E` (Deep Dark Theme)
  - Accent / Glow: `#7C3AED` (Void Purple) & `#10B981` (Emerald Status)
  - Card & Surfaces: `#252538` with Subtle Glassmorphism borders (`#3F3F50`)
* **Icons & Assets:** Native Android system icon style merged with high-contrast Material icons.

---

## 🚀 Core Features (160+ Functions)

### 🎮 1. Gaming & Performance (`Jogo`)
- **Game Mode & Match Hz:** Automatic high refresh rate locking per game profile.
- **Resolution & FPS Scaler:** Custom display scaling without modifying DPI permanently.
- **Graphic Path & ANGLE Driver:** Optimized Vulkan/OpenGL/ANGLE pipeline selection.
- **Thermal Shield:** Proactive thermal load reduction before throttling hits.
- **RAM Squeezer:** Deep memory flushing prior to match launch.
- **Stutter & Lag Detector:** Real-time frame-drop anticipation.
- **Void Fluidity:** Advanced frame generation (Off/Auto/Light) for Android 14+.
- **Game Vision 2.0:** 6 display presets (Balanced, Competitive, Vivid, Dark Vision, Cool Battery, True Color).
- **FPS Overlay (Balão VOID):** Floating purple bubble with real-time FPS, Hz, temp, RAM, and ping monitor.

### 🧠 2. AI & Void Engine (`Motor & IA`)
- **Void Engine:** 5-second polling loop monitoring temperature, battery, FPS, and RAM to prevent performance drops.
- **Void AI:** On-device machine learning predicting thermal spikes and frame drops 30 seconds prior.
- **Touch AI:** Dynamic touch sensitivity calibration.

### 📱 3. System Optimization (`Sistema`)
- **Light Android:** Optimized Doze, background task limits, and system audio.
- **Adaptive Hz:** High refresh rate on interaction, low on idle.
- **Process Freezer:** Freeze background apps during gaming sessions.
- **Google & WebView Slimmer:** Reduce background resource usage.

### 🌐 4. Network & Connectivity (`Rede`)
- **Match Network:** Wi-Fi 5/6 GHz priority and ping/packet-loss stabilization.
- **No Internet in Game:** Local zero-routing VPN firewall blocking unwanted background telemetry per app.
- **Bluetooth No-Lag:** Low-latency audio codec optimizer.

---

## 🔌 Plugins & Gelo Modules Support
LIGHT-Zenith supports dynamic loading of AxManager plugins and Magisk/KernelSU modules:
1. **FROST GUARD v3.3.1** — Smart rootless thermal control & graphs.
2. **VOID GPU Engine v2.3.3** — Non-root GPU optimizer & scheduler.
3. **Android Resource Flow v7.0.0** — Universal fluidity & ADB optimizer.
4. **APO Performance v3.3** — Safe system package manager (Debloater) with whitelist protection.
5. **VOID Battery & RAM Plugins** — Background efficiency modules.

---

## 📦 Repository Structure
- `docs/` — Full technical documentation & specs.
- `modules/` — Configuration templates for AxManager & Shizuku plugins.
- `plugins/` — Automation scripts & integration manifests.

© 2026 LIGHTKRUSHER / LIGHT-Zenith. All rights reserved.
