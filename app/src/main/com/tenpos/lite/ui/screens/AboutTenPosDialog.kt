package com.tenpos.lite.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tenpos.lite.BuildConfig
import com.tenpos.lite.data.StoreSettingsEntity
import com.tenpos.lite.legal.LegalDocuments
import com.tenpos.lite.ui.components.SectionCard
import com.tenpos.lite.ui.components.TentaLogoMark
import com.tenpos.lite.ui.theme.BorderHairline
import com.tenpos.lite.ui.theme.CanvasBg
import com.tenpos.lite.ui.theme.ForestGreen
import com.tenpos.lite.ui.theme.TextPrimary
import com.tenpos.lite.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LegalDocumentKind(val title: String, val text: String) {
    TERMS("Syarat Penggunaan", LegalDocuments.TERMS_TEXT),
    PRIVACY("Kebijakan Privasi", LegalDocuments.PRIVACY_TEXT)
}

@Composable
fun LegalDocumentDialog(
    kind: LegalDocumentKind,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CanvasBg)
                .safeDrawingPadding()
                .testTag("legal_document_${kind.name.lowercase()}")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        kind.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        "Versi ${if (kind == LegalDocumentKind.TERMS) LegalDocuments.TERMS_VERSION else LegalDocuments.PRIVACY_VERSION} • Berlaku sejak ${LegalDocuments.EFFECTIVE_DATE}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Text(
                text = kind.text,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(16.dp).height(52.dp)
            ) {
                Text("Tutup", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AboutTenPosDialog(
    settings: StoreSettingsEntity,
    onDismiss: () -> Unit,
    onSetBugReportsEnabled: (Boolean) -> Unit,
    onAcceptCurrentLegalDocuments: () -> Unit
) {
    val context = LocalContext.current
    var legalKind by remember { mutableStateOf<LegalDocumentKind?>(null) }
    val hasConsent = settings.legalConsentAcceptedAtMs > 0L &&
        settings.termsVersion == LegalDocuments.TERMS_VERSION &&
        settings.privacyVersion == LegalDocuments.PRIVACY_VERSION

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CanvasBg)
                .safeDrawingPadding()
                .testTag("about_tenpos_dialog")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                }
                Text(
                    "Tentang TenPOS Lite",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TentaLogoMark(size = 72)
                    Text(
                        "TenPOS Lite",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Text(
                        "by ${LegalDocuments.DEVELOPER_NAME}",
                        style = MaterialTheme.typography.titleSmall,
                        color = ForestGreen
                    )
                    Text(
                        "Versi ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        "Aplikasi kasir gratis dan offline-first untuk UMKM.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                SectionCard {
                    AboutLinkRow(
                        title = "Syarat Penggunaan",
                        subtitle = "Versi ${LegalDocuments.TERMS_VERSION} • dapat dibaca offline",
                        testTag = "about_terms",
                        onClick = { legalKind = LegalDocumentKind.TERMS }
                    )
                    HorizontalDivider(color = BorderHairline)
                    AboutLinkRow(
                        title = "Kebijakan Privasi",
                        subtitle = "Versi ${LegalDocuments.PRIVACY_VERSION} • dapat dibaca offline",
                        testTag = "about_privacy",
                        onClick = { legalKind = LegalDocumentKind.PRIVACY }
                    )
                }

                SectionCard {
                    Text(
                        "Persetujuan penggunaan",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (hasConsent) {
                            "Disetujui pada ${formatConsentDate(settings.legalConsentAcceptedAtMs)} " +
                                "(Syarat Penggunaan v${settings.termsVersion}, " +
                                "Kebijakan Privasi v${settings.privacyVersion})."
                        } else {
                            "Persetujuan versi dokumen saat ini belum tercatat di perangkat ini."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (!hasConsent) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onAcceptCurrentLegalDocuments,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForestGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("about_accept_legal")
                        ) {
                            Text("Setujui Syarat & Kebijakan Privasi", fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Laporan bug anonim",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextPrimary
                            )
                            Text(
                                "Data teknis terbatas untuk perbaikan. Data usaha tidak dikirim. " +
                                    "Matikan untuk menghentikan pengiriman berikutnya.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = settings.bugReportsEnabled,
                            onCheckedChange = onSetBugReportsEnabled,
                            modifier = Modifier.testTag("about_bug_reports_switch")
                        )
                    }
                }

                SectionCard {
                    Text(
                        "Dukungan & kontak",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    AboutLinkRow(
                        title = "Website",
                        subtitle = "tenta.biz.id",
                        testTag = "about_website",
                        onClick = { openUrl(LegalDocuments.WEBSITE_URL) }
                    )
                    HorizontalDivider(color = BorderHairline)
                    AboutLinkRow(
                        title = "Email dukungan",
                        subtitle = LegalDocuments.SUPPORT_EMAIL,
                        testTag = "about_email",
                        onClick = { openUrl("mailto:${LegalDocuments.SUPPORT_EMAIL}") }
                    )
                    HorizontalDivider(color = BorderHairline)
                    AboutLinkRow(
                        title = "Instagram",
                        subtitle = "@tentabiz",
                        testTag = "about_instagram",
                        onClick = { openUrl(LegalDocuments.INSTAGRAM_URL) }
                    )
                    HorizontalDivider(color = BorderHairline)
                    AboutLinkRow(
                        title = "GitHub",
                        subtitle = "Repository publik TenPOS Lite",
                        testTag = "about_github",
                        onClick = { openUrl(LegalDocuments.GITHUB_URL) }
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    legalKind?.let { kind ->
        LegalDocumentDialog(kind = kind, onDismiss = { legalKind = null })
    }
}

@Composable
private fun AboutLinkRow(
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary
                )
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = TextSecondary
            )
        }
    }
}

private fun formatConsentDate(epochMs: Long): String =
    SimpleDateFormat("d MMMM yyyy HH:mm", Locale("id", "ID")).format(Date(epochMs))
