# T-063 — Peringatan logout dan isolasi data
- **Fase:** R1f — Offline dan Sinkronisasi
- **Bergantung:** T-061, T-033
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-02, BR-03, BR-04)

## Tujuan
Mencegah data tertunda hilang saat logout dan menjamin data antar akun terpisah.

## Ubah
`domain/usecase/LogoutUseCase.kt`, `feature/settings/ProfileScreen.kt`, `SettingsViewModel.kt`

## Kerjakan
1. Jika ada baris `syncState=1`: dialog "Ada perubahan belum tersinkron" dengan pilihan **Sinkron dulu** (jalankan push, tunggu hasil) / **Tetap keluar** / **Batal**.
2. Setelah logout reset `lastPullTimestamp`.
3. Hapus akun dengan data tertunda → data tertunda dibuang.

## Selesai bila
- [ ] Peringatan muncul saat ada data tertunda
- [ ] Login A → logout → login B: B tidak melihat data A (uji manual)
- [ ] "Sinkron dulu" mengirim data sebelum keluar

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
