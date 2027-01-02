# Arise 1.1.0-Alpha.2

Mod Fabric bergaya Vanilla+: kalahkan mob, bangkitkan sebagai pasukan bayangan, lalu perintah mereka satu per satu.

**Status: Alpha (untuk pengujian).** Lihat "Pengujian yang belum selesai" di bagian bawah.

## Fitur
- Shadow Extraction: 3 percobaan, peluang menurun seiring waktu, 22 jenis mob.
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

Mob yang didukung (22): Zombie, Husk, Drowned, Zombie Villager, Zombified Piglin, Skeleton, Stray, Wither Skeleton, Bogged, Parched, Creeper, Spider, Cave Spider, Enderman, Blaze, Vindicator, Pillager, Piglin, Piglin Brute, Witch, Hoglin, Zoglin.

## Persyaratan
| Komponen | Versi |
|---|---|
| Minecraft Java Edition | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.170.0+26.3 |
| Java | 25 |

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

Riwayat sebelumnya: [CHANGELOG.md](CHANGELOG.md).

## Membangun jar
**Di komputer sendiri** (JDK 25, internet):

    ./gradlew build          (Windows: gradlew.bat build)

Hasil: `build/libs/arise-1.1.0-alpha.2.jar` (jangan pakai `-sources.jar`).

**Lewat GitHub** (tanpa memasang JDK): unggah isi folder ini ke repository baru, buka tab *Actions*,
tunggu workflow `build`, lalu unduh *Artifacts*.

Kalau gagal, kirim log error lengkapnya.

## Instalasi
Pasang Fabric Loader untuk 26.3, lalu taruh `arise-1.1.0-alpha.2.jar` dan Fabric API di folder `mods`.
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

## Known Issues
- Poison tidak berlaku pada zombie, skeleton (dan variannya), Spider, Cave Spider, serta Wither. Ini aturan vanilla.
- Cave Spider tidak memberi Poison pada difficulty Easy (aturan vanilla).
- Witch memilih potion dengan logika vanilla, sehingga Harming yang mengenai undead justru menyembuhkannya.
- Piglin dan Hoglin baby mengikuti perilaku vanilla (kurang atau tidak bertarung), dan mata birunya tidak digambar pada Piglin, Hoglin, dan Zoglin baby.
- Zombified Piglin, Zoglin, atau Wither Skeleton di dekat Piglin bisa mengganggu sesaat perilaku Piglin bayangan.
- Potion Witch yang masih melayang saat Witch di-recall bisa lolos dari perlindungan sekutu.

## Pengujian
**Otomatis (GitHub Actions):** aturan inti, audit mixin server, simpan/muat data, AI 22 spesies, efek serangan per difficulty, efek panah, potion Witch, perlindungan sekutu, transformasi, dan komponen crossbow. Hasilnya lihat di tab Actions.

**Manual (sudah lulus sampai Alpha.1 Hotfix 1):** semua item pengujian sebelumnya.

## Pengujian yang belum selesai
Bagian ini hanya memuat item yang belum lulus; item yang sudah dicentang dihapus pada update berikutnya.
Gunakan salinan world.

- [ ] Enam jenis baru: ekstraksi berhasil dan gagal, loot terlindungi
- [ ] Enam jenis baru: summon, recall, Follow, Attack, Guard, simpan dan restart
- [ ] Pillager mengisi ulang dan menembak; crossbow utuh setelah recall
- [ ] Piglin bertarung dengan pedang dan dengan crossbow; Piglin liar tidak ikut marah
- [ ] Piglin Brute memakai kapak emas
- [ ] Witch melempar potion dan minum sendiri; pemilik dan bayangan lain tidak terkena
- [ ] Hoglin dan Zoglin menyeruduk dengan knockback, tidak menyerang pemilik atau sekutu
- [ ] Hoglin dan Zoglin di ruang sempit tetap aman
- [ ] Pasukan campuran (melee, jarak jauh, support) dalam Attack dan Guard
- [ ] 16 jenis lama tetap berperilaku sama
- [ ] Mata biru tepat di wajah enam jenis baru

## Rencana Alpha.3 (belum dibuat)
Breeze, Phantom, Evoker, Vex, Ravager, dan Ghast. Target setelah Alpha.3: 28 jenis.
