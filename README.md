# TenPOS Lite

**Aplikasi kasir Android gratis, offline-first untuk UMKM.**

Dikembangkan oleh **ihamzah & ai agen**. TenPOS Lite adalah aplikasi mandiri yang berjalan secara lokal, tanpa server Tenta Core untuk transaksi sehari-hari.

> **Status: Release Candidate (source), belum rilis publik.** Versi 1.1.3 sudah diuji di Samsung A04 Android 14: aplikasi berjalan lancar, setup usaha bagus, printer Bluetooth EPPos RPP02 PASS, dan cetak otomatis PASS. Versi 1.1.4 memperbaiki feedback uji tersebut (setup awal muncul lagi setelah aplikasi dibuka ulang, hitungan penjualan hari ini, backup tanpa kata sandi, checkout QRIS/Transfer lebih cepat, mode solo/tim, dan PIN bebas) dan masih perlu diuji ulang di HP fisik sebelum disebut stabil. Dukungan HP Android 8/RAM 2 GB sungguhan, OCR, restore nyata, dan APK release bertanda tangan belum terbukti penuh.

## Persyaratan perangkat

- **Android 8.0 atau lebih baru**, ditargetkan tetap ringan untuk HP lama **RAM 2 GB**.
- Transaksi kasir berjalan offline. OCR nota memakai model ML Kit unbundled dari Google Play Services: model diminta saat pertama memakai OCR dan perlu diunduh sekali (butuh internet), sesudah itu pemindaian berjalan di perangkat. Input manual tetap bisa dipakai bila model belum terunduh.

## Fitur utama

- Transaksi kasir, katalog produk, diskon, dan metode pembayaran lokal.
- Pengelolaan stok, ringkasan keuangan, serta laporan laba-rugi.
- Pemindaian nota melalui OCR ML Kit unbundled (model diunduh sekali lewat Google Play Services, lalu berjalan di perangkat); input manual selalu tersedia.
- Backup/restore melalui pemilih berkas Android (*Storage Access Framework*), sehingga pengguna bisa menyimpan file cadangan JSON ke Google Drive pribadinya. Backup baru tidak memakai kata sandi dan tidak membawa PIN/hash PIN; setelah restore pengguna membuat PIN baru. File cadangan lama yang terenkripsi (`.posbackup`) tetap bisa dibuka dengan kata sandinya. Ini bukan sinkronisasi otomatis ke Google Drive, dan file cadangan berisi data usaha sehingga jangan dibagikan ke orang lain.
- Checkout QRIS dan Transfer hanya pilihan metode pembayaran agar transaksi cepat selesai: tanpa gambar QRIS, nomor rekening, atau checklist penerimaan di layar checkout. Data QRIS/rekening di pengaturan tetap bisa disimpan untuk kebutuhan lain.
- Dukungan cetak ke printer Bluetooth ESC/POS, bergantung kompatibilitas printer/perangkat.
- Instalasi baru mulai kosong lewat onboarding: pengguna memilih usaha dijalankan sendiri (mode solo, cukup PIN pemilik) atau ada kasir/karyawan (mode tim, PIN Owner dan PIN Kasir). PIN bebas 4-6 digit, boleh mudah diingat, tetapi PIN Owner dan PIN Kasir tidak boleh sama agar peran bisa dibedakan. Tidak ada PIN bawaan dan tidak ada produk/rekening contoh yang terpasang otomatis. Produk contoh berlabel [Contoh] hanya dimuat bila dipilih.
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
