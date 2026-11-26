# T-051 — Integrasi terjemahan (cari + detail)
- **Fase:** R1e — Bahasa Indonesia dan Resep Sendiri
- **Bergantung:** T-050, T-021, T-024
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-07, BR-24, BR-25)

## Tujuan
Membuat pencarian dan detail resep berbahasa Indonesia.

## Ubah
Implementasi `QueryTranslator` (ganti binding `IdentityQueryTranslator`), `DetailViewModel`, `DetailScreen`, `SearchResultScreen`, DataStore `displayLanguage`

## Kerjakan
1. **Cari:** "ayam" → "chicken" sebelum ke API (BR-07).
2. **Hasil dan detail:** terjemahkan judul, bahan (`nameId`, `measureId`), dan langkah (`instructionsId`) di latar belakang saat pertama dibuka; simpan di kolom Room terkait.
3. Default tampilan Indonesia. Tombol **"Teks asli"** per resep (bisa dikembalikan).
4. Model belum ada dan offline → teks asli + banner info (BR-25), tidak crash.

## Selesai bila
- [ ] Judul, bahan, dan langkah resep API tampil Indonesia secara default
- [ ] Tombol "Teks asli" bolak-balik
- [ ] Offline tanpa model → teks asli + banner

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
