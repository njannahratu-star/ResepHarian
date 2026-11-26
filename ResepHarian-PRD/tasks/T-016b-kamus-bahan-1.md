# T-016b — Kamus bahan, gelombang 1
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-016a
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-12, BR-26)

## Tujuan
50 entri pertama kamus bahan (daging, ikan, dan unggas).

## Buat
`app/src/main/assets/dictionary_ingredients_id.json`, tes validasi

## Kerjakan
- Objek JSON: **kunci = hasil `NameNormalizer`** (huruf kecil, tunggal) → nama Indonesia.
- Isi **50 entri**: daging, unggas, ikan, makanan laut, telur, dan olahan hewani yang sering muncul di TheMealDB.
- Hanya terjemahan yang kamu yakini. Yang ragu dilewati dan dicatat di laporan.

## Selesai bila
- [ ] JSON valid, tidak ada kunci ganda, 50 entri
- [ ] Tes: setiap kunci sama dengan `normalize(kunci)`
- [ ] Daftar entri yang diragukan dilaporkan

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
