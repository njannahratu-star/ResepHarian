# T-010 — Entity Room dan database
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-003
- **Baca dulu:** `00-ATURAN-AGENT.md`, `03-MODEL-DATA.md`

## Tujuan
Membuat 7 entity Room dan `AppDatabase`.

## Buat
`data/local/entity/*.kt` (7 entity), `data/local/AppDatabase.kt`, `core/di/DatabaseModule.kt`

## Kerjakan
1. Entity persis seperti tabel di `03-MODEL-DATA.md`: kolom, tipe, FK, INDEX, UNIQUE, default, dan kolom sinkron.
2. `AppDatabase` versi 1, `exportSchema = true` (folder `schemas/`).
3. Modul Hilt untuk database.

## Selesai bila
- [ ] Build sukses
- [ ] File schema JSON terbentuk
- [ ] Tidak ada kolom di luar `03-MODEL-DATA.md`

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
