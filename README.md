# Arise 1.0.3

Mod Fabric bergaya Vanilla+: kalahkan mob, bangkitkan sebagai pasukan bayangan, lalu perintah mereka satu per satu.

**Status: kandidat Stable.** Label Stable menunggu checklist pengujian 1.0.3 di bawah selesai.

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
- Hopper di bawah lokasi kematian tetap bisa menyedot item yang terkunci.
- Profesi Zombie Villager tidak dipertahankan.
- Semua bayangan ditarik saat pemilik mati, keluar, atau pindah dimensi, termasuk yang Guard.
- Bayangan Guard di chunk yang tidak termuat otomatis tersimpan.

### Checklist 1.0.3 (belum diuji)
- [ ] Ekstraksi 3 kesempatan; gagal membuka loot tepat satu kali
- [ ] Ritual tertunda bertahan setelah Minecraft ditutup
- [ ] `/arise recover` tidak menggandakan item
- [ ] Data, perlengkapan, dan mode bayangan bertahan setelah restart
- [ ] Guard tidak meninggalkan radius; Attack tetap mengikuti
- [ ] Summon 1, 3, 8, 15 di area luas dan sempit
- [ ] Pindah dimensi dan chunk tanpa entity ganda
- [ ] Melepas mod dari salinan world: tidak rusak, loot tidak hilang
- [ ] Multiplayer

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

Hasil: `build/libs/arise-1.0.3.jar` (jangan pakai `-sources.jar`).

**Lewat GitHub** (tanpa memasang JDK): unggah isi folder ini ke repository baru, buka tab *Actions*,
tunggu workflow `build`, lalu unduh *Artifacts*.

Kalau gagal, kirim log error lengkapnya.

## Instalasi
Pasang Fabric Loader untuk 26.3, lalu taruh `arise-1.0.3.jar` dan Fabric API di folder `mods`.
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
- Creeper bermuatan tetap meledak lebih kuat, tetapi tidak menampilkan aura petirnya.
- Iron Golem dan Snow Golem masih bisa menyerang bayangan; villager bisa kabur darinya.
- Bayangan tidak menyerang pemain (tanpa PvP).
- Teks GUI berbahasa Indonesia.

## Riwayat pengujian (sampai 1.0.2)
Tanda centang mencerminkan hasil pengujian sebelum 1.0.3. Gunakan salinan world saat menguji.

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
