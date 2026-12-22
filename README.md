# Tweak Launcher

Launcher Android untuk tweak performa **tanpa root**, memakai Shizuku. Tampilannya bisa dikustom penuh.

## Fitur
**Performa**
- Profil Game / Hemat / Normal (animasi, refresh rate, mode hemat daya), bisa diubah, ditambah, dan dihapus.
- Profil khusus per aplikasi dan jadwal profil per jam, berjalan lewat layanan latar.
- Halaman Perawatan: skor kesehatan HP, alat cepat (cache, optimasi, tidurkan aplikasi), aplikasi terakhir dan paling sering dipakai, serta Boost per aplikasi.
- Overlay monitor (Hz, RAM, suhu, baterai) di atas aplikasi lain.
- Optimalkan (compile speed), hentikan paksa, tidurkan aplikasi (dan cari yang jarang dipakai), bersihkan cache, dexopt.
- Atur DPI dan resolusi dengan konfirmasi 15 detik dan kembali otomatis.

**Tampilan**
- Tema siap pakai, mode AMOLED / Gelap / Terang, warna aksen bebas (hex), font, sudut kartu, kepekatan kartu.
- Latar warna polos atau wallpaper sistem dengan redaman.
- Bentuk ikon (squircle, bulat, kotak membulat, kotak, tetesan), ukuran ikon, label, kolom.
- Susunan Beranda: tampil/sembunyi dan urutan (jam, profil, statistik, aplikasi, widget).
- Badge notifikasi di ikon (angka atau titik, warna dan pengecualian per aplikasi), butuh akses notifikasi.
- Mode tampilan PDA (gabungan Palm dan Pocket PC): layar LCD, menu Start, tombol keras, ikon monokrom. Dipilih di Setelan > Tampilan.
- Mode tampilan Windows 95: desktop teal, taskbar, menu Start, jendela abu-abu timbul.
- Mode tampilan Windows XP: bukit dan langit, taskbar biru, tombol start hijau, menu Start dua kolom.
- Mode tampilan DOS: terminal sungguhan (DIR, jalankan program dengan nama atau nomor, MEM, MODE, SH lewat Shizuku), warna hijau, abu-abu, atau amber.
- Mode tampilan Mac OS klasik: bar menu putih, desktop abu-abu berpola, jendela dengan bar judul bergaris dan bayangan hitam.
- Grup aplikasi buatan sendiri di tab Aplikasi (satu aplikasi bisa di banyak grup), tab bisa diganti nama, diurutkan, dan disembunyikan.
- Paket ikon Windows 98 (586 ikon): ganti ikon aplikasi atau ikon sistem sesuka hati, dengan galeri pencarian dan tebak otomatis.
- Mode Windows 95/XP: ketuk jam di taskbar untuk popup kalender dan jam; wallpaper bisa diganti (warna, foto, wallpaper HP) per mode; ikon desktop tersusun di kiri. Mac OS klasik juga memakai ikon di kiri.
- Menu Start Windows 95 mirip aslinya: pita "Windows 95" di kiri, ikon besar, submenu Program berisi semua aplikasi dengan ikonnya.
- Windows 95: menu tahan-lama bergaya klasik (Pindahkan ikon, Susun ikon nama/bawaan, posisi tersimpan); tray punya ikon Wi-Fi (status, nyalakan/matikan via Shizuku), speaker (slider volume, bisukan), dan ikon baterai.
- Mode Windows 95: semua dialog (folder, pembaruan, grup, ikon, dan lainnya) tampil sebagai jendela klasik dengan title bar biru dan tombol timbul.
- Firewall per aplikasi di Perawatan (VPN lokal tanpa root): blokir semua jaringan, hanya Wi-Fi, atau hanya data seluler; tombol blokir semua aplikasi non-sistem.
- Firewall punya dua cara kerja: VPN lokal, atau Shizuku (tanpa VPN, blokir total per aplikasi).
- Blok iklan lewat DNS privat sistem (AdGuard, AdGuard Keluarga, atau host kustom) via Shizuku, untuk seluruh HP tanpa VPN.
- Penguji DNS: ukur kecepatan dan kemampuan blok iklan beberapa penyedia DNS, lalu pakai satu ketukan.
- Windows XP menyamai 95: menu Start dengan "Semua Program" berikon, menu tahan-lama XP (pindah dan susun ikon), dialog bergaya XP, tray dengan Wi-Fi, speaker, dan baterai.
- Mode Windows Phone: layar Start berisi ubin (kecil, sedang, lebar) dengan warna aksen, geser kiri ke daftar aplikasi alfabetis, tahan lama ubin untuk mengedit (lepas, ubah ukuran, pindah).
- Mode Symbian (Nokia S60): layar siaga dengan jam dan bilah pintasan, menu grid 3 kolom, softkey Pilihan/Keluar, menu Pilihan, dialog bergaya S60, wallpaper bisa diganti.
- Windows Phone lebih dekat ke aslinya: ubin berputar (live tile) untuk notifikasi dan baterai, efek miring saat ditekan, seret setelah tahan lama, ikon siluet putih, papan lompat huruf, halaman gaya pivot, tema gelap atau terang.
- Impor paket ikon (.zip PNG/WebP/JPG) di Setelan > Ikon, tampil di galeri, bisa dihapus dan dipakai tebak otomatis.
- Widget Android asli (jam, cuaca, dll), folder, dock, sembunyikan aplikasi.
- Daftar aplikasi gaya daftar (dengan indeks huruf) atau kotak, filter, pencarian.
- Gestur: geser atas/bawah, ketuk dua kali, tahan lama; aksinya bisa dipilih.

**Lainnya**
- Ekspor dan impor semua pengaturan (JSON).
- Pembaruan langsung dari aplikasi (GitHub Releases).

## Cara build dan rilis
1. Repo harus **publik** supaya fitur pembaruan di aplikasi bisa membaca rilis.
2. Setiap push ke `main`, GitHub Actions membuat APK dan **GitHub Release** (`v1.0.<nomor run>`).
3. Pasang APK dari tab Releases untuk pertama kali. Setelah itu, pembaruan cukup lewat **Setelan > Pembaruan**.

> APK memakai keystore tetap `app/release.keystore` supaya versi baru bisa menimpa versi lama. Keystore ini ada di repo, jadi hanya cocok untuk pemakaian pribadi. Jika repo dipakai luas, pindahkan ke GitHub Secrets.

## Cara pakai
1. Pasang Shizuku (Play Store atau github.com/RikkaApps/Shizuku/releases), aktifkan Wireless debugging, jalankan Shizuku.
2. Buka Tweak Launcher, tekan **Beri izin** pada kartu Shizuku.
3. Jadikan Tweak Launcher aplikasi Beranda default.
4. Fitur otomasi butuh izin tambahan yang diminta saat diaktifkan: Akses penggunaan (profil per aplikasi) dan Tampil di atas aplikasi lain (overlay).

## Catatan
- Setelah HP restart, Shizuku perlu dijalankan ulang.
- Paksa refresh rate belum tentu didukung semua HP; jika gagal, aplikasi menampilkan pesan.
- Tanpa root tidak bisa mengubah governor CPU. Tidak ada "RAM booster" karena justru memperlambat.
- Layar kunci Windows 95 di atas lockscreen HP (Setelan > Layar kunci): jam, tombol OK dan geser ke atas membuka kunci asli, bisa dimatikan.
- Tambah gambar PNG satuan ke paket ikon impor (atau paket baru "Ikon_saya") di Setelan > Ikon > Impor paket ikon.
- Folder Game di menu Start Win95 dan XP: Minesweeper dan Solitaire dalam jendela mengambang yang bisa digeser, plus game dari HP yang dipilih di Setelan > Folder Game.
- Winamp mengambang (Start Win95/XP): remote untuk YouTube Music lewat sesi media Android (judul, progres, play/jeda/next/prev, seek, volume), butuh akses notifikasi.
- Tampilan HUD Jarvis di mode Modern (Setelan > Tampilan > Jarvis): cincin jam animasi, indikator melingkar, sapaan dan status.
- Jarvis tahap 2 (mode Modern + HUD): ketuk cincin HUD lalu bicara (id-ID, utamakan offline) untuk buka aplikasi, ganti mode, tanya status; jawaban lewat suara. Opsi di Setelan > Tampilan > Jarvis.
- Jarvis tahap 3: peringatan proaktif (baterai, suhu, RAM, penyimpanan) dan ringkasan pagi di HUD; opsi di Setelan > Tampilan > Jarvis.
- Folder aplikasi: isi jendela putih di Win95/XP, dan ikon folder bisa diganti dari ikon paket (tombol Ganti ikon di jendela folder).
- Jendela folder: tombol pensil (kiri bawah) untuk ubah nama, ganti ikon, tambah/keluarkan aplikasi, hapus folder.
- Perawatan: kartu Aplikasi berjalan (hentikan/tidurkan, urut RAM) dan kartu Jaringan (cek kualitas koneksi, sambung ulang, hemat data).
- Impor paket ikon kini juga .rar (RAR4, via junrar) dan berkas .ico (pembaca ICO sendiri, juga untuk tambah gambar satuan).
- Overlay monitor: opsi kecepatan internet (unduh/unggah) di baris kedua.
- Impor RAR5 lewat 7-Zip JBinding (junrar untuk RAR4 dengan cadangan 7-Zip).
- Overlay monitor: isi bisa dipilih. Suara pengisian daya (mulai, level 60/80/100 dst, pesan dan bahasa bisa diubah).
- Opsi ikon garis neon (Modern): ikon asli diubah otomatis jadi garis neon berwarna dengan glow; tebal, cahaya, warna diatur di Setelan > Ikon.
- Beranda Modern: widget pemutar musik minimalis (judul, spektrum berwarna tema, kontrol) di atas kolom aplikasi.
- Mode mandiri: izin WRITE_SECURE_SETTINGS sekali (via Shizuku/adb) agar profil, profil otomatis, dan blok iklan DNS jalan tanpa Shizuku; hentikan via killBackgroundProcesses, kunci layar/panel notifikasi via Aksesibilitas, daftar berjalan via data penggunaan, sinyal via TelephonyManager.
- Perawatan: kartu Wi-Fi (info band/kanal/sinyal + saran, uji kecepatan unduh/unggah/ping, mode latensi rendah).
- Windows Phone: opsi ikon aplikasi garis putih/hitam (otomatis dari ikon asli), diatur di Tema Windows Phone.
- Grafik forex di Beranda Modern: kartu daftar simbol (emas, BTC, forex, dll) dengan harga, perubahan 24 jam, dan grafik area mini; sumber Biquote atau Deriv, cache untuk offline, ketuk baris untuk grafik besar.
- Grafik forex: pilihan timeframe M15/H1/H4/D1 di pengaturan.
- Grafik forex: endpoint Deriv diperbarui ke api.derivws.com (public), pesan galat tampil di baris bila gagal.
- Halaman Pasar di Beranda Modern (geser kiri): kalender ekonomi USD (WITA) dan berita Bitcoin/Emas Inggris + Indonesia, cache offline.
- Jarvis: jawaban bebas lewat Gemini API (kunci sendiri, opsional); perintah pendek tetap lewat kata kunci, kalimat panjang atau tak dikenali ke AI.
- Jarvis: bila Jawaban AI aktif, semua ucapan langsung ke AI. Halaman Pasar: terjemahan otomatis judul berita Inggris ke Indonesia (opsional).
- Kunci layar: opsi Admin perangkat (DevicePolicyManager.lockNow) selain Shizuku dan Aksesibilitas, metode bisa dipilih di Mode mandiri.
- Gaya ikon "ubin berwarna" (mode Modern): ubin gelap berpendar warna dominan ikon, simbol monokrom/neon satu warna, intensitas dan bentuk bisa diatur.
- Daftar aplikasi: geser jari di bilah huruf kanan langsung menggulir daftar, dengan gelembung huruf.
- Warna aksen: color picker (kotak kejenuhan/kecerahan dan bilah hue) selain swatch dan kode hex.
- Ubin Pengaturan Cepat "Aksesibilitas Tweak": satu ketukan menyalakan/mematikan layanan Aksesibilitas (butuh Mode mandiri), warna ubin menunjukkan status.
- Kartu Status HP: 5 gaya tampilan (batang, cincin, segmen LED, angka besar, ringkas) di Pengaturan > Beranda.
- Beranda: tekan lama ikon lalu seret untuk mengubah urutan (tanpa menggeser = menu); ikon tujuan diberi bingkai aksen.
- Impor paket ikon kini mendukung .7z (dan arsip lain yang dikenali 7-Zip), selain .zip dan .rar.
- Tebak ikon dari paket impor lebih cerdas: alias paket, seluruh label, kata umum (google, android) diabaikan, dan cocok mirip untuk typo kecil.
- Kartu forex di Beranda bisa dilipat; gestur geser kiri dan kanan bisa diatur di Pengaturan Gestur.
- Grafik forex dan pemutar musik kini bagian Beranda yang urutannya bisa diatur di Pengaturan.
- Halaman Pasar: garis waktu sesi trading XAUUSD (Sydney, Tokyo, London, New York) 24 jam dengan penanda waktu sekarang.
- Sesi trading: arsiran pada jam yang biasanya volatil (London buka, tumpang tindih London dan New York).
- Berita Pasar: tambah sumber Bloomberg Technoz (Bitcoin dan emas).
- Urutan halaman: Pasar, Beranda, Perawatan, Aplikasi (Pasar di kiri Beranda), dengan transisi geser halus.
- Pengingat pasar: notifikasi 15 menit sebelum berita USD berdampak tinggi dan 10 menit sebelum sesi London dan New York buka (opsional).
- Kartu sesi trading menampilkan hitung mundur buka dan tutup sesi berikutnya.
- Tema tambahan: Retro Terminal, Kertas, dan preset Cyberpunk Es, Darah, Emas; tema bisa dibagikan dan dimuat sebagai berkas.
- Kalender ekonomi: tanda (+) dan (-) perkiraan arah XAUUSD dan BTCUSD dari prakiraan versus data sebelumnya.
