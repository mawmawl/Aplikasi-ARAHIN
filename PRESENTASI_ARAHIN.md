# Bekal Presentasi ARAHIN

> Aplikasi Android smart mobility untuk Purwokerto & Banyumas. Semua angka di bawah berasal dari pengukuran sendiri (OpenStreetMap via Overpass, November–Desember 2026) atau sumber resmi yang dicatat. Bagian 8 memuat hal yang **jangan** diklaim.

---

## 1. Kalimat pembuka (30 detik)

> "ARAHIN adalah aplikasi Android untuk merencanakan dan menjalani perjalanan di Purwokerto dan sekitarnya. Masalah yang kami selesaikan ada dua: informasi perjalanan terpecah di beberapa aplikasi, dan pengguna tidak punya gambaran biaya serta risiko kehabisan bahan bakar. ARAHIN menggabungkan perencana perjalanan multi-titik, navigasi rute, peta offline, POI terkurasi, dan estimasi biaya BBM dalam satu aplikasi. Kategorinya **smart mobility (smart transportation)** — dalam kerangka ITS, layanan kami masuk **ATIS**: informasi sebelum perjalanan, perencanaan rute, dan panduan menuju tujuan."

Cara menutup kategori (kalau ditanya pariwisata):
> "Wisata di ARAHIN hanya **kategori POI**, sama seperti café dan SPBU. Produknya soal perpindahan antar lokasi, bukan katalog destinasi."

---

## 2. Angka yang harus hafal

| Angka | Arti |
|---|---|
| **9.402** | ruas jalan OSM di kotak kota Purwokerto |
| **1.079 (11,5%)** | di antaranya bertanda satu arah |
| **17** | relasi larangan belok — sangat sedikit, sumber rute salah |
| **72** | POI kuliner di OSM vs **504** di daftar lapangan (≈**14,3%**) |
| **5** | toko roti terdata (Roti'O, Roti Go, Nani, Purimas 3, Intisari) |
| **3 entri** | "Rita Supermall / SuperMall / Supermarket" — contoh duplikat |
| **34,6%** | jalan tanpa nama pada zoom 16 (71 dari 205) |
| **1.902** | poligon bangunan dalam satu layar zoom 16 |
| **61.238 / 128.274** | simpul / sisi graf kota |
| **174.891 / 361.819** | simpul / sisi graf Purwokerto–Baturraden |
| **4,5 MB · 12 MB · 41 MB** | paket peta offline: kota z0–15 · Banyumas z0–14 · Banyumas z0–15 |
| **1,79 km / 3,1 min** | Stasiun Purwokerto → Rita Supermall |
| **13,57 km / 22,7 min** | Stasiun Purwokerto → Lokawisata Baturraden |
| **28,67 km · 48 min** | rencana Stasiun → Rita → Baturraden → Stasiun |
| **0,64 L ≈ Rp6.371** | bahan bakar trip itu untuk motor (45 km/L, Pertalite) |
| **2,39 L ≈ Rp23.892** | untuk mobil (12 km/L) |
| **180 km** | jangkauan tangki motor 4 L → trip itu memakai 15,9% tangki |
| **Rp10.000 / Rp15.950** | Pertalite / Pertamax per liter (Jawa Tengah, 23 Nov 2026) |
| **Roti'O 2,39 km / 4,9 min** | studi kasus "ke Rita tapi mampir toko roti", detour **+1,8 min** dari 1,79 km |
| **235,26 juta (81,72%)** | pengguna internet Indonesia, APJII 2026 |
| **1.161.217** | kunjungan 13 objek wisata Pemkab Banyumas 2025 (Baturraden 274.578) |

Studi kasus andalan (bisa dipamerkan sebagai alur berpikir, bukan fitur yang sudah jadi):
> "Saya ingin ke Rita Supermall, tetapi ingin ke toko roti, carikan rute ter efisien."
> → tiga keputusan: kunci tujuan yang benar (Rita punya 3 entri) → pilih kandidat roti → tentukan urutan yang paling hemat waktu. Dari 5 kandidat, Roti'O paling efisien: 2,39 km / 4,9 menit, hanya **+1,8 menit** dari rute langsung.

---

## 3. Teknologi (kalau ditanya "dibuat pakai apa?")

| Bagian | Isi |
|---|---|
| Bahasa & UI | **Kotlin + Jetpack Compose** (tanpa XML layout) |
| Navigasi | **Navigation Compose (NavHost)**, 23 layar; Intent hanya untuk izin lokasi & buka peta eksternal |
| Basis data | **SQLite** lewat `SQLiteOpenHelper` versi 3 — 6 tabel: `users`, `saved_places`, `search_history`, `trips`, `app_state`, `fuel_logs` |
| Keamanan | kata sandi **PBKDF2-HMAC-SHA256, 120.000 iterasi** + salt per pengguna |
| Lokasi | `LocationManager` (tanpa Play Services): fix segar + akurasi, izin diminta di akar aplikasi, diperbarui setiap `ON_RESUME` |
| Peta | kanvas Compose + tile **OpenStreetMap** lewat Coil (daring) |
| Rute | **OSRM** (daring) + fallback perkiraan garis lurus ×1,25 |
| BBM | model sendiri: kapasitas tangki, indikator bar, km/L hasil catatan pengisian, jangkauan |
| State | satu `ArahinState` (~480 baris) dipersistensi ke SharedPreferences lewat `snapshotFlow` |
| Aset | font **Plus Jakarta Sans** (5 bobot) + logo ARAHIN, semuanya lokal |
| Pengujian | 23 layar diuji dari emulator: `tools/shots.py`, `verify_chrome.py`, `nav_test.py`, `fuel_test.py`, `geo_test.py`, `db_test.py` |

Keputusan yang bisa dipertahankan:
- **Kotlin, bukan Flutter** — fitur inti (graf rute, GPS, SQLite, suara) jalur native; target hanya Android, jadi keunggulan lintas platform tidak terpakai.
- **SQLite polos, bukan Room** — Room butuh KSP yang belum mendukung toolchain Kotlin versi ini; skema ditulis sebagai SQL biasa.
- **Tanpa API berbayar** — tile OpenStreetMap dan OSRM gratis dan tanpa kunci.

---

## 4. UI/UX

**Nama tema: "Daylight Frosted Glass"** (tema gelap "Warm Forest Smoked Glass" sudah digarap tapi diparkir).

**Palet** (dari `design/Tokens.kt`):

| Warna | Kode | Peran |
|---|---|---|
| Warm Forest Green | `#3F6B4F` | aksi utama, rute, tab aktif |
| Deep Forest | `#294936` | kartu tegas, header |
| Warm White | `#FAFAF7` | latar utama |
| Soft Cream | `#F5F4EE` | permukaan kedua |
| Sage | `#E5EBDD` | aksen lembut, chip |
| Earth Beige | `#D8CBB5` | garis, border |
| Terracotta | `#B86F52` | aksen hangat |
| Golden Sand | `#C69A55` | peringatan/keadaan khusus |
| Teks utama / kedua | `#202420` / `#737A73` | hierarki teks |

**Tipografi — Plus Jakarta Sans:**

| Peran | Ukuran / tinggi baris | Bobot |
|---|---|---|
| Display | 34 / 38,8 | Bold, letterSpacing −0,03em |
| Judul besar | 28 / 33 | Bold, −0,03em |
| Judul bagian | 20 / 25,6 | SemiBold, −0,02em |
| Isi | 15 / 22,5 | Regular |
| Sekunder | 13 / 18,9 | Regular, angka tabular |
| Keterangan | 11 / 14,9 | Medium, tabular |
| Tombol | 15 / 18 | SemiBold, −0,01em |
| Label kecil | 12 / 16 | SemiBold, +0,04em (huruf kapital) |

Angka memakai fitur `tnum` (tabular) supaya tidak goyang saat berubah — penting di layar BBM dan navigasi.

**Susunan layar — 23 layar:**

`01` splash · `02A–02C` onboarding · `03` masuk/daftar · `04` beranda · `05` jelajah · `06` pencarian · `07` detail POI · `08` rute · `09` navigasi · `10` rencana (form) · `11` rencana perjalanan · `12` peta · `13` peta offline · `14` favorit · `15` profil · `16` riwayat · `17` pengaturan · `18A` keadaan offline · `18B` favorit kosong · `18C` rencana kosong · `19` prediksi BBM.

**Navigasi bawah 5 tab:** Beranda · Jelajah · Rencana · Peta · Profil — sama di semua layar utama.

**Aturan desain yang kami pegang:**
1. Tanpa status bar buatan dan tanpa garis home-indicator palsu — chrome harus asli dari sistem.
2. Permukaan kaca (glass) hanya untuk kolom pencarian, panel mengapung, kontrol peta, dan elemen AI; kartu isi tetap solid agar tidak berkilau berlebihan.
3. Baris menu harus benar-benar bisa ditekan (target sentuh nyata), bukan hanya teks dengan tanda panah.
4. Satu sistem ikon, 20–24 px, garis tipis, ujung membulat.
5. Setiap keadaan kosong punya penjelasan + ajakan tindakan.
6. Bahasa Indonesia di seluruh teks.
7. Angka yang tampil harus berasal dari sumber nyata atau diberi label perkiraan.

**Pembagian kerja UI/UX vs front-end** (kalau ditanya):
- **UI/UX** = token warna, tipografi, jarak, radius, aturan kaca, alur 23 layar, keadaan kosong/offline, konsistensi tab.
- **Front-end** = implementasi Compose: NavHost, satu state terpusat, persistensi, kanvas peta, kartu daftar, pemformatan angka tabular, integrasi Coil/SQLite/OSRM.

---

## 5. Yang paling kuat untuk dipamerkan

1. **Peta offline nyata ada wujudnya**: tiga paket `.pmtiles` (4,5 MB kota · 12 MB · 41 MB) + render terbukti jalan, bangunan, sungai, rel, label, ikon POI tanpa internet.
2. **Alur lengkap 23 layar** dengan tema tunggal yang konsisten, sudah ditangkap sebagai 23 tangkapan layar.
3. **Studi kasus rute + BBM** dengan angka terukur (detour 1,8 menit; 0,64 L vs 2,39 L).
4. **Diagram pendukung**: flowchart alur aplikasi (PNG/SVG), ERD 11 tabel dasbor + 11 tabel perangkat, dokumen analisis kebutuhan (LKPD MK1), laporan PSAS (40 gambar).
5. **Data lapangan yang jujur**: 72 POI OSM vs 504 di lapangan → alasan kenapa kurasi manual wajib.

---

## 6. Alur demo (urutan yang aman)

1. Buka aplikasi → splash → onboarding (ceritakan tiga janji: rencanakan, temukan, diantar).
2. Masuk → beranda "Mau ke mana?" (sebutkan: sapaan, pencarian, kartu rute, kartu BBM, status GPS, status peta offline).
3. Tab **Jelajah** → cari "baturraden" → buka detail (jarak dihitung dari posisi pengguna).
4. Tab **Rencana** → isi waktu + jumlah titik → tunjukkan layar rencana perjalanan.
5. Tab **Peta** → tekan navigasi → tunjukkan instruksi belokan (sebut jujur: ini dari layanan OSRM, butuh internet).
6. Layar **13 Peta offline** → jelaskan paket peta & ukurannya.
7. Layar **19 Prediksi BBM** → catat pengisian → tunjukkan km/L dan jangkauan.
8. Tutup dengan flowchart: sebutkan mana yang sudah solid dan mana yang tahap berikutnya.

---

## 7. Pertanyaan yang mungkin ditanya (dan jawaban jujurnya)

| Pertanyaan | Jawaban |
|---|---|
| "Ini sudah offline?" | Belum sepenuhnya. Yang offline: akun, favorit, riwayat, BBM, dan **antarmuka** paket peta. Peta dan rute masih daring (tile OpenStreetMap + OSRM). Paket `.pmtiles` sudah disiapkan (4,5–41 MB) dan render offline-nya sudah diuji, tinggal dipasang di aplikasi memakai MapLibre. |
| "Kenapa tidak pakai Google Maps API?" | Ketentuan layanan Google melarang menyimpan/cache tile untuk dipakai ulang, dan Directions API hanya daring; ada biaya serta kunci API. MapLibre + PMTiles gratis, tanpa kunci, dan datanya bisa dibawa di perangkat. |
| "Ini smart tourism atau smart transportation?" | Smart transportation/smart mobility. Perencanaan perjalanan dan panduan rute termasuk layanan ATIS dalam kerangka ITS (ISO 14813-1:2024). Wisata hanya salah satu kategori POI. |
| "Data tempatnya dari mana?" | OpenStreetMap via Overpass, lalu dikurasi. Terbukti perlu kurasi: 72 vs 504, ada 3 entri duplikat untuk satu kompleks. |
| "AI-nya di mana?" | AI Mobility Planner saat ini berupa antarmuka + data contoh. Rencananya: model hanya menerjemahkan kalimat menjadi parameter, sedangkan angka jarak/waktu/biaya dihitung mesin rute lokal supaya tidak berhalusinasi. |
| "Kalau kehabisan bensin?" | Ada fitur BBM: catat liter dan kilometer → konsumsi nyata (km/L) → jangkauan sisa bahan bakar, ditambah SPBU sebagai kategori POI. |
| "Kalau rutenya salah?" | Semua angka diberi label perkiraan, POI duplikat dicek pada radius 75–100 m, ada laporan rute di dasbor dan mekanisme override jalur. |
| "Kenapa 13 tempat saja?" | Itu data contoh yang tertanam di kode, supaya alur bisa diuji. Basis data POI yang sebenarnya diisi lewat dasbor admin (rancangan ada di dokumen ERD dan CRUD). |
| "Dasbor adminnya mana?" | Belum dibuat. Rancangannya selesai: 11 tabel, CRUD POI/kategori/foto, rilis data bernomor versi, rollback, moderasi usulan, laporan rute, audit log. |

---

## 8. Jangan diklaim (biar tidak ketangkap saat demo)

1. Jangan bilang **peta sudah offline** — yang ada baru antarmuka paket + berkas `.pmtiles` yang siap dipakai.
2. Jangan bilang **navigasi live/bersuara** — posisi pengguna tidak diperbarui otomatis selama navigasi, belum ada suara, dan rute berasal dari server.
3. Jangan bilang **AI sudah jadi** — baru antarmuka + rencana contoh.
4. Jangan bilang **13 POI berasal dari basis data** — masih data contoh di dalam kode.
5. Jangan bilang **dasbor admin sudah ada** — baru rancangan.
6. Jangan menjanjikan **waktu tempuh real-time** — tanpa data lalu lintas, angkanya estimasi.

Kalau ada pertanyaan di luar itu, jawab: *"itu masuk tahap berikutnya, dan rancangannya sudah ada di dokumen"* — lalu tunjukkan dokumennya.

---

## 9. Berkas yang bisa ditunjukkan saat presentasi

| Berkas | Isi |
|---|---|
| `alur-aplikasi-arahin.png` / `.svg` | flowchart alur 23 layar (yang solid vs yang perlu internet) |
| `ERD.md` | 11 tabel dasbor + 11 tabel perangkat, semua relasi 1:N atau logis |
| `CRUD ARAHIN.md` | 15 tabel, hak akses per peran, alur terbit rilis & rollback |
| `LATAR_BELAKANG.md` | latar belakang lengkap dengan 21 rujukan + data primer |
| `ARAHIN_LKPD_MK1_...Revisi.docx` | dokumen analisis kebutuhan sistem |
| `Laporan_PSAS_XI_MK4_ARAHIN.docx` | laporan PSAS + 40 tangkapan layar |
| `Laporan_PSAS_XI_MK4_ARAHIN_apa-adanya.docx` | versi jujur, ada tabel status implementasi |
| `map/*.pmtiles` | paket peta offline 4,5 MB kota & 41 MB Banyumas |
| `build/shots/daylight/*.png` | 23 tangkapan layar aplikasi |
