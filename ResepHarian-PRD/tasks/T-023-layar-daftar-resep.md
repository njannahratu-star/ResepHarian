# T-023 — Layar daftar resep (S06)
- **Fase:** R1b — Resep
- **Bergantung:** T-022
- **Baca dulu:** `00-ATURAN-AGENT.md`, `05-LAYAR-NAVIGASI.md`

## Tujuan
Menampilkan hasil pencarian atau filter dalam bentuk daftar kartu.

## Buat
`feature/search/SearchResultScreen.kt`

## Kerjakan
1. Menerima argumen navigasi: kata kunci, atau kategori, atau area.
2. Kartu resep: gambar (Coil + placeholder bila gagal), judul. Ketuk → S07.
3. State loading, kosong ("Resep tidak ditemukan"), dan error.

## Selesai bila
- [ ] Mengetik "ayam" (≥ 2 karakter) menampilkan hasil
- [ ] Kata tanpa hasil menampilkan "Resep tidak ditemukan", bukan error
- [ ] Filter kategori dan area menampilkan resep sesuai pilihan

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
