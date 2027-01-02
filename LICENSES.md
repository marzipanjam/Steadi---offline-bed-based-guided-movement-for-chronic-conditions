# SteadiPace — Open Source & Asset Licenses

SteadiPace is strictly offline with zero Google Services, Firebase, analytics, or advertising SDKs.

## Application Source Code
- **Recommended repository license:** **GNU General Public License v3.0 or later (`GPL-3.0-or-later`)**
  - Chosen for full compatibility with bundled **eSpeak-NG** phoneme data (`GPLv3`).
  - Free for personal, open-source, commercial, and F-Droid distribution (source code of the distributed combined work must remain available under `GPL-3.0-or-later`).

## Bundled Runtime & Data Assets
| Component | License | Commercial Use | F-Droid Eligible | Source / Attribution |
|---|---|---|---|---|
| `com.github.k2-fsa:sherpa-onnx:v1.12.23` | **Apache-2.0** | Yes | Yes | https://github.com/k2-fsa/sherpa-onnx |
| `espeak-ng-data` | **GPL-3.0** | Yes (copyleft) | Yes | https://github.com/espeak-ng/espeak-ng |
| **Alba (Medium)** — `en_GB-alba-medium.onnx` | **CC BY 4.0** | Yes (attribution) | Yes | University of Edinburgh DataShare: https://datashare.ed.ac.uk/handle/10283/3270 |
| **Eoin (Medium)** — `en_GB-vctk-medium.onnx` (speaker `p245`, `sid = 97`) | **CC BY 4.0** | Yes (attribution) | Yes | University of Edinburgh CSTR VCTK 0.92: https://datashare.ed.ac.uk/handle/10283/3443 |
| Bundled Fonts (`Inter`, `Space Grotesk`, `Space Mono`, `DotGothic16`) | **SIL OFL 1.1** | Yes | Yes | Google Fonts / SIL Open Font License |
| `com.google.zxing:core:3.5.3` | **Apache-2.0** | Yes | Yes | https://github.com/zxing/zxing |
| AndroidX, Jetpack Compose, Room, DataStore, Kotlin Coroutines, Moshi | **Apache-2.0** | Yes | Yes | Android Open Source Project / Square / JetBrains |

## Piper Voice Model Checksums (SHA-256)
For offline / F-Droid builds with zero Gradle-time downloads, run `scripts/bundle_piper_models.sh` and commit the two `.onnx` files under `app/src/main/assets/piper/`. Gradle detects matching files in `app/src/main/assets/piper/` automatically and skips downloading.

- `piper/en_GB-alba-medium/en_GB-alba-medium.onnx`
  - Size: `63,201,430` bytes
  - SHA-256: `c904d007a8047ab13628b021351b983d0a2627c0d7a81c64a6fe9ad661adb1cf`
  - Mirror: `https://huggingface.co/csukuangfj/vits-piper-en_GB-alba-medium/resolve/main/en_GB-alba-medium.onnx`
- `piper/en_GB-vctk-medium/en_GB-vctk-medium.onnx` (Eoin = speaker `p245`, `sid = 97`)
  - Size: `76,952,891` bytes
  - SHA-256: `589b35f4acb05410179f0e46f34c2749634dde801b1e2883717782b100b6e9d5`
  - Mirror: `https://huggingface.co/csukuangfj/vits-piper-en_GB-vctk-medium/resolve/main/en_GB-vctk-medium.onnx`

## Attribution Note
- `en_GB-alba-medium` and `en_GB-vctk-medium` were converted for `sherpa-onnx` from the Rhasspy Piper VITS models (`rhasspy/piper-voices`) and trained on CC BY 4.0 datasets hosted by University of Edinburgh DataShare.
- `en_GB-alan-medium` was removed because its Mycroft AI Mimic 3 training dataset is *All Rights Reserved* (not commercially or F-Droid eligible).
