# T-040 — Favorit (F3)
- **Fase:** R1d — Favorit dan Belanja
- **Bergantung:** T-024, T-033
- **Baca dulu:** `00-ATURAN-AGENT.md` (bagian 3 butir 6–7), `04-ATURAN-BISNIS.md` (BR-02, BR-10)

## Tujuan
Menyimpan dan melihat resep favorit.

## Buat / ubah
`data/repository/FavoriteRepositoryImpl.kt`, `domain/usecase/ToggleFavorite.kt`, `feature/favorite/*` (S09), ubah `DetailScreen/ViewModel`

## Kerjakan
1. Ikon favorit di S07 (toggle). Toggle = insert atau hidupkan kembali, atau soft delete; `syncState=1`, `updatedAt=now`.
2. Resep API yang difavoritkan dipastikan tersimpan di Room dan tidak dibersihkan (BR-10).
3. S09 menampilkan daftar favorit (bisa dibuka offline) dengan state kosong.

## Selesai bila
- [ ] Ketuk sekali menyimpan, ketuk lagi menghapus
- [ ] Daftar favorit tampil dalam mode pesawat
- [ ] Favorit akun A tidak terlihat oleh akun B

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
