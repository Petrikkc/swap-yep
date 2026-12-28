# SwapYep — Pengingat World (Web + Android APK)

Aplikasi pengingat waktu world dengan pop-up notifikasi, suara alarm, pilihan cepat waktu yang dapat dikustomisasi (termasuk satuan detik, menit, jam, dan hari), serta **dukungan alarm native Android (`AlarmManager`)** agar notifikasi dan suara tetap berbunyi meskipun APK ditutup atau layar HP terkunci.

## Mengapa Notifikasi Chrome Tidak Muncul Saat Ditutup?
Jika dijalankan sebagai halaman web/PWA di Chrome tanpa push server, Android membekukan timer JavaScript saat browser ditutup atau layar terkunci.

Di dalam **APK Android SwapYep**, setiap pengingat aktif otomatis didaftarkan ke sistem **`AlarmManager` Android** (`AlarmHelper` & `AlarmReceiver`), sehingga:
- Notifikasi + suara alarm **tetap berbunyi tepat waktu walau aplikasi ditutup atau layar HP mati**.
- Pengingat otomatis dijadwalkan ulang setelah HP di-restart (`BootReceiver`).

---

## Cara Build File `.apk` Lewat GitHub Actions (Gratis, Tanpa Install Android Studio)

1. **Buat repositori baru di GitHub**
   - Buka https://github.com/new
   - Isi nama repositori, misalnya `swapyep-apk`, lalu klik **Create repository**.

2. **Upload seluruh isi folder ini ke GitHub**
   - Di halaman repositori baru, klik **uploading an existing file** (atau gunakan `git push` ke branch `main`).
   - Pastikan seluruh isi folder `C:\Users\USER\.gemini\antigravity\scratch\pengingat-app` ikut ter-upload, **termasuk folder tersembunyi `.github`**, `app`, `build.gradle`, `settings.gradle`, `gradle.properties`, dan file web (`index.html`, `styles.css`, `app.js`, `manifest.json`, `icon.svg`).
   - > **Tips Windows Explorer**: Aktifkan **View -> Show -> Hidden items** agar folder `.github` terlihat saat drag-and-drop ke browser GitHub. (Atau cukup drag seluruh isi folder sekaligus).

3. **Tunggu GitHub Actions Selesai Build**
   - Buka tab **Actions** di repositori GitHub Anda.
   - Workflow **Build SwapYep APK** akan berjalan otomatis (sekitar 1–2 menit).
   - Jika belum berjalan otomatis, klik **Build SwapYep APK** -> **Run workflow**.

4. **Download & Pasang `.apk` di HP Android**
   - Setelah workflow selesai (centang hijau), klik nama run-nya, scroll ke bagian **Artifacts**, lalu unduh **SwapYep-APK**.
   - Ekstrak file `.zip`-nya untuk mendapatkan `app-debug.apk`.
   - Kirim `app-debug.apk` ke HP Android dan install (izinkan **Install unknown apps** jika diminta).
   - Saat pertama kali dibuka di HP, **izinkan notifikasi** agar alarm latar belakang bisa tampil dan berbunyi.
