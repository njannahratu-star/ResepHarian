# T-090 — [MANUAL] Closed testing dan rilis produksi
- **Fase:** R3 — Produksi
- **Bergantung:** semua task sebelumnya
- **Baca dulu:** `00-ATURAN-AGENT.md`, `06-CHECKLIST-RILIS.md`, `07-KEPUTUSAN-TERBUKA.md`

## Tujuan
Membawa app ke Play Store.

## Kerjakan
1. Siapkan build `bundleRelease` (AAB, `targetSdk 36`).
2. Pandu user melalui `06-CHECKLIST-RILIS.md` **satu butir per giliran**; ingatkan user memeriksa ulang syarat terbaru di Play Console.
3. Pastikan kunci produksi TheMealDB terpasang dan kunci `1` tidak ada di build rilis.

## Selesai bila
- [ ] AAB terbentuk
- [ ] Setiap butir checklist dikonfirmasi user

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
