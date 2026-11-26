# T-001 — Proyek Gradle dan dependensi
- **Fase:** R0 — Persiapan
- **Bergantung:** —
- **Baca dulu:** `00-ATURAN-AGENT.md`, `02-STACK-DAN-STRUKTUR.md`

## Tujuan
Membuat kerangka proyek Android yang bisa dibuild, dengan semua pustaka siap.

## Buat
Proyek Android, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `.gitignore`

## Kerjakan
1. Tanyakan user nama paket final (default `com.resepharian.app`). Tunggu jawaban.
2. Buat proyek sesuai tabel stack: Compose + Material 3, Hilt, Room (KSP), Retrofit/OkHttp/Moshi (codegen KSP), Coil, Navigation Compose, WorkManager (+ Hilt Work), DataStore, Firebase BoM (Auth, Firestore, Crashlytics), Credential Manager + googleid, ML Kit Translate, pustaka tes (JUnit, MockK, Turbine, Room testing, Compose UI test).
3. `minSdk 26`, `compileSdk 36`, `targetSdk 36`.
4. **Jangan pasang plugin `google-services` dan `crashlytics` dulu** (dipasang di T-005 karena butuh `google-services.json`).
5. `buildFeatures { buildConfig = true }`. `BuildConfig.MEALDB_API_KEY` dibaca dari `local.properties` (default `1` bila tidak ada).
6. `.gitignore` memuat: `local.properties`, `google-services.json`, `*.jks`, `*.keystore`, `build/`.

## Selesai bila
- [ ] `./gradlew assembleDebug` sukses
- [ ] Versi semua pustaka terkunci di `libs.versions.toml`
- [ ] `.gitignore` memuat semua entri di atas
- [ ] Nama paket sesuai jawaban user

---
## Setelah selesai (wajib)
1. Jalankan perintah verifikasi (lihat `00-ATURAN-AGENT.md` bagian 1 butir 8).
2. Kirim laporan sesuai format di `00-ATURAN-AGENT.md` bagian 6.
3. Centang task ini di `PROGRESS.md`.
4. **BERHENTI.** Jangan mulai task lain sebelum user mengetik "lanjut".
