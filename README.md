# Arise 1.0.5

Mod Fabric bergaya Vanilla+: kalahkan mob, bangkitkan sebagai pasukan bayangan, lalu perintah mereka satu per satu.

**Status: kandidat Stable.** Lihat "Pengujian yang belum selesai" di bagian bawah.

## Fitur
- Shadow Extraction: 3 percobaan, peluang menurun seiring waktu, 11 jenis mob.
- Shadow Preservation: 15 slot, pilih yang disummon, lepaskan bayangan.
- Summon dan recall beranimasi, mode Guard dan Attack per bayangan.
- Loot ritual aman dari restart dan bisa dipulihkan.

## Keybinding
| Tombol | Fungsi |
|---|---|
| R | Summon bayangan terpilih / recall semua |
| K | Shadow Preservation |
| G | Panel Shadow Extraction |
| Shift + klik kanan | Menu perintah bayangan |

## Persyaratan
| Komponen | Versi |
|---|---|
| Minecraft Java Edition | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.170.0+26.3 |
| Java | 25 |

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

## Membangun jar
**Di komputer sendiri** (JDK 25, internet):

    ./gradlew build          (Windows: gradlew.bat build)

Hasil: `build/libs/arise-1.0.5.jar` (jangan pakai `-sources.jar`).

**Lewat GitHub** (tanpa memasang JDK): unggah isi folder ini ke repository baru, buka tab *Actions*,
tunggu workflow `build`, lalu unduh *Artifacts*.

Kalau gagal, kirim log error lengkapnya.

## Instalasi
Pasang Fabric Loader untuk 26.3, lalu taruh `arise-1.0.5.jar` dan Fabric API di folder `mods`.
Untuk multiplayer, server dan setiap client memerlukan keduanya.

## Cara bermain
1. Bunuh mob yang didukung (lihat daftar di bawah) dengan tanganmu sendiri (senjata atau panahmu).
2. Loot terkunci di tanah (terlihat, belum bisa diambil), dan hologram serta lingkaran bayangan muncul di tempat mob mati. XP tetap jatuh.
3. Dekati (5 block), tekan **G**, lalu **BANGKITKAN**. Maksimal 3 percobaan; peluang 50% dan menurun seiring waktu.
4. Gagal tiga kali: loot vanilla dijatuhkan. Berhasil: animasi lima tahap, lalu bayangan tersimpan.
5. **R**: panggil bayangan yang dipilih, tekan lagi untuk menarik.
6. **K**: buka Shadow Preservation (K atau ESC untuk menutup).

Kapasitas maksimal 15. Bayangan yang mati atau Creeper yang meledak pulih setelah 30 detik.
Bayangan tersimpan yang terluka pulih 1 HP tiap 2 detik.
Peluang dan durasi diatur di `src/main/java/arisemod/config/AriseConfig.java`.

## Keputusan yang di luar spesifikasi
- Tombol **G** ditambahkan, supaya panel tidak tiba-tiba merebut kursor di tengah pertarungan.
- Ritual yang dibiarkan 5 menit (di chunk termuat) melepaskan loot-nya. Maksimal 8 ritual tertunda per pemain.
- Barang yang dipungut mob darimu tetap dikembalikan saat ekstraksi berhasil.
- Bayangan dengan perlengkapan alami menyimpannya.

## Keamanan world
- Tidak ada block, biome, struktur, atau worldgen baru, dan tidak ada block yang diubah.
- Bayangan tidak pernah disimpan ke chunk, tidak bisa lewat portal, dan tidak bisa berkonversi.
- Ledakan Creeper bayangan diganti damage langsung, tanpa ledakan vanilla.
- Data mod ada di `data/arise/` di dalam folder world.
- **Sebelum menghapus mod**, jalankan `/arise recover all` (lihat bagian 1.0.3).

## Keterbatasan prototype
- Armor dan senjata yang dipakai bayangan tetap berwarna asli.
- Bayangan tidak menyerang pemain (tanpa PvP).
- Teks GUI berbahasa Indonesia.

## Pengujian yang belum selesai
Bagian ini hanya memuat item yang belum lulus; item yang sudah dicentang dihapus pada update berikutnya.
Gunakan salinan world.

- [ ] Melepas mod dari salinan world: tidak rusak, loot tidak hilang
- [ ] 1.0.4: golem dan villager mengabaikan bayangan
- [ ] Data bayangan 1.0.4 tetap utuh setelah update (jumlah, perlengkapan, mode)
- [ ] Simpan/muat: tutup Minecraft saat ritual tertunda, buka lagi, loot dan percobaan sama
- [ ] Crash: matikan paksa Minecraft tepat setelah membunuh mob, lalu setelah ekstraksi berhasil; tidak ada bayangan atau item ganda
- [ ] Hopper di bawah loot tidak mengambil apa pun sampai ritual selesai
- [ ] Guard dipancing keluar radius: kembali ke pos
- [ ] Multiplayer: pemain lain tidak bisa mengambil loot terkunci, memakai ritual, atau memerintah bayanganmu
- [ ] Mod removal: `/arise recover all`, lepas mod, item bisa diambil dan world tetap normal
