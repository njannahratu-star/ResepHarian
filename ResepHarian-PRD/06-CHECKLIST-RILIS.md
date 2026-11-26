# 06 — Checklist Rilis Play Store

Berdasarkan riset 3 November 2026. **Periksa ulang di Play Console sebelum rilis** karena kebijakan sering berubah.

- [ ] Akun Play Console (biaya sekali bayar US$25), data identitas akurat, 2-Step Verification aktif
- [ ] Build **AAB**, `targetSdk 36`, Play App Signing aktif
- [ ] **Kunci produksi TheMealDB** (supporter) terpasang; kunci `1` tidak dipakai
- [ ] Kebijakan privasi di URL web yang bisa dibuka, juga ada di dalam app, konsisten dengan Data Safety
- [ ] Form **Data Safety** lengkap (termasuk Firebase/Crashlytics/ML Kit)
- [ ] **Hapus akun** tersedia di app + tautan web permintaan hapus data di Play Console
- [ ] Content rating (IARC), Target audience (dewasa), Ads: **Tidak**
- [ ] App access: sediakan **akun uji** untuk reviewer (app wajib login)
- [ ] Store listing: nama, deskripsi singkat/panjang, ikon 512×512, feature graphic 1024×500, tangkapan layar ponsel
- [ ] Izin minimal, tanpa izin yang tidak dipakai
- [ ] Closed testing sesuai syarat akun (cek jumlah tester dan durasi terbaru di Play Console)
- [ ] Pre-launch report tanpa crash kritis; uji manual di minimal 3 ukuran/versi Android
- [ ] Kredit TheMealDB tampil di app
- [ ] Persyaratan registrasi/verifikasi developer yang berlaku saat itu sudah dipenuhi

**Uji manual sebelum rilis:** offline/online, ganti akun, hapus akun, terjemahan, layar kecil, mode gelap, rotasi layar.

**Draf Data Safety**
| Data | Dikumpulkan | Tujuan | Dibagikan |
|---|---|---|---|
| Email, nama tampilan | Ya | Akun / fungsi aplikasi | Tidak (diproses Firebase sebagai penyedia layanan) |
| Konten pengguna (resep, favorit, belanja) | Ya | Fungsi aplikasi, sinkronisasi | Tidak |
| Log crash, info perangkat | Ya | Analitik crash (Crashlytics) | Tidak |
| Lokasi, kontak, foto, kalender | Tidak | — | — |

Data dienkripsi saat transit; pengguna bisa meminta hapus data lewat **Hapus akun** di app dan tautan web di Play Console. Isian akhir harus mengikuti SDK yang benar-benar dipakai.
