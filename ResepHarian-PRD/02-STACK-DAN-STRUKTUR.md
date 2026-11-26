# 02 — Stack dan Struktur Proyek

## Stack (tetap, dilarang diganti)
| Kebutuhan | Pilihan | Catatan |
|---|---|---|
| Bahasa | Kotlin | Wajib |
| UI | Jetpack Compose + Material 3 | |
| Arsitektur | MVVM + Clean Architecture | |
| DI | Hilt | |
| Navigasi | Navigation Compose | |
| HTTP | Retrofit + OkHttp + Moshi | Timeout 15 dtk |
| Database lokal | Room | `exportSchema = true` |
| Gambar | Coil | |
| Akun + cloud | Firebase Auth + Cloud Firestore (Firebase BoM) | |
| Login Google | Credential Manager + Google Identity (googleid) | |
| Terjemahan | ML Kit Translate (on-device) + kamus JSON lokal | |
| Latar belakang | WorkManager (+ Hilt Work) | Sinkronisasi |
| Preferensi | DataStore | |
| Laporan crash | Firebase Crashlytics | Wajib diungkap di Data Safety |
| Pengujian | JUnit, MockK, Turbine, Room testing, Compose UI test | |
| Build | Gradle Kotlin DSL, version catalog, AAB, R8 | |
| SDK | `minSdk 26`, `compileSdk 36`, `targetSdk 36` | API 36 wajib untuk rilis baru (cek ulang saat rilis) |
| Nama paket | `com.resepharian.app` | **Konfirmasi user di T-001**; tidak bisa diganti setelah rilis |

Versi pustaka: stabil terbaru yang diverifikasi, dikunci di `gradle/libs.versions.toml`.

## Struktur folder proyek
```
ResepHarian/
├── gradle/libs.versions.toml
├── firestore.rules
├── docs/prd/                       (paket PRD ini)
└── app/
    ├── build.gradle.kts
    ├── google-services.json        (JANGAN di-commit)
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── assets/ (dictionary_ingredients_id.json, dictionary_units_id.json)
        │   ├── res/values/strings.xml
        │   └── java/com/resepharian/app/
        │       ├── ResepHarianApp.kt, MainActivity.kt
        │       ├── navigation/ (AppNavGraph.kt, Routes.kt)
        │       ├── core/
        │       │   ├── di/        (modul Hilt)
        │       │   ├── util/      (NameNormalizer, MeasureParser, ShareTextBuilder, Validators)
        │       │   └── common/    (AppResult, AppError, DispatcherProvider)
        │       ├── domain/
        │       │   ├── model/     (Recipe, Ingredient, ShoppingItem, ...)
        │       │   ├── repository/ (interface)
        │       │   └── usecase/
        │       ├── data/
        │       │   ├── local/ (AppDatabase.kt, dao/, entity/, mapper/)
        │       │   ├── remote/
        │       │   │   ├── mealdb/   (MealDbApi, dto/, MealMapper)
        │       │   │   └── firebase/ (AuthDataSource, FirestoreDataSource)
        │       │   ├── translation/  (Translator impls)
        │       │   ├── sync/         (SyncWorker, SyncManager)
        │       │   └── repository/   (implementasi)
        │       ├── feature/ (auth, home, search, detail, favorite, shopping, myrecipe, settings)
        │       ├── ui/ (theme/, components/)
        │       └── (di modul di core/di)
        ├── test/        (unit test)
        └── androidTest/ (Room, UI test)
```

## Modul fitur
| Modul | Isi | Fitur |
|---|---|---|
| `auth` | Daftar, login, reset password | F9 |
| `home` | Beranda, jelajah kategori/area, resep acak | F1 |
| `search` | Pencarian + hasil | F1, F10 |
| `detail` | Detail resep, ganti bahasa, mode masak | F2, F10, F15 |
| `favorite` | Daftar favorit | F3 |
| `shopping` | Daftar belanja, item manual, bagikan | F4, F5, F12 |
| `myrecipe` | Daftar + form resep sendiri | F11 |
| `settings` | Profil, tema, tentang, logout, hapus akun | F8, F9, F14 |
| `core` | Util, Result, DI | semua |
