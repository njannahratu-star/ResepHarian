# T-053 — Layar Resep Saya dan form (S11, S12)
- **Fase:** R1e — Bahasa Indonesia dan Resep Sendiri
- **Bergantung:** T-052, T-045
- **Baca dulu:** `00-ATURAN-AGENT.md`, `05-LAYAR-NAVIGASI.md`, `04-ATURAN-BISNIS.md` (BR-22, BR-23)

## Tujuan
UI untuk mengelola resep sendiri.

## Buat
`feature/myrecipe/*` (Screen, ViewModel, UiState untuk daftar dan form)

## Kerjakan
1. S11: daftar + FAB tambah.
2. S12: form dengan baris bahan (nama + takaran) dan langkah dinamis (tambah/hapus baris), pesan error per kolom, konfirmasi hapus.
3. Detail resep sendiri (S07) punya aksi **Ubah** dan tidak menampilkan kredit TheMealDB.

## Selesai bila
- [ ] Resep valid tersimpan dan muncul di daftar
- [ ] Resep tidak valid ditolak dengan pesan
- [ ] Ubah dan hapus berfungsi
- [ ] Bisa difavoritkan dan ditambahkan ke belanja

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
