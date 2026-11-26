# T-043 — Layar daftar belanja (S10)
- **Fase:** R1d — Favorit dan Belanja
- **Bergantung:** T-042
- **Baca dulu:** `00-ATURAN-AGENT.md`, `05-LAYAR-NAVIGASI.md`

## Tujuan
Layar daftar belanja yang berfungsi penuh offline.

## Buat
`feature/shopping/ShoppingScreen.kt`, `ShoppingViewModel.kt`, `ShoppingUiState.kt`

## Kerjakan
1. Daftar item: nama, takaran gabungan, checkbox; item belum dicentang di atas.
2. Hapus item; dialog tambah item manual dengan validasi.
3. Daftar resep yang masuk daftar, tiap resep punya tombol hapus.
4. State kosong.

## Selesai bila
- [ ] Item bisa dicentang dan dibatalkan
- [ ] Tambah manual valid berhasil; nama kosong ditolak
- [ ] Semua berfungsi dalam mode pesawat

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
