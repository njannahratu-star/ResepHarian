# T-071 — Tes UI dan tes alur
- **Fase:** R1g — Rilis Internal
- **Bergantung:** T-053, T-063
- **Baca dulu:** `00-ATURAN-AGENT.md`

## Tujuan
Tes otomatis untuk alur utama dan ukur cakupan.

## Buat
`androidTest/*` dengan modul Hilt untuk tes (repository palsu)

## Kerjakan
Lima tes Compose UI:
1. Validasi form login (email tidak valid, password pendek).
2. Cari → detail → favorit.
3. Tambah resep ke belanja + bahan yang sama digabung.
4. Centang item belanja.
5. Bagikan daftar kosong menampilkan info (tanpa chooser).

Ukur cakupan unit test logika domain dan util; target ≥ 70%.

## Selesai bila
- [ ] Lima tes lulus (atau "TIDAK DIJALANKAN" + perintah untuk user)
- [ ] Angka cakupan dilaporkan

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
