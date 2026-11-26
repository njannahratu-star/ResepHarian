# T-017 — Model domain dan interface repository
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-010
- **Baca dulu:** `00-ATURAN-AGENT.md` (bagian 3), `03-MODEL-DATA.md`

## Tujuan
Membuat lapisan domain murni dan mapper entity ↔ domain.

## Buat
`domain/model/*.kt` (`Recipe`, `Ingredient`, `RecipeSummary`, `ShoppingItem` dengan daftar sumber, `ShoppingRecipe`, `UserProfile`), `domain/repository/*.kt` (`RecipeRepository`, `FavoriteRepository`, `ShoppingRepository`, `MyRecipeRepository`, `AuthRepository`), `data/local/mapper/*.kt`

## Kerjakan
1. Model murni Kotlin (tanpa import Android/Room/Firebase).
2. Interface repository hanya berisi fungsi yang akan dipakai task berikutnya; kembalikan `AppResult` untuk operasi yang bisa gagal dan `Flow` untuk data yang diamati. `AuthRepository` memuat `currentUid: Flow<String?>`.
3. Mapper entity ↔ domain di `data/local/mapper`.

## Selesai bila
- [ ] Paket `domain` tidak mengimpor `android.*`, `room`, `retrofit`, `firebase`
- [ ] Build sukses

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
