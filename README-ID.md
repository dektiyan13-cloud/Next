# Pijar Assistant (starter Android project)

Proyek Android satu aplikasi dengan:
- UI Minimal Blue
- Floating Orb yang dapat dipindahkan (memerlukan izin tampil di atas aplikasi lain)
- Kolom teks latihan dan penjelasan AI melalui backend HTTPS
- Slider tingkat detail 10–100
- Workflow GitHub Actions untuk membangun APK

## Batasan versi awal
ZIP yang sebelumnya dikirim hanya berisi APK, bukan source code. Karena itu proyek ini adalah implementasi awal baru, bukan hasil edit dari source lama. OCR/screen capture belum diaktifkan pada starter ini. Gunakan sebagai asisten belajar untuk latihan, bukan untuk menyiasati ujian yang sedang berlangsung.

## Backend
Aplikasi mengirim POST JSON ke URL backend yang kamu masukkan:
`{"text":"...","detail":50,"purpose":"learning_explanation"}`
Backend diharapkan membalas JSON:
`{"text":"penjelasan..."}`

Jangan letakkan API key Gemini di APK. Simpan sebagai Secret di backend. Jangan gunakan URL halaman web AI Studio sebagai endpoint API.

## Build lewat HP Android
1. Ekstrak ZIP.
2. Buat repository GitHub baru.
3. Upload seluruh isi folder proyek ke repository (pastikan `.github/workflows/android.yml` ikut terunggah).
4. Buka tab Actions, pilih `Build Pijar Assistant APK`, lalu `Run workflow`.
5. Setelah selesai, buka hasil run dan unduh Artifact `PijarAssistant-debug-apk`.
6. Ekstrak artifact untuk mendapatkan `app-debug.apk`.

Build ini memerlukan koneksi internet dan GitHub account. APK debug bukan rilis Play Store.
