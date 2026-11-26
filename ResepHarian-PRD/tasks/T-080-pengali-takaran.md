# T-080 — Pengali takaran (F13, Should)
- **Fase:** R2 — Penyempurnaan
- **Bergantung:** T-014, T-045
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-20)

## Tujuan
Mengatur jumlah porsi lewat pengali takaran.

## Ubah
`feature/detail/DetailScreen.kt`, `DetailViewModel.kt`, `AddRecipeToShopping`

## Kerjakan
1. Pilihan pengali 0.5 / 1 / 2 / 3 di S07.
2. Takaran bahan dihitung ulang dengan `MeasureParser.scale`; takaran non-angka tidak berubah.
3. Pengali tersimpan di `shopping_recipe.multiplier` saat tambah ke belanja.

## Selesai bila
- [ ] ×2: "1 cup"→"2 cup", "1/2 tsp"→"1 tsp", "pinch" tetap
- [ ] Pengali tersimpan dan tercermin di daftar belanja

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
