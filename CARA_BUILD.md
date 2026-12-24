# PoulXSCRY

## Build APK dari HP (GitHub Actions)
1. Buat repository baru di github.com.
2. Ekstrak ZIP ini, upload SEMUA isinya (termasuk folder `.github`) ke repository.
   Jika folder `.github` tidak ikut terupload, buat manual file `.github/workflows/build.yml` lalu salin isinya.
3. Buka tab Actions > Build APK > Run workflow.
4. Setelah centang hijau, unduh artifact `PoulXSCRY-apk`, ekstrak, pasang APK-nya.

## Build di PC
Buka folder di Android Studio (JDK 17, Gradle 8.7) > Build > Build APK(s).

## Pemakaian
1. Pasang aplikasi Shizuku, jalankan (Wireless debugging atau root).
2. Di PoulXSCRY: Izinkan "tampil di atas aplikasi", lalu Aktifkan Shizuku.
3. Nyalakan saklar "Tampilkan overlay".
4. Aksesibilitas opsional (cadangan keyboard tanpa Shizuku). Di Android 13+ jika tombolnya abu-abu:
   Info aplikasi > menu titik tiga > Izinkan setelan terbatas.

## Catatan
- Mouse hanya terbaca lewat Shizuku.
- Shizuku tanpa root memberi akses setingkat ADB, bukan root; itu sudah cukup.
- Shizuku lewat Wireless debugging harus dijalankan ulang setelah HP restart.
- Aplikasi ini tidak punya izin internet.
