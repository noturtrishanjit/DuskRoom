# Contributing to Duskroom

Thank you for your interest in contributing to **Duskroom**! Contributions of all kinds—bug fixes, color-science improvements, UI polish, documentation, and new tests—are welcome.

## Development Setup

1. **Fork and clone** the repository:
   ```bash
   git clone https://github.com/<your-username>/duskroom.git
   cd duskroom
   ```
2. **Open in Android Studio** (Ladybug or newer recommended) with **JDK 11+**.
3. Let Gradle sync using the bundled version catalog (`gradle/libs.versions.toml`).
4. No API keys, cloud accounts, or `google-services.json` are required to build or run Duskroom.

## Building & Testing

```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run local unit & Robolectric tests
./gradlew :app:testDebugUnitTest
```

## Coding Guidelines

- **Language & UI:** Kotlin and Jetpack Compose with Material 3 components and centralized theming (`ui/theme/`).
- **Architecture:** MVVM with `ViewModel`, `StateFlow`, and `collectAsStateWithLifecycle`.
- **Privacy First:** Never introduce analytics, cloud uploads, API keys, or broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`). Always use the Android Photo Picker or Storage Access Framework.
- **Accessibility:** Keep interactive touch targets at least `48.dp` and provide meaningful `contentDescription` labels.
- **No Binary Commits:** Never commit `.apk`, `.aab`, `.jks`, `.keystore`, or `.env` files.

## Submitting a Pull Request

1. Create a feature branch from `main`:
   ```bash
   git checkout -b feat/your-feature-name
   ```
2. Keep changes focused and well-scoped.
3. Verify the project compiles and tests pass locally.
4. Open a pull request describing what changed, why, and screenshots if your change affects UI.

## Reporting Issues

When opening an issue, please include:
- Android version and device model
- Steps to reproduce
- Expected vs. actual behavior
- Relevant logcat output (if crashing)
