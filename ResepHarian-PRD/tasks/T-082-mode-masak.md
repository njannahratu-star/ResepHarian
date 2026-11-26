# T-082 — Mode masak (F15, Should)
- **Fase:** R2 — Penyempurnaan
- **Bergantung:** T-024
- **Baca dulu:** `00-ATURAN-AGENT.md`, `05-LAYAR-NAVIGASI.md`

## Tujuan
Layar langkah satu per satu dengan layar tetap menyala.

## Buat / ubah
`feature/detail/CookModeScreen.kt` (S08), ubah `DetailScreen` (tombol masuk)

## Kerjakan
1. Tampilkan satu langkah per layar dengan tombol Sebelumnya/Berikutnya dan indikator "Langkah 2 dari 8".
2. Layar tetap menyala selama mode aktif (`keepScreenOn`) dan flag dilepas saat keluar.

## Selesai bila
- [ ] Layar tidak mati selama mode masak
- [ ] Flag dilepas saat keluar
- [ ] Langkah bisa maju dan mundur

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
