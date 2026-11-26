# T-052 — Repository dan validasi resep sendiri
- **Fase:** R1e — Bahasa Indonesia dan Resep Sendiri
- **Bergantung:** T-017, T-013, T-011
- **Baca dulu:** `00-ATURAN-AGENT.md` (bagian 3 butir 6–7), `04-ATURAN-BISNIS.md` (BR-22, BR-23, tabel validasi)

## Tujuan
Logika CRUD resep buatan sendiri.

## Buat
`core/util/RecipeValidator.kt`, `data/repository/MyRecipeRepositoryImpl.kt`, `domain/usecase/{SaveMyRecipe,DeleteMyRecipe,ObserveMyRecipes}.kt`, tes

## Kerjakan
1. Validasi BR-23: judul 3–80, bahan 1–40 (nama 1–60), langkah 1–30 (maks 500 karakter).
2. `recipeKey = "user:{uuid}"`, `source=USER`, `ownerUid=uid`, `originalLang="id"`, `titleId=title`.
3. Tiap bahan: `nameKey` = normalisasi nama yang diketik. Langkah digabung dengan `\n`.
4. Ubah dan hapus (soft delete; `syncState=1`).
5. Resep sendiri tetap bisa difavoritkan dan masuk belanja memakai alur yang sama.

## Selesai bila
- [ ] Tes: judul 2 dan 81 karakter ditolak
- [ ] Tes: 0 bahan dan 0 langkah ditolak; 41 bahan ditolak
- [ ] Resep sendiri tidak terbaca oleh `uid` lain

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
