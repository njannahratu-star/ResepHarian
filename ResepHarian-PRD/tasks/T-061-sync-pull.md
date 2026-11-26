# T-061 — SyncManager: tarik perubahan (pull) dan penggabungan
- **Fase:** R1f — Offline dan Sinkronisasi
- **Bergantung:** T-060
- **Baca dulu:** `00-ATURAN-AGENT.md` (bagian 3 butir 7–8), `03-MODEL-DATA.md`, `04-ATURAN-BISNIS.md` (BR-27)

## Tujuan
Menarik data dari cloud dan menggabungkannya (last-write-wins).

## Ubah
`data/sync/SyncManager.kt`, `data/remote/firebase/FirestoreDataSource.kt`, alur login (panggil pull)

## Kerjakan
1. Tarik dokumen dengan `updatedAt > lastPullTimestamp` (DataStore per `uid`).
2. Gabung: baris lokal tidak ada → insert; lokal `syncState=0` → timpa; lokal `syncState=1` → yang `updatedAt`-nya lebih baru menang. `isDeleted=true` di cloud → soft delete lokal lalu bersihkan.
3. **Hidrasi:** resep API yang dirujuk favorit/shopping_recipe tetapi belum ada di Room → ambil lewat `lookup.php` sebelum menerapkan dokumen itu. Jika gagal/offline, **jangan terapkan dokumen itu dan jangan majukan `lastPullTimestamp` melewatinya**; coba lagi pada sinkron berikutnya.
4. Panggil pull sekali setelah login berhasil (email dan Google).

## Selesai bila
- [ ] Login di perangkat kedua memulihkan favorit, belanja, dan resep sendiri
- [ ] Penghapusan di satu perangkat tersinkron ke perangkat lain
- [ ] Tes: LWW memilih `updatedAt` yang lebih baru
- [ ] Hidrasi gagal tidak menghilangkan data

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
