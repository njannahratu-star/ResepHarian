# 00 — ATURAN AGENT (WAJIB DIPATUHI)

Dokumen ini berlaku untuk **semua task**. Baca sampai habis di awal setiap sesi.

## 0. Cara membaca paket PRD
- Kamu hanya mengerjakan **satu file task** di folder `tasks/` per giliran, sesuai perintah user.
- Di tiap task ada baris **"Baca dulu"**: baca hanya file yang disebut di situ. **Jangan membuka atau membaca seluruh folder.**
- Jangan membaca file task lain, kecuali untuk memeriksa apakah dependensi sudah selesai (cukup lihat `PROGRESS.md`).
- Jika task bergantung pada task yang belum tercentang di `PROGRESS.md`, **berhenti** dan beri tahu user.

## 1. Alur kerja
1. **Satu task per giliran.** Dilarang mengerjakan task lain, meski "sekalian" atau "sedikit lagi".
2. **Kerjakan hanya yang tertulis di task.** Dilarang menambah fitur, layar, pustaka, atau refactor di luar task.
3. **Kode harus lengkap.** Dilarang: `TODO`, `// ...`, `// sisanya sama`, fungsi kosong, kode terpotong, placeholder palsu. Jika sesuatu memang belum bisa dikerjakan (menunggu input user), tulis di laporan sebagai **"BELUM FINAL"** beserta alasannya.
4. **Tampilkan setiap file dengan path penuh** di baris sendiri sebelum blok kodenya. Saat mengubah file yang sudah ada, tampilkan isi file lengkap atau patch yang jelas (bagian lama → bagian baru) beserta path-nya.
5. **Jangan klaim sudah menjalankan build atau test kalau tidak benar-benar menjalankannya.** Jika tidak bisa menjalankan, tulis `TIDAK DIJALANKAN` dan berikan perintahnya untuk user.
6. **Satu task = satu commit.** Pesan commit: `T-013: tambah NameNormalizer`.
7. Setelah selesai: kirim laporan (Bagian 6), centang task di `PROGRESS.md`, lalu **BERHENTI** dan tunggu kata "lanjut" dari user.
8. Perintah standar:
   - Build: `./gradlew assembleDebug`
   - Unit test: `./gradlew testDebugUnitTest`
   - Lint: `./gradlew lintDebug`
   - Instrumented test (butuh emulator/perangkat): `./gradlew connectedDebugAndroidTest`

## 2. Aturan kode
- Bahasa **Kotlin**. UI **Jetpack Compose + Material 3**. DI **Hilt**. Annotation processing pakai **KSP** (bukan kapt).
- Dilarang: `!!`, `GlobalScope`, `runBlocking` di kode produksi, API deprecated jika ada penggantinya.
- Coroutine: dispatcher disuntik lewat `DispatcherProvider`. Aksi sekali jalan memakai `suspend`, aliran data memakai `Flow`.
- Operasi yang bisa gagal dibungkus `AppResult<T>` (`Success` / `Error(AppError)`). Dilarang melempar exception mentah ke ViewModel.
- ViewModel mengekspos `StateFlow<XxxUiState>`. Pesan sekali tampil (snackbar) ditaruh di `UiState` sebagai `message: UiMessage?` lalu dikosongkan lewat `onMessageShown()`.
- Composable: stateless (state diangkat ke ViewModel), `modifier: Modifier = Modifier` sebagai parameter opsional pertama setelah parameter wajib, state dikumpulkan dengan `collectAsStateWithLifecycle()`. Warna dan tipografi hanya dari `MaterialTheme`.
- **Dilarang hardcode teks UI.** Semua teks di `res/values/strings.xml`, kunci snake_case berawalan fitur (`auth_login_button`). Ikon wajib punya `contentDescription` dari string. Target sentuh ≥ 48dp.
- Satu file maksimal ± 300 baris; satu kelas satu tanggung jawab.
- Penamaan: `XxxScreen`, `XxxViewModel`, `XxxUiState`, `XxxUseCase`, `XxxRepository` (interface) dan `XxxRepositoryImpl`, `XxxDao`, `XxxEntity`, `XxxDto`. Nama tes memakai backtick Bahasa Indonesia: ``fun `bahan sama digabung jadi satu item`()``.
- Versi pustaka: pakai **versi stabil terbaru yang kamu verifikasi**, kunci di `gradle/libs.versions.toml`. Dilarang menebak nomor versi; jika tidak yakin, tanyakan user.
- Dilarang mengganti stack di `02-STACK-DAN-STRUKTUR.md`.

## 3. Aturan arsitektur
1. Lapisan: `UI (Compose)` → `ViewModel` → `UseCase` → `Repository (interface di domain)` → `Data (Room, Retrofit, Firebase, Translator)`.
2. UI hanya mengenal ViewModel. ViewModel hanya mengenal UseCase.
3. **Paket `domain` dilarang mengimpor** `android.*`, `androidx.room`, `retrofit`, `com.google.firebase`, atau ML Kit.
4. **UI membaca data dari Room** (offline-first). Jaringan hanya mengisi Room. Pengecualian sah: hasil `filter.php`, `categories.php`, `list.php` hanya berupa ringkasan (tanpa langkah), jadi tidak disimpan di Room dan diberikan repository langsung sebagai state.
5. Satu-satunya pintu ke Firebase dan TheMealDB adalah lapisan `data`.
6. Semua data milik pengguna difilter per `uid` (BR-02). Dilarang membuat query data pengguna tanpa kondisi `uid`.
7. **Penghapusan data pengguna memakai soft delete (tombstone):** set `isDeleted=1`, `syncState=1`, `updatedAt=now`. Semua query tampilan wajib memfilter `isDeleted=0`. Baris tombstone dihapus permanen hanya setelah berhasil tersinkron. Jika menambah data dengan kunci unik yang sama dengan baris tombstone, **hidupkan kembali baris itu** (`isDeleted=0`), jangan insert baru (menghindari pelanggaran UNIQUE).
8. `shopping_item_source` tidak punya kolom sinkron sendiri. Setiap perubahan source wajib menandai item induknya (`updatedAt=now`, `syncState=1`).

## 4. Larangan mutlak
- Jangan commit atau menuliskan di kode: kunci API, `google-services.json`, `local.properties`, keystore, password.
- Jangan menambah izin Android selain `INTERNET` dan `ACCESS_NETWORK_STATE`.
- Jangan mengubah skema Room di luar `03-MODEL-DATA.md` tanpa persetujuan user.
- Jangan memakai `fallbackToDestructiveMigration`.
- Jangan menulis ulang file yang tidak terkait task.
- Jangan memakai kunci TheMealDB `1` di build rilis.
- Jangan mengarang data (mis. nama bahan Indonesia yang tidak kamu yakini). Lewati dan sebutkan di laporan.
- Jangan mengerjakan fitur Could (F16–F21) atau hal di luar cakupan (lihat `01-PRODUK.md`).

## 5. Jika ragu atau terblokir
- Spesifikasi ambigu atau bertentangan: **berhenti dan tanya user (maksimal 3 pertanyaan singkat).** Jangan menebak diam-diam.
- Jika terpaksa mengambil asumsi kecil, tulis di laporan bagian "Asumsi".
- Task bertanda **[MANUAL]** butuh tindakan user (konsol Firebase, Play Console, dll). Beri langkah singkat bernomor, lalu tunggu konfirmasi user.

## 6. Format laporan (wajib, di akhir setiap task)

```
## Laporan T-0xx
- Status: SELESAI / SELESAI SEBAGIAN / TERBLOKIR
- File dibuat/diubah: (daftar path)
- Perintah dijalankan & hasil: (atau "TIDAK DIJALANKAN" + perintah untuk user)
- Kriteria "Selesai bila": [x] ... / [ ] ... (satu per satu, jujur)
- Asumsi yang diambil: ...
- Masalah / pertanyaan untuk user: ...
- Task berikutnya yang disarankan: T-0xx (menunggu "lanjut")
```

## 7. Definition of Done (berlaku untuk semua task)
Task selesai hanya jika: (1) kode lengkap dan terkompilasi, (2) `assembleDebug` sukses, (3) test milik task lulus, (4) tidak ada teks UI hardcode, (5) semua butir "Selesai bila" tercentang, (6) laporan dikirim, (7) `PROGRESS.md` diperbarui.

## 8. Menjaga konteks tetap ringan
- Jangan menempelkan ulang isi dokumen PRD di jawabanmu.
- Jangan membaca file proyek yang tidak terkait task.
- Jika percakapan sudah panjang atau kamu mulai lupa aturan, minta user membuka sesi baru. Di sesi baru: baca file ini + task yang diminta.
