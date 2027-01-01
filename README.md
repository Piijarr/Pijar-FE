# Pijar untuk Android

Pilih film, jam tayang, dan satu sofa untuk dua orang. Pijar menampilkan kursi yang masih tersedia lewat [API Pijar](https://github.com/Piijarr/Pijar-BE) dan menyimpan e-tiket di akunmu.

[Unduh APK](https://github.com/Piijarr/Pijar-FE/releases/latest) · [Profil Pijar](https://github.com/Piijarr) · [Hasil build](https://github.com/Piijarr/Pijar-FE/actions/workflows/android.yml)

<p align="center">
  <img src="https://raw.githubusercontent.com/Piijarr/.github/main/profile/assets/home.png" width="29%" alt="Beranda dan daftar film yang sedang tayang">
  &nbsp;
  <img src="https://raw.githubusercontent.com/Piijarr/.github/main/profile/assets/seats.png" width="29%" alt="Denah enam baris sofa berpasangan">
  &nbsp;
  <img src="https://raw.githubusercontent.com/Piijarr/.github/main/profile/assets/success.png" width="29%" alt="Konfirmasi pembayaran simulasi dan tombol Buka e-tiket">
</p>

## Mencoba aplikasi

Gunakan perangkat Android 11 atau lebih baru dengan koneksi internet. Katalog, bioskop, jadwal, dan harga menggunakan data contoh. **Pembayaran hanya simulasi.** Pijar tidak meminta nomor kartu atau memotong saldo. QR tidak berlaku di bioskop.

1. Buka **Film** dan ketuk poster. Pilih jadwal, bioskop, dan jam tayang dalam WIB.
2. Pilih satu sofa, lalu ketuk **Periksa pesanan**. Masuk dengan Google atau email untuk menahan sofa selama lima menit.
3. Pilih metode simulasi dan ketuk **Bayar simulasi**. E-tiket untuk dua orang bisa dibuka lagi dari **Tiketku** setelah masuk ulang.

Denah bioskop tersedia tanpa izin lokasi. **Pakai lokasi** mengurutkan bioskop berdasarkan jarak yang dihitung di perangkat. **Rute** membuka Google Maps melalui tautan.

## Menjalankan dari kode

Gunakan JDK 17, Android SDK Platform 37.0, dan Build Tools 37.0.0. Buka direktori utama repo di Android Studio. Paket aplikasi adalah `com.pijar.cinema`.

1. Untuk build proyek ini, simpan konfigurasi Firebase Android dari pengelola proyek di `app/google-services.json`. Git mengabaikan berkas tersebut. Daftarkan sertifikat debug di Firebase agar login Google berjalan di perangkat pengembangan.
2. Jika memakai proyek Firebase sendiri, sesuaikan pemeriksaan ID proyek dan alamat API di [app/build.gradle.kts](app/build.gradle.kts). Gunakan proyek Firebase yang sama dengan backend, aktifkan Email/Password dan Google, lalu unduh konfigurasi terbaru.
3. Jalankan Gradle dari root repo. Di Windows, ganti `./gradlew` dengan `.\gradlew.bat`.

| Perintah | Hasil |
| --- | --- |
| `./gradlew testDebugUnitTest` | Tes harga sofa, waktu Jakarta, dan aturan penerbitan kode QR |
| `./gradlew lintDebug` | Laporan Android Lint di `app/build/reports/` |
| `./gradlew assembleDebug` | APK uji di `app/build/outputs/apk/debug/` |
| `./gradlew assembleRelease` | APK rilis di `app/build/outputs/apk/release/` |

## Struktur dan rilis

- [domain](app/src/main/java/com/pijar/cinema/domain) memuat model film, jadwal, dan pesanan. [data](app/src/main/java/com/pijar/cinema/data) menangani Firebase, OkHttp, dan Socket.IO.
- [MainActivity](app/src/main/java/com/pijar/cinema/MainActivity.java) mengatur navigasi 13 layar. `Browse`, `BookingViews`, dan `AccountViews` merender tampilan AndroidX dan XML.
- [GitHub Actions](.github/workflows/android.yml) menjalankan tes, build, dan lint di `main`. Tag `vX.Y.Z` juga memeriksa nomor versi dan [catatan rilis](releases/).
- Pengelola menandatangani APK secara lokal sebelum mengunggah APK beserta `SHA256SUMS.txt` ke GitHub Releases. Tanpa keystore lokal, Gradle menghasilkan APK rilis yang belum ditandatangani.

Font Inter disertai [SIL Open Font License](docs/Inter-OFL.txt). Gambar film dan logo pihak ketiga digunakan untuk demonstrasi. Hak atas aset tersebut tetap pada pemilik masing-masing.
