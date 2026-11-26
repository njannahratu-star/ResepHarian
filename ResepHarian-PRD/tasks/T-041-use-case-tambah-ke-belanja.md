# T-041 — Use case tambah resep ke belanja (inti F4)
- **Fase:** R1d — Favorit dan Belanja
- **Bergantung:** T-013, T-014, T-017, T-011
- **Baca dulu:** `00-ATURAN-AGENT.md` (bagian 3 butir 6–8), `04-ATURAN-BISNIS.md` (BR-12 s.d. BR-19), `03-MODEL-DATA.md`

## Tujuan
Algoritma penggabungan bahan ke daftar belanja (opsi A).

## Buat
`data/repository/ShoppingRepositoryImpl.kt`, `domain/usecase/AddRecipeToShopping.kt`, `core/util/ShoppingTextFormatter.kt`, tes

## Kerjakan
Seluruhnya dalam **satu transaksi**:
1. Jika `shopping_recipe` aktif untuk (`uid`, `recipeKey`) sudah ada → kembalikan `AlreadyAdded`, tanpa perubahan.
2. Buat atau hidupkan `shopping_recipe` (`multiplier` default 1.0).
3. Untuk tiap bahan resep: ambil `nameKey` → cari `shopping_item` (`uid`, `nameKey`). Ada (atau tombstone) → hidupkan; tidak ada → buat baru dengan `displayName` = `nameId` bila ada, selain itu `name` asli.
4. Tambah `shopping_item_source` dengan `measureText` = takaran (diskalakan `MeasureParser` bila multiplier ≠ 1).
5. Tandai item induk `updatedAt=now`, `syncState=1`.

Teks takaran gabungan (`ShoppingTextFormatter`): sumber diurutkan `addedAt`, kosong → `secukupnya`, digabung ` + `, **tanpa dijumlahkan**.

## Selesai bila
- [ ] Tes: bawang putih `2 siung` + `1 tsp` → `2 siung + 1 tsp`
- [ ] Tes: takaran kosong → `secukupnya`
- [ ] Tes: resep yang sama dua kali → `AlreadyAdded`, tanpa duplikat
- [ ] Tes: dua bahan bernama sama dalam satu resep → satu item, dua takaran

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
