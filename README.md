# Islamic App

**Tagline:** *Your Daily Companion in Faith*  
**Versi:** `1.2.0` (`versionCode = 3`)  
**Application ID:** `com.aistudio.islamicapp.qalbun`  
**Platform:** Native Android (Kotlin + Jetpack Compose + Material 3 Liquid Glass UI)

---

## Ringkasan Fitur (Fase 1–11)

### Fase 1 — Foundation & Liquid Glass UI
- Desain *Liquid Glass* pastel Islami (*Warm Ivory*, *Sage Green*, *Soft Gold*, dan *Dark Charcoal*).
- Navigasi 5 tab utama (`Beranda`, `Al-Qur'an`, `Hadis`, `Ibadah`, `Profil`) lengkap dengan *adaptive NavigationBar / NavigationRail*.
- Dukungan mode tema **Light**, **Dark**, dan **Follow System** berbasis DataStore.

### Fase 2 — Modul Al-Qur'an
- Daftar lengkap **114 Surah** dengan nama Arab, Latin, arti, jumlah ayat, kategori Makkiyah/Madaniyah, pencarian, dan filter.
- Halaman pembaca ayat dengan teks Uthmani, terjemahan Bahasa Indonesia (Kemenag RI), transliterasi, mode terjemahan saja, pengatur ukuran & jenis huruf Arab (`Amiri`, `Scheherazade New`, `Noto Naskh Arabic`), serta tema halaman baca.
- Bookmark ayat dengan catatan pribadi dan pelacak *Terakhir Dibaca*.
- Pemutar audio murottal per ayat dengan pilihan 5 qari, kecepatan (`0.75x–1.5x`), mode ulang (*repeat*), serta **cache MP3 lokal (`filesDir/quran_audio`)** agar ayat yang pernah diputar dapat diputar ulang saat offline.

### Fase 3 — Perpustakaan Hadis
- Integrasi `fawazahmed0/hadith-api` via jsDelivr CDN dan fallback GitHub Raw.
- Pilihan Hadis Harian, daftar kitab hadis utama (Bukhari, Muslim, Abu Dawud, Tirmidzi, Nasa'i, Ibnu Majah, dll.), navigasi bab/section, lompat nomor hadis, bookmark lokal, riwayat bacaan, dan salin/bagikan hadis.

### Fase 4 — Ibadah, Tasbih Digital, Dzikir & Doa
- **Tasbih Digital** dengan daftar bacaan dzikir, target kustom, haptik opsional, simpan sesi otomatis/manual, dan pelindung reset.
- **Dzikir Pagi, Dzikir Petang, dan Dzikir Setelah Salat** dengan penghitung progres per bacaan.
- **Doa Harian & Doa Pilihan** dalam 17 kategori lengkap dengan teks Arab, transliterasi, terjemahan, sumber riwayat, bookmark, dan salin.
- **Riwayat & Statistik Ibadah** 7 hari terakhir yang dihitung dari database lokal.

### Fase 5 — Jadwal Salat & Kompas Kiblat
- **Jadwal Salat 5 Waktu** (*Subuh, Zuhur, Asar, Magrib, Isya*) berbasis API AlAdhan + fallback kalkulasi astronomis offline (`AstronomicalPrayerCalculator`), metode hisab (*Kemenag RI*, *MWL*, *ISNA*, dll.), mazhab Asar, serta koreksi tanggal Hijriah.
- **Deteksi Lokasi** (GPS Android `LocationManager` + pemilihan kota manual) tanpa koordinat palsu bila izin ditolak.
- **Kompas Kiblat** berbasis sensor magnetometer/rotasi perangkat dengan sudut geodesik ke Ka'bah (`21.4225° N, 39.8262° E`), status akurasi sensor, dan panduan kalibrasi angka delapan.

### Fase 6 & 7 — Offline-First, Sync, Download Manager & Finalisasi Android
- 4 database **Room** (`QuranDatabase` v3, `HadithDatabase` v2, `IbadahDatabase` v2, `PrayerDatabase` v2) lengkap dengan migrasi non-destruktif (`MIGRATION_1_2`, `MIGRATION_2_3`) dan indeks performa.
- **Download Manager Offline** untuk mengunduh 114 surah, tafsir, tajwid, dan koleksi hadis pilihan ke penyimpanan lokal secara bertahap dan dapat dilanjutkan bila koneksi terputus.
- **Storage Manager** terukur per modul; **Hapus Cache Konten** tidak pernah menghapus bookmark, riwayat bacaan, catatan ibadah, atau pengaturan pengguna.
- **Sync Coordinator** memantau konektivitas jaringan secara real-time (`ConnectivityObserver`) dan memberi status jujur (*Offline*, *Syncing*, *Synced*, *Failed*).

### Fase 8 — Premium Liquid Glass Redesign & Theme Studio
- **Theme Studio** dengan 8 preset tema Liquid Glass (*Sage Green*, *Lavender Dream*, *Ocean Blue*, *Rose Blush*, *Warm Cream*, *Mint Fresh*, *Midnight Emerald*, *Graphite Dark*), color picker HEX kustom, *Reduce Motion*, dan pratinjau langsung.
- Layar **Pengaturan** global terpusat.

### Fase 9 — Daily Worship Tracker
- **Dashboard Ibadah Harian** dengan ringkasan aktivitas, persentase progres, checklist *Ibadah Wajib* (5 salat) & *Sunah & Amalan Harian* (*Tilawah Al-Qur'an, Zikir Pagi/Petang, Doa Harian, Duha, Tahajud, Puasa Sunah*).
- **Target Ibadah Pribadi** (harian/mingguan/bulanan) yang dapat ditautkan otomatis ke progres Tilawah & Tasbih.
- **Kalender Aktivitas Ibadah & Analitik** mingguan/bulanan dari riwayat nyata di Room.

### Fase 10 — Quran Experience Pro
- **Tafsir Ayat Offline-First** (Tafsir Al-Muntakhab / Kemenag & Ibn Kathir dari sumber resmi Quran.com API v4).
- **Tajwid Berwarna & Legenda Tajwid** berbasis data penandaan tajwid resmi (`Quran.com API v4`).
- **Mode Fokus & Layar Penuh**, pengaturan *auto-advance* audio, serta pengulangan rentang ayat.
- **Mode Hafalan (*Memorization*)** & **Rencana Khatam Al-Qur'an** lengkap dengan target harian halaman mushaf.

### Fase 11 — Smart Prayer, Kalender Islam, Widget & Backup Lokal
- **Waktu Imsak & Terbit** terintegrasi di Jadwal Salat dan Ringkasan Beranda, dilengkapi **Mode Ramadan** (*Auto / Aktif / Nonaktif*) dengan hitung mundur Imsak atau Berbuka (Magrib).
- **Kalender Islam (Hijriah–Masehi)** berbasis AlAdhan `gToHCalendar` + cache bulanan di Room + fallback `ICU ISLAMIC_UMALQURA` saat offline.
- **Hari Penting Islam & Kalender Puasa Sunah** (Senin–Kamis, *Ayyamul Bidh* 13–15, *Tasu'a*, *Asyura*, *Arafah*, *Syawal*) terhubung langsung ke checklist `PUASA_SUNAH` dan checklist salat fardhu di *Daily Worship Tracker*.
- **Pengingat Imsak & 5 Waktu Salat** berbasis `AlarmManager` Android + `PrayerBootReceiver` untuk pemulihan alarm otomatis setelah reboot atau perubahan zona waktu.
- **Widget Layar Beranda (`PrayerWidgetProvider`)** yang menampilkan lokasi, tanggal Hijriah, salat berikutnya, dan 5 waktu salat.
- **Backup & Restore Lokal (`UserBackupRepository`)** berformat JSON versi 1 dengan **verifikasi checksum SHA-256**, penolakan berkas rusak/dimodifikasi, pratinjau ringkasan isi cadangan, dan pilihan mode **Gabungkan (*Merge*)** atau **Timpa (*Replace*)** via Android Storage Access Framework (tanpa izin penyimpanan luas).

---

## Identitas Visual & Aset Brand
Seluruh aset brand tersedia di direktori `/brand/` dan dikonfigurasi sebagai *Adaptive Launcher Icon* Android:
- `/brand/logo_primary.svg` & `/brand/logo_primary_1024.png`
- `/brand/logo_light.svg` & `/brand/logo_light_1024.png`
- `/brand/logo_dark.svg` & `/brand/logo_dark_1024.png`
- `/brand/logo_monochrome.svg` & `/brand/logo_monochrome_1024.png`
- `/brand/app_icon_512.png`, `/brand/favicon.svg`, `/brand/favicon_192.png`, `/brand/favicon_32.png`

---

## Catatan Keterbatasan & Kejujuran Implementasi
1. **Penyimpanan & Backup Lokal:** Aplikasi beroperasi secara *local-first*. Belum ada server backend akun atau sinkronisasi Google Drive / cloud antarperangkat; cadangan pengguna diekspor dan diimpor secara aman ke berkas JSON lokal melalui pemilih berkas Android (SAF).
2. **Preferensi Bahasa:** Pengaturan bahasa (`Indonesia` / `English (Label Antarmuka Parsial)`) tersimpan di DataStore, namun teks antarmuka utama saat ini menggunakan Bahasa Indonesia & Arab.
3. **Audio Murottal Offline:** Ayat yang pernah diputar atau diunduh disimpan ke cache MP3 lokal untuk diputar ulang saat offline, berjalan di `MediaPlayer` dalam aplikasi (belum menggunakan *foreground MediaSession* kontrol lock-screen).
4. **Application ID:** `com.aistudio.islamicapp.qalbun`.

---

## Spesifikasi Teknis
- **Bahasa & UI:** Kotlin, Jetpack Compose (`Material 3`), Navigation Compose
- **Persistensi Lokal:** Room (`QuranDatabase` v3, `HadithDatabase` v2, `IbadahDatabase` v2, `PrayerDatabase` v2), Jetpack DataStore Preferences
- **Jaringan & Serialisasi:** Retrofit, OkHttp (HTTPS-only), Moshi Codegen (`ksp`), Coroutines & Flow
- **Gambar & Sensor:** Coil Compose, Android `LocationManager`, Magnetometer/Rotation Vector Sensors, `AppWidgetProvider`, `AlarmManager`
- **Target SDK:** `minSdk = 24` (Android 7.0), `compileSdk = 37`, `targetSdk = 37`

---

## Panduan Build (APK & AAB)

### 1. Build Debug APK (Untuk Pengujian Cepat)
```bash
./gradlew :app:assembleDebug
```
Hasil file: `app/build/outputs/apk/debug/app-debug.apk`

### 2. Menjalankan Unit Test & Robolectric
```bash
./gradlew :app:testDebugUnitTest
```

### 3. Membuat Upload Keystore (Wajib Sebelum Build Release / Play Store)
```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias upload
```

### 4. Build Release APK & Release AAB (Google Play Store)
```bash
export KEYSTORE_PATH="/path/aman/my-upload-key.jks"
export STORE_PASSWORD="password_keystore_anda"
export KEY_PASSWORD="password_key_anda"

# Build Release APK
./gradlew :app:assembleRelease

# Build Release AAB (untuk Google Play Console)
./gradlew :app:bundleRelease
```
Lokasi output standar (setelah variabel environment keystore di atas dikonfigurasi atau via Android Studio *Generate Signed App Bundle / APK*):
- Release APK: `app/build/outputs/apk/release/app-release.apk`
- Release AAB: `app/build/outputs/bundle/release/app-release.aab`
