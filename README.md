# ULTheme V0.2 — Ultra-Light Android Launcher & AI Theme Studio

Pembaruan besar dari V0.1 untuk mengatasi penggunaan RAM & beban UI pada perangkat Android (khususnya vivo Y27s / Funtouch OS) sekaligus mengaktifkan seluruh 5 tab utama.

## Optimasi Performa Utama di V0.2
1. **Menghapus `material-icons-extended`** (memangkas ukuran APK & penggunaan memori Compose secara drastis).
2. **`IconCache` berbasis `LruCache`** yang memuat bitmap ikon secara asinkron di `Dispatchers.IO` — tidak lagi membuat bitmap di UI thread.
3. **Menghapus penyimpanan objek `Drawable` mentah** dari `InstalledApp`.
4. **Jam real-time berbasis `ACTION_TIME_TICK`** dari sistem Android (nol polling coroutine).
5. **Mode `LITE` benar-benar aktif**: menonaktifkan animasi transisi Drawer, membatasi cache ikon ke 72px / maks 3 MB.
6. **Penyimpanan tema JSON lokal ringan** tanpa overhead kompilasi Room KSP (tetap ramah laptop 4 GB RAM).
7. **Auto-trim memori** lewat `onTrimMemory()` + tombol **Bersihkan Cache Ikon** + **Memory Monitor** live.

## Fitur yang Berfungsi Penuh
- **Home:** Status default launcher, peluncur cepat ke Home, monitor RAM & cache ikon.
- **Create:** Generator tema dari prompt teks — berjalan **offline & Rp0** secara lokal, atau menggunakan **Gemini API** jika kamu mengisi API key pribadi di tab Settings.
- **Editor:** Preview langsung, ubah nama tema, warna latar & aksen hex, ukuran jam, transparansi dock, tanggal, dan petunjuk gestur.
- **Themes:** 4 tema bawaan + seluruh tema kustom (Pakai, Salin, Ekspor JSON via Share, Impor JSON tervalidasi, Hapus).
- **Settings:** Profil performa (`LITE` / `BALANCED` / `ADVANCED`), grid kolom (3–6), ukuran ikon, urutan A–Z/Z–A, label, dock, ketuk 2x Home buka Studio, kelola aplikasi tersembunyi, API key Gemini opsional, dan bersihkan cache.
- **Launcher Home & App Drawer:** Tahan lama ikon untuk **Info Aplikasi** atau **Sembunyikan dari Drawer**.
