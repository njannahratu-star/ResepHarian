# 07 — Keputusan Terbuka (butuh jawaban user)

| # | Pertanyaan | Default bila tidak dijawab | Dibutuhkan di |
|---|---|---|---|
| 1 | Nama paket final | `com.resepharian.app` | T-001 |
| 2 | URL kebijakan privasi (mis. GitHub Pages / Google Sites) | Ditandai "BELUM FINAL" | T-070 |
| 3 | Siapa membeli kunci supporter TheMealDB dan kapan | Dibeli sebelum T-090 | T-072, T-090 |
| 4 | Akun Play Console personal atau organisasi | Personal (syarat closed testing lebih ketat) | T-090 |
| 5 | Perlu daftar resep Indonesia bawaan buatan sendiri? (TheMealDB kemungkinan kurang masakan Indonesia) | Tidak untuk v1.0; user bisa menulis resep sendiri (F11) | Setelah R1e |

## Asumsi yang berlaku
Login wajib tanpa mode tamu; metode login email + Google; satu daftar belanja aktif per pengguna; takaran tidak dijumlahkan; teks bagikan hanya item belum dicentang; `minSdk 26`; resep sendiri tanpa foto; cakupan unit test ≥ 70% untuk domain dan util; kamus bahan ±200 entri dibuat manual; tanpa iklan dan pembayaran.
