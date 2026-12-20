<div align="center">

# 🪙 KasKu — Aplikasi Pengatur Keuangan Anak Kos

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9%2B-blue.svg?logo=kotlin)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Material%203-Design-757575?logo=materialdesign&logoColor=white)](https://m3.material.io)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26%2B-green.svg)](https://developer.android.com)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

*Solusi cerdas kelola keuangan, dompet aman sampai akhir bulan!* 🍜✨

</div>

---

## 📱 Tentang KasKu

**KasKu** adalah aplikasi Android modern yang dirancang khusus untuk membantu anak kos, mahasiswa, dan pekerja merantau dalam mengatur keuangan harian dengan mudah, efisien, dan bebas stres. Dibangun menggunakan teknologi Android modern terbaru seperti **Jetpack Compose**, **Material 3**, dan arsitektur MVVM yang bersih.

---

## ✨ Fitur Utama

- 📊 **Dashboard Keuangan Komprehensif**: Pantau total saldo, ringkasan pemasukan, dan pengeluaran secara real-time dengan visualisasi yang intuitif.
- 💸 **Pencatatan Transaksi Cepat**: Catat pemasukan, pengeluaran, atau lakukan *Top Up* / isi saldo dompet dalam hitungan detik.
- 🎯 **Manajemen Anggaran & Alert 80%**: Tetapkan batas anggaran per kategori (makanan, kos, transport, dll.). Aplikasi akan memberikan peringatan otomatis saat pengeluaran mendekati atau mencapai **80%** dari batas anggaran.
- ⏰ **Pengingat Pintar (Smart Reminders)**: Jadwal notifikasi otomatis menggunakan `WorkManager` untuk pengingat harian jam 20.00, tagihan kos, pengingat patungan, hingga laporan keuangan mingguan.
- 👤 **Manajemen Profil & Sesi Lokal**: Fitur login lokal yang aman dan halaman profil pengguna.

---

## 🛠️ Teknologi & Arsitektur (Tech Stack)

- **Bahasa Pemrograman**: [Kotlin](https://kotlinlang.org)
- **UI Toolkit**: [Jetpack Compose](https://developer.android.com/jetpack/compose) + [Material 3](https://m3.material.io)
- **Arsitektur**: MVVM (Model-View-ViewModel) dengan `StateFlow` & `Coroutines`
- **Database Lokal**: [Room Database](https://developer.android.com/training/data-storage/room) untuk penyimpanan transaksi & anggaran
- **Background Work**: [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager) untuk penjadwalan pengingat & notifikasi
- **Penyimpanan Pref**: SharedPreferences / DataStore untuk sesi login & preferensi pengguna

---

## 📂 Struktur Project

```text
com.kasku.app/
│
├── data/               # Room Database (Entity, DAO, Database) & Prefs
├── notif/              # Notifikasi sistem & ReminderWorker (WorkManager)
├── ui/                 # Kumpulan Screen Jetpack Compose
│   ├── HomeScreen.kt       # Dashboard utama & ringkasan
│   ├── AnggaranScreen.kt   # Pengaturan & monitoring budget
│   ├── PengingatScreen.kt  # Pengaturan jadwal notifikasi
│   ├── ProfilScreen.kt     # Halaman profil & akun
│   ├── LoginScreen.kt      # Autentikasi lokal
│   ├── RegisterScreen.kt   # Pendaftaran akun
│   ├── FormScreens.kt      # Form Tambah Transaksi & Isi Saldo
│   └── Components.kt       # Komponen UI reusable (M3)
│
├── KasViewModel.kt     # ViewModel utama (State management & business logic)
├── KasKuApp.kt         # Application class
└── MainActivity.kt     # Entry point & Navigasi utama
```

---

## 🚀 Cara Menjalankan Project

1. **Clone repository ini** atau download sebagai ZIP:
   ```bash
   git clone https://github.com/CuteXploit/KasKu.git
   ```
2. Buka **Android Studio** (disarankan versi Hedgehog, Iguana, Koala, atau yang lebih baru).
3. Pilih **File > Open** dan arahkan ke folder `KasKu`.
4. Tunggu proses **Gradle Sync** selesai (pastikan terhubung internet untuk mengunduh dependensi pertama kali).
5. Jalankan aplikasi pada **Emulator** atau **Perangkat Fisik** (Minimal Android 8.0 / API 26).

---

## 📝 Catatan Pengembangan

- **Autentikasi**: Saat ini menggunakan autentikasi lokal (email valid & password min. 8 karakter) yang siap dihubungkan ke Firebase Authentication.
- **Tombol Tambahan**: Tombol Google Sign-In, Lupa Password, dan Daftar Baru menampilkan toast interaktif *"segera hadir"*.
- **WorkManager**: Pengingat otomatis berjalan di latar belakang (dapat sedikit bergeser beberapa menit tergantung kebijakan optimalisasi baterai sistem operasi Android).

---

## 📄 Lisensi

Project ini dilisensikan di bawah [MIT License](LICENSE). Silakan gunakan dan kembangkan untuk kebutuhan belajar maupun produksi!
