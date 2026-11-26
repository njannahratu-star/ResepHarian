# T-016d — Kamus bahan, gelombang 3
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-016c
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-12, BR-26)

## Tujuan
50 entri berikutnya (bumbu, rempah, dan bahan pokok).

## Buat / ubah
`app/src/main/assets/dictionary_ingredients_id.json` (tambah entri)

## Kerjakan
- Tambah **50 entri baru**: bumbu, rempah, minyak, tepung, gula, garam, susu dan olahan, saus, pasta, beras, dan bahan pokok lain.
- Kunci = hasil `NameNormalizer`. Tidak boleh ada kunci ganda.

## Selesai bila
- [ ] JSON valid, total ±150 entri, tanpa kunci ganda
- [ ] Tes validasi tetap lulus
- [ ] Entri yang diragukan dilaporkan

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
