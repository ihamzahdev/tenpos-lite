# Status fitur dan batasan RC

Versi 1.1.7 (belum dirilis publik). Hasil uji perangkat terakhir: 1.1.4 lulus uji
Samsung A04; 1.1.5 crash LazyGrid di Samsung A04, 1.1.6 memperbaikinya dan
1.1.7 menambahkan input qty langsung di checkout; keduanya menunggu uji ulang. Review fitur 1.1.5 berasal dari HP Android 10 RAM 4 GB dan masih perlu
uji ulang di HP fisik.

| Area | Status |
|---|---|
| POS offline / database lokal | Ada; teruji di Samsung A04 (1.1.4) |
| Checkout lunas tunai/QRIS/transfer | Ada; QRIS/Transfer hanya pilihan metode agar cepat |
| Input qty langsung di checkout | Ada di 1.1.7 (ketik angka, mis. 500 pcs; validasi stok/desimal); perlu uji HP |
| Split payment | Ada di 1.1.5; perlu uji HP |
| DP / piutang + pelunasan | Ada di 1.1.5; perlu uji HP |
| Gambar produk + satuan custom | Ada di 1.1.5; gambar dikompres maks 512px JPEG q75 target <=150 KB; perlu uji HP |
| Kasir grid/list | Ada di 1.1.5; perlu uji HP |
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
| Rilis publik | Belum; NO-GO sampai uji perangkat dan persiapan rilis selesai |

Jangan klaim fitur yang belum lulus pengujian sebagai berfungsi penuh.
