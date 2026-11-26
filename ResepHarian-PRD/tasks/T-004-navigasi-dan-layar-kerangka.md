# T-004 — Navigasi dan layar kerangka
- **Fase:** R0 — Persiapan
- **Bergantung:** T-003
- **Baca dulu:** `00-ATURAN-AGENT.md`, `05-LAYAR-NAVIGASI.md`

## Tujuan
Membuat seluruh rute dan layar kosong (placeholder) beserta bottom navigation.

## Buat
`navigation/Routes.kt`, `navigation/AppNavGraph.kt`, layar placeholder S01–S14 di `feature/*` (tiap layar hanya menampilkan judulnya dari `strings.xml`)

## Kerjakan
1. Start destination: Splash. Sementara Splash langsung menuju Login.
2. Bottom nav 5 tab: Beranda · Favorit · Belanja · Resep Saya · Profil.
3. Terapkan aturan navigasi di `05-LAYAR-NAVIGASI.md` (kembali ke Beranda, `popUpTo` inklusif dari Login).
4. Bottom nav hanya tampil di 5 tab utama.

## Selesai bila
- [ ] Semua layar bisa dibuka lewat navigasi
- [ ] Kembali dari tab mana pun → Beranda → keluar app
- [ ] Bottom nav hanya muncul di 5 tab utama

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
