// LottieFlexAnimation — lottie-compose's LottieAnimation, with the file's poster shown automatically while the
// animation loads and when it cannot load. Use it wherever you would use LottieAnimation for an animation in the app's
// assets. A file without a poster shows nothing extra.
//
//   LottieFlexAnimation("animation.json", iterations = LottieConstants.IterateForever)
//
// LottieFlex — https://lottieflex.com/ · MIT License
package com.lottieflex.poster

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition

/** The animation `assetName` (a `.json` or `.lottie` file in the app's assets), with its poster until it plays. */
@Composable
fun LottieFlexAnimation(
    assetName: String,
    modifier: Modifier = Modifier,
    iterations: Int = 1,
    isPlaying: Boolean = true,
    contentScale: ContentScale = ContentScale.Fit,
) {
    val context = LocalContext.current
    val poster = remember(assetName) { LottieFlexPoster.fromAsset(context, assetName)?.bitmap()?.asImageBitmap() }
    val result = rememberLottieComposition(LottieCompositionSpec.Asset(assetName))
    val composition by result
    Box(modifier) {
        LottieAnimation(
            composition = composition,
            modifier = Modifier.matchParentSize(),
            iterations = iterations,
            isPlaying = isPlaying,
            contentScale = contentScale,
        )
        if (poster != null && (composition == null || result.isFailure)) {
            Image(bitmap = poster, contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = contentScale)
        }
    }
}

