# GAME-CRACK

## Status ekstraksi

Repositori ini sedang disiapkan sebagai proyek game yang bisa diedit ulang.

File asal `game.zip` merupakan APK Android berbasis Unity, bukan proyek Unity lengkap. Pemeriksaan menemukan data utama Unity di `assets/bin/Data/data.unity3d` (sekitar 96 MB), tetapi belum ada source C#, scene Unity, atau project settings asli yang bisa langsung dibuka sebagai proyek.

## Struktur kerja

```
UnityProject/
  Assets/
    Art/Characters/
    Art/Environment/
    Audio/
    Materials/
    Scenes/
    Scripts/
    Textures/
```

Folder tersebut adalah kerangka proyek baru. Folder masih kosong sampai aset dari paket Unity berhasil diekspor.

## Aset yang berhasil diekstrak

Paket awal berisi gambar banner notifikasi dan ikon aplikasi dari APK. File ZIP hasil ekstraksi awal disiapkan terpisah di percakapan ini sebagai `GAME-CRACK-EXTRACTED.zip`.

## Tahap berikutnya

1. Ekstrak `data.unity3d` menggunakan AssetRipper atau AssetStudio yang cocok dengan versi Unity game.
2. Periksa hasil ekspor: model, tekstur, audio, animasi, dan scene.
3. Masukkan aset yang memang boleh digunakan ke folder `UnityProject/Assets/`.
4. Buat ulang gameplay dan script yang tidak tersedia dari APK.

**Penting:** APK tidak menjamin source asli bisa dipulihkan. Jangan menganggap hasil dekompilasi sebagai source project asli. Gunakan aset hanya jika kamu memiliki hak atau izin untuk menggunakannya.
