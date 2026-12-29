# City-Fictor

Aplikasi Android 3D berbasis Kotlin, Jetpack Compose, dan OpenGL ES dengan shader halus (`SmoothShaderProgram`) yang memadukan **Zona Desa** dan **Zona Kota**, lengkap dengan karakter pemain, NPC, lalu lintas, kontrol sentuh, serta **HP dalam game**.

## Fitur Utama

- **Map 3D Desa & Kota Hybrid (`CityFictorRenderer`)**
  - Shader smooth: hemisphere ambient, Blinn-Phong specular, Fresnel rim light, fog atmosferik, refleksi jalan basah (`uWetness`), awan bergerak, bayangan kontak mengikuti matahari, serta waktu (`Siang`, `Senja`, `Malam`) & cuaca dinamis (`Cerah`, `Mendung`, `Hujan`).
  - Zona Desa (rumah atap terakota, air mancur, pasar, pohon bergoyang, lentera), sungai berkilau, jembatan kayu melengkung, serta Zona Kota (gedung kaca dengan jendela bercahaya, jalan raya, monumen kristal, mobil bergerak).
  - **Interior Bangunan Bisa Dimasuki**: Masuk ke **Kafe Desa** dan **City Mart Showroom** lewat portal pintu bercahaya dengan transisi halus dan NPC interior.
- **Kendaraan Pribadi, Dunia Hidup & Audio Prosedural (`GameAudioEngine`)**
  - Mobil & **motor sport pribadi** yang bisa dikendarai di desa dan kota lengkap dengan tombol gas, rem, belok kiri/kanan, klakson, lalu lintas mobil & motor AI, **7 burung 3D mengepak**, riak busa sungai mengalir, serta kustomisasi warna cat.
  - Suara dunia prosedural real-time: aliran sungai sesuai jarak, kicauan burung, hujan, deru mesin mobil, knalpot motor, lompat, klakson, bangun objek, koin, dan portal (bisa di-mute langsung dari HUD).
  - Mengatur pemasangan karakter, 6 NPC (4 eksterior & 2 interior), kamera third-person (geser layar untuk orbit), `SetJoystick(x, y)`, dan `Jump()`.
- **Auto-Save, Upload Kota & Upload Karakter**
  - **Save Otomatis** setiap 6 detik selama bermain dan setiap ada perubahan penting (saldo, misi, posisi pemain/mobil/motor, kota, profil karakter, foto avatar, pengaturan suara) lengkap dengan indikator waktu `"Tersimpan HH:mm"`.
  - **Upload & Simpan Kota (`.json`)** langsung dari Studio Kota 3D.
  - **Upload Karakter**: ganti nama karakter, unggah foto avatar (tanpa izin penyimpanan luas) yang otomatis mengambil warna dominan untuk diterapkan ke jaket 3D, serta ekspor/impor profil karakter `.json`.
- **Kenal File Eksternal 3D (`.obj`, `.glb`, `.gltf`, Tekstur, `.fbx`, `.mtl`, `.json`)**
  - Mendukung buka langsung dari luar APK (`ACTION_VIEW` & `ACTION_SEND`) maupun lewat tombol **Impor .OBJ / .GLB / .GLTF / Tekstur** di Studio Kota 3D.
  - Berkas `.obj` langsung diparsing dan dirender sebagai model 3D di atas pedestal di dalam dunia game; `.glb`/`.gltf` dibaca metadata mesh/node/material/teksturnya; gambar tekstur disimpan & siap dipakai; `.json` otomatis dideteksi sebagai kota atau profil karakter.
- **HP Dalam Game (9 Aplikasi)**
  - **DANA Wallet (Simulasi Virtual)**: Top up kas game (Rp) dari saldo DANA simulasi & konversi mata uang **Rp / USD ($) / BC**.
  - **Trading Pro**: Grafik harga langsung (mode Garis & Candlestick OHLC), total ekuitas portofolio (USD), beli `1x` / `5x`, jual semua, dan perhitungan PnL untuk `BC/USD`, `CFR/RP`, `VLG/RP`, serta `GLD/USD`.
  - **Belanja & Kustom 3D**: Profil & upload karakter, jaket, topi/helm/mahkota, warna visor, warna cat mobil, Sepatu Turbo Dash (+35% kecepatan), Mini Hover Drone, dan properti.
  - **GPS Minimap**: Peta interaktif desa, kota, interior, posisi mobil/motor, NPC, portal, dan penunjuk arah misi (waypoint) langsung di HUD maupun aplikasi GPS.
  - **Pesan NPC**: Kotak masuk pesan & notifikasi event dengan balasan cepat berhadiah atau penunjuk waypoint.
  - **Browser & Chrome**: Pencarian panduan internal serta tombol langsung **Buka & Cari di Chrome**.
  - **Misi & Event**: 9 misi cerita berbab dan 4 event aktif berhadiah Rp, USD, dan BC dengan pintasan arah GPS.
  - **Aset Legal**: Panduan impor aset pribadi secara legal (daftar periksa) dan pemeriksa metadata/header file lokal yang aman tanpa izin penyimpanan luas (SAF).
  - **Shader & Sistem**: Ubah waktu (`Siang` / `Senja` / `Malam`), cuaca (`Cerah` / `Mendung` / `Hujan`), reset posisi karakter, dan reset progres.
- **Studio Kota 3D (Editor Prosedural Tanpa Unity)**
  - Atur **Ukuran Map** (0.75x–1.80x), **Tinggi Gedung** (0.5x–2.2x), **Kepadatan Pohon Desa**, dan **Jumlah Lalu Lintas** (0–8 kendaraan) secara real-time.
  - **Mode Gabungan Wilayah**: pilih **Desa + Kota**, **Kota Penuh (Megakota)**, atau **Desa Asri**.
  - **Pasang & Gabung Model 3D**: pasang rumah, gedung, pohon, lampu, kristal, kios, air mancur, bangku, paket gabungan (`Paket Kios+`, `Paket Blok+`, `Paket Taman+`), **gabung 2–4 objek terdekat menjadi 1 grup model**, duplikasi, rotasi, skala, preset otomatis (**Bangun Kota Otomatis**), upload/simpan kota `.json`, serta impor aset 3D eksternal.
- **Konfigurasi APK (`City-Fictor.apk`)**
  - Langsung dapat dimainkan tanpa perlu Unity atau alat tambahan.
  - Setiap build (`./gradlew assembleDebug` / build otomatis) langsung menjalankan `exportCityFictorApk` dan memperbarui `app/City-Fictor.apk` serta `app/build/outputs/apk/city-fictor/City-Fictor.apk` (selain output standar `app-debug.apk`).

> Seluruh saldo Rp, USD ($), BC, top up DANA, belanja online, dan aktivitas trading di dalam aplikasi adalah simulasi virtual.

