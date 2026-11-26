# T-013 — NameNormalizer
- **Fase:** R1a — Fondasi Data
- **Bergantung:** T-003
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-12)

## Tujuan
Fungsi murni yang membuat `nameKey` dari nama bahan (dasar penggabungan belanja).

## Buat
`core/util/NameNormalizer.kt`, `NameNormalizerTest.kt`

## Kerjakan
`normalize(name: String): String` dengan urutan:
1. huruf kecil → trim
2. hapus tanda baca (sisakan huruf, angka, spasi)
3. rapikan spasi berlebih jadi satu
4. singularisasi sederhana: akhiran `ies`→`y`, `oes`→`o`, akhiran `s` dibuang **kecuali** berakhir `ss` atau `us`
5. daftar pengecualian singularisasi: `molasses`, `asparagus`
6. peta alias kecil sebagai konstanta (contoh: `green onion` → `spring onion`). Sebutkan isi peta di laporan.

## Selesai bila
- [ ] "Chicken Breast" dan "Chicken Breasts" menghasilkan nilai sama
- [ ] "  Olive   Oil " → `olive oil`
- [ ] "Salt." → `salt`
- [ ] "Tomatoes" → `tomato`
- [ ] "Molasses" dan "Lemongrass" tidak rusak

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
