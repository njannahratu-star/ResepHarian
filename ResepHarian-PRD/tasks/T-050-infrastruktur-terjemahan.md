# T-050 — Infrastruktur terjemahan
- **Fase:** R1e — Bahasa Indonesia dan Resep Sendiri
- **Bergantung:** T-016d, T-011
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-07, BR-24, BR-25, BR-26)

## Tujuan
Mesin terjemahan EN↔ID: kamus → ML Kit → cache.

## Buat
`domain/Translator.kt` (interface: `toEnglish`, `toIndonesian`), `data/translation/DictionaryTranslator.kt`, `MlKitTranslator.kt`, `CachedTranslator.kt`, `core/di/TranslationModule.kt`, tes

## Kerjakan
1. Urutan (BR-07/BR-26): kamus bahan/satuan → ML Kit → teks asli jika gagal.
2. Model ML Kit EN↔ID diunduh saat pertama dibutuhkan. Belum ada + offline → kembalikan teks asli dan tandai `modelUnavailable`.
3. `CachedTranslator` memakai `translation_cache`; kunci = SHA-256 dari `pasangan_bahasa + teks`.

## Selesai bila
- [ ] Tes (fake): urutan kamus → ML Kit → teks asli
- [ ] Tes: terjemahan kedua kali diambil dari cache
- [ ] "Garlic" → "Bawang putih"

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
