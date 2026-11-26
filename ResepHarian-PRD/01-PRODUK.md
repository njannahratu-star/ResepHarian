# 01 — Produk

**ResepHarian**: aplikasi Android untuk mencari resep dari berbagai negara (sumber TheMealDB), menyimpannya sebagai **favorit**, lalu **menyusun daftar belanja otomatis** dari bahan resep yang dipilih. Pengguna juga bisa menulis **resep buatan sendiri** (privat). Teks resep tampil Bahasa Indonesia lewat kamus lokal + ML Kit (on-device).

- Deskripsi dari dosen: *"Kumpulan resep favorit yang menyusun daftar belanja otomatis dari bahannya"*
- Peran tunggal: **Pengguna** (wajib login). Pengguna utama: ibu rumah tangga dan siapa pun yang mencari resep.
- Platform: Android (Kotlin), dipublikasikan lewat Google Play Store. UI dan isi resep Bahasa Indonesia.

## Tujuan
| Kode | Tujuan | Ukuran keberhasilan |
|---|---|---|
| G1 | Mempermudah menemukan resep | Pencarian tampil ≤ 3 detik di 4G |
| G2 | Mengurangi repot menyusun belanja | Satu ketukan menambah seluruh bahan resep ke daftar belanja |
| G3 | Berguna tanpa internet | Favorit dan daftar belanja bisa dibuka offline |
| G4 | Siap Play Store | Lolos `06-CHECKLIST-RILIS.md` |

## Fitur dan prioritas
| Kode | Fitur | Prioritas | Rilis |
|---|---|---|---|
| F1 | Cari resep, jelajah kategori/area, resep acak | Must | R1 |
| F2 | Detail resep (gambar, bahan, takaran, langkah, tautan video) | Must | R1 |
| F3 | Favorit (simpan, hapus, lihat daftar) | Must | R1 |
| F4 | Daftar belanja otomatis + penggabungan bahan (opsi A) | Must | R1 |
| F5 | Kelola belanja: centang, hapus, tambah item manual | Must | R1 |
| F6 | Mode offline (favorit, belanja, resep tersimpan) | Must | R1 |
| F7 | Status loading, kosong, error, offline | Must | R1 |
| F8 | Tentang, kebijakan privasi, kredit TheMealDB | Must | R1 |
| F9 | Akun: daftar, login (email + Google), reset password, logout, hapus akun | Must | R1 |
| F10 | Konten Bahasa Indonesia (terjemahan resep + kueri + kamus bahan) | Must | R1 |
| F11 | Resep buatan sendiri (privat) | Must | R1 |
| F12 | Bagikan daftar belanja | Must | R1 |
| F13 | Pengali takaran | Should | R2 |
| F14 | Mode gelap / ikuti sistem | Should | R2 |
| F15 | Mode masak | Should | R2 |
| F16–F21 | Meal planner, pantry, cari dari bahan, timer, notifikasi, foto resep sendiri | Could | **JANGAN DIKERJAKAN** |

## Di luar cakupan v1.0 (dilarang dikerjakan)
- Fitur sosial: komentar, rating, membagikan resep ke pengguna lain, feed.
- Resep publik (resep buatan sendiri bersifat **privat**).
- Informasi gizi/kalori.
- Penjumlahan satuan takaran otomatis (sengaja opsi A: takaran apa adanya).
- iOS, web, tablet khusus, Wear OS.
- Iklan, langganan, pembelian dalam aplikasi, integrasi pesan-antar belanjaan.

## Rilis bertahap
| Tahap | Isi |
|---|---|
| R0 Persiapan | Proyek, Hilt, tema, navigasi, Firebase |
| R1a Fondasi data | Room, Retrofit, mapper, normalizer, kamus |
| R1b Resep | F1, F2, F7 |
| R1c Akun | F9 |
| R1d Favorit + belanja | F3, F4, F5, F12 |
| R1e Bahasa + resep sendiri | F10, F11 |
| R1f Offline + sinkron | F6 |
| R1g Rilis internal | F8, uji, hardening |
| R2 Penyempurnaan | F13, F14, F15 |
| R3 Produksi | Rilis Play Store |
