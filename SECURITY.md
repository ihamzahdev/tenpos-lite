# Security Policy

Jangan kirim PIN, data transaksi asli, backup pelanggan, password, API key, atau berkas keystore melalui GitHub Issues.

Untuk pelaporan kerentanan, gunakan fitur **Report a vulnerability** melalui GitHub Private Vulnerability Reporting apabila diaktifkan pada repository. Jika belum tersedia, hubungi **support@tenta.biz.id**.

Tidak ada secret penandatanganan APK yang seharusnya di-commit ke repository. Semua signing key untuk release disimpan secara privat dan hanya didekode saat GitHub Actions berjalan.
