# T-081 — Mode gelap (F14, Should)
- **Fase:** R2 — Penyempurnaan
- **Bergantung:** T-070
- **Baca dulu:** `00-ATURAN-AGENT.md`

## Tujuan
Pilihan tema Terang / Gelap / Ikuti sistem.

## Ubah
`ui/theme/Theme.kt`, `feature/settings/ProfileScreen.kt`, DataStore `themeMode`

## Kerjakan
1. Pilihan di Profil, disimpan di DataStore (`themeMode`).
2. Diterapkan di `Theme.kt`; rotasi layar mempertahankan state.

## Selesai bila
- [ ] Pilihan tersimpan setelah app ditutup
- [ ] Seluruh layar terbaca di kedua mode

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
