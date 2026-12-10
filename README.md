# Terminal JuL — Android MVP

Aplikasi Android Kotlin + Jetpack Compose dengan:
- command runner lokal berbasis `/system/bin/sh` (satu perintah per eksekusi; bukan PTY penuh)
- file explorer pada direktori workspace privat aplikasi
- editor teks sederhana
- deteksi Termux dan bridge opsional untuk membuka sesi Termux

## Batasan penting
Android mengisolasi aplikasi dalam sandbox. APK ini **tidak memasang Termux/Ubuntu secara diam-diam** dan tidak menyertakan root. Pengguna memasang Termux secara terpisah dari sumber resminya. Terminal lokal MVP menjalankan shell Android, bukan Ubuntu. Kiro CLI tidak dijalankan di shell Android ini.

Kiro CLI membutuhkan lingkungan Linux yang didukung. Jalankan Ubuntu/proot dan Kiro di Termux; bridge yang disediakan hanya meminta Termux membuka sesi perintah. Integrasi Kiro yang benar-benar tertanam di panel terminal APK memerlukan PTY + shell Linux yang dapat diakses secara sah oleh aplikasi, bukan sekadar menjalankan `ProcessBuilder`.

## Build APK
1. Instal Android Studio (versi stabil terbaru) dan Android SDK Platform 35.
2. Buka folder `TerminalJuL` di Android Studio.
3. Tunggu Gradle Sync.
4. Pilih Build > Build Bundle(s) / APK(s) > Build APK(s).
5. APK debug biasanya berada di `app/build/outputs/apk/debug/app-debug.apk`.
6. Pindahkan APK ke Samsung ARM64 dan instal. Jika Android meminta izin, izinkan instalasi dari sumber tersebut.

Konfigurasi: minSdk 29 (Android 10), targetSdk 35.

## Termux dan Ubuntu (manual, satu kali)
Pasang Termux dari sumber resmi F-Droid atau rilis GitHub resmi Termux. Hindari mencampur APK Termux dan plugin dari sumber/tanda tangan berbeda.

Di Termux:
```bash
pkg update && pkg upgrade -y
pkg install proot-distro git curl wget -y
proot-distro install ubuntu
proot-distro login ubuntu
apt update && apt upgrade -y
apt install curl git ca-certificates -y
uname -m
ldd --version
```
Lanjutkan instalasi Kiro hanya jika arsitektur dan ABI Linux yang dihasilkan memang didukung oleh rilis Kiro CLI saat ini:
```bash
curl -fsSL https://cli.kiro.dev/install | bash
kiro-cli --version
```
Jangan menganggap keberhasilan instalasi di Ubuntu proot pada Android sebagai dukungan resmi. Kiro CLI dapat gagal karena keterbatasan ABI, libc, atau PTY.

## Terminal dalam APK
Terminal MVP menggunakan satu proses `/system/bin/sh -c` per perintah. Ini cocok untuk `pwd`, `ls`, `cat`, `mkdir`, `echo`, dan perintah non-interaktif. Belum mendukung `vim`, `top` interaktif, `ssh` interaktif, atau Kiro CLI di panel terminal. Untuk sesi Kiro, gunakan tombol "Buka Termux" lalu jalankan Kiro di Ubuntu.

## Keamanan
- Jangan jalankan perintah yang tidak dipahami.
- Terminal tidak meminta akses root.
- Workspace berada di penyimpanan privat aplikasi.
- Jangan menaruh token, password, atau private key di source code.
