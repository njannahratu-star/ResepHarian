# T-045 — Tombol "Tambah ke belanja" di detail dan favorit
- **Fase:** R1d — Favorit dan Belanja
- **Bergantung:** T-041, T-040
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-15)

## Tujuan
Menghubungkan UI ke use case `AddRecipeToShopping`.

## Ubah
`feature/detail/DetailScreen.kt`, `DetailViewModel.kt`, `feature/favorite/FavoriteScreen.kt`, `FavoriteViewModel.kt`

## Kerjakan
1. Tombol di S07 (pengali default 1) → `AddRecipeToShopping` → snackbar "Bahan ditambahkan", atau info "sudah ada di daftar belanja" bila `AlreadyAdded`. Sediakan aksi menuju S10.
2. S09: pilih beberapa favorit lalu tambahkan ke belanja sekaligus; ringkas hasilnya dalam satu snackbar.

## Selesai bila
- [ ] Satu ketukan menambah seluruh bahan resep
- [ ] Resep yang sama dua kali menampilkan info, tanpa duplikat
- [ ] Multi-pilih di Favorit berfungsi

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
