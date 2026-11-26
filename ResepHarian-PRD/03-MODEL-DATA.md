# 03 — Model Data

## Pembagian penyimpanan
| Penyimpanan | Isi | Peran |
|---|---|---|
| Room (SQLite) | Resep, bahan, favorit, daftar belanja, cache terjemahan | Sumber data utama UI (offline-first) |
| Cloud Firestore | Favorit, resep sendiri, daftar belanja | Cadangan + sinkron antar perangkat |
| Firebase Auth | Identitas dan sesi | Login |
| DataStore | `themeMode` (SYSTEM/LIGHT/DARK), `displayLanguage` (ID/EN, default ID), `lastPullTimestamp` per uid | Pengaturan lokal |

## Kolom sinkron
Semua tabel milik pengguna (`recipe`, `favorite`, `shopping_recipe`, `shopping_item`) punya: `uid TEXT`, `updatedAt INTEGER` (ms), `isDeleted INTEGER DEFAULT 0`, `syncState INTEGER DEFAULT 0` (0 = tersinkron, 1 = tertunda). Tabel `shopping_item_source` dan `translation_cache` **tidak** punya kolom sinkron.

## Tabel Room
| Tabel | Kolom dan constraint |
|---|---|
| `recipe` | `recipeKey` TEXT PK (`api:{idMeal}` / `user:{uuid}`); `source` (`API`/`USER`) NOT NULL; `externalId`; `ownerUid`; `title` NOT NULL (teks asli); `originalLang` (`en`/`id`) NOT NULL; `titleId` (terjemahan; = title jika `originalLang=id`); `category`, `area`, `tags`; `instructions` NOT NULL (langkah dipisah `\n`); `instructionsId`; `thumbUrl`, `youtubeUrl`, `sourceUrl`; `fetchedAt` INTEGER |
| `recipe_ingredient` | `id` INTEGER PK autoincrement; `recipeKey` FK→recipe ON DELETE CASCADE + INDEX; `position` NOT NULL; `name` NOT NULL (asli); `nameKey` NOT NULL (hasil normalisasi BR-12) + INDEX; `nameId`; `measure` NOT NULL DEFAULT ''; `measureId` |
| `favorite` | PK (`uid`,`recipeKey`); FK `recipeKey`→recipe; `createdAt` |
| `shopping_recipe` | `id` TEXT PK (uuid); `uid`; `recipeKey` FK→recipe; `multiplier` REAL DEFAULT 1.0; `addedAt`; **UNIQUE(`uid`,`recipeKey`)** |
| `shopping_item` | `id` TEXT PK (uuid); `uid`; `nameKey` NOT NULL; `displayName` NOT NULL; `isChecked` INTEGER DEFAULT 0; `createdAt`; **UNIQUE(`uid`,`nameKey`)** |
| `shopping_item_source` | `id` TEXT PK; `itemId` FK→shopping_item ON DELETE CASCADE; `shoppingRecipeId` FK→shopping_recipe ON DELETE CASCADE, **NULL = item manual**; `measureText` NOT NULL DEFAULT ''; `addedAt` INTEGER |
| `translation_cache` | `key` TEXT PK (hash dari `pasangan_bahasa + teks`); `sourceText`; `translatedText`; `createdAt` |

Relasi: USER adalah entitas logis (data di Firebase Auth/Firestore; Room hanya memakai `uid`). `translation_cache` berdiri sendiri.

## Struktur Firestore
```
users/{uid}                          -> displayName, email, createdAt
users/{uid}/favorites/{recipeKey}    -> createdAt, updatedAt, isDeleted, snapshot ringkas (title, thumbUrl)
users/{uid}/recipes/{recipeKey}      -> resep sendiri (bahan tertanam sebagai array), updatedAt, isDeleted
users/{uid}/shoppingRecipes/{id}     -> recipeKey, multiplier, updatedAt, isDeleted
users/{uid}/shoppingItems/{id}       -> nameKey, displayName, isChecked, sources[], updatedAt, isDeleted
```
Terjemahan **tidak** disinkronkan.

## TheMealDB
Base URL: `https://www.themealdb.com/api/json/v1/{KEY}/`. Kunci dari `BuildConfig.MEALDB_API_KEY` (dari `local.properties`; default dev `1`).

| Endpoint | Kegunaan |
|---|---|
| `search.php?s=` | Cari (respons penuh) |
| `lookup.php?i=` | Detail by id |
| `random.php` | Resep acak |
| `categories.php` | Daftar kategori |
| `list.php?a=list` | Daftar area |
| `filter.php?c=` / `filter.php?a=` | Ringkasan (`idMeal`, `strMeal`, `strMealThumb`) |

Pemetaan: `idMeal`→`externalId`+`recipeKey`; `strMeal`→`title`; `strCategory/strArea/strTags`→`category/area/tags`; `strInstructions`→`instructions`; `strMealThumb`→`thumbUrl`; `strYoutube/strSource`→`youtubeUrl/sourceUrl`; `strIngredient1..20` + `strMeasure1..20`→baris `recipe_ingredient`. Field `meals` bisa `null`.
