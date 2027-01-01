# Arise 1.1.0-Alpha.1

Mod Fabric bergaya Vanilla+: kalahkan mob, bangkitkan sebagai pasukan bayangan, lalu perintah mereka satu per satu.

**Status: Alpha (untuk pengujian).** Lihat "Pengujian yang belum selesai" di bagian bawah.

## Fitur
- Shadow Extraction: 3 percobaan, peluang menurun seiring waktu, 16 jenis mob.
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

Mob yang didukung (16): Zombie, Husk, Drowned, Zombie Villager, Zombified Piglin, Skeleton, Stray, Wither Skeleton, Bogged, Parched, Creeper, Spider, Cave Spider, Enderman, Blaze, Vindicator.

## Persyaratan
| Komponen | Versi |
|---|---|
| Minecraft Java Edition | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.170.0+26.3 |
| Java | 25 |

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

Riwayat sebelumnya: [CHANGELOG.md](CHANGELOG.md).

## Membangun jar
**Di komputer sendiri** (JDK 25, internet):

    ./gradlew build          (Windows: gradlew.bat build)

Hasil: `build/libs/arise-1.1.0-alpha.1.jar` (jangan pakai `-sources.jar`).

**Lewat GitHub** (tanpa memasang JDK): unggah isi folder ini ke repository baru, buka tab *Actions*,
tunggu workflow `build`, lalu unduh *Artifacts*.

Kalau gagal, kirim log error lengkapnya.

## Instalasi
Pasang Fabric Loader untuk 26.3, lalu taruh `arise-1.1.0-alpha.1.jar` dan Fabric API di folder `mods`.
Untuk multiplayer, server dan setiap client memerlukan keduanya.

## Cara bermain
1. Bunuh mob yang didukung (lihat daftar di atas) dengan tanganmu sendiri (senjata atau panahmu).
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
- **Sebelum menghapus mod**, jalankan `/arise recover all` (lihat [CHANGELOG.md](CHANGELOG.md)).

## Keterbatasan prototype
- Armor dan senjata yang dipakai bayangan tetap berwarna asli.
- Bayangan tidak menyerang pemain (tanpa PvP).
- Teks GUI berbahasa Indonesia.

## Pengujian yang belum selesai
Bagian ini hanya memuat item yang belum lulus; item yang sudah dicentang dihapus pada update berikutnya.
Gunakan salinan world.

- [x] Melepas mod dari salinan world: tidak rusak, loot tidak hilang
- [x] 16 jenis: ekstraksi berhasil dan gagal, loot terlindungi, summon dan recall
- [x] 11 jenis lama masih menyerang, Guard, dan Attack seperti sebelumnya
- [ ] Cave Spider memanjat dan memberi Poison (Normal/Hard)
- [ ] Bogged memberi Poison; Parched memberi Weakness
- [x] Vindicator mengejar dengan kapak, tidak membuka atau merusak pintu
- [x] Zombified Piglin (dewasa dan baby) diam sampai diprovokasi; piglin liar tidak marah massal
- [x] Kelima jenis baru: perlengkapan dan ciri bertahan setelah restart, tanpa entity atau loot ganda
- [x] Mata biru tepat di wajah kelima jenis baru
