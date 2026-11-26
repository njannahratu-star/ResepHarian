# T-012 — Retrofit TheMealDB
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-003
- **Baca dulu:** `00-ATURAN-AGENT.md`, `03-MODEL-DATA.md` (bagian TheMealDB), `04-ATURAN-BISNIS.md` (BR-08, BR-29)

## Tujuan
Membuat klien HTTP dan DTO untuk TheMealDB.

## Buat
`data/remote/mealdb/MealDbApi.kt`, `data/remote/mealdb/dto/*.kt`, `core/di/NetworkModule.kt`, tes MockWebServer

## Kerjakan
1. Endpoint sesuai `03-MODEL-DATA.md`. Base URL memakai `BuildConfig.MEALDB_API_KEY`.
2. `MealDto` memuat `strIngredient1..20` dan `strMeasure1..20` sebagai `String?` eksplisit. `MealsResponse(meals: List<MealDto>?)`. DTO untuk kategori, area, dan hasil filter.
3. Timeout 15 detik, logging hanya di debug, HTTPS saja, Moshi mengabaikan field tak dikenal.
4. Ekstensi pemetaan exception → `AppError` (timeout → `Timeout`, IO → `Network`, 5xx → `Server`).

## Selesai bila
- [ ] Tes MockWebServer: respons normal, `meals: null`, dan field tak dikenal diabaikan
- [ ] Tes: timeout menghasilkan `AppError.Timeout`

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
