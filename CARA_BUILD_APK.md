# Cara membuat APK SalesHarian (tanpa Android Studio)

1. Buat akun GitHub (gratis) lalu buat repository baru (boleh Private).
2. Upload SELURUH isi folder ini (termasuk folder .github dan file debug.keystore) ke repository.
   - Di HP/PC: Add file > Upload files. Pastikan folder `.github` ikut.
3. Buka tab **Actions** > pilih "Build APK" > **Run workflow** (atau otomatis jalan setelah upload).
4. Tunggu +-5-10 menit sampai centang hijau.
5. Klik run tersebut > bagian **Artifacts** > unduh **SalesHarian-apk** (zip) > ekstrak > pasang file `.apk` di HP.
   (Aktifkan "Install dari sumber tidak dikenal" di HP.)

Alternatif: buka folder ini di Android Studio > Build > Build APK(s).
