# PROGRESS — Daftar Task ResepHarian

Agent: centang task yang sudah **selesai dan lulus semua kriteria**. Kerjakan berurutan dari atas.

Cara memanggil agent: `Baca 00-ATURAN-AGENT.md lalu kerjakan tasks/<nama-file>.md`


## R0 — Persiapan

- [ ] **T-001** Proyek Gradle dan dependensi — `tasks/T-001-proyek-gradle.md` (bergantung: —)
- [ ] **T-002** Tema dan strings dasar — `tasks/T-002-tema-dan-strings.md` (bergantung: T-001)
- [ ] **T-003** Hilt dan fondasi `core` — `tasks/T-003-hilt-dan-core.md` (bergantung: T-002)
- [ ] **T-004** Navigasi dan layar kerangka — `tasks/T-004-navigasi-dan-layar-kerangka.md` (bergantung: T-003)
- [ ] **T-005** [MANUAL] Firebase — `tasks/T-005-firebase-manual.md` (bergantung: T-004)

## R1a — Fondasi Data

- [ ] **T-010** Entity Room dan database — `tasks/T-010-entity-room-dan-database.md` (bergantung: T-003)
- [ ] **T-011** DAO dan tes DAO — `tasks/T-011-dao-dan-tes-dao.md` (bergantung: T-010)
- [ ] **T-012** Retrofit TheMealDB — `tasks/T-012-retrofit-themealdb.md` (bergantung: T-003)
- [ ] **T-013** NameNormalizer — `tasks/T-013-name-normalizer.md` (bergantung: T-003)
- [ ] **T-014** MeasureParser — `tasks/T-014-measure-parser.md` (bergantung: T-003)
- [ ] **T-015** MealMapper — `tasks/T-015-meal-mapper.md` (bergantung: T-010, T-012, T-013)
- [ ] **T-016a** Kamus satuan — `tasks/T-016a-kamus-satuan.md` (bergantung: T-013)
- [ ] **T-016b** Kamus bahan, gelombang 1 — `tasks/T-016b-kamus-bahan-1.md` (bergantung: T-016a)
- [ ] **T-016c** Kamus bahan, gelombang 2 — `tasks/T-016c-kamus-bahan-2.md` (bergantung: T-016b)
- [ ] **T-016d** Kamus bahan, gelombang 3 — `tasks/T-016d-kamus-bahan-3.md` (bergantung: T-016c)
- [ ] **T-017** Model domain dan interface repository — `tasks/T-017-model-domain-dan-interface-repository.md` (bergantung: T-010)
- [ ] **T-018** RecipeRepositoryImpl — `tasks/T-018-recipe-repository.md` (bergantung: T-011, T-015, T-017)

## R1b — Resep

- [ ] **T-020** Komponen status dan pemantau koneksi (F7) — `tasks/T-020-komponen-status-dan-koneksi.md` (bergantung: T-004)
- [ ] **T-021** Use case dan ViewModel pencarian — `tasks/T-021-use-case-dan-viewmodel-pencarian.md` (bergantung: T-018, T-020)
- [ ] **T-022** Layar Beranda (S05) — `tasks/T-022-layar-beranda.md` (bergantung: T-021)
- [ ] **T-023** Layar daftar resep (S06) — `tasks/T-023-layar-daftar-resep.md` (bergantung: T-022)
- [ ] **T-024** Layar detail resep (S07, versi dasar) — `tasks/T-024-layar-detail-resep.md` (bergantung: T-018, T-023)

## R1c — Akun

- [ ] **T-030** AuthDataSource dan AuthRepositoryImpl — `tasks/T-030-auth-data-source-dan-repository.md` (bergantung: T-005, T-017)
- [ ] **T-031** Layar Splash, Login, Daftar, Lupa password (S01–S04) — `tasks/T-031-layar-auth.md` (bergantung: T-030, T-020)
- [ ] **T-032** Login Google — `tasks/T-032-login-google.md` (bergantung: T-031)
- [ ] **T-033** Logout dan hapus akun — `tasks/T-033-logout-dan-hapus-akun.md` (bergantung: T-031, T-011)

## R1d — Favorit dan Belanja

- [ ] **T-040** Favorit (F3) — `tasks/T-040-favorit.md` (bergantung: T-024, T-033)
- [ ] **T-041** Use case tambah resep ke belanja (inti F4) — `tasks/T-041-use-case-tambah-ke-belanja.md` (bergantung: T-013, T-014, T-017, T-011)
- [ ] **T-042** Hapus resep dari belanja dan kelola item — `tasks/T-042-hapus-resep-dan-kelola-item.md` (bergantung: T-041)
- [ ] **T-043** Layar daftar belanja (S10) — `tasks/T-043-layar-daftar-belanja.md` (bergantung: T-042)
- [ ] **T-044** Bagikan daftar belanja (F12) — `tasks/T-044-bagikan-daftar-belanja.md` (bergantung: T-043)
- [ ] **T-045** Tombol "Tambah ke belanja" di detail dan favorit — `tasks/T-045-tombol-tambah-ke-belanja.md` (bergantung: T-041, T-040)

## R1e — Bahasa Indonesia dan Resep Sendiri

- [ ] **T-050** Infrastruktur terjemahan — `tasks/T-050-infrastruktur-terjemahan.md` (bergantung: T-016d, T-011)
- [ ] **T-051** Integrasi terjemahan (cari + detail) — `tasks/T-051-integrasi-terjemahan.md` (bergantung: T-050, T-021, T-024)
- [ ] **T-052** Repository dan validasi resep sendiri — `tasks/T-052-repository-dan-validasi-resep-sendiri.md` (bergantung: T-017, T-013, T-011)
- [ ] **T-053** Layar Resep Saya dan form (S11, S12) — `tasks/T-053-layar-resep-saya-dan-form.md` (bergantung: T-052, T-045)

## R1f — Offline dan Sinkronisasi

- [ ] **T-060** SyncManager: dorong perubahan (push) — `tasks/T-060-sync-push.md` (bergantung: T-040, T-042, T-052, T-005)
- [ ] **T-061** SyncManager: tarik perubahan (pull) dan penggabungan — `tasks/T-061-sync-pull.md` (bergantung: T-060)
- [ ] **T-062** Aturan Firestore [MANUAL sebagian] — `tasks/T-062-aturan-firestore-manual.md` (bergantung: T-060)
- [ ] **T-063** Peringatan logout dan isolasi data — `tasks/T-063-peringatan-logout-dan-isolasi-data.md` (bergantung: T-061, T-033)

## R1g — Rilis Internal

- [ ] **T-070** Profil, Tentang, kredit, dan privasi (S13, S14) — `tasks/T-070-profil-tentang-privasi.md` (bergantung: T-033)
- [ ] **T-071** Tes UI dan tes alur — `tasks/T-071-tes-ui-dan-alur.md` (bergantung: T-053, T-063)
- [ ] **T-072** Pengerasan rilis (hardening) — `tasks/T-072-pengerasan-rilis.md` (bergantung: T-071)
- [ ] **T-073** Dokumen rilis (draf) — `tasks/T-073-dokumen-rilis-draf.md` (bergantung: T-072)

## R2 — Penyempurnaan

- [ ] **T-080** Pengali takaran (F13, Should) — `tasks/T-080-pengali-takaran.md` (bergantung: T-014, T-045)
- [ ] **T-081** Mode gelap (F14, Should) — `tasks/T-081-mode-gelap.md` (bergantung: T-070)
- [ ] **T-082** Mode masak (F15, Should) — `tasks/T-082-mode-masak.md` (bergantung: T-024)

## R3 — Produksi

- [ ] **T-090** [MANUAL] Closed testing dan rilis produksi — `tasks/T-090-rilis-produksi-manual.md` (bergantung: semua task sebelumnya)
