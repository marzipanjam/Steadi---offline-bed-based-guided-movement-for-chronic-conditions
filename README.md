# Steadi

Steadi is a calm, strictly offline Android app for bed-based yoga, pilates, mobility, stretches, and breathwork tailored to chronic illness and fluctuating energy.

- **Zero Google Play Services / Firebase / analytics / ads**
- **No `INTERNET` permission** — all workouts, history, PT visits, and preferences live strictly on your device
- **Offline neural TTS** via bundled Sherpa-ONNX (Apache-2.0) + CC BY 4.0 Piper voices (**Alba** and **Eoin / VCTK p245**)
- **Real-time procedural ambient audio** (Brown, Pink, and Green noise + warm sine-bell chimes)

---

## Automated APK Builds (GitHub Actions)

Every push automatically compiles an installable APK via `.github/workflows/android-build.yml` with zero manual setup:

1. Push this project to GitHub.
2. Open the **Actions** tab → click the latest **Build Steadi APK** run.
3. Scroll to **Artifacts** and download **`Steadi-debug-apk`** (`Steadi-debug.apk`).
4. Unzip and tap `Steadi-debug.apk` on your Android phone to install.

### One-tap direct APK downloads (GitHub Releases)
Push a version tag (for example `v1.0.0`):
```bash
git tag v1.0.0
git push origin v1.0.0
```
The workflow automatically publishes `Steadi-debug.apk` (and `Steadi-release.apk` if release signing secrets are set) directly under **Releases** so you can download and install on your phone without unzipping an artifact.

### Optional: Signed Release APKs
In your GitHub repository go to **Settings → Secrets and variables → Actions** and add:
- `KEYSTORE_BASE64` — base64-encoded contents of your `.jks` upload keystore (key alias `upload`)
- `STORE_PASSWORD` — keystore password
- `KEY_PASSWORD` — key password

When all three secrets are present, CI automatically compiles and uploads a signed `Steadi-release.apk` alongside the debug APK. Never commit `.jks` keystores or passwords.

---

## Offline / F-Droid Voice Model Bundling

The two CC BY 4.0 Piper `.onnx` voice models (~140 MB combined) are SHA-256 verified during CI and cached between runs. To commit them directly inside the repository for completely offline reproducible / F-Droid builds (zero Gradle-time downloads), run:

```bash
./scripts/bundle_piper_models.sh
```

Gradle automatically detects matching verified files in `app/src/main/assets/piper/` and skips downloading.

---

## Note on Google Dependencies

- **Runtime APK:** Zero Google Play Services, zero Firebase, zero Google Analytics, zero Ads, zero network permissions.
- **Build-time Maven:** Like all Jetpack Compose / AndroidX apps, Gradle resolves open-source Apache-2.0 `androidx.*` libraries and the Android Gradle Plugin from Google's Maven repository at build time only.

See [`LICENSES.md`](LICENSES.md) for full component and voice dataset attributions.
