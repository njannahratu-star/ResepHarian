# T-070 — Profil, Tentang, kredit, dan privasi (S13, S14)
- **Fase:** R1g — Rilis Internal
- **Bergantung:** T-033
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (BR-28), `07-KEPUTUSAN-TERBUKA.md`

## Tujuan
Melengkapi layar Profil dan Tentang (F8).

## Ubah / buat
`feature/settings/ProfileScreen.kt`, `AboutScreen.kt`

## Kerjakan
1. S13: tampilkan nama dan email, tombol Tentang, Kebijakan privasi, Logout, Hapus akun.
2. S14: versi (dari `BuildConfig`), kredit "Data resep oleh TheMealDB", tautan kebijakan privasi.
3. **Tanyakan user URL kebijakan privasi.** Simpan di satu konstanta/string. Jika belum ada, tandai **"BELUM FINAL"** di laporan.

## Selesai bila
- [ ] Versi dan kredit tampil
- [ ] Tautan privasi terbuka
- [ ] URL sama dengan yang akan didaftarkan di Play Console

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
