<div align="center">

<img src="docs/assets/duskroom-hero.jpg" alt="Duskroom — Shape the light. Keep the feeling." width="100%" />

<br /><br />

**Shape the light. Keep the feeling.**

A minimalist, offline-first professional photo and video editor for Android, built with Kotlin, Jetpack Compose, CameraX, and Media3.

![Platform](https://img.shields.io/badge/Platform-Android%207.0%2B%20(API%2024%E2%80%9337)-1f2428?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)
![3D LUTs](https://img.shields.io/badge/3D%20LUTs-.cube%202%E2%80%9365%C2%B3-D4A373?style=flat-square)
![Offline First](https://img.shields.io/badge/Privacy-100%25%20On--Device-2ea44f?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)

</div>

---

## Live Color Grading Preview

Smooth before-and-after comparison demonstrating Duskroom's non-destructive film and cinema looks (*Portra 400*, *Cinema Teal*, and *Noir Classic*):

<p align="center">
  <img src="docs/assets/duskroom-color-demo.gif" alt="Duskroom Live Color Grading Demo — Original vs Portra 400, Cinema Teal, and Noir Classic" width="100%" />
</p>

<p align="center">
  <sub>Prefer the full-resolution MP4? <a href="docs/assets/duskroom-color-demo.mp4"><strong>Watch / Download <code>duskroom-color-demo.mp4</code> (960×540 H.264)</strong></a></sub>
</p>

---

## Film & Cinema Looks

<p align="center">
  <img src="docs/assets/duskroom-grading-triptych.jpg" alt="Duskroom Color Grading Comparison — RAW Original, Portra Warm, and Cinema Teal" width="100%" />
</p>

Duskroom ships with **40 built-in film & cinema presets** across 10 curated categories plus support for custom user presets and standard Adobe / Iridas **`.cube` 3D Look-Up Tables**.

---

## Non-Destructive Pipeline

<p align="center">
  <img src="docs/assets/duskroom-pipeline.png" alt="Duskroom Non-Destructive Color Pipeline Diagram" width="100%" />
</p>

Every adjustment is stored as a serializable **Moshi / Room** recipe rather than overwriting your source image. Real-time **RGB, Luma, and Parade** histogram scopes sample directly downstream of the active grade—including imported `.cube` 3D LUTs.

---

## Features

### Photo Color Grading Engine
- **Light & Tone:** Exposure (EV), Brightness, Contrast, Highlights, Shadows, Whites, Blacks, and one-tap **Auto Tone**.
- **Color & White Balance:** Temperature, Tint, Vibrance, Saturation, and individual RGB channel gains.
- **Real-Time Histogram & Scopes:** Live RGB histogram overlay that updates on every drag frame, hold-to-compare with the original image histogram, and expandable **RGB / Luma / Parade** modes with R/G/B/L averages and shadow/highlight clipping indicators.
- **Interactive HSL Color Tuning:** Dedicated Hue, Saturation, and Luminance tuning wheel panel across Red, Orange, Yellow, Green, Blue, and Purple channels.
- **Color Grading Wheels:** Shadows, Midtones, and Highlights split-toning wheels with luminance and balance bias controls.
- **Tone Curves:** Master RGB and per-channel Red, Green, and Blue spline curves.
- **Detail & Atmosphere:** Clarity, Texture, Sharpness, Dehaze, Film Grain, Vignette, Bloom, Halation, Fade, Softness, Chromatic Aberration, and Blur.
- **Darkroom Monochrome & Frames:** Classic B&W color filters (Neutral, Red, Orange, Yellow, Green, Blue) and print/gallery frames (Thin White, Gallery White, Darkroom Black, Polaroid).
- **Selective Masking:** Brush, Subject Center, Sky Gradient, and Outer Vignette masks with feathering, opacity, inversion, and local exposure/contrast/saturation/warmth deltas.
- **Crop & Geometry:** Free and preset aspect ratios (`1:1`, `4:5`, `3:4`, `16:9`, `9:16`), 90° rotation, ±45° straighten, and horizontal/vertical flip.
- **Copy / Paste Edits & Undo/Redo:** Full editing history plus clipboard copy/paste across photos.

### 3D `.cube` LUT Support
- Import standard **Adobe / Iridas `.cube` 3D Look-Up Tables** (`2³`–`65³`, including `17³`, `33³`, and `65³`) directly via the Android Storage Access Framework — no storage permissions required.
- Zero-allocation trilinear interpolation pipeline with live graded preview thumbnails on the active photo.
- Per-LUT **0–100% intensity** blending, rename/delete management, real-time histogram feedback, and full-resolution export baking.

### 40 Built-In Film & Cinema Presets + Custom Presets
- Curated presets across **Film, Cinematic, Portrait, Landscape, Street, Vintage, Monochrome, Warm, Cool, and Minimal** categories — including *Portra 400*, *Cine 800T*, *Velvia 50*, *Kodachrome 64*, *Tri-X 400*, *HP5 Plus*, *Pro 400H*, *Gold 200*, *Superia 400*, *Bleach Bypass*, *Teal & Orange*, *Noir Classic*, and more.
- Original vs. Graded preview inspection, intensity scaling, favorites, and saving/editing your own custom presets.

### Video Grading & Pro Camera
- **Media3 Video Editor:** Color grading and trim controls powered by Jetpack Media3 (`exoplayer`, `effect`, `transformer`), with 720p and 1080p export options.
- **In-App Camera:** Optional CameraX / Camera2 capture module built directly into the studio workflow.

### Library, Projects & Export
- **Zero-Permission Media Import:** Imports photos, videos, and **RAW DNG** files via the Android Photo Picker and copies them into private app storage so originals are never modified.
- **Non-Destructive Projects:** All edits are stored locally with **Room** and serialized with **Moshi** so projects can be revisited, duplicated, or refined anytime.
- **Flexible Export & Share:** Export in **JPEG**, **PNG**, or **WebP** at Original, 4K (`3840px`), 2K (`2048px`), or Standard (`1080px`) resolution directly to `MediaStore` or share via `FileProvider`.
- **Adaptive UI:** Edge-to-edge layout with Dark, Light, and System themes, frosted neutral navigation bar on phones, and navigation rail on larger screens.

---

## Privacy & Permissions

<p align="center">
  <img src="docs/assets/duskroom-studio-overview.jpg" alt="Duskroom Offline-First Darkroom Philosophy" width="100%" />
</p>

Duskroom is strictly **offline-first** — there are **no API keys**, **no cloud uploads**, **no accounts**, and **no analytics**.

| Permission | Type | Purpose |
| :--- | :--- | :--- |
| `android.permission.CAMERA` | Optional (runtime) | Used only if you open the in-app camera module (`android.hardware.camera.any` is `required="false"`). |
| `android.permission.VIBRATE` | Normal | Subtle haptic feedback ticks when adjustment sliders cross zero. |

Media selection and `.cube` LUT imports rely exclusively on the **Android Photo Picker** and **Storage Access Framework (`OpenDocument`)**. Broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`) are intentionally never requested.

---

## Tech Stack

| Layer | Libraries & Versions |
| :--- | :--- |
| **Language & Build** | Kotlin `2.4.21`, AGP `9.1.1`, KSP `2.3.14`, Gradle Kotlin DSL |
| **UI & Design** | Jetpack Compose BOM `2026.06.01`, Material 3, Navigation Compose `2.8.9`, Coil `2.7.0` |
| **Architecture** | MVVM, Lifecycle ViewModel & Runtime Compose `2.8.7`, Coroutines `1.10.2` |
| **Local Storage** | Room `2.7.0`, DataStore Preferences `1.1.7`, Moshi `1.15.2` (codegen) |
| **Imaging & Video** | Custom Kotlin pixel & 3D LUT engine, ExifInterface `1.4.1`, Media3 `1.6.1`, CameraX `1.5.0` |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, Compose UI Test, Coroutines Test |

- **Package / Application ID:** `com.noturtrishanjit.duskroom`
- **Minimum SDK:** API 24 (Android 7.0 Nougat)
- **Target / Compile SDK:** API 37

---

## Project Structure

```text
app/src/main/java/com/example/
├── DuskroomApp.kt                  # Application entry point & manual dependencies
├── MainActivity.kt                 # Edge-to-edge host, navigation shell & adaptive rail
├── data/
│   ├── db/                         # Room database, entities, and DAOs
│   ├── model/                      # EditConfig, curve/HSL/LUT models, 40-preset catalog
│   ├── prefs/                      # DataStore user preferences
│   └── repository/                 # Non-destructive project & media repository
├── engine/
│   ├── CubeLutEngine.kt            # Adobe/Iridas .cube 3D LUT parser, cache & storage
│   ├── ImageProcessor.kt           # Color grading, HSL, curves, masks, frames & histogram
│   ├── MediaStorageManager.kt      # Private import storage, MediaStore export & sharing
│   └── VideoExportEngine.kt        # Media3 Transformer video color grading export
└── ui/
    ├── DuskroomViewModel.kt        # Unified state, history, render & export orchestration
    ├── components/                 # Shared UI primitives & frosted navigation bar
    ├── screens/                    # Library, Presets, Discover, Projects, Settings,
    │                               # PhotoEditor, LutPanel, EditorControls, VideoEditor, Camera
    └── theme/                      # Material 3 colors, typography & shapes

docs/assets/
├── duskroom-hero.jpg               # README hero banner (1280×720)
├── duskroom-social-preview.png     # GitHub OpenGraph social preview (1280×640)
├── duskroom-color-demo.gif         # Looping live grading showcase for README
├── duskroom-color-demo.mp4         # Full-resolution H.264 grading demo video (960×540)
├── duskroom-demo-poster.jpg        # Mid-wipe poster frame
├── duskroom-grading-triptych.jpg   # 3-way look comparison (RAW / Portra / Cinema Teal)
├── duskroom-pipeline.png           # Non-destructive color pipeline architecture diagram
└── duskroom-studio-overview.jpg    # Offline-first darkroom editorial artwork
```

---

## Getting Started

### Prerequisites
- **Android Studio** (Ladybug or newer recommended)
- **JDK 11+**
- Android SDK platform matching `compileSdk` in `app/build.gradle.kts`

### Build Locally

1. **Clone the repository**
   ```bash
   git clone https://github.com/<your-username>/duskroom.git
   cd duskroom
   ```

2. **Open in Android Studio** and let Gradle sync. No `.env` file, API key, or `google-services.json` is needed.

3. **Build a debug APK from the command line**
   ```bash
   ./gradlew :app:assembleDebug
   ```

4. **Run local unit & Robolectric tests**
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

### Release Signing (Optional)

Release builds read signing credentials from environment variables so no keystores or passwords are ever committed to source control:

| Environment Variable | Description |
| :--- | :--- |
| `KEYSTORE_PATH` | Path to your `.jks` upload keystore (defaults to `./my-upload-key.jks`) |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password for the `upload` alias |

```bash
export KEYSTORE_PATH=/path/to/your-release.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew :app:assembleRelease
```

---

## Contributing

Contributions are welcome! Please read [CONTRIBUTING.md](CONTRIBUTING.md) for setup details, coding standards, and pull request guidelines.

> **Tip for repo maintainers:** Upload `docs/assets/duskroom-social-preview.png` (`1280×640`) under **GitHub Repository Settings → General → Social preview** for a crisp link preview card when sharing the repo.

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
