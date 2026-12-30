# Changelog

## 1.1.3 (belum dirilis)
- Akar crash startup ditemukan dari log Samsung A04: `ClassNotFoundException: com.ihamzah.tenposlite.MainActivity`. Source Kotlin berada di `app/src/main/com/...` dan test di `app/src/test/com/...`, bukan folder `java/`/`kotlin/` bawaan AGP, sehingga build/CI hijau tanpa mengompilasi kelas aplikasi ke DEX.
- `app/build.gradle.kts` kini mendaftarkan source set main/test/androidTest secara eksplisit ke root paket yang ada, dan ada test penjaga yang memastikan `MainActivity` serta kelas inti benar-benar ada di classpath. Layout folder nonstandar dipertahankan agar perbaikan satu commit bersih; pemindahan ke `java/com/...` bisa menyusul terpisah.
- Build diagnostik startup 1.1.2 digabungkan ke versi ini. `versionCode` naik ke 5.
- Minimum diturunkan ke **Android 8.0 (minSdk 26)**, tetap ditargetkan ringan untuk RAM 2 GB. Izin Bluetooth disesuaikan: Android 8-11 memakai `BLUETOOTH`/`BLUETOOTH_ADMIN` install-time, Android 12+ memakai `BLUETOOTH_CONNECT`/`BLUETOOTH_SCAN` runtime; test startup Robolectric kini SDK 26 dan 34. Dukungan Android 8 belum terbukti di HP fisik.
- Belum terbukti sembuh di A04 sampai artifact 1.1.3 diuji ulang di perangkat tersebut.

## 1.1.2 (belum dirilis, digabungkan ke 1.1.3)
- APK 1.1.1 tetap crash di Samsung A04 Android 14, jadi logo besar bukan penyebab tunggal.
- Startup dibuat bertahap: frame ringan tampil sebelum database/ViewModel, error seed/pengaturan ditampilkan sebagai layar diagnostik dengan tombol coba lagi, salin, dan bagikan detail.
- Crash terakhir dan tahap startup terakhir disimpan lokal tanpa PIN/data usaha, lalu ditampilkan pada pembukaan berikutnya sebelum aplikasi dicoba lagi.
- `targetSdk` diturunkan ke 35 untuk perilaku yang lebih konservatif di Android 10-14, meta-data OCR saat startup dihapus, dan tooling Compose debug tidak lagi ikut APK debug. `versionCode` naik ke 4.
- Build ini belum terbukti memperbaiki crash A04 sampai artifact barunya diuji ulang di perangkat tersebut.

## 1.1.1 (belum dirilis)
- Target perangkat ringan: minimum Android 10, dioptimalkan untuk HP lama RAM 2 GB. `versionCode` naik ke 3.
- Logo splash/login diganti vector ringan; PNG 2048x2048 (3,3 MB) dihapus karena berisiko membengkak saat di-decode di HP RAM kecil (tersangka crash startup di Samsung A04 Android 14, belum terbukti tanpa stack trace).
- Layar awal hanya membaca pengaturan toko; data kasir lengkap, dashboard, dan laporan baru dimuat setelah login. Splash tidak lagi menahan 900 ms.
- OCR memakai ML Kit unbundled Play Services agar APK jauh lebih kecil; model diunduh sekali saat pertama memakai OCR, input manual tetap tersedia.
- Release memakai R8 minify + shrink resources; tooling preview Compose hanya untuk debug.
- Test startup Robolectric Android 10 dan Android 14 membuktikan onboarding tampil di instal bersih.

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
