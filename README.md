<div align="center">

# LottieFlexPoster for Android

**A still image inside your Lottie file — shown while the animation loads, kept if it fails.**

[Website](https://lottieflex.com/) · [Install](#install) · [Usage](#usage) · [API](#api) · [File format](#file-format) · [Web](https://www.npmjs.com/package/@lottieflex/poster) · [iOS](https://github.com/lottieflex/poster-ios)

</div>

---

> **LottieFlex is launching soon.** The website and the editor open at launch; this library already works today.
>
> **[Get early access →](https://lottieflex.com/)** Leave your email and we'll send you an invitation.

A Lottie animation shows nothing until it has loaded — an empty box, and for good if the file cannot play. A
**LottieFlex poster** is one frame of the animation, saved as a WebP image **inside the file itself**.
`LottieFlexPoster` shows it while [lottie-compose](https://github.com/airbnb/lottie-android) loads the animation and
keeps it if loading fails.

- **One file.** The poster travels inside the Lottie JSON or dotLottie file. Nothing extra to bundle or keep in sync.
- **A drop-in composable.** `LottieFlexAnimation` is lottie-compose's `LottieAnimation` with the poster underneath.
- **Plays everywhere as before.** Every Lottie player ignores the poster; files without one are left untouched.
- **Safe with any file.** A damaged or hostile file gives `null`, never a crash; archives are read with every offset
  checked and sizes capped.

Made by [LottieFlex](https://lottieflex.com/), the editor that writes these files. The poster is set there with
**Set as Poster** in the Timeline and saved with **Poster / Fallback** when you export Lottie (JSON or dotLottie).

## Requirements

- Android 5.0 (API 21) or later
- Jetpack Compose
- lottie-compose 6.5+ (installed with this library)

## Install

From Maven Central, in your module's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.lottieflex:poster:0.1.0")
}
```

## Usage

### Show an animation with its poster

Put `hero.json` or `hero.lottie` in `src/main/assets`, then use `LottieFlexAnimation` where you would use
`LottieAnimation`:

```kotlin
import com.airbnb.lottie.compose.LottieConstants
import com.lottieflex.poster.LottieFlexAnimation

@Composable
fun Hero() {
    LottieFlexAnimation(
        "hero.json",
        modifier = Modifier.size(240.dp),
        iterations = LottieConstants.IterateForever,
    )
}
```

The poster shows while the animation loads and stays if it cannot load. A file without a poster shows nothing extra.
`LottieConstants` belongs to lottie-compose — add `com.airbnb.android:lottie-compose` to your app to use it directly.

### Read the poster yourself

```kotlin
import com.lottieflex.poster.LottieFlexPoster

val poster = LottieFlexPoster.fromAsset(context, "hero.json")   // an animation in the app's assets
imageView.setImageBitmap(poster?.bitmap())

val downloaded = LottieFlexPoster.read(bytes)                    // a file's bytes, for example downloaded
```

## API

| | |
|---|---|
| `LottieFlexAnimation(assetName, modifier, iterations = 1, isPlaying = true, contentScale = ContentScale.Fit)` | `LottieAnimation` for an animation in the app's assets, with its poster until it plays |
| `LottieFlexPoster.fromAsset(context, fileName)` | The poster of an animation in the app's assets, or `null` |
| `LottieFlexPoster.read(file: ByteArray)` | The poster in a Lottie JSON or dotLottie file's bytes, or `null` |
| `LottieFlexPoster.fromAnimation(animation: JSONObject)` | The poster in an already-parsed Lottie JSON animation, or `null` |

`LottieFlexPoster` holds:

| Property | Type | Meaning |
|---|---|---|
| `data` | `ByteArray` | The poster image file (WebP) |
| `bitmap()` | `Bitmap?` | The decoded image |
| `mimeType` | `String` | `image/webp` |
| `width`, `height` | `Int` | Its size in pixels |
| `frame` | `Double` | The frame it shows, at the file's frame rate |
| `time` | `Double` | The same moment in seconds from the start |
| `lossless` | `Boolean` | Whether the WebP is lossless |

Limits: `LottieFlexPoster.MAX_POSTER_BYTES` (16 MB) for the image and `LottieFlexPoster.MAX_ANIMATION_BYTES` (128 MB)
for the animation entry of an archive.

## File format

| File | Where the image is |
|---|---|
| Lottie JSON | `metadata.lottieflex.poster.data` — a `data:image/webp;base64,…` URL |
| dotLottie | The archive entry `lottieflex/poster.webp`, named by `metadata.lottieflex.poster.path` |

`metadata.lottieflex.poster` also holds `version` (1), `frame`, `time`, `width`, `height` and `lossless`. The full
description is in the [web library's README](https://www.npmjs.com/package/@lottieflex/poster#file-format).

## Other platforms

- **Web:** [`@lottieflex/poster`](https://www.npmjs.com/package/@lottieflex/poster) on npm, for lottie-web and the
  dotLottie player.
- **iOS:** [`lottieflex/poster-ios`](https://github.com/lottieflex/poster-ios) with Swift Package Manager, for lottie-ios.

## License

MIT © [LottieFlex](https://lottieflex.com/)

The LottieFlex and NeoLottie names and logos belong to LottieFlex. The MIT License covers the code only, not the names or logos.
