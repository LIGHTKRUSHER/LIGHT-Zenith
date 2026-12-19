# LIGHT-Zenith — VANTA Edition (v2.2.0)

> **Non-root optimization, HUD & tools dashboard** untuk ekosistem LIGHT. Tampilan neon-purple **VANTA**, 194 fitur dalam 9 grup, 24 tools, dan dukungan **9 bahasa** dengan jembatan **Shizuku**.

---

## VANTA UI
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
- **Dialog & pop-up VANTA:** semua pop-up memakai `VantaDialog` (surface gelap `#17142A`, border neon ungu, tombol pill gradien) — bukan AlertDialog abu-abu bawaan.
- **Notifikasi banner:** setiap fitur/profil/master yang diubah memunculkan banner VANTA di atas layar: judul aksi + status Shizuku (diterapkan lewat Shizuku / tersimpan di perangkat / mesin standby).
- **Catatan fitur:** tap kartu fitur membuka dialog detail berisi deskripsi, grup, status, ID fitur, status Shizuku, dan catatan cara kerjanya.
- **Tab Fitur:** chip **Aktif (N)**, header per grup dengan jumlah fitur, badge **Aktif / Nonaktif** di tiap kartu, dan toggle langsung yang memperbarui status tanpa reload. Tombol **Setelan Manual** tersedia di Beranda, Fitur, Setelan, dan Tools.
- **Setelan Manual (baru):** atur target refresh rate / FPS (min–max Hz), skala animasi (0.0x–2.0x), DPI layar, dan editor tabel setelan Android (system, secure, global) lewat Shizuku.
- **Label jujur:** fitur yang belum punya perintah sistem otomatis ditandai "hanya tersimpan di profil", dan tool yang masih halaman info diberi badge **Info saja**.
- **Ikon vektor asli, bukan emoji:** 105 vector drawable `ic_*` + 18 ikon brand dari pack `uicons-brands` (Google, Play Store, YouTube, WhatsApp, Instagram, GitHub, dll) di `res/drawable/`. Semua tile, chip, tombol, dialog, dan HUD memakai ikon vektor yang di-tint neon VANTA.
- **Ikon aplikasi kustom:** artwork dari `ICON LIGHT KRUSHER/ini iconnya.png` dijadikan adaptive icon VANTA (mipmap mdpi–xxxhdpi, foreground + round) dan disimpan juga sebagai `icon.png` (512 px) di root repo.
- Layout mendukung RTL (Arab) dan edge-to-edge insets.

## Bahasa (9 + System)
English, Bahasa Indonesia, Português, Español, Русский, 中文, Tiếng Việt, Türkçe, العربية — seluruh UI dan katalog 194 fitur + 24 tools diterjemahkan. Pilih di **Setelan → Bahasa**.

## Fitur
- **Katalog 194 fungsi** dalam 9 grup (Game, Performa, Memori, Jaringan, Google, Layar & Suara, Baterai, Sistem, Lainnya) dengan branding & versi LIGHT-Zenith.
- **Game Driver:** pilihan driver GPU terbaru untuk game, plus Game Mode dan deteksi game otomatis.
- **Perintah Shizuku nyata:** animasi, blur, flush memori, trim cache, suara sistem, haptic, scan Wi-Fi/Bluetooth, Wi-Fi wakeup, captive portal probe, idle doze, dan fstrim. Fitur lain tersimpan di profil dan bisa diatur manual lewat Setelan Manual.
- **4 profil performa:** Extreme, Balanced, Battery Saver, Custom.
- **Master engine switch** + pencatatan aktivitas (Activity Log).
- **Shizuku bridge:** minta izin, eksekusi perintah ADB-shell via Shizuku tanpa root. Perintah aman yang diterapkan langsung: skala animasi, blur, pembersihan cache, `am kill-all`, dan suara sistem; toggle lain tersimpan di profil dan siap diterapkan saat engine aktif.
- **HUD melayang:** suhu baterai, persen cas, refresh rate layar, RAM bebas, dan jam; bisa digeser (butuh izin overlay).
- **Touch Test:** ukur report rate sentuhan (Hz) dan jumlah sentuhan dengan visual titik neon.
- **Cek panas & laporan perangkat:** model, Android, core CPU, RAM bebas, suhu baterai.
- **Tools lain:** Activity Log, Emergency Restore, uninstall bersih, panduan awal, dan halaman info untuk plugin/modul/skrip yang diberi badge **Info saja**.

## Download & Release
- **Signed APK:** [GitHub Releases](https://github.com/LIGHTKRUSHER/LIGHT-Zenith/releases). Asset release memakai nama berversi, misalnya `LIGHT-Zenith-v2.2.0.apk` (bukan `app-release.apk`), lengkap dengan ukuran dan SHA-256 di catatan release.
- **Debug build:** `./gradlew assembleDebug` (butuh JDK 17 + Android SDK 35). Workflow CI mengunggah artifact `LIGHT-Zenith-v2.2.0-debug.apk`.
- **Release bertanda tangan:** otomatis lewat `.github/workflows/release.yml` saat tag `v*` di-push (rename APK + verifikasi `apksigner` + checksum).
- **Kenapa APK sekitar 3 MB?** Aplikasi 100% Kotlin + vector drawable XML, tanpa library native berat atau aset gambar besar. Semua kode ada di `classes.dex` (~6 MB sebelum kompresi) dan katalog di `assets/catalog.json`. Kecil itu normal karena kompresi, bukan fitur hilang.

## Struktur
- `app/src/main/java/com/lightkrusher/zenith/` — `MainActivity`, `Catalog`, `Prefs`, `Ui`, `Widgets`, `Icons`, `VantaDialog`, `LocaleHelper`, `Shell`/`Engine`, `HudService`, `TouchTestActivity`.
- `app/src/main/assets/catalog.json` — katalog 194 fitur + 24 tools + 9 grup dalam 9 bahasa.
- `app/src/main/res/values*/` — string 9 bahasa (125 key per locale), palet warna & tema VANTA.
- `modules/` — template konfigurasi modul.
- `.github/workflows/` — CI build & release pipeline.

© 2026 LIGHTKRUSHER / LIGHT-Zenith. All rights reserved.
