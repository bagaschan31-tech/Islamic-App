# Panduan & Konten Listing Google Play Store — Islamic App

## 1. Informasi Identitas Aplikasi
- **Nama Aplikasi (App Title, max 30 karakter):** `Islamic App`
- **Package Name (`applicationId`):** `com.aistudio.islamicapp.qalbun`
- **Versi:** `1.2.0` (`versionCode = 3`)
- **Kategori:** Gaya Hidup (*Lifestyle*) / Buku & Referensi (*Books & Reference*)
- **Iklan:** Tidak mengandung iklan (*No ads*)
- **Pembelian Dalam Aplikasi:** Tidak ada (*Free without IAP*)

---

## 2. Deskripsi Singkat (Short Description — maks. 80 karakter)
**Indonesia:**
> Al-Qur'an, Hadis, Jadwal Salat, Kiblat, Kalender Islam & Pelacak Ibadah Offline.

**English:**
> Offline-first Quran, Hadith, Prayer Times, Qibla, Hijri Calendar & Worship Tracker.

---

## 3. Deskripsi Lengkap (Full Description — Indonesia)
**Islamic App — Your Daily Companion in Faith**

Hadirkan ketenangan dalam rutinitas ibadah harian Anda dengan **Islamic App**, aplikasi gaya hidup Islami modern dengan antarmuka **Liquid Glass** yang bersih, lembut di mata, dan dirancang berjalan **offline-first** langsung dari perangkat Anda.

### Fitur Utama:
1. **Al-Qur'an Experience Pro**
   - 114 Surah lengkap dengan teks Uthmani, terjemahan Bahasa Indonesia (Kemenag RI), dan transliterasi.
   - **Tafsir & Tajwid Berwarna** dari sumber terverifikasi lengkap dengan legenda aturan tajwid.
   - Pemutar **Audio Murottal** per ayat (5 pilihan qari, pengatur kecepatan, mode ulang rentang ayat) dengan cache MP3 lokal untuk diputar ulang offline.
   - **Mode Hafalan** & **Rencana Khatam Al-Qur'an** dengan pelacak halaman harian.
   - Bookmark berkoleksi dengan catatan pribadi, pencarian ayat, Mode Fokus, dan Layar Penuh.

2. **Perpustakaan Hadis Tepercaya**
   - Koleksi kitab utama (*Sahih Bukhari, Muslim, Abu Dawud, Tirmidzi, Nasa'i, Ibnu Majah*, dan lainnya).
   - Navigasi per bab, lompat nomor hadis, Hadis Pilihan Harian, pencarian cache lokal, dan bookmark.

3. **Jadwal Salat, Kalender Islam & Kompas Kiblat**
   - Jadwal **Imsak, Terbit, Subuh, Zuhur, Asar, Magrib, Isya** lengkap dengan hitung mundur langsung dan **Mode Ramadan**.
   - **Kalender Hijriah–Masehi**, daftar **Hari Penting Islam**, dan **Kalender Puasa Sunah** (*Senin–Kamis, Ayyamul Bidh, Tasu'a, Asyura, Arafah, Syawal*).
   - **Pengingat Adzan/Imsak** via `AlarmManager` dengan pemulihan otomatis saat perangkat restart, plus **Widget Layar Beranda**.
   - **Kompas Kiblat** berbasis sensor perangkat dengan indikator akurasi dan panduan kalibrasi.

4. **Daily Worship Tracker, Tasbih, Dzikir & Doa**
   - Checklist ibadah wajib & sunah harian yang terhubung otomatis dengan Jadwal Salat, Kalender Puasa, dan Tilawah Qur'an.
   - **Target Ibadah Pribadi**, kalender aktivitas, dan grafik analitik mingguan/bulanan.
   - **Tasbih Digital**, **Dzikir Pagi, Petang, dan Setelah Salat**, serta **17 Kategori Doa Harian**.

5. **Offline-First, Theme Studio & Backup JSON Lokal**
   - **Theme Studio**: 8 preset tema Liquid Glass, pemilih warna HEX kustom, Mode Terang/Gelap/Sistem, dan *Reduce Motion*.
   - **Download Manager Offline** untuk mengunduh 114 surah dan kitab hadis pilihan.
   - **Ekspor & Impor Backup JSON** terverifikasi checksum **SHA-256** (mode *Gabungkan* atau *Timpa*).

---

## 4. Deklarasi Keamanan Data (Play Console Data Safety)
- **Pengumpulan Data oleh Pengembang:** **Tidak Ada** (aplikasi tidak mengoperasikan server pengguna atau SDK analitik/iklan).
- **Akses Lokasi (Opsional):** Digunakan semata untuk menghitung arah Kiblat secara lokal serta mengambil jadwal salat dari `api.aladhan.com` saat pengguna mengizinkan lokasi atau memilih kota secara manual.
- **Penyimpanan File Backup:** Menggunakan Android *Storage Access Framework* (`CreateDocument` / `OpenDocument`) atas inisiatif pengguna; tidak mengakses galeri atau penyimpanan eksternal secara luas.

---

## 5. Daftar Aset Visual & Checklist Pra-Unggah
- [x] Ikon Aplikasi PNG 512×512: `brand/app_icon_512.png`
- [x] Adaptive Icon Lengkap: `app/src/main/res/mipmap-anydpi-v26/ic_launcher*.xml`
- [x] Kebijakan Privasi: `PRIVACY_POLICY.md`
- [x] Aturan ProGuard & Auto-Backup (`backup_rules.xml`, `data_extraction_rules.xml`)
- [ ] Upload Keystore (`my-upload-key.jks`) & Build Release AAB tertandatangani
- [ ] Feature Graphic 1024×500 & 4–8 tangkapan layar dari perangkat fisik/emulator
- [ ] Pengujian menyeluruh di perangkat fisik (GPS, kompas sensor, alarm doze mode, widget launcher, dark mode)
