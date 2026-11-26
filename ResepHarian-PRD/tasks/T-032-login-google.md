# T-032 — Login Google
- **Fase:** R1c — Akun
- **Bergantung:** T-031
- **Baca dulu:** `00-ATURAN-AGENT.md`

## Tujuan
Login dengan akun Google lewat Credential Manager.

## Buat / ubah
`feature/auth/GoogleSignInHelper.kt`, ubah `LoginScreen` dan ViewModel

## Kerjakan
1. Credential Manager + `GetGoogleIdOption`, web client ID dari `default_web_client_id` (hasil google-services).
2. Alur: ambil ID token → `signInWithCredential` → Beranda.
3. Gagal atau dibatalkan → pesan, tetap di Login, tidak crash.
4. Penarikan data dari Firestore **ditambahkan nanti di T-061**; jangan dikerjakan sekarang.

## Selesai bila
- [ ] Login Google berhasil di perangkat/emulator ber-Play Services
- [ ] Pembatalan tidak membuat app crash

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
