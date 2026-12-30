# Changelog

## 1.1 (belum dirilis)
- Perbaikan blocker rilis: CI memakai package Android SDK yang benar dan jalan juga untuk Pull Request; workflow rilis signed terpisah dan gagal keras bila secret/APK tidak ada.
- Instalasi baru mulai kosong lewat onboarding; tidak ada PIN bawaan, produk contoh, atau rekening contoh otomatis. Instalasi lama wajib mengganti PIN sekali setelah upgrade, data usaha tetap utuh.
- PIN baru memakai PBKDF2, PIN lemah ditolak, ada lockout setelah salah berulang, dan sesi dikunci setelah aplikasi lama di latar belakang.
- Backup: kata sandi minimal 10 karakter dengan konfirmasi, gambar logo/QRIS/foto nota ikut terenkripsi, restore memvalidasi isi, membuat file pengaman sebelum menimpa, lalu wajib login dengan PIN hasil restore.
- Transaksi: nomor invoice dibuat di dalam transaksi, insert menolak konflik, validasi cart/stok/diskon/tunai di lapisan data, stok manual tercatat sebagai mutasi, void mengembalikan stok dan kas tepat satu kali.
- `versionCode` naik ke 2 dan database migrasi ke versi 8 agar upgrade dari instalasi lama aman.

## 1.0.0-rc-public (2026-12-30)
- Kredit pengembang menjadi **ihamzah & ai agen**.
- Menetapkan namespace dan application ID `com.ihamzah.tenposlite` sebelum publikasi awal.
- Membersihkan konfigurasi proyek contoh dan menambahkan dokumentasi repository publik.
- Menambahkan langkah tes unit di GitHub Actions sebelum menghasilkan APK debug.
- Tidak mengklaim lulus build atau uji perangkat sampai hasil CI tersedia.
