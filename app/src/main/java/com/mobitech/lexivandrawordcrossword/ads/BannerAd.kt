package com.mobitech.lexivandrawordcrossword.ads

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.mobitech.lexivandrawordcrossword.BuildConfig

/** Anchored adaptive banner. Renders nothing until consent allows ads and the SDK is ready. */
@Composable
fun BannerAd(ads: AdsManager, modifier: Modifier = Modifier) {
    val ready by ads.ready.collectAsStateWithLifecycle()
    if (!ready) return
    val context = LocalContext.current
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val widthDp = maxWidth.value.toInt()
        val size = remember(widthDp) { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp) }
        Box(Modifier.fillMaxWidth().height(size.height.dp), contentAlignment = Alignment.Center) {
            AndroidView(
                factory = { ctx ->
                    AdView(ctx).apply {
                        setAdSize(size)
                        adUnitId = BuildConfig.BANNER_AD_UNIT_ID
                        loadAd(ads.request())
                    }
                },
                onRelease = { it.destroy() },
            )
        }
    }
}
