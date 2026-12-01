# Pijar Assistant — proyek Android awal

## Status
Ini adalah **starter project/source code**, bukan APK yang sudah dikompilasi. Proyek menyediakan:
- Antarmuka minimalis biru.
- Slider Nilai 10–100.
- Tombol mode Manual/Auto.
- Permintaan izin screen capture Android.
- Floating Orb biru yang bisa digeser dan ditutup.
- Dependensi ML Kit OCR dan fungsi pemrosesan bitmap sebagai fondasi.

## Batasan yang wajib diketahui
1. Modul MediaProjection saat ini hanya meminta izin; pengambilan frame layar belum diimplementasikan. Karena itu OCR belum aktif dari layar.
2. Integrasi Gemini belum diaktifkan. Tambahkan backend HTTPS milik sendiri; jangan menaruh API key Gemini di APK.
3. Tombol Auto saat ini mengubah status mode, bukan menjalankan pemindaian otomatis.
4. Proyek belum diuji atau dikompilasi di perangkat OPPO A5 2020.
5. Aplikasi membutuhkan Android SDK 35 dan JDK 17 untuk proses build.

## Cara membuka
Buka folder proyek ini di Android IDE yang mendukung proyek Gradle Kotlin DSL, atau berikan seluruh ZIP kepada AI pembuat aplikasi dengan instruksi:
"Periksa dan selesaikan TODO/batasan pada README. Implementasikan MediaProjection satu-frame yang terlihat dan segera dihentikan, sambungkan OCR ML Kit, buat backend Gemini aman, lalu build dan uji APK Android 11. Jangan menyatakan selesai sebelum build berhasil."

## Build
Dari lingkungan yang memiliki Android SDK dan JDK 17:
`gradle assembleDebug`

APK debug, jika build berhasil, berada di:
`app/build/outputs/apk/debug/app-debug.apk`

## Privasi
Screen capture hanya boleh dilakukan setelah persetujuan Android. Implementasi produksi harus menampilkan indikator/layanan yang jelas, mengambil satu frame seperlunya, lalu segera menghentikan sesi capture.
