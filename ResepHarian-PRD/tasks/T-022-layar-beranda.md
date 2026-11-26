# T-022 — Layar Beranda (S05)
- **Fase:** R1b — Resep
- **Bergantung:** T-021
- **Baca dulu:** `00-ATURAN-AGENT.md`, `05-LAYAR-NAVIGASI.md`

## Tujuan
Layar Beranda dengan pencarian, kategori, area, dan resep acak.

## Buat
`feature/home/HomeScreen.kt`, `HomeViewModel.kt`, `HomeUiState.kt`

## Kerjakan
1. Kolom cari (submit membuka S06 dengan kata kunci).
2. Daftar kategori (chip/kartu) dan area; ketuk membuka S06 dengan filter.
3. Tombol "Resep acak" membuka S07.
4. Tiap bagian punya state loading, kosong, dan error (komponen T-020).

## Selesai bila
- [ ] Kategori dan area termuat
- [ ] Resep acak membuka detail
- [ ] Error jaringan menampilkan tombol Coba lagi

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
