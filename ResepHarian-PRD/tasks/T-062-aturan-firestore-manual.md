# T-062 — Aturan Firestore [MANUAL sebagian]
- **Fase:** R1f — Offline dan Sinkronisasi
- **Bergantung:** T-060
- **Baca dulu:** `00-ATURAN-AGENT.md`

## Tujuan
Mengamankan data: pengguna hanya boleh mengakses datanya sendiri.

## Buat
`firestore.rules`

## Kerjakan
1. Isi file:
   ```
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /users/{uid}/{document=**} {
         allow read, write: if request.auth != null && request.auth.uid == uid;
       }
     }
   }
   ```
2. Beri user langkah menerapkannya di Firebase Console (Firestore → Rules → Publish), lalu tunggu konfirmasi.

## Selesai bila
- [ ] File aturan ada di repo
- [ ] User mengonfirmasi aturan terpasang
- [ ] Akun A tidak bisa membaca `users/{uidB}` (uji manual oleh user)

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
