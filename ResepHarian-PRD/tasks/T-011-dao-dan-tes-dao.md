# T-011 — DAO dan tes DAO
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-010
- **Baca dulu:** `00-ATURAN-AGENT.md` (terutama bagian 3 butir 6–8), `03-MODEL-DATA.md`, `04-ATURAN-BISNIS.md` (BR-10)

## Tujuan
Membuat semua DAO beserta tes integrasinya.

## Buat
`data/local/dao/RecipeDao.kt`, `FavoriteDao.kt`, `ShoppingDao.kt`, `TranslationCacheDao.kt`, tes di `androidTest/`

## Kerjakan
1. `RecipeDao`: upsert resep + ganti bahannya dalam satu `@Transaction`; observe by key (Flow); cari lokal by judul (untuk offline); hapus resep API non-favorit yang `fetchedAt` lebih dari 7 hari (BR-10).
2. `FavoriteDao`, `ShoppingDao` (resep, item, source), `TranslationCacheDao`.
3. **Semua query data pengguna** memfilter `uid` dan `isDeleted=0`.
4. Tambah query ambil baris `syncState=1` dan penghapusan permanen tombstone (dipakai sinkronisasi nanti).

## Selesai bila
- [ ] Tes: UNIQUE `shopping_item(uid, nameKey)` terbukti
- [ ] Tes: CASCADE menghapus bahan saat resep dihapus
- [ ] Tes: query tidak mengembalikan baris `isDeleted=1` dan data `uid` lain

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
