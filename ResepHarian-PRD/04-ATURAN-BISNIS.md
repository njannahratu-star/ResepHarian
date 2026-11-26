# 04 — Aturan Bisnis dan Validasi

## Akun dan data
- **BR-01** Login wajib sebelum Beranda; satu akun email/Google = satu pengguna (tanpa mode tamu).
- **BR-02** Data pengguna (favorit, belanja, resep sendiri) dipisah per `uid`.
- **BR-03** Logout menghapus data pengguna lokal (sudah tersinkron). Jika ada perubahan belum tersinkron, tampilkan peringatan dulu.
- **BR-04** Hapus akun permanen: konfirmasi + login ulang; hapus data Firestore, akun Auth, lalu data lokal.
- **BR-05** Email sudah terdaftar dengan provider lain (mis. Google): arahkan masuk dengan provider itu.

## Pencarian dan resep
- **BR-06** Kata kunci: trim, minimal 2 karakter, debounce 400 ms.
- **BR-07** Kata kunci Indonesia diterjemahkan ke Inggris sebelum ke API: kamus lokal → ML Kit → kata asli jika gagal.
- **BR-08** `meals: null` = hasil kosong, bukan error.
- **BR-09** Identitas resep: `api:{idMeal}` / `user:{uuid}`.
- **BR-10** Resep API yang pernah dibuka/difavoritkan disimpan di Room (snapshot) agar bisa dibuka offline. Cache non-favorit kedaluwarsa 7 hari.
- **BR-11** Bahan dari `strIngredient1..20` + `strMeasure1..20`; pasangan bernama kosong dibuang.

## Daftar belanja (opsi A)
- **BR-12** `nameKey` = nama bahan **asli (Inggris)**: huruf kecil, trim, hapus tanda baca, rapikan spasi, jamak sederhana jadi tunggal, plus peta alias kecil. Bahan resep sendiri memakai nama yang diketik dengan aturan sama.
- **BR-13** `nameKey` sama digabung jadi **satu item**. Takaran **apa adanya**, dipisah ` + ` menurut urutan penambahan, **tanpa dijumlahkan**. Contoh: `Bawang putih: 2 siung + 1 tsp`.
- **BR-14** Takaran kosong tampil `secukupnya`. Takaran persis sama dari dua resep tetap ditulis dua kali.
- **BR-15** Resep yang sama tidak ditambahkan dua kali; tampilkan info "sudah ada di daftar belanja".
- **BR-16** Menghapus resep dari daftar menghapus kontribusi takarannya; item tanpa sumber sama sekali ikut terhapus (sumber manual dihitung sebagai sumber).
- **BR-17** Satu daftar belanja aktif per pengguna.
- **BR-18** Item manual: nama 1–60 karakter, takaran opsional maks 30. `nameKey` sama dengan item ada → digabung (BR-13).
- **BR-19** Centang berlaku per item gabungan. Menghapus item menghapus semua sumbernya.
- **BR-20** Pengali hanya mengubah takaran yang diawali angka/pecahan sederhana (`1`, `1/2`, `1 1/2`, `0.5`); selain itu apa adanya.
- **BR-21** Teks bagikan: judul, tanggal, dan hanya item **belum dicentang**, satu baris per item `- Nama: takaran`.

## Resep sendiri
- **BR-22** Privat (hanya pemilik).
- **BR-23** Judul 3–80 karakter, bahan 1–40 (nama 1–60), langkah 1–30 (maks 500 karakter per langkah).

## Terjemahan
- **BR-24** Default tampilan Indonesia. Hasil disimpan di `translation_cache`. Pengguna bisa beralih ke teks asli per resep.
- **BR-25** Model ML Kit belum ada + offline: tampilkan teks asli (EN) dengan banner info; jangan gagal total.
- **BR-26** Nama bahan lewat kamus lokal dulu; satuan lewat kamus satuan; sisanya ML Kit.

## Sinkronisasi dan lain-lain
- **BR-27** *Last-write-wins* berdasarkan `updatedAt`; penghapusan memakai tombstone `isDeleted`.
- **BR-28** Kredit "Data resep oleh TheMealDB" tampil di Tentang dan di detail resep sumber API.
- **BR-29** Timeout jaringan 15 detik; percobaan ulang otomatis maksimal 2 kali.

## Validasi input
| Field | Aturan | Pesan |
|---|---|---|
| Email | Format valid | "Format email tidak valid" |
| Password | Min 8 karakter | "Password minimal 8 karakter" |
| Nama tampilan | 2–50 | "Nama 2–50 karakter" |
| Kata kunci cari | ≥ 2 setelah trim | (tombol cari nonaktif) |
| Judul resep | 3–80 | "Judul 3–80 karakter" |
| Nama bahan | 1–60 | "Nama bahan wajib diisi" |
| Takaran manual | ≤ 30 | "Takaran terlalu panjang" |
| Langkah | 1–500 per langkah | "Langkah wajib diisi" |

## Penanganan error (ringkas)
| Kondisi | Perilaku |
|---|---|
| Tanpa internet | Banner "Anda sedang offline"; tampilkan data Room; fitur butuh jaringan menampilkan pesan jelas |
| Timeout / 5xx API | "Gagal memuat" + tombol **Coba lagi**; cache tetap tampil bila ada |
| API `meals: null` | "Resep tidak ditemukan", bukan error |
| Gagal Firebase Auth | Pesan spesifik (email dipakai, password salah, akun beda provider) |
| Gagal sinkronisasi | Diulang otomatis (backoff); tidak memblokir UI |
| Model terjemahan belum ada | Teks asli + banner (BR-25) |
| Gambar gagal dimuat | Placeholder |
| Penyimpanan penuh | Pesan gagal simpan, tidak crash |
