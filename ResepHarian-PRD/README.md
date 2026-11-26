# ResepHarian — Paket PRD untuk Agent AI

Paket ini adalah PRD ResepHarian (Android, Kotlin, Compose) yang **dipecah menjadi file-file kecil** supaya agent tidak kelebihan beban konteks. Satu task = satu file = satu giliran kerja.

## Isi folder

| File / folder | Fungsi |
|---|---|
| `00-ATURAN-AGENT.md` | **Aturan wajib** agent. Dibaca di awal setiap sesi |
| `01-PRODUK.md` | Ringkasan produk, fitur, prioritas, di luar cakupan |
| `02-STACK-DAN-STRUKTUR.md` | Stack tetap, SDK, struktur folder proyek |
| `03-MODEL-DATA.md` | Tabel Room, struktur Firestore, endpoint TheMealDB |
| `04-ATURAN-BISNIS.md` | Aturan bisnis BR-01..BR-29 dan validasi input |
| `05-LAYAR-NAVIGASI.md` | Daftar layar S01..S14 dan aturan navigasi |
| `06-CHECKLIST-RILIS.md` | Checklist Play Store |
| `07-KEPUTUSAN-TERBUKA.md` | Pertanyaan yang butuh jawaban user |
| `PROGRESS.md` | Daftar centang semua task (diperbarui agent) |
| `tasks/` | **Satu file per task** (T-001 s.d. T-090) |

## Cara memakai (untuk user)

1. Taruh folder ini di dalam proyek (mis. `ResepHarian/docs/prd/`) atau lampirkan ke agent.
2. Mulai sesi baru, kirim prompt ini:

```
Baca 00-ATURAN-AGENT.md sampai habis. Lalu kerjakan tasks/T-001-proyek-gradle.md.
Jangan buka file task lain. Ikuti format laporan di aturan.
```

3. Setelah agent mengirim laporan dan berhenti, periksa hasilnya. Jika baik, kirim:

```
Lanjut. Kerjakan tasks/T-002-tema-dan-strings.md.
```

4. Jika sesi agent sudah panjang atau agent mulai melanggar aturan, **buka sesi baru** dan kirim prompt yang sama dengan task berikutnya. Status ada di `PROGRESS.md`.

## Prinsip desain paket ini
- Task kecil dan atomik, tiap task punya kriteria **"Selesai bila"** yang bisa dicek lulus/gagal.
- Tiap task menyebut file acuan yang **perlu** dibaca, agent tidak perlu membaca semuanya.
- Urutan pengerjaan mengikuti nomor task (lihat `PROGRESS.md`). Task bertanda **[MANUAL]** membutuhkan tindakan user.
