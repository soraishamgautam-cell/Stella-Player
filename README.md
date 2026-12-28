# Stella

An Android local Hi-Fi music player built with Kotlin and Jetpack Compose, inspired by ColorOS 17 living glass optics, word-synced lyrics, and smooth 120Hz motion.

## Features

- **ColorOS 17 Living Glass UI:** Custom Android 12+ `RenderEffect` live backdrop blur chained with a `ColorMatrix` vibrancy boost, 45° diagonal specular rims, mirrored lockscreen player layout, and a dynamic display title (`36sp` → `25sp`) that scales smoothly when lyrics open.
- **Word-by-Word Synced Lyrics Engine:** Multi-provider parallel lyrics waterfall (Apple Music / bLyrics / LyricsPlus / AMLL / QQ / NetEase / KuGou / LRCLIB & more) with syllable-level sweep, auto pop-up background vocals, duet left/right alignment, and instrumental break indicators.
- **Offline Romanization & Translation:** Built-in Kuromoji Japanese romaji, Korean Hangul, Hindi Devanagari, Punjabi Gurmukhi, and Cyrillic romanization, plus Hinglish-aware translation with disk caching.
- **Beat-Matched AutoMix & Dual-Queue Mix:** Dual-deck BPM/beat-phase analysis for equal-power transitions, plus a YouTube Music-style dual queue with mood chips.
- **Audio Engine:** 5-band customizable equalizer + presets, speed/pitch control, real-time vocal FFT seekbar visualizers (Comet Trail, Wavy, Waveform), and sleep timer.
- **AMOLED Launch & Onboarding:** Pure `#000000` cold-start theme, muted AMOLED intro splash, and a 3-step first-run setup flow.

## Building Locally

Requirements: **JDK 17**, **Android SDK (API 34)**, and **Gradle 8.7+** (or Android Studio).

```bash
gradle assembleRelease
```

The optimized R8 release APK will be output to `app/build/outputs/apk/release/app-release.apk`.

## Automated GitHub Releases

Pushing a version tag (for example `v1.0.0`) automatically triggers `.github/workflows/release.yml`, builds the R8-minified release APK, and publishes `Stella-v1.0.0.apk` to the GitHub Releases page.

To sign releases with your own production keystore, add these repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Description |
| :--- | :--- |
| `STELLA_KEYSTORE_BASE64` | Base64-encoded `.jks` keystore (`base64 -w 0 release.jks`) |
| `STELLA_KEYSTORE_PASSWORD` | Keystore password |
| `STELLA_KEY_ALIAS` | Signing key alias |
| `STELLA_KEY_PASSWORD` | Signing key password |

If those secrets are not set, the workflow falls back to debug signing so the R8-optimized release APK remains directly installable for testing.

## License

Licensed under the **GNU General Public License v3.0 (GPL-3.0-or-later)**. See [`LICENSE`](LICENSE) for details.
