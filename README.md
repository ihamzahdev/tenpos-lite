# TenPOS Lite

**Aplikasi kasir Android gratis, offline-first untuk UMKM.**

Dikembangkan oleh **ihamzah & ai agen**. TenPOS Lite adalah aplikasi mandiri yang berjalan secara lokal, tanpa server Tenta Core untuk transaksi sehari-hari.

> **Status: Release Candidate (source), belum rilis publik.** Versi 1.1.4 **lulus uji di Samsung A04** (setup usaha, printer Bluetooth EPPos RPP02, cetak otomatis, dan perbaikan feedback 1.1.3). Versi 1.1.5 mengerjakan review berikutnya di HP Android 10 RAM 4 GB: gambar produk, satuan custom, tampilan kasir grid/list, split payment, DP/piutang, COA modal awal/hutang/piutang, produk terlaris berdasarkan qty, perbaikan OCR nota minimarket satu baris, kontras tombol pilihan, menu Data Contoh hanya di onboarding, dan icon launcher yang tidak terpotong. Versi 1.1.5 crash di Samsung A04 saat membuka kasir (LazyVerticalGrid); versi 1.1.6 memperbaikinya dan menunggu uji ulang di HP fisik, belum dinyatakan sembuh. Versi 1.1.7 menambahkan input qty langsung di checkout agar pesanan besar (mis. 500 pcs) tidak perlu menekan tombol + berulang. Dukungan HP Android 8/RAM 2 GB sungguhan, OCR foto nota nyata, restore nyata, dan APK release bertanda tangan belum terbukti penuh.

## Persyaratan perangkat

- **Android 8.0 atau lebih baru**, ditargetkan tetap ringan untuk HP lama **RAM 2 GB**.
- Transaksi kasir berjalan offline. OCR nota memakai model ML Kit unbundled dari Google Play Services: model diminta saat pertama memakai OCR dan perlu diunduh sekali (butuh internet), sesudah itu pemindaian berjalan di perangkat. Input manual tetap bisa dipakai bila model belum terunduh.

## Fitur utama

- Transaksi kasir, katalog produk, diskon, dan metode pembayaran lokal: lunas tunai/QRIS/transfer, **split payment** (beberapa metode dalam satu transaksi), dan **DP** (bayar sebagian, sisa tercatat piutang dan bisa dilunasi dari riwayat).
- Gambar produk dari galeri (disalin terkompresi ke penyimpanan internal (maks 512px, target <=150 KB per gambar agar hemat ruang dan backup tidak membengkak), tampil offline di kasir grid/list dan kelola produk, ikut backup/restore) dan satuan produk yang bisa ditambah/dihapus (satuan bawaan tetap ada; satuan yang masih dipakai produk tidak bisa dihapus).
- COA bawaan termasuk **Piutang Usaha, Hutang Usaha, dan Modal Awal Pemilik**; sisa DP tampil sebagai piutang. Produk terlaris diurutkan berdasarkan **qty terjual terbanyak**.
- Pengelolaan stok, ringkasan keuangan, serta laporan laba-rugi.
- Pemindaian nota melalui OCR ML Kit unbundled (model diunduh sekali lewat Google Play Services, lalu berjalan di perangkat); input manual selalu tersedia.
- Backup/restore melalui pemilih berkas Android (*Storage Access Framework*), sehingga pengguna bisa menyimpan file cadangan JSON ke Google Drive pribadinya. Backup baru tidak memakai kata sandi dan tidak membawa PIN/hash PIN; setelah restore pengguna membuat PIN baru. File cadangan lama yang terenkripsi (`.posbackup`) tetap bisa dibuka dengan kata sandinya. Ini bukan sinkronisasi otomatis ke Google Drive, dan file cadangan berisi data usaha sehingga jangan dibagikan ke orang lain.
- Checkout QRIS dan Transfer hanya pilihan metode pembayaran agar transaksi cepat selesai: tanpa gambar QRIS, nomor rekening, atau checklist penerimaan di layar checkout. Data QRIS/rekening di pengaturan tetap bisa disimpan untuk kebutuhan lain.
- Dukungan cetak ke printer Bluetooth ESC/POS, bergantung kompatibilitas printer/perangkat.
- Instalasi baru mulai kosong lewat onboarding: pengguna memilih usaha dijalankan sendiri (mode solo, cukup PIN pemilik) atau ada kasir/karyawan (mode tim, PIN Owner dan PIN Kasir). PIN bebas 4-6 digit, boleh mudah diingat, tetapi PIN Owner dan PIN Kasir tidak boleh sama agar peran bisa dibedakan. Tidak ada PIN bawaan dan tidak ada produk/rekening contoh yang terpasang otomatis. Produk contoh berlabel [Contoh] hanya ditawarkan saat setup awal/onboarding dan tidak dimuat otomatis; tidak ada menu Data Contoh di Manajemen. Pengguna lama yang sudah terlanjur punya data contoh tetap bisa menghapusnya dari Pengaturan Toko selama data contoh masih ada.
- Slot promosi internal: **konfigurasi JSON masih contoh lokal**. Pengambilan konfigurasi jarak jauh dan SDK AdMob belum diimplementasikan.

## Tampilan aplikasi

Screenshot dari pengujian di HP Android 10 (data contoh/demo):

| | | |
|---|---|---|
| ![Login](docs/screenshots/01-login.jpg)<br>Masuk sebagai Kasir atau Owner dengan PIN | ![Kasir](docs/screenshots/02-kasir.jpg)<br>Kasir: grid produk per kategori, penjualan hari ini | ![Checkout](docs/screenshots/03-checkout.jpg)<br>Checkout: diskon, Tunai/QRIS/Transfer, kembalian, pelanggan opsional |
| ![Keuangan](docs/screenshots/04-keuangan.jpg)<br>Keuangan: saldo kas tunai & QRIS/transfer, scan nota, arus kas | ![Ringkasan](docs/screenshots/05-ringkasan.jpg)<br>Ringkasan: grafik penjualan vs pengeluaran, produk terlaris, ekspor | ![Laba Rugi](docs/screenshots/06-laba-rugi.jpg)<br>Laba Rugi mode HPP Produk |
| ![Manajemen](docs/screenshots/07-manajemen.jpg)<br>Manajemen: produk, stok, pelanggan, printer, cadangan data | ![Produk](docs/screenshots/08-produk.jpg)<br>Kelola Produk & Kategori | ![Stok](docs/screenshots/09-stok.jpg)<br>Stok & koreksi stok |
| ![Pelanggan](docs/screenshots/10-pelanggan.jpg)<br>Pelanggan: tambah manual atau impor kontak | ![Backup](docs/screenshots/11-backup.jpg)<br>Cadangkan & pulihkan ke Google Drive pribadi | ![Printer](docs/screenshots/12-printer.jpg)<br>Printer & struk Bluetooth 58/80mm |
| ![Pengaturan PIN](docs/screenshots/13-pengaturan-pin.jpg)<br>Akun & PIN lokal mode tim Owner & Kasir | | |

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
