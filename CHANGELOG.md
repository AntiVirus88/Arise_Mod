# Changelog Arise

Riwayat lengkap, terbaru di atas. README hanya memuat dua versi terakhir.

## Arise 1.1.0-Alpha.2
Versi alpha untuk pengujian, bukan rilis stabil.

- Enam Shadow baru: Pillager, Piglin, Piglin Brute, Witch, Hoglin, Zoglin (total 22).
- Piglin, Brute, Hoglin, dan Zoglin tetap memakai AI Brain vanilla; adapter hanya menentukan target dan tujuan jalan.
- Efek merugikan dari bayangan (potion, panah, gigitan) tidak mengenai pemilik, sekutu, villager, atau mob yang bukan musuh.
- Witch bayangan menyerang Raider musuh, bukan menyembuhkannya.
- Piglin, Brute, dan Hoglin bayangan tidak berubah; yang liar tetap seperti vanilla.
- Bayangan yang terluka tidak mengajak kawanan Piglin atau Hoglin marah.
- Crossbow yang sudah terisi tetap terisi setelah recall.
- Author mod: AntiVirus88.

## Arise 1.1.0-Alpha.1 Hotfix 1
Laporan: Cave Spider dan Bogged tidak memberi Poison.

- Diperiksa: bayangan memakai serangan gigitan dan panah asli vanilla. Kode serangan tidak diubah.
- Penyebab gejala: aturan vanilla. Semua undead, Spider, dan Cave Spider kebal Poison; hanya Parched yang kebal Weakness.
- Ditambahkan uji regresi di server self-test: Cave Spider pada Easy, Normal, Hard, serta isi panah Bogged, Parched, Stray, dan Skeleton.

## Arise 1.1.0-Alpha.1
Versi alpha untuk pengujian, bukan rilis stabil.

- AI Shadow modular: kemampuan serang bawaan tiap mob dipertahankan; hanya perilaku berkeliaran, kabur, merusak block, dan menarget bebas yang dimatikan.
- Lima Shadow baru: Cave Spider, Bogged, Parched, Vindicator, Zombified Piglin (total 16).
- Blaze memakai goal serangan vanilla; fireball-nya tetap tidak menyalakan api.
- Zombified Piglin netral: tidak menyerang lebih dulu dan tidak mengajak piglin lain marah.
- Data versi 3 dengan ciri spesies yang bisa diperluas; data 1.0.5 tetap dimuat.
- Tempat summon diperiksa untuk seluruh badan entity.

## Arise 1.0.5
Fokus keamanan data dan kestabilan.

- Transaksi loot langsung ditulis ke disk, sehingga data tidak tertinggal dari dunia setelah crash.
- Jika dunia mundur setelah crash: ritual yang mobnya hidup lagi dibatalkan, dan loot ritual yang sudah menjadi bayangan tidak diberikan ulang.
- Hopper dan hopper minecart tidak bisa mengambil loot selama ritual berlangsung.
- Data divalidasi dan dimigrasikan (versi 2). Tipe bayangan atau item yang tidak dikenali disimpan utuh, tidak diubah menjadi Zombie.
- Cadangan otomatis `data/arise/shadows.dat.bak` dan `.bak2` setiap server dinyalakan.
- Guard: keluar dari radius 10 block berarti berhenti bertarung dan pulang; dipindahkan bila tersangkut 5 detik atau lebih dari 14 block.
- CI menyalakan server asli untuk memeriksa mixin server serta simpan/muat data.

**Memulihkan data:** tutup world, salin `shadows.dat.bak` menjadi `shadows.dat`, lalu buka lagi. Loot yang sudah diambil sejak cadangan itu tidak kembali.

## Arise 1.0.4
- Iron Golem dan Snow Golem tidak menyerang bayangan; Villager (dan Wandering Trader) tidak kabur.
- Mode Attack langsung menyerang mob hostile yang terlihat dalam 12 block dari pemain. Enderman, Piglin, dan Zombified Piglin yang tenang serta Warden tidak diserang duluan. Guard tetap 10 block dari posnya.
- Creeper bayangan bermuatan menampilkan aura petir.
- Bayangan hampir hitam pekat dengan mata biru menyala. Lapisan luar Drowned, pakaian Stray, dan pakaian profesi Zombie Villager disembunyikan.
- Jejak asap halus saat berjalan, percikan biru saat menyerang.
- Lingkaran bayangan membuka dan menutup bertahap.
- Gerakan diam berbeda untuk tiap jenis.

## Arise 1.0.3 — Stable Release (kandidat)

### Fitur baru
- **Mode Guard dan Attack** per bayangan, tersimpan permanen.
- Perintah `/arise status` dan `/arise recover`.
- Peringatan saat masuk world bila masih ada ritual tertunda.

### Perintah Guard dan Attack
Shift + klik kanan bayanganmu, atau pilih slot di panel K lalu klik tombol mode.
- **Guard:** menjaga posisimu saat perintah diberikan (radius 10 block), menyerang musuh di area itu, lalu kembali.
- **Attack:** mengikutimu dan melindungimu (target sampai 20 block darimu).
- Saat disummon lagi, pos Guard dipakai kembali bila masih satu dimensi dan dalam 32 block. Jika tidak, pindah ke posisimu.

### Keamanan loot dan data
- Loot ritual kini berupa item vanilla asli yang dikunci di tempat mob mati, bukan salinan di data mod. Item terlihat tetapi belum bisa diambil.
- Gagal atau kedaluwarsa: item dibuka. Berhasil: item digantikan bayangan.
- Data bayangan tidak gagal dimuat hanya karena satu item perlengkapan tidak dikenali.

### Memulihkan loot sebelum melepas mod
1. `/arise status` untuk melihat ritual dan lokasinya.
2. `/arise recover` (milikmu) atau `/arise recover all` (operator, semua pemain).
3. Kunjungi lokasi tersebut dan ambil item-nya.

Jika mod telanjur dilepas, item yang terkunci tetap ada di world dan bisa diambil setelah chunk-nya termuat sekitar 27 menit.
Bayangan tersimpan hanya bisa dipakai selama mod terpasang.

### Summon
- Posisi 2 sampai 4 block dari pemain, berformasi sesuai jumlah, tidak bertumpuk, tidak di cairan atau api, dan tidak menembus dinding.
- Bila tidak ada ruang aman, bayangan tetap tersimpan.

### Perubahan teknis
- Data 1.0.2 dibaca apa adanya; field baru punya nilai bawaan.
- Jangan kembali ke 1.0.2 di world yang sama: loot ritual tertunda dari 1.0.3 tidak dikenalinya.
- GitHub Actions menjalankan `tools/RulesTest.java` dan membuat Release untuk tag `v*`.

### Cara menguji persistensi
Simpan beberapa jenis bayangan (termasuk yang memegang senjata), atur mode berbeda, tutup Minecraft sepenuhnya,
buka lagi, lalu cocokkan jumlah, jenis, perlengkapan, dan mode di panel K.

### Keterbatasan
- Hopper di bawah lokasi kematian tetap bisa menyedot item yang terkunci (diperbaiki di 1.0.5).
- Profesi Zombie Villager tidak dipertahankan.
- Semua bayangan ditarik saat pemilik mati, keluar, atau pindah dimensi, termasuk yang Guard.
- Bayangan Guard di chunk yang tidak termuat otomatis tersimpan.

## Perubahan 1.0.2
- Lingkaran bayangan bergaya piksel, transparan, dengan tepi biru menyala.
- Shadow Storage menjadi **Shadow Preservation**: 15 slot, 5 kolom, bisa digulir, pilih yang disummon, lepaskan bayangan.
- Peluang ekstraksi 50% pada 5 detik pertama, lalu turun sampai 10% pada 2 menit.
- Mob baru: Spider, Enderman, Husk, Drowned, Stray, Blaze, Wither Skeleton, Zombie Villager.
- Perbaikan: fireball tidak menyalakan api, bayangan ditarik sebelum berubah di air atau salju, hologram tidak menghalangi klik, pencarian target disebar antar tick.

Mob yang didukung: Zombie, Husk, Drowned, Zombie Villager, Skeleton, Stray, Wither Skeleton, Creeper, Spider, Enderman, Blaze.

## Perubahan 1.0.1
- Panel semi-transparan dengan tema biru (gelap ke terang).
- Jeda 0,8 detik di panel ekstraksi sebelum hasil keluar.
- Animasi summon (lingkaran di pemain, lalu bayangan naik dari tanah) dan recall (turun, lalu kembali ke pemain).
- Shadow baru aktif setelah animasi summon selesai (1,8 detik). R saat animasi membatalkan summon.

## Perubahan 1.0.0
- Prototype pertama: Shadow Extraction untuk Zombie, Skeleton, dan Creeper, storage 6 slot, tombol R, K, dan G.
