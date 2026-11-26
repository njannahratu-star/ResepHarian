# T-024 — Layar detail resep (S07, versi dasar)
- **Fase:** R1b — Resep
- **Bergantung:** T-018, T-023
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-10, BR-28)

## Tujuan
Detail resep yang bisa dibuka offline.

## Buat
`feature/detail/DetailScreen.kt`, `DetailViewModel.kt`, `DetailUiState.kt`

## Kerjakan
1. Observe resep dari Room; panggil `refreshRecipe` bila belum ada.
2. Tampilkan gambar, judul, bahan beserta takaran, dan langkah bernomor (pisah per `\n`, buang baris kosong).
3. Tautan video hanya muncul bila `youtubeUrl` ada (intent).
4. Resep sumber API menampilkan kredit "Data resep oleh TheMealDB" (BR-28).
5. **Jangan** menambah tombol favorit dan belanja sekarang (dikerjakan di T-040 dan T-045).

## Selesai bila
- [ ] Resep yang pernah dibuka bisa dibuka lagi saat offline
- [ ] Tautan video hanya muncul bila datanya ada
- [ ] Kredit TheMealDB tampil

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
