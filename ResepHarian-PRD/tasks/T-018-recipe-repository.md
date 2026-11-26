# T-018 — RecipeRepositoryImpl
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-011, T-015, T-017
- **Baca dulu:** `00-ATURAN-AGENT.md` (bagian 3 butir 4), `04-ATURAN-BISNIS.md` (BR-08, BR-10)

## Tujuan
Implementasi repository resep (jaringan mengisi Room, UI membaca Room).

## Buat
`data/repository/RecipeRepositoryImpl.kt`, `core/di/RepositoryModule.kt`, tes

## Kerjakan
1. `search(query)`: panggil `search.php` → upsert ke Room → kembalikan daftar. Gagal/offline → `searchLocal` dari Room + info error.
2. `observeRecipe(key): Flow<Recipe?>` dari Room. `refreshRecipe(key)` memanggil `lookup.php` bila belum ada atau kedaluwarsa.
3. `random()`, `getCategories()`, `getAreas()`, `filterByCategory(c)`, `filterByArea(a)`: ringkasan, **tidak disimpan di Room**.
4. Bersihkan cache kedaluwarsa (BR-10) saat app mulai. Resep favorit tidak pernah dibersihkan.
5. Daftarkan binding Hilt.

## Selesai bila
- [ ] Tes: `meals: null` → daftar kosong **sukses** (bukan error)
- [ ] Tes: gagal jaringan → `AppResult.Error` + hasil lokal bila ada
- [ ] Tes: resep favorit tidak ikut dibersihkan

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
