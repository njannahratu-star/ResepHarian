# T-044 — Bagikan daftar belanja (F12)
- **Fase:** R1d — Favorit dan Belanja
- **Bergantung:** T-043
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-21)

## Tujuan
Membagikan item belum dicentang lewat Share Sheet.

## Buat / ubah
`core/util/ShareTextBuilder.kt`, `ShareTextBuilderTest.kt`, ubah `ShoppingScreen`

## Kerjakan
1. Format teks:
   ```
   Daftar Belanja ResepHarian
   4 November 2026
   - Bawang putih: 2 siung + 1 sdt
   ```
   Tanggal berformat Indonesia (tanggal disuntik sebagai parameter agar mudah diuji). Hanya item belum dicentang.
2. Tombol bagikan → `ACTION_SEND` `text/plain` lewat chooser.
3. Tidak ada item belum dicentang → tampilkan info, jangan buka chooser.
4. `ActivityNotFoundException` → tampilkan info.

## Selesai bila
- [ ] Tes format teks sesuai contoh
- [ ] Item tercentang tidak ikut
- [ ] Daftar kosong tidak membuka chooser

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
