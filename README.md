# CashflowApp
aplikasi penghitung finansial

Aplikasi Android offline untuk mencatat pemasukan dan pengeluaran, dengan ringkasan harian, mingguan, bulanan, dan riwayat per bulan. Desain lengkap ada di `docs/design.md`.

## Menjalankan

1. Buka folder ini di Android Studio (Ladybug atau lebih baru, JDK 17).
2. Tunggu Gradle sync selesai. Android Studio akan membuat Gradle wrapper dan mengunduh dependensi.
3. Pilih emulator atau perangkat (Android 8.0 / API 26 ke atas), lalu Run.

Stack: Kotlin, Jetpack Compose (Material 3), Room, MVVM.

## Membuat APK tanpa Android Studio

Buka tab **Actions** di GitHub, jalankan workflow "Build APK" (atau buka run dari pull request), lalu unduh artifact `keuangan-debug-apk`.
