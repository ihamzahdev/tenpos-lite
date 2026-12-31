# Status fitur dan batasan RC

Versi 1.2.0 (persiapan rilis publik, belum dirilis). Versi 1.1.7 sudah diuji
keseluruhan oleh pengembang dan dinilai layak publish; bug berikutnya dipantau
saat operasional nyata. Versi 1.2.0 mengganti branding menjadi by Tenta Reka
Digital, application ID/package menjadi `com.tenpos.lite`, nama APK menjadi
`tenposlite.apk`, dan menambahkan halaman Tentang serta persetujuan legal.
APK signed 1.2.0 belum diuji di HP fisik.

| Area | Status |
|---|---|
| POS offline / database lokal | Ada; teruji di Samsung A04 (1.1.4) |
| Checkout lunas tunai/QRIS/transfer | Ada; QRIS/Transfer hanya pilihan metode agar cepat |
| Input qty langsung di checkout | Ada sejak 1.1.7; termasuk uji keseluruhan yang dinilai layak publish |
| Split payment | Ada sejak 1.1.5; termasuk uji keseluruhan 1.1.7 |
| DP / piutang + pelunasan | Ada sejak 1.1.5; termasuk uji keseluruhan 1.1.7 |
| Gambar produk + satuan custom | Ada sejak 1.1.5; gambar dikompres maks 512px JPEG q75 target <=150 KB |
| Kasir grid/list | Ada sejak 1.1.5; perbaikan crash 1.1.6 termasuk uji keseluruhan 1.1.7 |
| COA piutang/hutang/modal awal | Ada di 1.1.5 |
| Produk terlaris berdasarkan qty | Ada di 1.1.5 |
| OCR nota on-device | Parser nota minimarket satu baris diperbaiki di 1.1.5; foto nota nyata perlu uji ulang |
| Printer Bluetooth | EPPos RPP02 PASS di Samsung A04 (1.1.3/1.1.4); printer lain bergantung kompatibilitas |
| Backup/restore | Backup baru tanpa kata sandi ke file pilihan pengguna (bisa Google Drive pribadi); backup lama terenkripsi tetap bisa dibuka. Restore nyata dari Drive perlu uji |
| Google Drive appDataFolder otomatis | Belum ada (bukan sinkronisasi otomatis) |
| Remote JSON iklan | Belum ada pengambilan aktif |
| AdMob | SDK belum aktif |
| Registrasi email/WhatsApp dalam aplikasi | Belum ada |
| Koneksi Tenta Core | Tidak termasuk produk ini |
| HP Android 8 / RAM 2 GB sungguhan | Belum teruji di perangkat fisik |
| APK release bertanda tangan (R8) | Belum diproduksi/diuji |
| Tentang, Syarat Penggunaan, Kebijakan Privasi | Ada di 1.2.0; dokumen terbaca offline, persetujuan setup satu checkbox |
| Laporan bug anonim | Ketentuan dan pilihan mematikan ada; pengiriman ke server belum diaktifkan |
| Rilis publik | Belum; menunggu signed APK diuji fisik, workflow rilis diperbarui, lisensi dipilih, lalu izin merge/release |

Jangan klaim fitur yang belum lulus pengujian sebagai berfungsi penuh.
