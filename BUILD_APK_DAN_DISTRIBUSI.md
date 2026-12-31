# TenPOS Lite: Build dan Rilis

TenPOS Lite dikembangkan oleh **Tenta Reka Digital**.

- Application ID: `com.tenpos.lite`
- Android minimum: 8.0
- Nama file APK rilis: `tenposlite.apk`
- Data usaha tersimpan lokal di perangkat.
- Backup berupa file JSON tanpa kata sandi melalui pemilih berkas Android. Pengguna dapat menyimpannya di Google Drive pribadi atau lokasi lain.
- Backup lama berformat `.posbackup` yang terenkripsi tetap dapat dibuka dengan kata sandinya.

## Build otomatis

GitHub Actions menjalankan:

1. **CI TenPOS Lite**
   - Berjalan pada push ke `main`, Pull Request ke `main`, atau manual.
   - Menjalankan unit test dan membuat APK uji internal.

2. **Release TenPOS Lite**
   - Berjalan manual dari tab Actions atau saat tag versi dibuat, misalnya `v1.2.0`.
   - Tag harus sama dengan `versionName` aplikasi.
   - Workflow menghasilkan APK rilis resmi dan file checksum.

## Hasil rilis

Workflow rilis menghasilkan:

- `tenposlite.apk`
- `tenposlite.apk.sha256`

Workflow memeriksa:

- Application ID
- `versionCode`
- `versionName`
- Ukuran file
- SHA-256
- Keberadaan `MainActivity`

Saat tag versi dibuat, kedua file tersebut diterbitkan sebagai asset GitHub Release.

## Update aplikasi

Untuk versi berikutnya:

1. Naikkan `versionCode`.
2. Perbarui `versionName`.
3. Buat tag yang sama dengan `versionName`, misalnya `v1.2.1`.
4. Jangan mengubah application ID.

Application ID yang sama diperlukan agar pengguna dapat memperbarui aplikasi tanpa kehilangan data.
