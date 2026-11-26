# T-072 — Pengerasan rilis (hardening)
- **Fase:** R1g — Rilis Internal
- **Bergantung:** T-071
- **Baca dulu:** `00-ATURAN-AGENT.md`, `06-CHECKLIST-RILIS.md`

## Tujuan
Menyiapkan build rilis yang aman dan minimal.

## Ubah
`AndroidManifest.xml`, `app/build.gradle.kts`, `proguard-rules.pro`

## Kerjakan
1. Izin hanya `INTERNET` dan `ACCESS_NETWORK_STATE`; `usesCleartextTraffic=false`.
2. R8 + shrink resources aktif di release, dengan aturan keep yang diperlukan (Moshi, Retrofit, Firebase, ML Kit, Hilt).
3. Log debug mati di release.
4. `versionCode` dan `versionName`.
5. Konfigurasi tanda tangan dibaca dari `local.properties` (rahasia tidak masuk repo).
6. Kunci TheMealDB build release diambil dari properti (bukan `1`).

## Selesai bila
- [ ] `bundleRelease` sukses
- [ ] App release berjalan (login, cari, favorit)
- [ ] `lintDebug` tanpa error
- [ ] Manifest hanya memuat 2 izin

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
