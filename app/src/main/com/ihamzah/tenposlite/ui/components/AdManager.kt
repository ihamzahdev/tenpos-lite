package com.ihamzah.tenposlite.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.ihamzah.tenposlite.ui.theme.AccentOrange
import com.ihamzah.tenposlite.ui.theme.AccentOrangeSoft
import com.ihamzah.tenposlite.ui.theme.AccentOrangeText
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.ForestGreen
import com.ihamzah.tenposlite.ui.theme.MintSoft
import com.ihamzah.tenposlite.ui.theme.MintText
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextPrimary
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * Mode penayangan iklan yang didukung TenPOS Lite.
 * Nilai key JSON mengikuti skema remote config: `'none' | 'upsell' | 'admob'`.
 */
enum class AdMode(val key: String) {
    NONE("none"),
    UPSELL("upsell"),
    ADMOB("admob")
}

/**
 * Skema konfigurasi iklan aktif (lokal default maupun hasil sinkronisasi remote config).
 */
data class RemoteAdConfig(
    val enabled: Boolean = AdConfig.DEFAULT_ENABLED,
    val mode: AdMode = AdConfig.DEFAULT_MODE
) {
    val isActive: Boolean
        get() = enabled && mode != AdMode.NONE
}

/**
 * Konfigurasi terpusat Iklan & Telemetri untuk TenPOS Lite (Native Android).
 *
 * Untuk rilis awal:
 * - Semua iklan DINONAKTIFKAN secara default (`enabled = false`, `mode = AdMode.NONE`).
 * - Pelacakan pengguna aktif DINONAKTIFKAN (`ENABLE_ACTIVE_USER_PING = false`).
 * - Seluruh kode UI & konstanta tetap dipertahankan agar dapat diaktifkan kembali
 *   melalui remote config di [REMOTE_AD_CONFIG_URL] tanpa menghapus kode atau rebuild besar.
 *
 * Cara mengaktifkan Google Mobile Ads SDK asli saat rilis APK/AAB:
 * 1. Tambahkan dependency di `app/build.gradle.kts`:
 *    `implementation("com.google.android.gms:play-services-ads:23.6.0")`
 * 2. Tambahkan `<meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" android:value="..." />`
 *    di `AndroidManifest.xml` menggunakan [ADMOB_APP_ID].
 * 3. Panggil `MobileAds.initialize(this)` di `MainActivity.onCreate()`.
 * 4. Untuk **Banner**: ganti isi di [MiniAdBanner] dengan `AndroidView` yang memuat `AdView`
 *    menggunakan [BANNER_AD_UNIT_ID].
 * 5. Untuk **Interstitial**: muat `InterstitialAd.load(context, INTERSTITIAL_AD_UNIT_ID, ...)`
 *    di background lalu panggil `interstitialAd?.show(activity)` di titik jeda yang aman
 *    (bukan di dalam modal Checkout, Struk Berhasil, Scan Nota, atau Input PIN).
 */
object AdConfig {
    const val DEFAULT_ENABLED: Boolean = false
    val DEFAULT_MODE: AdMode = AdMode.NONE

    /** URL konfigurasi iklan jarak jauh agar nanti dapat diaktifkan dari web tanpa rebuild. */
    const val REMOTE_AD_CONFIG_URL: String = "https://tenta.biz.id/tenpos-ad-config.json"

    /** Pelacakan pengguna aktif (telemetry/ping) dinonaktifkan untuk rilis awal. */
    const val ENABLE_ACTIVE_USER_PING: Boolean = false

    /** Placeholder URL endpoint ping (tidak pernah dipanggil selama [ENABLE_ACTIVE_USER_PING] == false). */
    const val ACTIVE_USER_PING_URL: String = "https://tenta.biz.id/api/tenpos-ping"

    const val SHOW_ADS: Boolean = false
    const val ADMOB_APP_ID: String = "ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY"
    const val BANNER_AD_UNIT_ID: String = "ca-app-pub-3940256099942544/6300978111" // Google Test Banner ID
    const val INTERSTITIAL_AD_UNIT_ID: String = "ca-app-pub-3940256099942544/1033173712" // Google Test Interstitial ID
    const val MINI_BANNER_DISMISS_COOLDOWN_MS: Long = 5 * 60_000L // 5 menit setelah ditutup manual
    const val INTERSTITIAL_MIN_DELAY_MS: Long = 4 * 60_000L // Acak 4 menit
    const val INTERSTITIAL_MAX_DELAY_MS: Long = 7 * 60_000L // s.d. 7 menit
    val OPTIONAL_TARGET_URL: String? = null

    val defaultRemoteConfig: RemoteAdConfig = RemoteAdConfig(
        enabled = DEFAULT_ENABLED,
        mode = DEFAULT_MODE
    )

    fun nextInterstitialDelayMs(): Long {
        return Random.nextLong(INTERSTITIAL_MIN_DELAY_MS, INTERSTITIAL_MAX_DELAY_MS + 1L)
    }

    /**
     * Placeholder pelacakan pengguna aktif (telemetry ping).
     * Selama [ENABLE_ACTIVE_USER_PING] bernilai `false`, fungsi ini langsung kembali tanpa
     * melakukan request jaringan dan tanpa membaca atau mengirim data perangkat apa pun.
     *
     * Contoh aktivasi nanti (saat `ENABLE_ACTIVE_USER_PING = true` & online):
     * ```kotlin
     * // val payload = JSONObject().apply {
     * //     put("deviceId", anonymousDeviceId)   // UUID anonim lokal (tanpa PII)
     * //     put("appVersion", appVersion)        // BuildConfig.VERSION_NAME
     * //     put("platform", platform)            // "android"
     * // }
     * // Kirim POST ke ACTIVE_USER_PING_URL secara asynchronous dengan timeout singkat
     * // dan abaikan error secara diam-diam agar tetap 100% offline-first.
     * ```
     */
    @Suppress("UNUSED_PARAMETER")
    fun sendActiveUserPingPlaceholder(
        deviceId: String? = null,
        appVersion: String? = null,
        platform: String = "android"
    ) {
        if (!ENABLE_ACTIVE_USER_PING) return
        // Sengaja dikosongkan untuk rilis awal agar tidak ada ping ke server.
    }
}

/**
 * State holder untuk mengatur konfigurasi iklan (`enabled`, `mode`), cooldown Mini Banner (5 menit),
 * dan jadwal Interstitial (4–7 menit). Saat `enabled == false` atau `mode == AdMode.NONE`,
 * seluruh tampilan iklan dan penjadwalan dihentikan tanpa error.
 */
class AdManagerState(
    initialConfig: RemoteAdConfig = AdConfig.defaultRemoteConfig
) {
    var config by mutableStateOf(initialConfig)
        private set
    var miniBannerDismissedUntilMs by mutableLongStateOf(0L)
        private set
    var pendingInterstitial by mutableStateOf(false)
        private set
    var showInterstitial by mutableStateOf(false)
        private set

    val isAdsActive: Boolean
        get() = config.isActive

    fun applyRemoteConfig(newConfig: RemoteAdConfig) {
        config = newConfig
        if (!newConfig.isActive) {
            pendingInterstitial = false
            showInterstitial = false
        }
    }

    fun dismissMiniBanner(nowMs: Long = System.currentTimeMillis()) {
        miniBannerDismissedUntilMs = nowMs + AdConfig.MINI_BANNER_DISMISS_COOLDOWN_MS
    }

    fun isMiniBannerSuppressed(nowMs: Long = System.currentTimeMillis()): Boolean {
        return !isAdsActive || nowMs < miniBannerDismissedUntilMs
    }

    fun markInterstitialReady() {
        if (!isAdsActive) return
        pendingInterstitial = true
    }

    fun tryShowInterstitial(isOnline: Boolean, isAdBlocked: Boolean) {
        if (isAdsActive && isOnline && !isAdBlocked && pendingInterstitial) {
            showInterstitial = true
            pendingInterstitial = false
        }
    }

    fun dismissInterstitial() {
        showInterstitial = false
    }
}

@Composable
fun rememberAdManagerState(
    initialConfig: RemoteAdConfig = AdConfig.defaultRemoteConfig
): AdManagerState {
    return remember { AdManagerState(initialConfig) }
}

/**
 * Komponen controller yang menjalankan timer cooldown Mini Banner (5 menit)
 * dan jadwal Interstitial berkala (4–7 menit) hanya saat iklan aktif dan aplikasi online.
 * Tidak melakukan request jaringan maupun telemetry ping saat fitur nonaktif.
 */
@Composable
fun AdScheduleController(
    adState: AdManagerState,
    isOnline: Boolean,
    isAdBlocked: Boolean,
    onTickNow: (Long) -> Unit
) {
    // Active user ping tetap nonaktif selama AdConfig.ENABLE_ACTIVE_USER_PING == false
    LaunchedEffect(Unit) {
        if (AdConfig.ENABLE_ACTIVE_USER_PING && isOnline) {
            AdConfig.sendActiveUserPingPlaceholder()
        }
    }

    // Jika iklan nonaktif atau mode 'none', jangan jadwalkan timer apa pun
    if (!adState.isAdsActive) return

    // Cek berkala cooldown mini banner agar muncul lagi setelah 5 menit
    LaunchedEffect(adState.miniBannerDismissedUntilMs) {
        val target = adState.miniBannerDismissedUntilMs
        if (target > 0L) {
            val remaining = target - System.currentTimeMillis()
            if (remaining > 0L) delay(remaining)
            onTickNow(System.currentTimeMillis())
        }
    }

    // Jadwalkan interstitial berikutnya setiap 4–7 menit
    LaunchedEffect(adState.isAdsActive, adState.showInterstitial, adState.pendingInterstitial) {
        if (!adState.isAdsActive || adState.showInterstitial || adState.pendingInterstitial) return@LaunchedEffect
        delay(AdConfig.nextInterstitialDelayMs())
        adState.markInterstitialReady()
    }

    // Tampilkan interstitial hanya saat online dan tidak sedang di alur penting kasir
    LaunchedEffect(adState.isAdsActive, isOnline, isAdBlocked, adState.pendingInterstitial) {
        if (adState.isAdsActive && adState.pendingInterstitial && isOnline && !isAdBlocked) {
            adState.tryShowInterstitial(isOnline = true, isAdBlocked = false)
        }
    }
}

/**
 * Mini Banner kompak tepat 36.dp, sticky di atas konten dengan zIndex(99f).
 *
 * - Ketika offline (`!isOnline`), `SHOW_ADS == false`, atau sedang ditutup manual (cooldown 5 menit),
 *   komponen ini tidak merender apa pun (tanpa ruang kosong 36.dp), sehingga header langsung naik rapi.
 * - Dialog/modal Compose dirender di window terpisah di atas layar utama, sehingga tidak pernah
 *   tertutup oleh Mini Banner ini.
 */
@Composable
fun MiniAdBanner(
    isOnline: Boolean,
    isSuppressed: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    config: RemoteAdConfig = AdConfig.defaultRemoteConfig,
    targetUrl: String? = AdConfig.OPTIONAL_TARGET_URL
) {
    if (!config.isActive || !isOnline || isSuppressed) return

    val context = LocalContext.current
    val promoClick = if (!targetUrl.isNullOrBlank()) {
        Modifier.clickable {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
            }
        }
    } else Modifier

    Column(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(99f)
            .background(SurfaceMuted)
            .testTag("mini_ad_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .then(promoClick),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = AccentOrangeSoft,
                    border = BorderStroke(0.5.dp, AccentOrange.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Iklan",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 11.sp
                        ),
                        color = AccentOrangeText,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Sponsor • Dukung TenPOS Lite gratis",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Tombol tutup (×) dengan area sentuh minimal yang nyaman tanpa memperbesar tinggi visual 36.dp
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .testTag("mini_ad_banner_close"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup iklan",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = BorderHairline)
    }
}

/**
 * Placeholder Iklan Interstitial (AdMob) layar penuh dengan tombol `× Tutup`.
 * Dirender sebagai Dialog agar berada di lapisan paling atas (setara `z-[120]`),
 * dan tidak pernah muncul saat user berada di Checkout, Struk, Scan Nota, atau Input PIN.
 */
@Composable
fun InterstitialAdDialog(
    onDismiss: () -> Unit,
    config: RemoteAdConfig = AdConfig.defaultRemoteConfig,
    targetUrl: String? = AdConfig.OPTIONAL_TARGET_URL
) {
    if (!config.isActive) return
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF00F172A))
                .padding(20.dp)
                .testTag("interstitial_ad_dialog")
        ) {
            // Badge Iklan di kiri atas
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = AccentOrangeSoft,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = "Iklan",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = AccentOrangeText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            // Tombol × Tutup di kanan atas (48.dp+ touch target)
            Surface(
                onClick = onDismiss,
                shape = RoundedCornerShape(999.dp),
                color = CardWhite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .height(48.dp)
                    .testTag("interstitial_ad_close_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup iklan", tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Text("Tutup", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                }
            }

            // Kreatif Placeholder AdMob
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MintSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = ForestGreen,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Text(
                        text = "Sponsor TenPOS Lite",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Dukungan sponsor menjaga TenPOS Lite tetap gratis untuk UMKM. Iklan tidak akan mengganggu saat transaksi atau cetak struk.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    if (!targetUrl.isNullOrBlank()) {
                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text("Pelajari Lebih Lanjut", fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        color = MintSoft,
                        border = BorderStroke(1.dp, ForestGreen.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, tint = MintText, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tutup & Lanjutkan", color = MintText, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }
}
