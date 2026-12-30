package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AdMobLoadState {
  data object NotConfigured : AdMobLoadState
  data object Idle : AdMobLoadState
  data object Loading : AdMobLoadState
  data object Ready : AdMobLoadState
  data class Error(val message: String) : AdMobLoadState
}

/**
 * Manages Google AdMob Rewarded Video Ads exclusively (no Unity Ads or other ad networks).
 * Reward rate: 1 completed Google AdMob rewarded video ad = 1 Deposit Coin (Rs. 1.00).
 *
 * AdMob App ID and Ad Unit ID are public, non-secret publisher identifiers required inside the
 * Android manifest and APK.
 */
object AdMobRewardedManager {
  private const val TAG = "AdMobRewarded"
  const val COINS_PER_AD = 1L

  const val ADMOB_APP_ID = "ca-app-pub-7618464294126588~9883746952"
  const val ADMOB_REWARDED_AD_UNIT_ID = "ca-app-pub-7618464294126588/7949296565"

  private val APP_ID_REGEX = Regex("^ca-app-pub-\\d{16}~\\d{10}$")
  private val AD_UNIT_REGEX = Regex("^ca-app-pub-\\d{16}/\\d{10}$")

  private var initialized = false
  private var rewardedAd: RewardedAd? = null

  private val _state = MutableStateFlow<AdMobLoadState>(
    if (isConfigured) AdMobLoadState.Idle else AdMobLoadState.NotConfigured,
  )
  val state: StateFlow<AdMobLoadState> = _state.asStateFlow()

  val isAppIdValid: Boolean
    get() = APP_ID_REGEX.matches(ADMOB_APP_ID.trim())

  val isAdUnitValid: Boolean
    get() = AD_UNIT_REGEX.matches(ADMOB_REWARDED_AD_UNIT_ID.trim())

  val isConfigured: Boolean
    get() = isAppIdValid && isAdUnitValid

  fun initializeIfConfigured(context: Context) {
    if (!isConfigured) {
      _state.value = AdMobLoadState.NotConfigured
      return
    }
    if (initialized) {
      if (rewardedAd == null && _state.value !is AdMobLoadState.Loading) {
        loadRewardedAd(context.applicationContext)
      }
      return
    }
    initialized = true
    val appContext = context.applicationContext
    runCatching {
      MobileAds.initialize(appContext) {
        loadRewardedAd(appContext)
      }
    }.onFailure { err ->
      initialized = false
      Log.w(TAG, "Google AdMob initialization failed", err)
      _state.value = AdMobLoadState.Error(err.localizedMessage ?: "AdMob init failed.")
    }
  }

  fun loadRewardedAd(context: Context) {
    if (!isConfigured) {
      _state.value = AdMobLoadState.NotConfigured
      return
    }
    val appContext = context.applicationContext
    if (!initialized) {
      initializeIfConfigured(appContext)
      return
    }
    if (rewardedAd != null) {
      _state.value = AdMobLoadState.Ready
      return
    }
    if (_state.value is AdMobLoadState.Loading) return

    _state.value = AdMobLoadState.Loading
    val adUnitId = ADMOB_REWARDED_AD_UNIT_ID.trim()
    val request = AdRequest.Builder().build()

    RewardedAd.load(
      appContext,
      adUnitId,
      request,
      object : RewardedAdLoadCallback() {
        override fun onAdLoaded(ad: RewardedAd) {
          rewardedAd = ad
          _state.value = AdMobLoadState.Ready
        }

        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
          rewardedAd = null
          Log.w(TAG, "Rewarded ad failed to load: ${loadAdError.message}")
          _state.value = AdMobLoadState.Error(
            loadAdError.message.ifBlank { "No Google AdMob video available right now." },
          )
        }
      },
    )
  }

  fun showRewardedAd(
    activity: Activity,
    onRewardEarned: () -> Unit,
    onDismissed: () -> Unit = {},
    onError: (String) -> Unit,
  ) {
    if (!isConfigured) {
      onError("Google AdMob IDs are missing or invalid.")
      return
    }
    val appContext = activity.applicationContext
    val ad = rewardedAd
    if (ad == null) {
      loadRewardedAd(appContext)
      onError("Loading Google AdMob video ad — please tap again in a moment.")
      return
    }

    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
      override fun onAdDismissedFullScreenContent() {
        rewardedAd = null
        _state.value = AdMobLoadState.Idle
        onDismissed()
        loadRewardedAd(appContext)
      }

      override fun onAdFailedToShowFullScreenContent(adError: AdError) {
        rewardedAd = null
        val msg = adError.message.ifBlank { "Failed to display Google AdMob video." }
        _state.value = AdMobLoadState.Error(msg)
        onError(msg)
        loadRewardedAd(appContext)
      }
    }

    ad.show(activity) {
      onRewardEarned()
    }
  }
}
