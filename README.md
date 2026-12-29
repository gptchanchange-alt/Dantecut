# Dante Cut

Aplikasi editor video Android offline berbasis Kotlin & Jetpack Compose (tanpa watermark).

## Unduh & Instal APK di Android

Setelah kode diunggah ke GitHub, workflow otomatis (`.github/workflows/android-apk.yml`) akan membangun, menandatangani (skema v1 + v2 + v3), dan memverifikasi file APK:

1. Buka tab **Releases** di repositori GitHub ini.
2. Pilih rilis **Dante Cut (Versi Terbaru)** dan unduh file **`DanteCut.apk`** di bagian **Assets** (bukan file `.zip`).
3. Buka **`DanteCut.apk`** di HP Android, izinkan **Instal aplikasi tidak dikenal**, lalu jalankan **Dante Cut**.

### Solusi Jika Gagal Instal APK
- **Konflik paket / tanda tangan berbeda**: Hapus (uninstall) versi **Dante Cut** lama terlebih dahulu, lalu instal ulang `DanteCut.apk`.
- **Diblokir Play Protect**: Ketuk **Detail selengkapnya → Tetap instal**.
- **File tidak bisa dibuka**: Pastikan mengunduh `DanteCut.apk` langsung dari tab **Releases** (file dari tab **Actions** berformat `.zip` dan harus diekstrak dulu).
- **Versi Android tidak didukung**: Minimal **Android 7.0 (API 24)**.
