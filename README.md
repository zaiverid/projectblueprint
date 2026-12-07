# Project Blueprint

![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B-008080)
![Language](https://img.shields.io/badge/Language-Java%2011-000080)
![Version](https://img.shields.io/badge/Version-1.0%20Beta-C0C0C0)
![License](https://img.shields.io/badge/License-MIT-black)

**Visual IDE for project architecture, Win98 style.**  
*"Design your project architecture visually."* / *"Rancang arsitektur proyekmu secara visual."*

---

## 🇬🇧 English Documentation

### 1. Overview
**Project Blueprint** is a landscape-only, fullscreen Android visual IDE designed in a crisp **Windows 98 Retro-Modern** aesthetic (sharp 2dp borders, hard drop shadows, `#008080` Teal or `#1E1E1E` Dark Retro backgrounds, beveled buttons, and `#000080` navy title bars). It lets software engineers, students, and architects map out system architectures, app flows, and project plans with drag-and-drop nodes and labeled connectors.

### 2. Core Features
- **Infinite Blueprint Canvas**: Smooth pinch-to-zoom (`35%`–`250%`), two-finger pan, and configurable single-finger pan or vertical zoom over a responsive blueprint dot grid.
- **Visual Architecture Nodes & Notes**:
  - Add service cards (`+ Node`) or sticky text annotations (`T Text`).
  - Drag & drop positioning with optional `24dp` auto-snap to grid.
  - Interactive bottom-right corner handle to resize cards.
  - Double-tap (or tap Edit) to customize icon preset (`Android`, `Server`, `Database`, `Payment`, `API`, `Provider`, `User`, `Cloud`, `Note`), title, description, and card fill color.
- **Directional Connectors**:
  - Connect nodes in `Connect` mode via drag-from-node or tap-source-to-target.
  - Supports **Orthogonal (90°)** and **Bezier** curved routing with automatic edge-anchor snapping.
  - Double-tap any connector to edit its protocol label (e.g., `HTTPS`, `JSON`, `gRPC`), line style, and color.
- **Collapsible Win98 Toolbar**:
  - Includes `+ Node`, `T Text`, `Select`, `Connect`, `Delete`, `Undo`, `Redo`, `Save`, `Export`, `Files`, and `Config`.
  - Collapses cleanly with a crisp 110ms mechanical transition.
- **Local Persistence, Export & Print**:
  - Local project index stored in **Room** (`blueprint_projects`) paired with JSON files in app storage.
  - Export/Import `.json` files via Android Storage Access Framework (SAF).
  - Export high-resolution **PNG** diagrams directly to `Pictures/ProjectBlueprint` via `MediaStore`.
  - Print diagrams directly via Android `PrintManager`.
- **Multi-Language (EN / ID)**:
  - Instant in-app switching between **English** (`values/strings.xml`) and **Bahasa Indonesia** (`values-in/strings.xml`) powered by `AppCompatDelegate`.

### 3. Tech Stack
- **Language**: Java 11
- **UI**: Android XML Layouts, custom Win98 beveled drawables, Custom `View` (`BlueprintCanvasView`) using Android `Canvas` API
- **Persistence**: Room (`androidx.room:room-runtime` + `annotationProcessor`) + `org.json` local files
- **Export / Print**: `Bitmap.compress(PNG)` + `MediaStore` + `PrintManager`
- **Localization**: `AppCompatDelegate.setApplicationLocales`

### 4. Project Structure
```text
app/src/main/
├── AndroidManifest.xml
├── java/com/projectblueprint/
│   ├── canvas/
│   │   ├── BlueprintCanvasView.java
│   │   └── CanvasManager.java
│   ├── model/
│   │   ├── Connector.java
│   │   └── Node.java
│   ├── storage/
│   │   ├── AppDatabase.java
│   │   ├── BlueprintProject.java
│   │   └── ProjectDao.java
│   ├── ui/
│   │   ├── ConnectorEditDialog.java
│   │   ├── LanguageActivity.java
│   │   ├── MainActivity.java
│   │   ├── NodeEditDialog.java
│   │   ├── ProjectListDialog.java
│   │   ├── SettingsActivity.java
│   │   ├── SplashActivity.java
│   │   └── Win98ToolbarView.java
│   └── utils/
│       ├── BitmapExporter.java
│       ├── FullscreenHelper.java
│       ├── JsonExporter.java
│       └── LocaleHelper.java
└── res/
    ├── drawable/
    ├── layout/
    ├── values/strings.xml
    └── values-in/strings.xml
```

### 5. Build From Source (Install)
1. Clone this repository and open it in Android Studio (or build via Gradle CLI).
2. Ensure JDK 11+ and Android SDK (API 36) are configured.
3. Run:
   ```bash
   gradle assembleDebug
   ```
4. Install `app/build/outputs/apk/debug/app-debug.apk` on an Android device or emulator.

### 6. How to Use
1. **Add Nodes**: Tap `+ Node` or `T Text` on the left Win98 toolbar.
2. **Move & Resize**: Ensure `Select` is active, drag any card to reposition it, or drag the bottom-right corner handle to resize.
3. **Edit Content**: Double-tap any node or connector (or tap the Edit button on the title bar).
4. **Connect Nodes**: Tap `Connect`, then drag from one node to another (or tap source node, then tap target node).
5. **Save & Export**: Tap `Save` to store in your local workspace, or `Export` to save a PNG to Gallery, export/import JSON, or print.

### 7. Requirements
- **OS**: Android 7.0 (API 24) or higher
- **RAM**: 1 GB+
- **Orientation**: Landscape only (Fullscreen Immersive Mode)

### 8. Known Limitations
- Local-only storage (no cloud synchronization).
- Maximum of **100 nodes** per canvas to preserve smooth 60fps Canvas rendering.

### 9. Roadmap
- Multi-select lasso & group alignment tools.
- Prebuilt microservice / mobile architecture starter templates.
- SVG / MermaidJS text export.

### 10. Contributing & License
Contributions are welcome via Pull Requests. Licensed under the **MIT License**.

---

## 🇮🇩 Dokumentasi Bahasa Indonesia

### 1. Ringkasan
**Project Blueprint** adalah Visual IDE fullscreen khusus mode lanskap di Android dengan gaya **Windows 98 Retro-Modern** (border tajam 2dp, hard shadow tanpa blur, latar Teal `#008080` atau Dark Retro `#1E1E1E`, tombol bevel klasik, dan title bar biru tua `#000080`). Dirancang untuk memetakan arsitektur aplikasi, alur sistem, dan rencana proyek secara visual dengan drag-and-drop.

### 2. Fitur Utama
- **Kanvas Blueprint Tanpa Batas**: Mendukung Pinch-to-Zoom (`35%`–`250%`), Geser Dua Jari (Two-finger Pan), serta opsi geser satu jari atau zoom vertikal pada latar grid titik blueprint.
- **Node & Catatan Visual**:
  - Tambah kartu layanan (`+ Node`) atau catatan teks (`T Teks`).
  - Geser (drag & drop) dengan fitur opsional *auto-snap* ke grid `24dp`.
  - Ubah ukuran kartu dengan menyeret sudut kanan-bawah node yang dipilih.
  - Ketuk dua kali untuk mengedit ikon preset (`Android`, `Server`, `Database`, `Payment`, `API`, `Provider`, `User`, `Cloud`, `Note`), judul, deskripsi, dan warna kartu.
- **Konektor Panah Terarah**:
  - Hubungkan node pada mode `Hubung` (seret dari node asal ke tujuan, atau ketuk node asal lalu ketuk node tujuan).
  - Pilihan rute **Ortogonal (Siku 90°)** dan **Bezier (Lengkung)** dengan penyesuaian otomatis saat node digeser.
  - Ketuk dua kali garis panah untuk memberi label (mis. `HTTPS`, `JSON`, `API`), gaya garis, dan warna.
- **Toolbar Ala Win98 (Dapat Dilipat)**:
  - Berisi `+ Node`, `T Teks`, `Pilih`, `Hubung`, `Hapus`, `Undo`, `Redo`, `Simpan`, `Ekspor`, `Berkas`, dan `Atur`.
- **Simpan Lokal, Ekspor & Cetak**:
  - Daftar proyek disimpan di **Room** (`blueprint_projects`) dan isi diagram disimpan dalam file JSON lokal.
  - Ekspor/Impor file `.json` melalui Storage Access Framework (SAF).
  - Ekspor gambar **PNG** resolusi tinggi ke `Pictures/ProjectBlueprint`.
  - Cetak diagram langsung melalui Android `PrintManager`.
- **Multi-Bahasa (EN / ID)**:
  - Ganti bahasa langsung di dalam aplikasi antara **English** dan **Bahasa Indonesia** via `AppCompatDelegate`.

### 3. Tech Stack
- **Bahasa**: Java 11
- **UI**: XML Layout, Win98 Drawable Bevel, Custom `View` (`BlueprintCanvasView`) dengan Android `Canvas` API
- **Penyimpanan Lokal**: Room + File JSON (`org.json`)
- **Ekspor & Cetak**: `Bitmap.compress(PNG)`, `MediaStore`, `PrintManager`

### 4. Cara Install (Build from Source)
1. Clone repositori ini dan buka di Android Studio (atau via Gradle CLI).
2. Jalankan perintah:
   ```bash
   gradle assembleDebug
   ```
3. Pasang APK dari `app/build/outputs/apk/debug/app-debug.apk` ke perangkat Android Anda.

### 5. Cara Pakai
1. Ketuk `+ Node` atau `T Teks` untuk menambah komponen ke kanvas.
2. Pada mode `Pilih`, seret kartu untuk memindahkan atau seret sudut kanan-bawah untuk mengubah ukuran.
3. Ketuk dua kali node/garis panah untuk mengubah judul, ikon, label, atau warna.
4. Aktifkan mode `Hubung`, lalu seret antar node untuk membuat panah koneksi.
5. Gunakan `Simpan` untuk menyimpan ke database lokal, atau `Ekspor` untuk menyimpan PNG ke galeri / ekspor JSON / cetak.

### 6. Kebutuhan Sistem
- Android 7.0 (API 24) atau lebih baru
- RAM 1 GB+
- Orientasi Layar: Lanskap (Fullscreen)

### 7. Keterbatasan Saat Ini
- Tidak ada sinkronisasi cloud (penyimpanan lokal sepenuhnya).
- Maksimal **100 node** per kanvas.

### 8. Roadmap
- Seleksi banyak node sekaligus.
- Template arsitektur siap pakai.
- Ekspor teks ke format MermaidJS / SVG.

### 9. Kontribusi & Lisensi
Kontribusi melalui Pull Request sangat diterima. Dirilis di bawah lisensi **MIT**.
