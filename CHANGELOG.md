# Changelog

All notable changes to **Duskroom** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2027-01-01

### Added
- **Non-Destructive Photo Editor:** Exposure (EV), Brightness, Contrast, Highlights, Shadows, Whites, Blacks, Auto Tone, Temperature, Tint, Vibrance, Saturation, RGB channel gains, Clarity, Texture, Sharpness, Dehaze, Film Grain, Vignette, Bloom, Halation, Fade, Softness, Chromatic Aberration, and Blur.
- **3D `.cube` LUT Support:** Zero-permission import of standard Adobe/Iridas `.cube` 3D LUTs (`2³`–`65³`) via Storage Access Framework with trilinear interpolation, live preview thumbnails, 0–100% intensity blending, rename/delete controls, and full-res export baking.
- **Real-Time Histogram & Scopes:** Live RGB histogram overlay updating on every drag frame, hold-to-compare original histogram, and expandable RGB, Luma, and Parade modes with R/G/B/L averages and clipping indicators.
- **HSL Color Tuning & Color Grading Wheels:** Interactive Hue, Saturation, and Luminance wheel panel for 6 color ranges plus Shadows, Midtones, and Highlights split-toning wheels with luminance and balance bias.
- **Tone Curves, B&W Filters & Frames:** Master RGB and per-channel spline curves, 6 classic darkroom monochrome color filters, and gallery/print frames (Thin White, Gallery White, Darkroom Black, Polaroid).
- **40 Built-In Film & Cinema Presets + Custom Presets:** Curated looks across Film, Cinematic, Portrait, Landscape, Street, Vintage, Monochrome, Warm, Cool, and Minimal categories with original/graded preview toggle and editable custom presets.
- **Selective Masking, Crop & Geometry:** Brush, Subject Center, Sky Gradient, and Outer Vignette masks with feather, opacity, invert, and local tone deltas; aspect ratios, 90° rotation, ±45° straighten, and flips.
- **Media3 Video Editor & CameraX Camera:** Non-destructive video color grading and trimming with 720p/1080p export, plus an optional in-app CameraX/Camera2 camera module.
- **Offline-First Library & Export:** Zero-permission Android Photo Picker import (photos, videos, RAW DNG), local Room + Moshi project storage, copy/paste edits, undo/redo, and JPEG/PNG/WebP export at Original, 4K, 2K, or 1080p resolution.
- **Adaptive UI:** Edge-to-edge layout with Dark/Light/System themes, frosted neutral bottom navigation bar, and navigation rail on larger screens.
- **Open-Source Documentation:** Added `README.md`, `LICENSE` (MIT), `CONTRIBUTING.md`, showcase visuals, pipeline diagram, and animated live grading demo in `docs/assets/`.
