# T-060 — SyncManager: dorong perubahan (push)
- **Fase:** R1f — Offline dan Sinkronisasi
- **Bergantung:** T-040, T-042, T-052, T-005
- **Baca dulu:** `00-ATURAN-AGENT.md` (bagian 3 butir 7–8), `03-MODEL-DATA.md` (Firestore), `04-ATURAN-BISNIS.md` (BR-27, BR-29)

## Tujuan
Mengirim perubahan lokal yang tertunda ke Firestore.

## Buat
`data/remote/firebase/FirestoreDataSource.kt`, `data/sync/SyncManager.kt`, `data/sync/SyncWorker.kt`, `core/di/SyncModule.kt`

## Kerjakan
1. Ambil baris `syncState=1` dari favorite, recipe (USER), shopping_recipe, shopping_item (+ `sources[]` tertanam). Tulis ke path Firestore di `03-MODEL-DATA.md` dengan `updatedAt = serverTimestamp()`.
2. Setelah berhasil: baca kembali dokumen untuk mendapat `updatedAt` final, simpan ke baris lokal, `syncState=0`. Baris tombstone yang sudah tersinkron dihapus permanen.
3. `SyncWorker` (`@HiltWorker`) dijadwalkan: (a) saat ada jaringan, (b) saat app dibuka, (c) berkala (mis. 6 jam), (d) sesudah penulisan lokal. Constraint `NETWORK_CONNECTED`, backoff eksponensial, unique work. Tidak boleh memblokir UI.

## Selesai bila
- [ ] Perubahan offline terkirim otomatis setelah online
- [ ] Baris tombstone hilang setelah tersinkron
- [ ] Kegagalan jaringan diulang dengan backoff

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
