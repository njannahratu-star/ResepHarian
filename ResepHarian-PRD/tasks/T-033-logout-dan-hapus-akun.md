# T-033 — Logout dan hapus akun
- **Fase:** R1c — Akun
- **Bergantung:** T-031, T-011
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-03, BR-04)

## Tujuan
Logout dan hapus akun permanen.

## Buat
`feature/settings/ProfileScreen.kt` (versi minimal), `SettingsViewModel.kt`, `domain/usecase/LogoutUseCase.kt`, `DeleteAccountUseCase.kt`

## Kerjakan
1. **Logout:** dialog konfirmasi → `signOut` → hapus semua data lokal milik `uid` → Login (back stack bersih). Peringatan data tertunda ditambahkan di T-063.
2. **Hapus akun** (urut): dialog konfirmasi → login ulang (password atau Google) → hapus semua dokumen di `users/{uid}` termasuk subkoleksi (hapus per dokumen secara berkelompok) → hapus user Auth → hapus data lokal → Login.
3. Gagal di langkah mana pun → pesan, data tidak berubah, bisa diulang.

## Selesai bila
- [ ] Login ulang setelah logout tidak menampilkan data akun sebelumnya
- [ ] Re-auth salah → pesan, akun tetap ada
- [ ] Hapus akun membersihkan Auth dan Firestore

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
