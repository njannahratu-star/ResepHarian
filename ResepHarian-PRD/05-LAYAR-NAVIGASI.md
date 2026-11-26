# 05 — Layar dan Navigasi

| ID | Layar | Isi |
|---|---|---|
| S01 | Splash | Cek sesi → Login atau Beranda |
| S02 | Login | Email+password, Google, link Daftar, link Lupa password |
| S03 | Daftar | Nama, email, password |
| S04 | Lupa password | Input email |
| S05 | Beranda | Kolom cari, kategori, area, resep acak |
| S06 | Daftar resep | Hasil cari atau filter kategori/area |
| S07 | Detail resep | Gambar, bahan, langkah, favorit, tambah ke belanja, ganti bahasa |
| S08 | Mode masak | Langkah satu per satu (R2) |
| S09 | Favorit | Daftar + pilih beberapa untuk belanja |
| S10 | Daftar belanja | Item, centang, hapus, tambah manual, bagikan |
| S11 | Resep Saya | Daftar resep sendiri |
| S12 | Form resep | Tambah/ubah |
| S13 | Profil & Pengaturan | Tema, Tentang, Privasi, Logout, Hapus akun |
| S14 | Tentang | Versi, kredit TheMealDB, tautan kebijakan privasi |

**Bottom navigation (setelah login):** Beranda · Favorit · Belanja · Resep Saya · Profil.

## Aturan navigasi
- Tombol kembali dari tab mana pun kembali ke Beranda; dari Beranda keluar aplikasi.
- Login tidak boleh bisa dicapai lewat tombol kembali setelah masuk (`popUpTo` dengan `inclusive`).
- Detail resep bisa dibuka dari Beranda, hasil cari, Favorit, dan Resep Saya.
- Logout dan hapus akun → Login dengan back stack dibersihkan.
- Splash: belum login → Login; sudah login → Beranda.
- Alur: Beranda → Daftar resep → Detail → (Mode masak / Tambah ke belanja → Daftar belanja); Resep Saya → Form resep; Profil → Tentang.
