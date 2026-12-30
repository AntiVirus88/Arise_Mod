# Arise 1.0.2 (Prototype)

Kalahkan mob yang didukung, lalu bangkitkan sebagai pasukan bayangan.

## Persyaratan
| Komponen | Versi |
|---|---|
| Minecraft Java Edition | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.170.0+26.3 |
| Java | 25 |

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

## Membangun jar
**Di komputer sendiri** (JDK 25, internet):

    ./gradlew build          (Windows: gradlew.bat build)

Hasil: `build/libs/arise-1.0.2.jar` (jangan pakai `-sources.jar`).

**Lewat GitHub** (tanpa memasang JDK): unggah isi folder ini ke repository baru, buka tab *Actions*,
tunggu workflow `build`, lalu unduh *Artifacts*.

Kalau gagal, kirim log error lengkapnya.

## Instalasi
Pasang Fabric Loader untuk 26.3, lalu taruh `arise-1.0.2.jar` dan Fabric API di folder `mods`.
Untuk multiplayer, server dan setiap client memerlukan keduanya.

## Cara bermain
1. Bunuh mob yang didukung (lihat daftar di bawah) dengan tanganmu sendiri (senjata atau panahmu).
2. Loot ditahan, dan hologram serta lingkaran bayangan muncul di tempat mob mati. XP tetap jatuh.
3. Dekati (5 block), tekan **G**, lalu **BANGKITKAN**. Maksimal 3 percobaan; peluang 50% dan menurun seiring waktu.
4. Gagal tiga kali: loot vanilla dijatuhkan. Berhasil: animasi lima tahap, lalu bayangan tersimpan.
5. **R**: panggil semua bayangan, tekan lagi untuk menarik.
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
- **Sebelum menghapus mod**, selesaikan semua ritual. Loot yang masih ditahan tidak akan bisa diambil.

## Keterbatasan prototype
- Creeper bermuatan tetap meledak lebih kuat, tetapi tidak menampilkan aura petirnya.
- Iron Golem dan Snow Golem masih bisa menyerang bayangan; villager bisa kabur darinya.
- Bayangan tidak menyerang pemain (tanpa PvP).
- Teks GUI berbahasa Indonesia.

## Checklist pengujian di dalam game
Tidak satu pun sudah diuji di game. Gunakan salinan world.

- [x] Mod termuat di 26.3
- [x] Panel muncul untuk Zombie, Skeleton, Creeper
- [x] Gagal mengurangi kesempatan; 3x gagal menjatuhkan loot satu kali
- [x] Berhasil: kelima tahap animasi berjalan dan bayangan tersimpan
- [x] Model bayangan tampak gelap (mixin kosmetik; jika tidak, game tetap jalan)
- [x] R memanggil dan menarik; K membuka storage
- [x] Kapasitas berhenti di 6/6
- [x] Data bertahan setelah keluar-masuk; tidak ada loot atau entity ganda
- [x] Creeper bayangan tidak merusak block
- [ ] Menghapus mod dari salinan world tidak merusaknya
- [ ] Multiplayer: pemain lain tidak bisa memakai ritualmu
