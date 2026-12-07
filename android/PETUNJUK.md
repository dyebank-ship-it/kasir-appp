# Aplikasi Android Kasir (pembungkus, kasir offline)

STATUS JUJUR: proyek ini ditulis tetapi **belum pernah dikompilasi atau dijalankan** (tempat pembuatnya tidak punya Android SDK). Kemungkinan perlu perbaikan kecil saat pertama kali dibangun. Kirim pesan error dari Android Studio bila ada.

## Mode aplikasi (pembaruan)
- Bawaan: **Aplikasi lengkap** (semua menu, tampilan menyesuaikan layar HP dengan bilah menu bawah). Lewat menu aplikasi bisa diganti ke Kasir Sentuh saja atau Kasir Klasik saja, yang memblokir menu lain.
- Kasir Klasik dirancang untuk layar komputer; di HP pakai Kasir Sentuh.

## Khusus mode kasir (pembaruan)
- Aplikasi hanya membuka halaman kasir: Kasir Sentuh (bawaan, cocok untuk HP/tablet) atau Kasir Klasik, ditambah login, cari pelanggan, dan nota/struk. Alamat lain (dasbor, stok, laporan, keuangan, pengaturan, dst.) diblokir dengan pesan "Aplikasi ini hanya untuk kasir". Tombol "Menu" di Kasir Sentuh kembali ke kasir, bukan ke dasbor.
- Menu aplikasi (tombol Kembali di halaman awal, atau tombol Menu bila ada): ganti alamat server, pilih mode Sentuh atau Klasik, tutup aplikasi.
- Pemblokiran ini hanya di sisi aplikasi; hak akses akun tetap diatur server. Untuk kasir, buat akun berperan karyawan.
- STATUS: perubahan ini ditulis tanpa bisa dikompilasi atau dijalankan di Android (tidak ada Android SDK di lingkungan pembuat).

## Apa yang dilakukannya
- Membuka server Kasir di komputer toko (alamat diisi sekali, mis. `192.168.1.5:5000`) langsung di layar penuh, tanpa bilah browser.
- Menyimpan salinan halaman Kasir (`/kasir`, `/kasir/shopee`, `/kasir/tiktok`) dan file tampilan (`/static/`) di HP setiap kali dibuka saat tersambung. Saat HP tidak tersambung, halaman kasir dibuka dari salinan itu, sehingga **halaman kasir bisa dibuka tanpa koneksi** (hal yang tidak bisa dilakukan browser lewat http biasa).
- Transaksi saat offline diantrekan oleh halaman kasir (offline.js) dan dikirim otomatis begitu tersambung lagi. Daftar barang juga tersimpan di HP.
- Tombol Menu (jika HP punya) membuka isian alamat server untuk diganti.

## Syarat
1. Buka dan **masuk** ke Kasir lewat aplikasi ini **saat tersambung** minimal sekali. Tanpa itu belum ada salinan.
2. Setelah itu, bila HP offline, buka lagi aplikasinya: halaman kasir muncul dari salinan.
3. Yang tidak bisa offline sama seperti di README: harga di luar batas, edit/batal/retur, laporan, nota tercetak, dan semua menu selain tiga kasir. Login pertama dan login ulang butuh koneksi.
4. Server tetap komputer toko; data tidak disimpan permanen di HP selain antrean sementara.

## Cara membangun APK (di komputer Windows)
1. Pasang **Android Studio** (gratis, developer.android.com/studio).
2. Pilih Open, pilih folder `android` ini. Tunggu Gradle selesai sinkron (butuh internet, 5 sampai 15 menit pertama).
3. Menu **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Klik "locate" di notifikasi. File `app-debug.apk` ada di `app/build/outputs/apk/debug/`.
5. Kirim file itu ke HP (kabel USB, WhatsApp ke diri sendiri, atau Drive), buka, izinkan "Instal dari sumber tidak dikenal", lalu pasang.
6. Buka aplikasi **Kasir**, isi alamat komputer toko, masuk.

## Batasan
- APK debug tidak ditandatangani untuk Play Store; hanya untuk dipasang sendiri.
- Hanya Android 7.0 ke atas.
- Alamat server memakai http (jaringan lokal). Bila IP komputer berubah, ganti alamat lewat tombol Menu atau pasang ulang.

## Cara 2: bangun otomatis di GitHub (tanpa Android Studio)
1. Buat akun GitHub (gratis) dan repositori baru **privat**.
2. Unggah seluruh isi folder aplikasi ini (termasuk folder `.github` dan `android`) ke repositori itu. JANGAN unggah folder `instance` (data toko).
3. Buka tab **Actions**, pilih "Bangun APK Kasir", klik **Run workflow**.
4. Tunggu 5 sampai 10 menit. Setelah hijau, buka jalannya, lalu unduh **kasir-apk** di bagian Artifacts. Di dalamnya ada `app-debug.apk`.
5. Pasang di HP seperti biasa. STATUS: workflow ini juga belum pernah dijalankan; bila gagal, salin pesan error dari log ke Claude.
