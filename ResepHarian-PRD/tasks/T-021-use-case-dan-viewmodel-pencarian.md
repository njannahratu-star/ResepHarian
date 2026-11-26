# T-021 — Use case dan ViewModel pencarian
- **Fase:** R1b — Resep
- **Bergantung:** T-018, T-020
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-06, BR-07, BR-08)

## Tujuan
Logika pencarian dan filter, dengan titik sambung untuk terjemahan kueri.

## Buat
`domain/usecase/{SearchRecipes,GetCategories,GetAreas,FilterByCategory,FilterByArea,GetRandomRecipe}.kt`, `feature/search/SearchViewModel.kt`, `SearchUiState.kt`, `domain/QueryTranslator.kt` (interface), `IdentityQueryTranslator` (mengembalikan teks apa adanya) + binding Hilt, tes

## Kerjakan
1. Debounce 400 ms, trim, minimal 2 karakter (BR-06).
2. Kata kunci melewati `QueryTranslator` sebelum dikirim ke API. Sementara pakai `IdentityQueryTranslator` (diganti di T-051).
3. State: Idle, Loading, Success(list), Empty, Error.

## Selesai bila
- [ ] Tes Turbine: 1 karakter tidak memanggil API
- [ ] Tes: ketikan cepat hanya memicu 1 panggilan
- [ ] Tes: hasil kosong → state Empty (bukan Error)

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
