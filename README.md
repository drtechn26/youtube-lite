# Youtube Lite

Ultra-lightweight, zero-animation, sharp-cornered, `arm64-v8a`-only Android YouTube client based on [StreamTube](https://github.com/shreyas-bangera/streamtube) / SmartTube.

## Changes from upstream StreamTube
- **App identity:** Renamed to **Youtube Lite** (`com.youtube.lite`) with a sharp geometric ReVanced-style `V` + play triangle icon (`phone_launcher_bg.xml`, `phone_launcher_fg.xml`, `ic_phone_brand.xml`).
- **Sharp corners only (`0dp`):** Flattened 39 XML drawables/layouts and 24 Java UI files — removed all rounded corners, pills, circles, ovals, and circular avatar crops (replaced with crisp sharp rectangles).
- **Zero animations & effects:**
  - Disabled window/activity transition animations (`@null` window styles, zeroed `res/anim/*.xml`, `overridePendingTransition(0, 0)`).
  - Zeroed all `ViewPropertyAnimator` / `ValueAnimator` / `ObjectAnimator` durations and start delays, disabled RecyclerView item animators, and replaced `<ripple>` with a flat instant `<selector>`.
  - Replaced heavy/decorative subsystems with zero-overhead stubs: `PhoneSkeleton` (shimmer), `PhoneAmbient` (video glow), `PhoneSeasonalDecor` / `PhoneSeasonalTheme` (remote theme polling & snow/sleigh effects), `PhoneMusicFx` (Sky/Aura/Halo/Glare), `PhoneMood` (particle backdrop), `PhoneFeedPreview` (secondary ExoPlayer auto-preview), `PhoneUpdateBanner`, and `PhoneWhatsNew`.
  - Removed custom TTF font (`oswald_semibold.ttf`) and switched to system `sans-serif-condensed`.
  - Retargeted `PhoneUpdater` to `drtechn26/youtube-lite` (`YoutubeLite-arm64.apk`) and disabled automatic background update polling.
- **Pure Java app & UI modules:** Converted all 8 Kotlin files in the main repository (`MediaStoreFile.kt` and all 7 files in `doubletapplayerview`) to pure Java and removed `kotlin-android` from `common` and `doubletapplayerview`. Upstream submodules `MediaServiceCore` (236 `.kt` files) and `SharedModules` (4 `.kt` files) are kept untouched to preserve reliable YouTube/Innertube extraction.
- **ARM64-only & R8 minified:**
  - Locked `abiFilters` to `arm64-v8a` only, disabled ABI splits/universal APKs, and excluded `armeabi`, `armeabi-v7a`, `x86`, and `x86_64` `.so` libraries.
  - Enabled R8 (`minifyEnabled true`) and `shrinkResources true` with safe keep rules in `smarttubetv/proguard-rules.pro`.
  - Verified build: **23 MB** APK (`classes.dex` + `classes2.dex` = ~11.7 MB uncompressed vs. ~27.3 MB unminified).

## Build
Requires JDK 17 and Android SDK (`compileSdkVersion 34`).

```bash
git submodule update --init --recursive
git -C MediaServiceCore apply --ignore-whitespace --whitespace=nowarn ../.github/patches/mediaservicecore.patch
./gradlew assembleStphoneRelease
```

Output APK: `smarttubetv/build/outputs/apk/stphone/release/YoutubeLite_32.72_arm64-v8a.apk`
