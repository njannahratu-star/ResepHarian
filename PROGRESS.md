# Progress

- [x] T-001: Konfigurasi Gradle, Version Catalog, BuildConfig (`MEALDB_API_KEY`), `.gitignore`, dan verifikasi build `./gradlew assembleDebug`
- [x] T-002: Tema Material 3 (terang dan gelap), strings dasar, dan kerangka MainActivity edge-to-edge
- [x] T-003: Hilt dan fondasi `core` (`ResepHarianApp`, `MainActivity` `@AndroidEntryPoint`, `AppResult`, `AppError`, `DispatcherProvider`, `DispatcherModule`, `AppResultTest`, serta `hilt = "2.60.1"`)
- [x] T-004: Navigasi (`Routes`, `AppNavGraph` + bottom nav 5 tab) dan layar kerangka S01–S14 (`feature/*`, `strings.xml`, ikon vector lokal)
- [x] T-005: Pasang Firebase (Auth, Firestore, Crashlytics, `google-services` `4.6.0`, `firebase-crashlytics` `3.0.8`, serta konfirmasi provider aktif)
- [x] T-010: Entity Room (`RecipeEntity`, `RecipeIngredientEntity`, `FavoriteEntity`, `ShoppingRecipeEntity`, `ShoppingItemEntity`, `ShoppingItemSourceEntity`, `TranslationCacheEntity`), `AppDatabase` v1 (`exportSchema = true`), `DatabaseModule`, dan schema JSON `app/schemas/.../1.json`
- [x] T-011: DAO Room (`RecipeDao`, `FavoriteDao`, `ShoppingDao`, `TranslationCacheDao`), provider DAO di `DatabaseModule`, dan tes instrumen `DaoIntegrationTest`
- [x] T-012: Klien Retrofit TheMealDB (`MealDbApi`, DTO, `NetworkModule`, pemetaan `AppError`, tes MockWebServer)
- [x] T-013: NameNormalizer (`NameNormalizer.normalize`, pengecualian singularisasi, peta alias bahan, dan `NameNormalizerTest`)
- [x] T-014: MeasureParser (`MeasureParser.scale`, format hasil, pengecualian rentang/non-angka, dan `MeasureParserTest`)
- [x] T-015: MealMapper (`MealMapper`, `MappedMeal`, `RecipeSummary` sementara, dan `MealMapperTest`)
- [x] T-016a: Kamus satuan (`dictionary_units_id.json` dan `UnitDictionaryTest`)
- [x] T-016b: Kamus bahan gelombang 1 (`dictionary_ingredients_id.json` 50 entri protein hewani dan `IngredientDictionaryTest`)
- [x] T-016c: Kamus bahan gelombang 2 (`dictionary_ingredients_id.json` total 100 entri sayur, buah, umbi, jamur, kacang-kacangan dan `IngredientDictionaryTest`)
- [x] T-016d: Kamus bahan gelombang 3 (`dictionary_ingredients_id.json` total 150 entri bumbu, rempah, bahan pokok dan `IngredientDictionaryTest`)
- [x] T-017: Model domain murni, 5 interface repository, mapper entity ↔ domain, penggantian `RecipeSummary` sementara, dan `LocalMapperTest`
- [x] T-018: `RecipeRepositoryImpl`, `RepositoryModule`, pembersihan cache awal di `ResepHarianApp`, dan `RecipeRepositoryImplTest`
- [x] T-020: Komponen status (`LoadingView`, `EmptyView`, `ErrorView`, `OfflineBanner`), `ConnectivityObserver`, `ACCESS_NETWORK_STATE`, dan tes string/logika murni
