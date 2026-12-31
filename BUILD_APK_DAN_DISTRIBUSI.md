# TenPOS Lite: Build, rilis gratis, dan distribusi publik dan pengenalan Tenta

## 1. Arsitektur rilis
- Native Android: Kotlin/Jetpack Compose, Room/SQLite.
- Semua transaksi, produk, laporan, PIN, dan backup file tetap bekerja tanpa server sendiri.
- Backup saat ini: JSON tanpa kata sandi via Storage Access Framework ke lokasi pilihan pengguna (misalnya Google Drive pribadi); backup lama terenkripsi tetap dapat dibuka. Tidak ada sinkronisasi Drive otomatis.
- Identitas aplikasi: `com.tenpos.lite`.
- Pengembang: **Tenta Reka Digital**.
- Nama berkas APK rilis: `tenposlite.apk`.

## 2. Build otomatis GitHub Actions
1. Buat repository Public dan upload source setelah memeriksa tidak ada rahasia di file maupun riwayat commit (folder `app`, `gradle`, `.github`, `gradlew`, file Gradle).
2. CI biasa: Actions → `CI TenPOS Lite` (jalan pada push ke `main`, Pull Request ke `main`, atau manual). CI menjalankan unit test + APK uji internal bernama `tenposlite.apk`, bukan distribusi resmi.
3. Untuk rilis publik, buat keystore satu kali di mesin aman dengan Java JDK:
   `keytool -genkeypair -v -keystore tenpos-release.jks -alias tenpos -keyalg RSA -keysize 3072 -validity 10000`
4. Di GitHub Settings → Secrets and variables → Actions → New repository secret, tambah:
   - `TENPOS_KEYSTORE_BASE64`: isi base64 file `.jks` (satu baris)
   - `TENPOS_STORE_PASSWORD`: sandi keystore
   - `TENPOS_KEY_ALIAS`: `tenpos`
   - `TENPOS_KEY_PASSWORD`: sandi private key
5. Rilis signed memakai workflow terpisah `Release TenPOS Lite (signed APK)`: jalankan manual dari tab Actions, atau dorong tag versi yang cocok dengan `versionName` (misalnya `v1.1`). Workflow ini **gagal** bila secret belum lengkap atau APK signed tidak terbentuk; tidak ada lagi status hijau tanpa APK.
6. Unduh artifact rilis signed. Isinya harus persis `tenposlite.apk` dan file checksum-nya. Workflow sudah memverifikasi signature (apksigner), package, versionCode, versionName, ukuran, dan SHA-256 di ringkasan run. Simpan APK yang sama persis untuk diuji di HP dan dibagikan; artifact Actions punya masa simpan, jadi arsipkan salinan rilis di tempat yang dikendalikan (misalnya GitHub Release dari tag yang sama).
7. Untuk update berikutnya, tingkatkan `versionCode` di `app/build.gradle.kts`, jangan ubah applicationId dan signing key.

**Keystore harus dibackup di tempat aman di luar repo.** Jika hilang, pengguna APK sideload tidak dapat memasang upgrade dengan data lama secara normal.

## 3. Funnel download Lynk.id
- Halaman produk gratis: jelaskan app offline, fitur utama, persyaratan Android, ukuran APK, update, dukungan, keamanan sideload.
- Kumpulkan email lewat form unduh berizin; WA **opsional** dan consent WA terpisah. Catat timestamp, versi kebijakan privasi, sumber persetujuan dan kanal kontak.
- Jangan campurkan kontak pelanggan kasir yang tersimpan lokal dengan database leads calon pengguna TenPOS.
- Email download dan promosi dibedakan: pengguna boleh mendapatkan APK tanpa wajib setuju broadcast promosi.
- Sediakan unsubscribe email dan STOP WhatsApp, serta tautan kebijakan privasi / penghapusan data.
- Pertimbangkan HTTPS direct download dan checksum SHA-256 di halaman download. Jelaskan APK belum di Play Store sehingga Android dapat menampilkan peringatan instalasi dari sumber luar.

## 4. Promosi & AdMob
- `config/tenpos-ad-config.example.json` adalah contoh data, BUKAN backend remote config yang sudah aktif. Saat ini mode iklan dinonaktifkan.
- Implementasi kelak: fetch HTTPS `api.tenta.biz.id` atau domain yang ditetapkan, validate schema, allowlist host URL klik, cache terakhir berhasil, failure defaults OFF, timeout singkat, dan jangan memblokir POS saat offline.
- Untuk AdMob asli, perlu SDK resmi, App ID dan Ad Unit produksi, kebijakan privasi, persetujuan jika diperlukan, pengujian ID test. Placeholder bukan iklan AdMob aktif. Ketersediaan dan ketentuan layanan AdMob untuk distribusi di luar Play Store harus ditinjau saat aktivasi.
- Jangan tampilkan interstitial pada checkout, scan nota, cetak struk, atau input PIN. Lebih baik upsell halus via banner pada layar Manajemen/Ringkasan daripada modal berkala saat kasir bekerja.

## 5. Pengujian sebelum kirim ke Lynk.id
- Build uji internal dan **signed release** dari GitHub Actions sukses.
- Install bersih di Android 8+ dan perangkat Android terbaru. Buka app tanpa internet, selesaikan transaksi cash/noncash, stok, laporan L/R.
- Matikan/nyalakan internet saat transaksi, pastikan tidak terjadi double submit.
- Uji PIN role kasir vs owner, void transaksi, koreksi stok, ekspor struk, printer Bluetooth (Android 12+ permission).
- Uji backup file terenkripsi, restore dengan password salah, restore setelah instal ulang di perangkat uji, serta data sesudah upgrade APK dengan signature sama.
- Jalankan uji izin, performa, rotasi, storage minim, dan kebijakan privasi. Jangan gunakan perangkat produksi sebelum tes backup-restore lulus.
- Catat nomor versi, tanggal rilis, SHA-256, changelog, download URL, dan jalur support.

## 6. Status audit ini
Pemeriksaan statis dan pengemasan source saja; tidak tersedia Android SDK/Gradle dependencies di lingkungan audit untuk kompilasi atau pengujian runtime. Jika Actions gagal, gunakan log Gradle untuk iterasi patch. Jangan menandai APK stabil sebelum semua uji di atas selesai.

## 7. Gate publish 1.2.0
- Workflow GitHub harus memakai package `com.tenpos.lite`, artifact tanpa nama debug, dan file akhir persis `tenposlite.apk`.
- Keystore dibuat dan disimpan oleh pemilik di luar repository. Nilai keystore/password hanya dimasukkan ke GitHub Actions Secrets melalui GitHub UI, tidak lewat chat dan tidak di-commit.
- Tenta Core, konfigurasi server privat, signing material, data pengguna, dan kredensial tidak masuk repository publik TenPOS Lite.
- Lisensi kode publik harus dipilih sebelum rilis publik.
- APK signed yang sama persis dengan artifact rilis wajib diuji di HP fisik sebelum merge dan GitHub Release.
