# Build notes

## Android

Requirements:
- JDK 17 or newer (CI uses JDK 21).
- Gradle 9.9.1.
- Android SDK Platform 37 and Build Tools 36.0.0.

Build:

    cd android
    gradle assembleDebug testDebugUnitTest

The CI workflow installs the pinned Gradle version and Android SDK platform, builds the debug APK, runs unit tests, and uploads the APK as a workflow artifact.

The local authoring environment used for the initial scaffold had JDK 21 but no Android SDK or Gradle executable. Therefore the Android source has not yet been compiled in that environment. Do not treat the initial commit as APK-build verified until the GitHub Actions Android job passes.

## PC contract tests

    python -m unittest discover -s pc/tests -v
    python -m compileall -q pc/src pc/tests

The PC contracts use only the Python standard library. FastAPI is an optional adapter dependency, declared in pc/pyproject.toml.
