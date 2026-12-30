package com.ihamzah.tenposlite.ui.components

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ihamzah.tenposlite.ui.theme.AccentOrangeText
import com.ihamzah.tenposlite.ui.theme.BorderHairline
import com.ihamzah.tenposlite.ui.theme.CardWhite
import com.ihamzah.tenposlite.ui.theme.SurfaceMuted
import com.ihamzah.tenposlite.ui.theme.TextSecondary
import com.ihamzah.tenposlite.ui.theme.TextTertiary

/**
 * Konfigurasi terpusat untuk slot banner iklan Google AdMob.
 *
 * Cara mengaktifkan AdMob asli saat rilis APK/AAB:
 * 1. Tambahkan dependency `com.google.android.gms:play-services-ads` di `app/build.gradle.kts`.
 * 2. Tambahkan `<meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" .../>`
 *    di `AndroidManifest.xml` menggunakan [AD_CLIENT_ID].
 * 3. Panggil `MobileAds.initialize(context)` di `MainActivity.onCreate()`.
 * 4. Ganti isi placeholder di dalam [AdBannerSlot] dengan:
 *    ```kotlin
 *    AndroidView(
 *        factory = { ctx ->
 *            AdView(ctx).apply {
 *                setAdSize(AdSize.BANNER) // 320x50
 *                adUnitId = AdBannerConfig.AD_SLOT_ID
 *                loadAd(AdRequest.Builder().build())
 *            }
 *        }
 *    )
 *    ```
 *    (Untuk testing awal, gunakan Test Banner ID resmi Google:
 *     `ca-app-pub-3940256099942544/6300978111`.)
 */
object AdBannerConfig {
    const val SHOW_ADS: Boolean = false
    const val AD_CLIENT_ID: String = "ca-app-pub-XXXXXXXXXXXXXXXX"
    const val AD_SLOT_ID: String = "ca-app-pub-3940256099942544/6300978111" // Test Banner ID
    val OPTIONAL_TARGET_URL: String? = null
}

/**
 * Mendeteksi status koneksi internet secara reaktif dan offline-safe
 * menggunakan [ConnectivityManager] + [NetworkCallback].
 */
@Composable
fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    val cm = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }

    fun checkConnected(): Boolean {
        val manager = cm ?: return false
        return try {
            val active = manager.activeNetwork ?: return false
            val caps = manager.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            false
        }
    }

    var isOnline by remember { mutableStateOf(checkConnected()) }

    DisposableEffect(cm) {
        val manager = cm ?: return@DisposableEffect onDispose {}
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isOnline = checkConnected()
            }

            override fun onLost(network: Network) {
                isOnline = checkConnected()
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                isOnline = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
        }
        val registered = try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            manager.registerNetworkCallback(request, callback)
            true
        } catch (_: Exception) {
            false
        }
        onDispose {
            if (registered) {
                try {
                    manager.unregisterNetworkCallback(callback)
                } catch (_: Exception) {
                }
            }
        }
    }

    return isOnline
}

/**
 * Slot Banner Iklan kompak (320x50 / tinggi tetap 50.dp) di bagian paling atas layar.
 *
 * - Otomatis tersembunyi saat offline (atau jika [AdBannerConfig.SHOW_ADS] == false),
 *   sehingga header langsung naik rapi tanpa ruang kosong atau pesan error.
 * - Tidak dipasang di dalam dialog/modal Checkout, Struk Berhasil, maupun Scan Nota
 *   agar fokus kasir tetap terjaga dan terhindar dari salah klik.
 */
@Composable
fun AdBannerSlot(
    modifier: Modifier = Modifier,
    showAds: Boolean = AdBannerConfig.SHOW_ADS,
    targetUrl: String? = AdBannerConfig.OPTIONAL_TARGET_URL
) {
    val context = LocalContext.current
    val isOnline = rememberIsOnline()
    val visible = showAds && isOnline

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        val clickModifier = if (!targetUrl.isNullOrBlank()) {
            Modifier.clickable {
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                }
            }
        } else {
            Modifier
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceMuted)
                .testTag("ad_banner_slot")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .then(clickModifier)
                    .padding(horizontal = 10.dp)
            ) {
                // Label kecil "Iklan" di pojok kiri atas sesuai standar Google Ads
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = CardWhite,
                    border = BorderStroke(0.5.dp, BorderHairline),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 4.dp)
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

                // Area konten placeholder banner (320x50)
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = TextTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Ruang Iklan Google (320x50)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = BorderHairline)
        }
    }
}
