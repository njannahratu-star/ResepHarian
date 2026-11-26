# T-042 — Hapus resep dari belanja dan kelola item
- **Fase:** R1d — Favorit dan Belanja
- **Bergantung:** T-041
- **Baca dulu:** `00-ATURAN-AGENT.md` (bagian 3 butir 7–8), `04-ATURAN-BISNIS.md` (BR-16, BR-18, BR-19)

## Tujuan
Use case untuk menghapus resep dari daftar, centang, hapus, dan tambah manual.

## Buat
`domain/usecase/{RemoveRecipeFromShopping,ToggleShoppingItem,DeleteShoppingItem,AddManualShoppingItem}.kt`, tes

## Kerjakan
1. **RemoveRecipe (BR-16):** hapus source milik resep itu; item tanpa sumber tersisa → soft delete.
2. **DeleteItem (BR-19):** hapus semua source item, soft delete item.
3. **AddManual (BR-18):** validasi nama 1–60 dan takaran ≤ 30; `shoppingRecipeId = NULL`; `nameKey` sama → digabung sebagai source baru.
4. Toggle centang per item gabungan.

## Selesai bila
- [ ] Tes: hapus resep hanya menghapus takaran resep itu
- [ ] Tes: item yang masih punya sumber lain tetap ada
- [ ] Tes: item manual bernama sama dengan item resep → digabung
- [ ] Tes: nama kosong ditolak

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
