# T-031 — Layar Splash, Login, Daftar, Lupa password (S01–S04)
- **Fase:** R1c — Akun
- **Bergantung:** T-030, T-020
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (tabel validasi), `05-LAYAR-NAVIGASI.md`

## Tujuan
Alur akun email lengkap dengan validasi.

## Buat
`feature/auth/*` (Screen, ViewModel, UiState per layar), `core/util/Validators.kt`, `ValidatorsTest.kt`

## Kerjakan
1. Validasi sesuai tabel di `04-ATURAN-BISNIS.md`, pesan tampil di bawah kolom.
2. Tombol nonaktif saat loading; toggle lihat password.
3. Splash: cek sesi → Login atau Beranda (back stack bersih).
4. Reset password menampilkan pesan "email terkirim".
5. Pesan error spesifik: email sudah dipakai, password salah, akun beda provider, tanpa jaringan.

## Selesai bila
- [ ] Tes validator mencakup semua aturan di tabel
- [ ] Daftar email valid → Beranda
- [ ] Email sudah dipakai menampilkan pesan jelas
- [ ] Tombol kembali dari Beranda tidak menuju Login

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
