# TenPOS Lite

**Aplikasi kasir Android gratis, offline-first untuk UMKM.**

Dikembangkan oleh **ihamzah & ai agen**. TenPOS Lite adalah aplikasi mandiri yang berjalan secara lokal, tanpa server Tenta Core untuk transaksi sehari-hari.

> **Status: Release Candidate (source).** CI hijau untuk build debug, tetapi uji HP fisik Samsung A04 Android 14 tetap crash saat aplikasi dibuka pada instal bersih, termasuk setelah perbaikan ringan 1.1.1. Akar crash ditemukan dari log perangkat: `ClassNotFoundException` untuk `MainActivity` karena source Kotlin di `app/src/main/com/...` tidak terdaftar sebagai source set AGP, sehingga kelas aplikasi tidak masuk DEX meski CI hijau. Versi 1.1.3 mendaftarkan source set itu secara eksplisit dan menggabungkan build diagnostik startup; belum terbukti sembuh sebelum artifact-nya diuji ulang di A04. Jangan sebut versi ini stabil sebelum uji HP fisik dan kasir lulus.

## Persyaratan perangkat

- **Android 8.0 atau lebih baru**, ditargetkan tetap ringan untuk HP lama **RAM 2 GB**.
- Transaksi kasir berjalan offline. OCR nota memakai model ML Kit unbundled dari Google Play Services: model diminta saat pertama memakai OCR dan perlu diunduh sekali (butuh internet), sesudah itu pemindaian berjalan di perangkat. Input manual tetap bisa dipakai bila model belum terunduh.

## Fitur utama

- Transaksi kasir, katalog produk, diskon, dan metode pembayaran lokal.
- Pengelolaan stok, ringkasan keuangan, serta laporan laba-rugi.
- Pemindaian nota melalui OCR ML Kit unbundled (model diunduh sekali lewat Google Play Services, lalu berjalan di perangkat); input manual selalu tersedia.
- Backup/restore terenkripsi melalui pemilih berkas Android (*Storage Access Framework*); penyimpanan Drive dapat dipilih apabila tersedia di perangkat. Bukan sinkronisasi otomatis ke Google Drive.
- Dukungan cetak ke printer Bluetooth ESC/POS, bergantung kompatibilitas printer/perangkat.
- Instalasi baru mulai kosong lewat onboarding: Owner membuat PIN sendiri, tidak ada PIN bawaan dan tidak ada produk/rekening contoh yang terpasang otomatis. Produk contoh berlabel [Contoh] hanya dimuat bila dipilih.
- Slot promosi internal: **konfigurasi JSON masih contoh lokal**. Pengambilan konfigurasi jarak jauh dan SDK AdMob belum diimplementasikan.

## Unduh APK

Tautan resmi Lynk.id akan ditambahkan setelah APK release ditandatangani, lulus pengujian, dan halaman distribusi siap. **Jangan mengunduh APK dari pihak yang tidak dipercaya.**

## Build dari source

1. Instal JDK 17 atau versi yang kompatibel dengan AGP yang dipakai, beserta Android SDK. Alternatif: jalankan **GitHub Actions**.
2. Buka tab **Actions → CI TenPOS Lite → Run workflow**, push ke `main`, atau buka Pull Request ke `main`. CI menjalankan unit test dan build APK debug.
3. Setelah workflow sukses, unduh artifact `TenPOS-Lite-debug` untuk pengujian internal saja.
4. Signed release memakai workflow terpisah **Release TenPOS Lite (signed APK)** dan membutuhkan empat GitHub Actions Secrets. Workflow rilis gagal bila secret atau APK signed tidak ada. Lihat [Panduan build dan distribusi](BUILD_APK_DAN_DISTRIBUSI.md).

**Application ID:** `com.ihamzah.tenposlite` (tetapkan sebelum distribusi pertama dan jangan diganti setelah pengguna memasang APK).

## Privasi dan distribusi

Transaksi beroperasi secara lokal. Pengumpulan email/nomor WhatsApp untuk unduhan dan pemasaran, jika diterapkan melalui Lynk.id, harus menggunakan informasi privasi dan pilihan persetujuan yang jelas. Jangan gunakan daftar pelanggan yang tersimpan di POS untuk promosi tanpa dasar dan persetujuan yang sesuai.

Dokumentasi: [panduan build](BUILD_APK_DAN_DISTRIBUSI.md) · [status fitur](docs/STATUS_FITUR.md) · [keamanan](SECURITY.md).

## Hak cipta dan lisensi

Copyright © 2026 ihamzah & ai agen. Source tersedia untuk dilihat di repository publik. **Belum ada lisensi penggunaan ulang**; izin menyalin, memodifikasi, dan mendistribusikan kode tidak diberikan otomatis hanya karena repository bersifat Public. Lisensi open-source dapat dipilih setelah kepemilikan dan hak atas seluruh komponen terverifikasi.
