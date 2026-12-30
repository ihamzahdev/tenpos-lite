package com.ihamzah.tenposlite

import com.ihamzah.tenposlite.ui.components.AdConfig
import com.ihamzah.tenposlite.ui.components.AdManagerState
import com.ihamzah.tenposlite.ui.components.AdMode
import com.ihamzah.tenposlite.ui.components.RemoteAdConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdManagerConfigTest {

    @Test
    fun defaults_disableAllAdsAndActiveUserPingWhileKeepingRemoteUrl() {
        assertFalse(AdConfig.DEFAULT_ENABLED)
        assertEquals(AdMode.NONE, AdConfig.DEFAULT_MODE)
        assertFalse(AdConfig.SHOW_ADS)
        assertFalse(AdConfig.ENABLE_ACTIVE_USER_PING)
        assertEquals("https://tenta.biz.id/tenpos-ad-config.json", AdConfig.REMOTE_AD_CONFIG_URL)

        // All modes preserved for future re-activation
        assertEquals(listOf("none", "upsell", "admob"), AdMode.entries.map { it.key })

        // Placeholder ping safely returns without throwing even offline/null args
        AdConfig.sendActiveUserPingPlaceholder(deviceId = null, appVersion = null, platform = "android")
    }

    @Test
    fun adManagerState_suppressesBannerAndInterstitialWhenDisabledOrModeNone() {
        val state = AdManagerState()
        assertFalse(state.isAdsActive)
        assertTrue(state.isMiniBannerSuppressed())

        state.markInterstitialReady()
        state.tryShowInterstitial(isOnline = true, isAdBlocked = false)
        assertFalse(state.pendingInterstitial)
        assertFalse(state.showInterstitial)

        // enabled=true with mode=NONE stays inactive
        state.applyRemoteConfig(RemoteAdConfig(enabled = true, mode = AdMode.NONE))
        assertFalse(state.isAdsActive)
        assertTrue(state.isMiniBannerSuppressed())

        // enabled=false with mode=ADMOB stays inactive
        state.applyRemoteConfig(RemoteAdConfig(enabled = false, mode = AdMode.ADMOB))
        assertFalse(state.isAdsActive)
        assertTrue(state.isMiniBannerSuppressed())

        // enabled=true with mode=UPSELL activates cleanly without deleting logic
        state.applyRemoteConfig(RemoteAdConfig(enabled = true, mode = AdMode.UPSELL))
        assertTrue(state.isAdsActive)
        assertFalse(state.isMiniBannerSuppressed())
        state.markInterstitialReady()
        state.tryShowInterstitial(isOnline = true, isAdBlocked = false)
        assertTrue(state.showInterstitial)
    }
}
