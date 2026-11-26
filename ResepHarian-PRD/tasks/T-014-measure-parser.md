# T-014 — MeasureParser
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-003
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-20)

## Tujuan
Fungsi murni untuk mengalikan takaran (dipakai pengali dan belanja).

## Buat
`core/util/MeasureParser.kt`, `MeasureParserTest.kt`

## Kerjakan
`scale(measure: String, multiplier: Double): String` sesuai BR-20.
- Hanya takaran yang **diawali** angka tunggal, pecahan (`1/2`), campuran (`1 1/2`), atau desimal (`0.5`) yang diubah.
- Hasil: bilangan bulat tampil tanpa desimal; selain itu maksimal 2 desimal tanpa nol di belakang.
- **Tidak diubah** bila diawali rentang (`2-3`, `1 to 2`) atau bukan angka.

## Selesai bila
- [ ] `"1 cup"` ×2 = `"2 cup"`
- [ ] `"1/2 tsp"` ×2 = `"1 tsp"`
- [ ] `"1 1/2 cup"` ×2 = `"3 cup"`
- [ ] `"pinch"` tetap `"pinch"`
- [ ] `"2-3 cloves"` tidak berubah
- [ ] `""` tetap `""`

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
