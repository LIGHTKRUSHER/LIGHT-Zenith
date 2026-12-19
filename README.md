# LIGHT-Zenith — VANTA Edition (v2.6.0)

> **Non-root optimization, HUD & tools dashboard** for the LIGHT ecosystem. Dark neon-purple **VANTA** UI, 194 features across 9 groups, 24 tools, and **9 languages** with a **Shizuku** bridge.

<p align="center">
  <img src="Dev.png" width="280" alt="LIGHTKRUSHER — Developer of LIGHT-Zenith">
  <br>
  <b>LIGHTKRUSHER</b> — Developer
</p>

---

## English

### VANTA UI
Inspired by a dark neon-purple dashboard:

| Role | Color |
| --- | --- |
| Background | `#07060F` → `#0D0A1F` |
| Surface / Card | `#12101F`, `#17142A`, `#1E1935` |
| Border | `#2A2145`, glow `#5B3FA8` |
| Primary neon | `#A855F7` / `#C084FC`, gradient `#8B5CF6` → `#6D28D9` |
| Status | Emerald `#10B981`, Cyan `#22D3EE`, Amber `#F59E0B`, Red `#EF4444` |
| Text | `#F5F3FF` / `#A8A3C2` / `#6E6890` |

- Header with Shizuku status pill, profile cards, feature cards with generous spacing (16dp padding, 14dp card gap), and neon pill toggles.
- Bottom navigation: **Home**, **Features**, **Tools**, **Settings**.
- **VANTA dialogs & pop-ups:** every pop-up uses `VantaDialog` (dark `#17142A` surface, neon purple border, gradient pill buttons) — not the default gray AlertDialog.
- **Notification banners:** changing any feature, profile, or the master switch shows a VANTA banner at the top of the screen with the action title and Shizuku status (applied via Shizuku / saved on device / engine standby).
- **Feature notes:** tapping a feature card opens a detail dialog with description, group, status, feature ID, Shizuku state, and notes on how it works.
- **Features tab:** **Active (N)** filter chip, per-group headers with feature counts, **Active / Inactive** badges on every card, and live toggles without reloading. A **Manual Tuning** shortcut is available on Home, Features, Settings, and Tools.
- **Manual Tuning:** set refresh rate / FPS target (min–max Hz), animation scale (0.0x–2.0x), screen DPI, and edit Android settings tables (`system`, `secure`, `global`) through Shizuku.
- **Honest labels:** features without an automatic system command are marked as saved-only, and info-only tools carry an **Info only** badge.
- **Real vector icons, no emoji:** 105 `ic_*` vector drawables + 18 brand icons from the `uicons-brands` pack (Google, Play Store, YouTube, WhatsApp, Instagram, GitHub, etc.) in `res/drawable/`. Every tile, chip, button, dialog, and HUD element uses vector icons tinted in VANTA neon.
- **Custom launcher icon:** artwork from `ICON LIGHT KRUSHER/ini iconnya.png` became the adaptive VANTA launcher icon (`mipmap-mdpi`–`xxxhdpi`, foreground + round); a 512px preview is saved as `icon.png` in the repo root.
- **Developer photo:** `Dev.png` is shown in the app's **About** and **Developer Profile** dialogs (`res/drawable-nodpi/dev_photo.jpg`) and in this README.
- **Developer Profile at the top of Settings:** pinned as the first card in **Settings**, with clickable links to the [Telegram community group](https://t.me/lightkrushercommunity), [Magisk Modules author page](https://www.magiskmodule.com/author/lightkrusher), and [GitHub profile](https://github.com/LIGHTKRUSHER).
- **In-app updates:** auto-checks GitHub Releases on launch and adds **Check for updates** in Settings. Shows release notes, downloads the APK directly through the Android DownloadManager (browser-style progress/completion notification, no browser redirect), and prompts to install.
- **Push notifications (FCM):** Firebase Cloud Messaging integration with a VANTA notification channel, foreground/background message handling, automatic subscription to the `updates` topic, and the Android 13+ notification permission prompt. `google-services.json` is injected during CI from the `GOOGLE_SERVICES_JSON` repo secret.
- **FCM on release:** when a `v*` tag is released, the release workflow sends a push notification to the `updates` topic using the Firebase Admin SDK. Add a service account JSON to the `FIREBASE_SERVICE_ACCOUNT` repo secret (raw JSON or base64). Push text is in English so it works for all users.
- RTL (Arabic) support and edge-to-edge insets.

### Languages (9 + System)
English, Bahasa Indonesia, Português, Español, Русский, 中文, Tiếng Việt, Türkçe, العربية — the entire UI and the 194-feature + 24-tool catalog are translated. Choose in **Settings → Language**.

### Features
- **194-function catalog** across 9 groups (Game, Performance, Memory, Network, Google, Screen & Sound, Battery, System, Other) under LIGHT-Zenith branding and versioning.
- **Game Driver:** latest GPU driver option for games, plus Game Mode and automatic game detection.
- **Real Shizuku commands:** animations, blur, memory flush, cache trim, system sounds, haptics, Wi-Fi/Bluetooth scanning, Wi-Fi wakeup, captive portal probe, idle doze, and fstrim. Other toggles are stored in the profile, labeled saved-only, and can be applied manually through Manual Tuning.
- **Manual Tuning:** refresh rate / FPS target, animation scale, DPI, and a searchable settings-table editor (`system`, `secure`, `global`) with inline editing.
- **4 performance profiles:** Extreme, Balanced, Battery Saver, Custom.
- **Master engine switch** + Activity Log.
- **Shizuku bridge:** request permission and run ADB-shell commands via Shizuku without root.
- **Floating HUD:** battery temperature, charge level, screen refresh rate, free RAM, and clock; draggable (requires overlay permission).
- **Touch Test:** measure touch report rate (Hz) and tap count with neon visual dots.
- **Heat & device report:** model, Android version, CPU cores, free RAM, battery temperature.
- **Other tools:** Activity Log, Emergency Restore, clean uninstall, first-use guide, About with developer photo, and Developer Profile. **Plugin Manager, Modules, Scripts, Brevent, Labs, and other upcoming tools are intentionally left as info-only placeholders for a future update** (marked **Info only**).
- **Minimal APK size (~3.6 MB):** 100% Kotlin + vector XML resources, no heavy native libraries or large image assets. All code lives in `classes.dex` (~6 MB before compression) and the catalog in `assets/catalog.json`; the small size is normal ZIP compression, not missing features (plus a small developer photo asset).

### Download & Release
- **Signed APK:** [GitHub Releases](https://github.com/LIGHTKRUSHER/LIGHT-Zenith/releases). Release assets use versioned names, e.g. `LIGHT-Zenith-v2.6.0.apk` (not `app-release.apk`), with size and SHA-256 included in the release notes.
- **Debug build:** `./gradlew assembleDebug` (requires JDK 17 + Android SDK 35). CI uploads the artifact `LIGHT-Zenith-v2.6.0-debug.apk`.
- **Signed release:** automated via `.github/workflows/release.yml` when a `v*` tag is pushed (APK rename + `apksigner` verification + checksum).

### Project Structure
- `app/src/main/java/com/lightkrusher/zenith/` — `MainActivity`, `Catalog`, `Prefs`, `Ui`, `Widgets`, `Icons`, `VantaDialog`, `LocaleHelper`, `Shell`/`Engine`, `HudService`, `TouchTestActivity`, `TuningActivity`, `UpdateChecker`, `ZenithMessagingService`.
- `app/src/main/assets/catalog.json` — 194 features + 24 tools + 9 groups in 9 languages.
- `app/src/main/res/values*/` — 9-language strings (154 keys per locale), VANTA color palette & themes.
- `app/src/main/res/mipmap-*/` — custom adaptive launcher icons; `app/src/main/res/drawable-nodpi/dev_photo.jpg` — developer photo.
- `icon.png`, `Dev.png` — launcher icon preview and developer photo for documentation.
- `modules/` — module configuration templates.
- `.github/workflows/` — CI build & release pipeline.

---

## Bahasa Indonesia

> **Optimasi non-root, HUD & dashboard tools** untuk ekosistem LIGHT. Tampilan neon-purple **VANTA**, 194 fitur dalam 9 grup, 24 tools, dan dukungan **9 bahasa** dengan jembatan **Shizuku**.

### VANTA UI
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
- **Setelan Manual:** atur target refresh rate / FPS (min–max Hz), skala animasi (0.0x–2.0x), DPI layar, dan editor tabel setelan Android (`system`, `secure`, `global`) lewat Shizuku.
- **Label jujur:** fitur yang belum punya perintah sistem otomatis ditandai "hanya tersimpan di profil", dan tool yang masih halaman info diberi badge **Info saja**.
- **Ikon vektor asli, bukan emoji:** 105 vector drawable `ic_*` + 18 ikon brand dari pack `uicons-brands` (Google, Play Store, YouTube, WhatsApp, Instagram, GitHub, dll) di `res/drawable/`. Semua tile, chip, tombol, dialog, dan HUD memakai ikon vektor yang di-tint neon VANTA.
- **Ikon aplikasi kustom:** artwork dari `ICON LIGHT KRUSHER/ini iconnya.png` dijadikan adaptive icon VANTA (mipmap mdpi–xxxhdpi, foreground + round) dan disimpan juga sebagai `icon.png` (512 px) di root repo.
- **Foto Developer:** `Dev.png` ditampilkan di dialog **Tentang** dan **Profil Pengembang** (`res/drawable-nodpi/dev_photo.jpg`) serta di README ini.
- **Profil Pengembang di atas Pengaturan:** ditempatkan sebagai kartu pertama di **Pengaturan**, dengan tautan yang bisa diklik ke [grup Telegram](https://t.me/lightkrushercommunity), [halaman Magisk Modules](https://www.magiskmodule.com/author/lightkrusher), dan [profil GitHub](https://github.com/LIGHTKRUSHER).
- **Update di dalam aplikasi:** otomatis cek GitHub Releases saat buka aplikasi dan menambah tombol **Periksa pembaruan** di Pengaturan. Menampilkan catatan rilis, mengunduh APK langsung lewat DownloadManager Android (notifikasi progres/selesai di bar notifikasi seperti unduhan browser, tanpa diarahkan ke browser), lalu minta pasang update.
- **Notifikasi push (FCM):** integrasi Firebase Cloud Messaging dengan channel notifikasi VANTA, penanganan pesan foreground/background, langganan otomatis ke topik `updates`, dan permintaan izin notifikasi Android 13+. `google-services.json` disuntikkan saat CI lewat secret repo `GOOGLE_SERVICES_JSON`.
- **FCM saat rilis:** setiap tag `v*` dirilis, workflow release mengirim push notification ke topic `updates` lewat Firebase Admin SDK. Tambahkan JSON service account ke secret repo `FIREBASE_SERVICE_ACCOUNT` (JSON mentah atau base64). Teks notifikasi berbahasa Inggris agar cocok untuk semua pengguna.
- Layout mendukung RTL (Arab) dan edge-to-edge insets.

### Bahasa (9 + System)
English, Bahasa Indonesia, Português, Español, Русский, 中文, Tiếng Việt, Türkçe, العربية — seluruh UI dan katalog 194 fitur + 24 tools diterjemahkan. Pilih di **Setelan → Bahasa**.

### Fitur
- **Katalog 194 fungsi** dalam 9 grup (Game, Performa, Memori, Jaringan, Google, Layar & Suara, Baterai, Sistem, Lainnya) dengan branding & versi LIGHT-Zenith.
- **Game Driver:** pilihan driver GPU terbaru untuk game, plus Game Mode dan deteksi game otomatis.
- **Perintah Shizuku nyata:** animasi, blur, flush memori, trim cache, suara sistem, haptic, scan Wi-Fi/Bluetooth, Wi-Fi wakeup, captive portal probe, idle doze, dan fstrim. Toggle lain tersimpan di profil, diberi label "hanya tersimpan", dan bisa diatur manual lewat Setelan Manual.
- **Setelan Manual:** target refresh rate / FPS, skala animasi, DPI, dan editor tabel setelan (`system`, `secure`, `global`) dengan pencarian dan edit langsung.
- **4 profil performa:** Extreme, Balanced, Battery Saver, Custom.
- **Master engine switch** + pencatatan aktivitas (Activity Log).
- **Shizuku bridge:** minta izin dan jalankan perintah ADB-shell via Shizuku tanpa root.
- **HUD melayang:** suhu baterai, persen cas, refresh rate layar, RAM bebas, dan jam; bisa digeser (butuh izin overlay).
- **Touch Test:** ukur report rate sentuhan (Hz) dan jumlah sentuhan dengan visual titik neon.
- **Cek panas & laporan perangkat:** model, versi Android, core CPU, RAM bebas, suhu baterai.
- **Tools lain:** Activity Log, Emergency Restore, uninstall bersih, panduan awal, Tentang dengan foto developer, dan Profil Pengembang. **Plugin Manager, Modul, Skrip, Brevent, Labs, dan tools lain yang akan datang sengaja dibiarkan sebagai halaman info kosong dulu untuk update berikutnya** (badge **Info saja**).
- **Ukuran APK ringkas (~3.6 MB):** 100% Kotlin + resource vektor XML, tanpa library native berat atau aset gambar besar. Semua kode ada di `classes.dex` (~6 MB sebelum kompresi) dan katalog di `assets/catalog.json`; ukuran kecil adalah hasil kompresi ZIP normal, bukan fitur yang hilang (ditambah aset foto developer yang kecil).

### Download & Release
- **Signed APK:** [GitHub Releases](https://github.com/LIGHTKRUSHER/LIGHT-Zenith/releases). Asset release memakai nama berversi, misalnya `LIGHT-Zenith-v2.6.0.apk` (bukan `app-release.apk`), lengkap dengan ukuran dan SHA-256 di catatan release.
- **Debug build:** `./gradlew assembleDebug` (butuh JDK 17 + Android SDK 35). Workflow CI mengunggah artifact `LIGHT-Zenith-v2.6.0-debug.apk`.
- **Release bertanda tangan:** otomatis lewat `.github/workflows/release.yml` saat tag `v*` di-push (rename APK + verifikasi `apksigner` + checksum).

### Struktur
- `app/src/main/java/com/lightkrusher/zenith/` — `MainActivity`, `Catalog`, `Prefs`, `Ui`, `Widgets`, `Icons`, `VantaDialog`, `LocaleHelper`, `Shell`/`Engine`, `HudService`, `TouchTestActivity`, `TuningActivity`, `UpdateChecker`, `ZenithMessagingService`.
- `app/src/main/assets/catalog.json` — katalog 194 fitur + 24 tools + 9 grup dalam 9 bahasa.
- `app/src/main/res/values*/` — string 9 bahasa (154 key per locale), palet warna & tema VANTA.
- `app/src/main/res/mipmap-*/` — ikon aplikasi adaptive kustom; `app/src/main/res/drawable-nodpi/dev_photo.jpg` — foto developer.
- `icon.png`, `Dev.png` — preview ikon aplikasi dan foto developer untuk dokumentasi.
- `modules/` — template konfigurasi modul.
- `.github/workflows/` — CI build & release pipeline.

© 2026 LIGHTKRUSHER / LIGHT-Zenith. All rights reserved.
