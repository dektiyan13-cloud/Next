# Pijar Assistant — panduan build

## Build otomatis tanpa Android Studio
1. Buat repository GitHub baru.
2. Upload seluruh isi folder proyek ini (termasuk folder `.github`).
3. Buka tab Actions dan jalankan `Build Pijar Assistant APK`.
4. Setelah workflow sukses, unduh artifact `pijar-assistant-apk`, ekstrak ZIP, lalu instal `app-debug.apk` pada Android 11.

## Kontrak backend
Endpoint proxy harus menerima POST JSON:
`{"question":"teks OCR","detail":50,"instruction":"..."}`

Balasan yang disarankan: `{"answer":"penjelasan AI"}`. API key dikirim sebagai header `Authorization: Bearer ...`. Gunakan HTTPS dan proxy milik sendiri; jangan menaruh kunci provider di repository.

## Batasan platform yang disengaja
- Android selalu menampilkan dialog persetujuan MediaProjection. Aplikasi tidak dapat mengambil layar aplikasi lain secara diam-diam.
- Orb membuka aplikasi Pijar; pengguna harus menekan Pindai Layar dan menyetujui sesi capture. Ini diperlukan karena token MediaProjection dihentikan setelah satu frame untuk privasi dan penghematan RAM.
- POST_NOTIFICATIONS baru menjadi runtime permission pada Android 13; target Android 11 tidak memerlukan dialog izin tersebut.
- Endpoint backend tidak disediakan. Tanpa endpoint yang kompatibel, OCR tetap menampilkan teks yang terbaca tetapi tidak meminta jawaban AI.
- API key disimpan di SharedPreferences privat aplikasi. Untuk aplikasi produksi, gunakan Android Keystore/encrypted storage dan backend proxy.

## Unit test
Jalankan `gradle testDebugUnitTest`. Test ada di `app/src/test/java/com/pijar/assistant/AnswerFormatterTest.kt` dan otomatis dijalankan oleh workflow GitHub Actions sebelum build APK.
