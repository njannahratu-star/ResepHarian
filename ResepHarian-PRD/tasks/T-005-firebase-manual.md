# T-005 — [MANUAL] Firebase
- **Fase:** R0 — Persiapan
- **Bergantung:** T-004
- **Baca dulu:** `00-ATURAN-AGENT.md`

## Tujuan
Menghubungkan app dengan Firebase (Auth + Firestore + Crashlytics).

## Kerjakan
1. Beri user langkah bernomor, lalu **tunggu konfirmasi**:
   1. Buat proyek di Firebase Console.
   2. Daftarkan app Android (nama paket sesuai T-001, SHA-1 dan SHA-256 debug).
   3. Authentication → aktifkan **Email/Password** dan **Google**.
   4. Buat **Cloud Firestore** (mode produksi).
   5. Unduh `google-services.json` ke folder `app/`.
2. Setelah user konfirmasi: pasang plugin `google-services` dan Crashlytics, inisialisasi Firebase.

## Selesai bila
- [ ] Build sukses dengan plugin terpasang
- [ ] `google-services.json` tidak masuk git
- [ ] User mengonfirmasi provider Email/Password dan Google aktif

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
