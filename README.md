# KasKu

Aplikasi pengatur keuangan anak kos. Kotlin + Jetpack Compose (Material 3), Room, WorkManager.

## Cara buka
1. Ekstrak zip, lalu di Android Studio pilih **File > Open** dan arahkan ke folder `KasKu`.
2. Tunggu Gradle sync selesai. Butuh JDK 17 (bawaan Android Studio Hedgehog/Iguana/Koala sudah cukup).
3. Jalankan di emulator atau HP (minSdk 26 / Android 8.0).

## Struktur
- `data/` Room (Transaksi, Anggaran), Prefs
- `notif/` notifikasi, ReminderWorker, penjadwalan pengingat
- `ui/` layar: Login, Home, Anggaran, Pengingat, Profil, Isi Saldo, Tambah Transaksi
- `KasViewModel.kt` logika data, termasuk peringatan saat kategori mencapai 80% batas

## Catatan
- Login masih lokal (email valid + password minimal 8 karakter). Ganti ke Firebase Auth nanti.
- Tombol Google, Lupa password, dan Daftar baru menampilkan toast "segera hadir".
- Pengingat jalan lewat WorkManager (harian 20.00, kos, patungan, mingguan). Waktunya bisa meleset beberapa menit karena sifat WorkManager.
