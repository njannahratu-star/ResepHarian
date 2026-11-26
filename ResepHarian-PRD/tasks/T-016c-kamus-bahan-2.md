# T-016c — Kamus bahan, gelombang 2
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-016b
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-12, BR-26)

## Tujuan
50 entri berikutnya (sayur, buah, dan umbi) ditambahkan ke kamus yang sudah ada.

## Buat / ubah
`app/src/main/assets/dictionary_ingredients_id.json` (tambah entri; jangan menghapus yang lama)

## Kerjakan
- Tambah **50 entri baru**: sayuran, buah, umbi, jamur, kacang-kacangan.
- Kunci = hasil `NameNormalizer`. Tidak boleh ada kunci ganda dengan gelombang sebelumnya.
- Hanya terjemahan yang kamu yakini.

## Selesai bila
- [ ] JSON valid, total ±100 entri, tanpa kunci ganda
- [ ] Tes validasi dari T-016b tetap lulus
- [ ] Entri yang diragukan dilaporkan

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
