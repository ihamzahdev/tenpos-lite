# TenPOS Lite

**Aplikasi kasir Android gratis, offline-first untuk UMKM.**

Dikembangkan oleh **Tenta Reka Digital**. TenPOS Lite adalah aplikasi mandiri yang berjalan secara lokal, tanpa server Tenta Core untuk transaksi sehari-hari.

> **Status: persiapan rilis 1.2.0.** Versi 1.1.7 sudah diuji keseluruhan oleh pengembang dan dinilai layak publish; bug berikutnya dipantau saat operasional nyata. Rilis publik 1.2.0 menunggu APK signed diuji di HP fisik, workflow rilis diperbarui, dan lisensi kode dipilih. Jangan mengunduh APK dari pihak yang tidak dipercaya.

## Persyaratan perangkat

- **Android 8.0 atau lebih baru**, ditargetkan tetap ringan untuk HP lama **RAM 2 GB**.
- Transaksi kasir berjalan offline. OCR nota memakai model ML Kit unbundled dari Google Play Services: model diminta saat pertama memakai OCR dan perlu diunduh sekali (butuh internet), sesudah itu pemindaian berjalan di perangkat. Input manual tetap bisa dipakai bila model belum terunduh.

## Fitur utama

- Transaksi kasir, katalog produk, diskon, dan metode pembayaran lokal: lunas tunai/QRIS/transfer, **split payment**, dan **DP** dengan sisa piutang yang bisa dilunasi dari riwayat.
- Input qty langsung di checkout untuk pesanan besar, misalnya 500 pcs, dengan validasi stok dan satuan desimal.
- Gambar produk dari galeri yang disalin terkompresi ke penyimpanan internal, tampil offline, dan ikut backup/restore.
- Satuan produk yang bisa ditambah/dihapus; satuan bawaan tetap ada dan satuan yang masih dipakai produk tidak bisa dihapus.
- Pengelolaan stok, ringkasan keuangan, laporan laba-rugi, COA piutang/hutang/modal awal, dan produk terlaris berdasarkan qty terjual.
- Pemindaian nota melalui OCR ML Kit unbundled; input manual selalu tersedia.
- Backup/restore melalui pemilih berkas Android, sehingga pengguna bisa menyimpan file cadangan JSON ke Google Drive pribadinya. Backup baru tidak membawa PIN/hash PIN; setelah restore pengguna membuat PIN baru. File cadangan lama yang terenkripsi (`.posbackup`) tetap bisa dibuka dengan kata sandinya. Ini bukan sinkronisasi otomatis ke Google Drive.
- Checkout QRIS dan Transfer hanya pilihan metode pembayaran agar transaksi cepat selesai.
- Dukungan cetak ke printer Bluetooth ESC/POS, bergantung kompatibilitas printer/perangkat.
- Instalasi baru mulai kosong lewat onboarding mode solo atau tim. Setup awal memuat satu persetujuan Syarat Penggunaan dan Kebijakan Privasi, termasuk ketentuan laporan bug anonim berupa data teknis terbatas. Detail dokumen dapat dibaca offline di **Manajemen → Perangkat & Sistem → Tentang TenPOS Lite**.
- Slot promosi internal masih berupa konfigurasi JSON contoh lokal. Pengambilan konfigurasi jarak jauh, pengiriman laporan bug ke server, dan SDK AdMob belum diaktifkan.

## Unduh APK

APK rilis resmi bernama **`tenposlite.apk`** dan hanya diterbitkan setelah ditandatangani dengan kunci rilis Tenta Reka Digital serta diuji di HP fisik. Tautan unduh resmi akan dicantumkan di halaman rilis dan website setelah gate publish selesai.

**Application ID:** `com.tenpos.lite`

Karena application ID berubah sebelum rilis publik pertama, instalasi uji lama dengan identitas aplikasi sebelumnya dianggap aplikasi berbeda oleh Android dan datanya tidak terbawa otomatis. Gunakan backup/restore bila data uji lama perlu dipindahkan.

## Build dari source

1. Instal JDK 17 atau versi yang kompatibel dengan AGP yang dipakai, beserta Android SDK. Alternatif: jalankan **GitHub Actions**.
2. CI menjalankan unit test dan build APK uji internal bernama `tenposlite.apk`. APK uji internal bukan rilis resmi.
3. Signed release memakai workflow terpisah **Release TenPOS Lite (signed APK)** dan membutuhkan empat GitHub Actions Secrets. Workflow rilis harus gagal bila secret atau APK signed tidak ada. Lihat [Panduan build dan distribusi](BUILD_APK_DAN_DISTRIBUSI.md).

## Privasi, syarat, dan dukungan

- [Syarat Penggunaan](TERMS.md)
- [Kebijakan Privasi](PRIVACY.md)
- [Kebijakan keamanan](SECURITY.md)
- Website: https://tenta.biz.id
- Email dukungan: support@tenta.biz.id
- Instagram: https://www.instagram.com/tentabiz

Transaksi dan data usaha beroperasi secara lokal. Jangan gunakan daftar pelanggan yang tersimpan di POS untuk promosi tanpa dasar dan persetujuan yang sesuai.

## Hak cipta dan lisensi

Copyright © 2026 Tenta Reka Digital. Source tersedia untuk dilihat di repository publik. **Lisensi penggunaan ulang belum dipilih**; izin menyalin, memodifikasi, dan mendistribusikan kode tidak diberikan otomatis hanya karena repository bersifat Public. Nama, logo, dan identitas TenPOS Lite/Tenta tidak termasuk lisensi kode kecuali dinyatakan lain secara tertulis.
