<div align="center">

# 🪙 KasKu — Aplikasi Pengatur Keuangan Anak Kos

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9%2B-blue.svg?logo=kotlin)](https://kotlinlang.org)
[![Kotlin Coroutines](https://img.shields.io/badge/Kotlin-Coroutines-%237F52FF.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Material%203-Design-757575?logo=materialdesign&logoColor=white)](https://m3.material.io)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-24%2B-green.svg)](https://developer.android.com)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

*Solusi cerdas kelola keuangan, dompet aman sampai akhir bulan!* 🍜✨

</div>

---

## 📱 Tentang KasKu

**KasKu** adalah aplikasi Android modern 100% berbasis **Kotlin** yang dirancang khusus untuk membantu anak kos, mahasiswa, dan pekerja merantau dalam mengatur keuangan harian dengan mudah, efisien, dan bebas stres. Dibangun menggunakan teknologi Android modern terbaru seperti **Jetpack Compose**, **Material 3**, dan arsitektur MVVM yang bersih.

---

## ✨ Fitur Utama

- 🎬 **Animated Splash Screen & Hardware Acceleration**: Animasi pembuka video resolusi tinggi berbasis `TextureView` & `MediaPlayer` dengan transisi *crossfade* 60/120 FPS tanpa kilatan layar putih (*no white flash*).
- 🎨 **Kustomisasi Tema Aplikasi (Dynamic Color Palette)**: Pilihan tema visual yang estetik dan kontras (**Fresh Mint [Default]**, **Cyber Dark [Mode Gelap]**, dan **Crimson Red [Neon Coral]**) yang dapat diubah secara instan dari menu Profil tanpa emoji.
- 📊 **Dashboard Keuangan Komprehensif**: Pantau total saldo, ringkasan pemasukan, dan pengeluaran secara real-time dengan visualisasi yang intuitif.
- 💳 **Kategori Saldo Akun (Tunai, Mobile Banking, E-Wallet)**: Kelola dan pantau rincian saldo berdasarkan tempat penyimpanan uang (Tunai, M-Banking, dan E-Wallet) saat melakukan *Top Up* atau pencatatan pengeluaran.
- 📶 **Kategori Pengeluaran Lengkap (Termasuk Kuota & Pulsa)**: Kategori khusus untuk mencatat pengeluaran paket data internet & pulsa bulanan.
- 🔄 **Transfer Saldo Antar Akun & Reset Saldo**: Kirim saldo antar dompet (tarik tunai ATM / transfer e-wallet) atau sesuaikan saldo dompet per akun secara presisi.
- 📈 **Fitur Rekap Keuangan Fleksibel**: Lihat rekapitulasi keuangan (pemasukan, pengeluaran, dan sisa saldo) berdasarkan **Hari Ini**, **Minggu Ini**, dan **Bulan Ini** langsung dari halaman Profil.
- 💸 **Pencatatan Transaksi Cepat**: Catat pemasukan, pengeluaran, atau lakukan *Top Up* / isi saldo dompet dalam hitungan detik.
- 🎯 **Manajemen Anggaran & Alert 80%**: Tetapkan batas anggaran per kategori (makanan, kos, transport, kuota, dll.). Aplikasi akan memberikan peringatan otomatis saat pengeluaran mendekati atau mencapai **80%** dari batas anggaran.
- ⏰ **Pengingat Pintar (Smart Reminders)**: Jadwal notifikasi otomatis menggunakan `Notif` & Kotlin Coroutines. Tetap aktif di latar belakang, dilengkapi **auto-initialization** saat startup & **BootReceiver** agar notifikasi tetap berjalan otomatis setelah HP direstart.
- 💡 **Interactive Spotlight Tour (`PanduanDialog`)**: Efek sorotan *canvas cutout* transparan yang memandu pengguna baru memahami setiap fitur dengan interaktif.
- 🔐 **Manajemen Profil & Database Terisolasi**: Sistem login & registrasi dengan nama lengkap pengguna, avatar kustom, serta database Room terisolasi per email (`kasku_<email>.db`).

---

## ⚡ Keunggulan Implementasi Kotlin di KasKu

KasKu memanfaatkan fitur-fitur powerful dari **Kotlin** untuk performa yang optimal dan *clean code*:
- **Null Safety**: Mencegah *NullPointerException* (*NPE*) pada data transaksi dan manajemen saldo yang krusial.
- **Kotlin Coroutines & Flow**: Mengelola operasi asynchronous (Room Database queries, background tasks) secara efisien tanpa memblokir Main Thread (*UI Smooth*).
- **Jetpack Compose UI DSL**: Antarmuka sepenuhnya dibangun dengan Kotlin declarative UI, membuat kode UI lebih ringkas, reaktif, dan mudah di-maintain.
- **Extension Functions & Higher-Order Functions**: Digunakan untuk formatting mata uang Rupiah (`IDR`) dan manipulasi data transaksi yang elegan.

---

## 🛠️ Teknologi & Arsitektur (Tech Stack)

- **Bahasa Pemrograman**: [Kotlin](https://kotlinlang.org) (100% Kotlin Codebase)
- **Asynchronous**: Kotlin Coroutines & `StateFlow`
- **UI Toolkit**: [Jetpack Compose](https://developer.android.com/jetpack/compose) + [Material 3](https://m3.material.io)
- **Arsitektur**: MVVM (Model-View-ViewModel)
- **Media Playback**: `TextureView` + `MediaPlayer` untuk Splash Screen Video Hardware Accelerated
- **Database Lokal**: [Room Database](https://developer.android.com/training/data-storage/room) untuk penyimpanan transaksi & anggaran (terisolasi per akun)
- **Notifikasi**: Android Notification Manager & `BroadcastReceiver` (`BootReceiver`)
- **Penyimpanan Pref**: SharedPreferences / Prefs helper untuk sesi login & preferensi pengguna

---

## 📂 Struktur Project

```text
com.kasku.app/
│
├── data/               # Room Database (Entity, DAO, Database) & Prefs (SharedPreferences)
├── notif/              # Notifikasi sistem & BootReceiver (Notification Manager + BroadcastReceiver)
├── ui/                 # Kumpulan Screen Jetpack Compose (100% Kotlin UI)
│   ├── SplashScreen.kt     # Video Splash Screen dengan TextureView & Crossfade
│   ├── HomeScreen.kt       # Dashboard utama & ringkasan saldo akun
│   ├── AnggaranScreen.kt   # Pengaturan & monitoring budget
│   ├── PengingatScreen.kt  # Pengaturan jadwal notifikasi
│   ├── ProfilScreen.kt     # Halaman profil, kustomisasi tema, target tabungan & rekap keuangan
│   ├── PanduanDialog.kt    # Interactive Spotlight Tour (Spotlight canvas cutout)
│   ├── LoginScreen.kt      # Autentikasi lokal
│   ├── RegisterScreen.kt   # Pendaftaran akun
│   ├── FormScreens.kt      # Form Tambah Transaksi, Isi Saldo, & Transfer Saldo
│   └── Components.kt       # Komponen UI reusable & Dynamic Theme System (M3)
│
├── KasViewModel.kt     # ViewModel utama (State management, Coroutines & business logic)
├── KasKuApp.kt         # Entry point Jetpack Compose & Navigation Host
├── Util.kt             # Utility functions (Formatter Rupiah, kalkulasi rekap & akun)
└── MainActivity.kt     # Entry point Activity & Izin Notifikasi
```

---

## 🚀 Cara Menjalankan Project

1. **Clone repository ini** atau download sebagai ZIP:
   ```bash
   git clone https://github.com/arka1337x/KasKu.git
   ```
2. Buka **Android Studio** (disarankan versi Ladybug / 2024.2+ atau yang lebih baru).
3. Pilih **File > Open** dan arahkan ke folder `KasKu`.
4. Tunggu proses **Gradle Sync** selesai (pastikan terhubung internet untuk mengunduh dependensi pertama kali).
5. Jalankan aplikasi pada **Emulator** atau **Perangkat Fisik** (Minimal Android 8.0 / API 26).

---

## 📄 Hak Cipta & Lisensi

Copyright © 2025 **ArkaDev (arka1337x)**. All Rights Reserved.

Seluruh kode sumber dan aset dalam project **KasKu** dilindungi oleh undang-undang hak cipta. Dilarang keras menyalin, memodifikasi, mendistribusikan ulang, atau mengklaim project ini tanpa izin tertulis dari **ArkaDev (arka1337x)**. Informasi selengkapnya dapat dilihat pada file [LICENSE](LICENSE).
