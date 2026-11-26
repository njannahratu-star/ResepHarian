# T-016a — Kamus satuan
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-013
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-26)

## Tujuan
Kamus satuan takaran Inggris → Indonesia.

## Buat
`app/src/main/assets/dictionary_units_id.json`, tes validasi JSON

## Kerjakan
Objek JSON: kunci Inggris huruf kecil → Indonesia. Contoh: `cup`→`cangkir`, `tbsp`→`sdm`, `tsp`→`sdt`, `pinch`→`sejumput`, `clove`/`cloves`→`siung`, `slice`/`slices`→`iris`, `can`→`kaleng`, `handful`→`genggam`, `bunch`→`ikat`, `to taste`→`secukupnya`. Satuan metrik (`g`, `kg`, `ml`, `l`) tetap. Hanya isi yang kamu yakini benar.

## Selesai bila
- [ ] JSON valid dan tidak ada kunci ganda
- [ ] Tes membaca file dan menemukan `cup`→`cangkir`
- [ ] Entri yang diragukan (dilewati) dilaporkan

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
