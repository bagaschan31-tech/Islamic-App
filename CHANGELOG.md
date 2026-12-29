# Changelog — Islamic App

Semua perubahan penting pada proyek **Islamic App** (*Your Daily Companion in Faith*) didokumentasikan dalam file ini.

## [1.2.0] — Fase 11, Backup Lokal & Kesiapan Rilis (`versionCode = 3`)
### Ditambahkan
- **Identitas Brand & Adaptive Icon Lengkap**: Aset SVG/PNG lengkap di `/brand/` (`1024px`, `512px`, `192px`, `32px`), seluruh mipmap `mdpi–xxxhdpi`, adaptive icon foreground/background/monochrome, serta Splash Screen terpadu (`ic_brand_emblem`).
- **Smart Prayer & Kalender Islam (Fase 11)**:
  - Penambahan waktu **Imsak** dan **Terbit** (*Sunrise*) di Jadwal Salat dan Ringkasan Beranda, beserta pengingat Imsak terpisah di `AlarmManager`.
  - **Mode Ramadan** (*Auto / Aktif / Nonaktif*) dengan hitung mundur **Imsak** atau **Berbuka (Magrib)**.
  - **Kalender Islam (Hijriah–Masehi)** berbasis AlAdhan `gToHCalendar` + cache bulanan di Room (`PrayerDatabase` v2 dengan `MIGRATION_1_2`) + fallback kalkulasi `ICU ISLAMIC_UMALQURA` offline.
  - **Hari Penting Islam & Kalender Puasa Sunah** (Senin–Kamis, *Ayyamul Bidh*, *Tasu'a*, *Asyura*, *Arafah*, *Syawal*) yang tersinkron langsung dengan `WorshipTrackerRepository`.
  - **Checklist Salat Terintegrasi**: Penandaan salat fardhu selesai langsung dari halaman Jadwal Salat.
  - **`PrayerBootReceiver`**: Pemulihan jadwal alarm pengingat salat & widget otomatis saat perangkat restart, perubahan zona waktu, atau update aplikasi.
  - **Widget Layar Beranda (`PrayerWidgetProvider`)**: Widget native Android menampilkan lokasi, tanggal Hijriah, salat berikutnya, dan 5 waktu salat.
- **Backup & Restore Lokal (`UserBackupRepository`)**:
  - Ekspor & impor seluruh data pribadi (bookmark Qur'an/Hadis/Doa, catatan, riwayat, hafalan, rencana khatam, tasbih, dzikir, tracker ibadah, target pribadi, tema, profil, dan lokasi/pengaturan salat) dalam format JSON tervalidasi.
  - Verifikasi integritas **checksum SHA-256**, validasi struktur & batas nilai, penolakan berkas rusak/dimodifikasi, serta dialog pratinjau dengan pilihan mode **Gabungkan (*Merge*)** dan **Timpa Semua (*Replace*)** via Android SAF.
- **Kebijakan Privasi & Dokumentasi Play Store**: Penambahan `PRIVACY_POLICY.md` dan `docs/PLAY_STORE_LISTING.md`, serta konfigurasi `backup_rules.xml` dan `data_extraction_rules.xml`.

### Diperbarui
- `versionCode` dinaikkan ke `3` dan `versionName` menjadi `1.2.0`.
- `PrayerWidgetProvider` diset `android:exported="true"` agar launcher Android dapat memasang dan memperbarui widget layar beranda dengan aman.

---

## [1.1.0] — Fase 8–10 (`versionCode = 2`)
### Ditambahkan
- **Fase 8 — Liquid Glass Redesign & Theme Studio**: 8 preset tema pastel & gelap, color picker HEX kustom, *Reduce Motion*, pratinjau langsung, dan layar **Pengaturan** global.
- **Fase 9 — Daily Worship Tracker**: Dashboard ibadah harian, checklist Wajib & Sunah, target ibadah pribadi (harian/mingguan/bulanan), sinkronisasi otomatis tilawah & tasbih, kalender aktivitas, serta analitik mingguan/bulanan.
- **Fase 10 — Quran Experience Pro**: Tafsir Al-Qur'an offline-first, Tajwid berwarna + legenda aturan tajwid, Mode Fokus & Layar Penuh, auto-advance audio, rentang ulang ayat, Mode Hafalan (*Memorization*), dan Rencana Khatam Al-Qur'an (`QuranDatabase` v3).

---

## [1.0.0] — Fase 7 (Finalisasi & Rilis Android, `versionCode = 1`)
### Ditambahkan
- Dokumentasi awal (`README.md`), ikon notifikasi vektor monokrom (`ic_notification_prayer.xml`), cache MP3 audio murottal lokal, aturan ProGuard/R8, dan perlindungan keystore di `.gitignore`.

## [0.6.0] — Fase 6 (Offline-First, Sync, Download Manager & Personalisasi)
- Arsitektur *offline-first* di seluruh modul utama, migrasi Room v1 -> v2, Download Manager, Storage Manager, Sync Coordinator, dan personalisasi DataStore.

## [0.5.0] — Fase 5 (Jadwal Salat & Kompas Kiblat)
- Integrasi AlAdhan API, tanggal Hijriah, metode hisab & mazhab Asar, deteksi lokasi GPS & manual, pengingat `AlarmManager`, dan kompas kiblat berbasis sensor.

## [0.4.0] — Fase 4 (Tasbih Digital, Dzikir & Doa)
- Tasbih Digital, Dzikir Pagi/Petang/Setelah Salat, 17 kategori Doa Harian, dan statistik ibadah 7 hari.

## [0.3.0] — Fase 3 (Modul Hadis)
- Integrasi `fawazahmed0/hadith-api`, Hadis Harian, daftar kitab, navigasi bab, bookmark, dan riwayat.

## [0.2.0] — Fase 2 (Modul Al-Qur'an)
- Daftar 114 surah, pembaca ayat Uthmani & terjemahan Kemenag RI, audio murottal, bookmark catatan, dan pengaturan pembaca.

## [0.1.0] — Fase 1 (Foundation & Liquid Glass UI)
- Fondasi proyek Kotlin + Jetpack Compose Material 3 dengan tema *Liquid Glass* pastel Islami, *adaptive navigation*, dan mode tema Light/Dark/System.
