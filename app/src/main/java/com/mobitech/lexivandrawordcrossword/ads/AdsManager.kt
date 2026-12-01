package com.mobitech.lexivandrawordcrossword.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.mobitech.lexivandrawordcrossword.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AdMob integration: consent (UMP), SDK start-up, banners and interstitials.
 *
 * Interstitials are only offered at natural breaks (leaving a completion page),
 * never during the tutorial levels, at most once every [LEVELS_BETWEEN_INTERSTITIALS]
 * completed puzzles and never more often than [MIN_INTERVAL_MS].
 */
class AdsManager(context: Context) {
    private val app = context.applicationContext
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(app)
    private val started = AtomicBoolean(false)

    private val _ready = MutableStateFlow(false)
    /** True once consent allows ads and the SDK is initialised. */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private var interstitial: InterstitialAd? = null
    private var loading = false
    private var completionsSinceAd = 0
    private var lastShownAt = 0L

    /** Call from the activity on launch: updates consent, shows the form if required, then starts ads. */
    fun gatherConsent(activity: Activity) {
        if (!BuildConfig.ADS_ENABLED) return
        val params = ConsentRequestParameters.Builder().build()
        consent.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    _privacyOptionsRequired.value = consent.privacyOptionsRequirementStatus ==
                        ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                    startIfAllowed()
                }
            },
            { startIfAllowed() },
        )
        // Consent from a previous session lets ads start without waiting for the network.
        startIfAllowed()
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { startIfAllowed() }
    }

    private fun startIfAllowed() {
        if (!consent.canRequestAds() || started.getAndSet(true)) return
        Thread {
            MobileAds.initialize(app) {
                // Callback arrives on the main thread.
                _ready.value = true
                loadInterstitial()
            }
        }.start()
    }

    fun request(): AdRequest = AdRequest.Builder().build()

    private fun loadInterstitial() {
        if (!_ready.value || loading || interstitial != null) return
        loading = true
        InterstitialAd.load(
            app,
            BuildConfig.INTERSTITIAL_AD_UNIT_ID,
            request(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    loading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitial = null
                    loading = false
                }
            },
        )
    }

    /** Records a finished puzzle (journey position [levelNumber], 1-based). Main thread only. */
    fun onLevelCompleted(levelNumber: Int) {
        if (levelNumber > TUTORIAL_LEVELS) completionsSinceAd++
    }

    /**
     * Shows an interstitial if one is due and loaded, then runs [onContinue]
     * (immediately when no ad is shown). Main thread only.
     */
    fun showInterstitialIfDue(activity: Activity?, onContinue: () -> Unit) {
        val ad = interstitial
        val due = completionsSinceAd >= LEVELS_BETWEEN_INTERSTITIALS &&
            SystemClock.elapsedRealtime() - lastShownAt >= MIN_INTERVAL_MS
        if (activity == null || ad == null || !due) {
            if (ad == null) loadInterstitial()
            onContinue()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                loadInterstitial()
                onContinue()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitial = null
                loadInterstitial()
                onContinue()
            }
        }
        completionsSinceAd = 0
        lastShownAt = SystemClock.elapsedRealtime()
        ad.show(activity)
    }

    companion object {
        const val TUTORIAL_LEVELS = 3
        const val LEVELS_BETWEEN_INTERSTITIALS = 3
        const val MIN_INTERVAL_MS = 120_000L
    }
}
