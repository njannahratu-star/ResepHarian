# T-015 — MealMapper
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-010, T-012, T-013
- **Baca dulu:** `00-ATURAN-AGENT.md`, `03-MODEL-DATA.md`, `04-ATURAN-BISNIS.md` (BR-09, BR-11)

## Tujuan
Memetakan DTO TheMealDB ke entity Room.

## Buat
`data/remote/mealdb/MealMapper.kt`, `MealMapperTest.kt`

## Kerjakan
1. `MealDto` → `RecipeEntity` + daftar `RecipeIngredientEntity` sesuai pemetaan di `03-MODEL-DATA.md`.
2. `recipeKey = "api:{idMeal}"`, `source = API`, `originalLang = "en"`, `fetchedAt = now`.
3. Bahan: pasangan nama kosong dibuang (BR-11); nama di-trim; `nameKey` dari `NameNormalizer`; takaran null atau hanya spasi → `''`.
4. Mapper hasil `filter.php` → `RecipeSummary` (domain, dibuat di T-017; jika belum ada, buat data class sementara di `data/remote/mealdb/dto` dan sebutkan di laporan).

## Selesai bila
- [ ] Tes: bahan kosong dibuang
- [ ] Tes: takaran null → `''`
- [ ] Tes: 20 bahan terisi terbaca semua
- [ ] Tes: `recipeKey` berformat `api:{idMeal}`

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
