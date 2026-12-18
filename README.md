# LIGHT-Zenith ⚡ — VANTA Edition (v2.0.1)

> **Non-root optimization, HUD & tools dashboard** untuk ekosistem LIGHT. Tampilan neon-purple **VANTA**, 194 fitur dalam 9 grup, 24 tools, dan dukungan **9 bahasa** dengan jembatan **Shizuku**.

---

## 🎨 VANTA UI
Terinspirasi dari dashboard neon purple dark mode:

| Peran | Warna |
| --- | --- |
| Background | `#07060F` → `#0D0A1F` |
| Surface / Card | `#12101F`, `#17142A`, `#1E1935` |
| Border | `#2A2145`, glow `#5B3FA8` |
| Primary neon | `#A855F7` / `#C084FC`, gradien `#8B5CF6` → `#6D28D9` |
| Status | Emerald `#10B981`, Cyan `#22D3EE`, Amber `#F59E0B`, Red `#EF4444` |
| Teks | `#F5F3FF` / `#A8A3C2` / `#6E6890` |

- Header dengan pill status Shizuku, kartu profil, kartu fitur dengan jarak lega (padding 16dp, spacing antar kartu 14dp), toggle pill neon.
- Bottom navigation: **Beranda**, **Fitur**, **Tools**, **Setelan**.
- **Ikon vektor asli, bukan emoji:** 105 vector drawable `ic_*` dari VOID_ADB + 18 ikon brand dari pack `uicons-brands` (Google, Play Store, YouTube, WhatsApp, Instagram, GitHub, dll) di `res/drawable/`. Semua tile, chip, tombol, dialog, dan HUD sudah pakai ikon vektor yang di-tint neon VANTA.
- Layout mendukung RTL (Arab) dan edge-to-edge insets.

## 🌍 Bahasa (9 + System)
English, Bahasa Indonesia, Português, Español, Русский, 中文, Tiếng Việt, Türkçe, العربية — seluruh UI dan katalog 194 fitur + 24 tools diterjemahkan. Pilih di **Setelan → Bahasa**.

## 🚀 Fitur
- **Katalog 194 fungsi** dalam 9 grup (Game, Performa, Memori, Jaringan, Google, Layar & Suara, Baterai, Sistem, Lainnya) — dari engine VOID ADB, branding & versi LIGHT-Zenith.
- **4 profil performa:** Extreme, Balanced, Battery Saver, Custom.
- **Master engine switch** + pencatatan aktivitas (Activity Log).
- **Shizuku bridge:** minta izin, eksekusi perintah ADB-shell via Shizuku tanpa root. Perintah aman yang diterapkan langsung: skala animasi, blur, pembersihan cache, `am kill-all`, dan suara sistem; toggle lain tersimpan di profil dan siap diterapkan saat engine aktif.
- **HUD melayang:** suhu baterai, persen cas, refresh rate layar, RAM bebas, dan jam; bisa digeser (butuh izin overlay).
- **Touch Test:** ukur report rate sentuhan (Hz) dan jumlah sentuhan dengan visual titik neon.
- **Cek panas & laporan perangkat:** model, Android, core CPU, RAM bebas, suhu baterai.
- **Tools lain:** Activity Log, Emergency Restore, uninstall bersih, panduan awal, tentang aplikasi, plugin/modul/skrip/editor (info & status).

## 📥 Download & Build
- **Signed APK:** [GitHub Releases](https://github.com/LIGHTKRUSHER/LIGHT-Zenith/releases).
- **Debug build:** `./gradlew assembleDebug` (butuh JDK 17 + Android SDK 35).
- **Release bertanda tangan:** otomatis lewat `.github/workflows/release.yml` saat tag `v*` di-push.

## 📦 Struktur
- `app/src/main/java/com/lightkrusher/zenith/` — `MainActivity`, `Catalog`, `Prefs`, `Ui`, `Widgets`, `LocaleHelper`, `Shell`/`Engine`, `HudService`, `TouchTestActivity`.
- `app/src/main/assets/catalog.json` — katalog 194 fitur + 24 tools + 9 grup dalam 9 bahasa.
- `app/src/main/res/values*/` — string 9 bahasa, palet warna & tema VANTA.
- `modules/` — template konfigurasi modul.
- `.github/workflows/` — CI build & release pipeline.

© 2026 LIGHTKRUSHER / LIGHT-Zenith. All rights reserved.
