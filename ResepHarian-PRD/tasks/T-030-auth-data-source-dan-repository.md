# T-030 — AuthDataSource dan AuthRepositoryImpl
- **Fase:** R1c — Akun
- **Bergantung:** T-005, T-017
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-01, BR-05)

## Tujuan
Pembungkus Firebase Auth di lapisan data.

## Buat
`data/remote/firebase/AuthDataSource.kt`, `data/repository/AuthRepositoryImpl.kt`, tes

## Kerjakan
1. Fungsi: `signUp(name, email, password)` (set displayName + buat dokumen `users/{uid}`), `signIn`, `signInWithGoogleToken`, `sendPasswordReset`, `signOut`, `reauthenticate`, `deleteAccount`, `authState`.
2. Petakan exception Firebase → `AppError.Auth(code)` untuk: email sudah dipakai, password lemah, kredensial salah, akun beda provider (BR-05), tanpa jaringan.

## Selesai bila
- [ ] Tes dengan fake: tiap exception terpetakan ke error yang benar
- [ ] Paket `domain` tidak mengimpor Firebase

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
