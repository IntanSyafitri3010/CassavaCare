<div align="center">

# 🌿 CassavaCare

**Aplikasi Android untuk membantu identifikasi dan informasi penyakit singkong, dilengkapi pustaka penyakit serta riwayat lokal menggunakan SQLite.**

[https://img.shields.io/badge/JAVA-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white]
[https://img.shields.io/badge/ANDROID-3DDC84?style=for-the-badge&logo=android&logoColor=white]
[https://img.shields.io/badge/SQLITE-003B57?style=for-the-badge&logo=sqlite&logoColor=white]
[https://img.shields.io/badge/GRADLE-02303A?style=for-the-badge&logo=gradle&logoColor=white]

</div>

---

## ✨ Tentang Aplikasi

**CassavaCare** adalah aplikasi Android berbasis Java yang membantu pengguna mengenali penyakit pada tanaman daun singkong dengan mudah. Dilengkapi dengan fitur pemilihan/pemrosesan gambar, pustaka informasi penyakit singkong, serta penyimpanan riwayat lokal menggunakan SQLite.

---

## 🎯 Fitur Utama

| Ikon | Fitur | Keterangan |
| :---: | :--- | :--- |
| 📷 | **Input Gambar** | Memilih atau memuat gambar daun singkong untuk diproses |
| 📚 | **Pustaka Penyakit Singkong** | Menampilkan daftar informasi penyakit pada tanaman singkong |
| 🕘 | **Riwayat Pemeriksaan** | Menyimpan dan menampilkan total riwayat menggunakan SQLite |
| 💾 | **Penyimpanan Lokal** | Data riwayat tersimpan di perangkat melalui `DatabaseHelper` |


---

## 📱 Daftar Layar

| No | Layar | Fungsi |
| :---: | :--- | :--- |
| 1 | 🏠 **Main Activity** | Layar utama aplikasi, akses input gambar, pustaka penyakit, dan ringkasan riwayat |
| 2 | 📚 **Dialog Pustaka Penyakit** | Menampilkan informasi lengkap penyakit singkong |

---

## 🖼️ Tangkapan Layar

> Upload file screenshot aplikasimu ke repositori (misal `01-beranda.jpg`, `02-pustaka.jpg`, `03-riwayat.jpg`), lalu hapus tanda komentar `<!--` dan `-->` di bawah ini.

<!--
<table>
  <tr>
    <td><img src="01-beranda.jpg" width="240" alt="Beranda"></td>
    <td><img src="02-pustaka.jpg" width="240" alt="Pustaka Penyakit"></td>
    <td><img src="03-riwayat.jpg" width="240" alt="Riwayat"></td>
  </tr>
</table>
-->

---

## 🛠️ Teknologi yang Digunakan

| Komponen | Teknologi |
| :--- | :--- |
| 💻 Bahasa | Java |
| 📱 Platform | Android Studio |
| 🗄️ Database Lokal | SQLite (`SQLiteOpenHelper`) |
| ⚙️ Build | Gradle (Kotlin DSL) |
| 🧩 UI | XML Layout (`AppCompatActivity`) |

---

## 📁 Struktur Proyek

```text
CassavaCare/
├── app/
│   ├── build.gradle.kts        # Pengaturan modul dan library
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/                # Layout XML, drawable, values
│       └── java/com/example/cassavacare/
│           ├── MainActivity.java     # Logika utama aplikasi
│           └── DatabaseHelper.java   # Pengelolaan database SQLite
├── gradle/                     # Gradle wrapper & libs.versions.toml
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── .gitignore
```

---

## 🚀 Cara Menjalankan

1. 📥 **Unduh atau clone** repositori ini.
   ```bash
   git clone [https://github.com/IntanSyafitri3010/CassavaCare.git](https://github.com/IntanSyafitri3010/CassavaCare.git)
   ```
2. 📂 Buka folder proyek di **Android Studio** (menu **File → Open**).
3. ⏳ Tunggu **Gradle Sync** selesai (butuh internet saat pertama kali).
4. 📲 Colokkan HP dengan **USB debugging** aktif, atau pakai emulator.
5. ▶️ Klik tombol **Run**. Aplikasi akan terpasang dan terbuka di perangkat.

---

## 📦 Membuat File APK

1. Buka menu **Build → Generate App Bundles or APKs → Generate APKs**.
2. Klik **locate** pada notifikasi yang muncul.
3. File ada di `app/build/outputs/apk/debug/app-debug.apk`.

---

## 👩‍💻 Penyusun

| | |
| :--- | :--- |
| 👤 **Nama** | Intan Syafitri |
| 🆔 **NPM** | [2459201027] |
| 🏫 **Kelas** | [5A] |
| 🎓 **Universitas** | [Universitas Muhammadiyah Kotabumi] |
| 📖 **Mata Kuliah** | [Pemrograman Mobile] |
| 🔗 **GitHub** | [github.com/IntanSyafitri3010](https://github.com/IntanSyafitri3010) |

---

<div align="center">

⭐ Kalau proyek ini bermanfaat, jangan lupa beri bintang! ⭐

</div>
