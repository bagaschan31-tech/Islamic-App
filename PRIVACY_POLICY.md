# Kebijakan Privasi — Islamic App

**Tanggal Berlaku:** Desember 2026  
**Pengembang:** Islamic App Project  
**Package ID Android:** `com.aistudio.islamicapp.qalbun`

Islamic App dirancang dengan prinsip **Local-First & Privacy-First**. Kami menghormati privasi ibadah dan data pribadi Anda tanpa mengumpulkan informasi identitas pribadi ke server eksternal.

---

## 1. Data yang Disimpan di Perangkat Anda
Seluruh catatan ibadah dan preferensi pengguna disimpan **secara lokal di perangkat Anda** menggunakan database Room dan Jetpack DataStore:
- Nama sapaan profil (opsional) dan preferensi bahasa/tema (*Theme Studio*).
- Bookmark Al-Qur'an, catatan ayat, progres hafalan, rencana khatam, bookmark hadis, bookmark doa, serta riwayat bacaan.
- Catatan Tasbih Digital, progres Dzikir Pagi/Petang/Ba'da Salat, checklist *Daily Worship Tracker*, dan target ibadah pribadi.
- Lokasi tersimpan (kota atau koordinat) dan pengaturan jadwal salat/notifikasi.
- Cache konten unduhan offline (teks Al-Qur'an, tafsir, tajwid, hadis, audio MP3 murottal, jadwal salat, dan kalender Hijriah).

Anda dapat menghapus cache konten, mereset pengaturan, atau menghapus bookmark kapan saja melalui **Profil -> Penyimpanan & Manajemen Data**.

---

## 2. Izin Perangkat yang Digunakan
1. **Lokasi (`ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`) — Opsional**
   - Digunakan hanya ketika Anda menekan tombol **"Gunakan Lokasi Saat Ini"** untuk menghitung jadwal salat, waktu Imsak, dan arah Kompas Kiblat sesuai posisi Anda.
   - Jika izin lokasi tidak diberikan, aplikasi tidak akan pernah mengirim atau memalsukan lokasi Anda; Anda tetap dapat memilih kota secara manual.
   - Koordinat lokasi hanya dikirim secara langsung melalui koneksi terenkripsi (HTTPS) ke API **AlAdhan** (`api.aladhan.com`) saat mengambil jadwal salat atau kalender Hijriah.
2. **Notifikasi & Boot Completed (`POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`) — Opsional**
   - Digunakan hanya jika Anda mengaktifkan pengingat waktu salat / Imsak agar alarm tetap terjadwal setelah perangkat dinyalakan ulang.
3. **Internet & Status Jaringan (`INTERNET`, `ACCESS_NETWORK_STATE`)**
   - Digunakan untuk mengunduh teks Al-Qur'an, terjemahan, tafsir, tajwid, hadis, audio murottal, jadwal salat, dan kalender Islam dari API publik tepercaya (`api.quran.com`, `api.alquran.cloud`, `cdn.jsdelivr.net`, `raw.githubusercontent.com`, `api.aladhan.com`).
4. **Getaran (`VIBRATE`)**
   - Digunakan untuk umpan balik haptik opsional pada penghitung Tasbih Digital.

Islamic App **tidak** meminta izin akses penyimpanan foto/video/file luas (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_*`). Fitur **Ekspor & Impor Backup JSON Lokal** menggunakan pemilih berkas bawaan sistem Android (*Storage Access Framework*).

---

## 3. Tidak Ada Akun, Iklan, atau Pelacakan Pihak Ketiga
- Islamic App **tidak** menampilkan iklan.
- Islamic App **tidak** menggunakan SDK analitik pelacakan perilaku atau broker data pihak ketiga.
- Islamic App **tidak** mengunggah catatan ibadah, bookmark, atau cadangan JSON Anda ke server cloud kami.

---

## 4. Cadangan & Pemulihan Data (JSON Lokal)
Saat Anda menggunakan fitur **Ekspor JSON** di menu *Penyimpanan & Sinkronisasi*, aplikasi membuat berkas JSON berisi data ibadah dan preferensi Anda beserta *checksum* SHA-256 ke lokasi folder yang Anda pilih sendiri. Keamanan salinan berkas cadangan tersebut berada di bawah kendali penuh Anda.

---

## 5. Perubahan Kebijakan Privasi
Apabila di masa mendatang terdapat fitur sinkronisasi akun cloud opsional atau perubahan layanan eksternal, kebijakan ini akan diperbarui dan dijelaskan secara transparan di dalam aplikasi maupun repositori rilis.
