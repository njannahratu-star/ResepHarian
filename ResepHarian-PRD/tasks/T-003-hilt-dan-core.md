# T-003 — Hilt dan fondasi `core`
- **Fase:** R0 — Persiapan
- **Bergantung:** T-002
- **Baca dulu:** `00-ATURAN-AGENT.md`

## Tujuan
Memasang Hilt dan tipe dasar untuk hasil operasi dan error.

## Buat
`ResepHarianApp.kt`, `core/common/AppResult.kt`, `core/common/AppError.kt`, `core/common/DispatcherProvider.kt`, `core/di/DispatcherModule.kt`, tes unit

## Kerjakan
1. `@HiltAndroidApp` di `ResepHarianApp`, `@AndroidEntryPoint` di `MainActivity`; daftarkan di manifest.
2. `AppError` (sealed): `Network`, `Timeout`, `Server(code)`, `NotFound`, `Validation(message)`, `Auth(code)`, `Unknown(cause)`.
3. `AppResult<T>` (sealed): `Success(data)`, `Error(error)`; helper `map`, `onSuccess`, `onError`.
4. `DispatcherProvider` (io, default, main) + modul Hilt-nya.

## Selesai bila
- [ ] Build sukses, app terbuka
- [ ] Tes unit `AppResult.map` lulus (Success dan Error)

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
