# T-020 — Komponen status dan pemantau koneksi (F7)
- **Fase:** R1b — Resep
- **Bergantung:** T-004
- **Baca dulu:** `00-ATURAN-AGENT.md`, `04-ATURAN-BISNIS.md` (bagian penanganan error)

## Tujuan
Komponen UI bersama untuk loading, kosong, error, dan offline.

## Buat
`ui/components/LoadingView.kt`, `EmptyView.kt`, `ErrorView.kt`, `OfflineBanner.kt`, `core/util/ConnectivityObserver.kt`

## Kerjakan
1. `ErrorView` memiliki tombol **Coba lagi**.
2. `ConnectivityObserver` mengekspos `Flow<Boolean>` (callbackFlow pada `ConnectivityManager`); tambah izin `ACCESS_NETWORK_STATE`; sediakan lewat Hilt.
3. `OfflineBanner` berteks "Anda sedang offline".
4. Semua komponen punya `@Preview`.

## Selesai bila
- [ ] Banner muncul/hilang saat mode pesawat diaktifkan/dimatikan
- [ ] Semua teks dari `strings.xml`

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
