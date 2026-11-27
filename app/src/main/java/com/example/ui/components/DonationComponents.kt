package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import com.example.R
import com.example.data.BillingUiState
import com.example.data.DonationPromptTrigger
import com.example.data.DonationTier
import com.example.ui.theme.CardBorderNavy
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DeepBackground
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedicalGlowBlue
import com.example.ui.theme.OnAccentContent
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PAYPAL_USERNAME = "systemdoctortv"
private const val KOFI_URL = "https://ko-fi.com/systemdoctortv"

private enum class DonationChannel {
    GOOGLE_PLAY,
    PAYPAL_QR,
    KOFI
}

private data class PayPalPreset(
    val label: String,
    val amountUsd: Int?
) {
    fun buildUrl(): String = if (amountUsd != null) {
        "https://paypal.me/$PAYPAL_USERNAME/${amountUsd}USD"
    } else {
        "https://paypal.me/$PAYPAL_USERNAME"
    }
}

private fun generateQrBitmap(content: String, sizePx: Int = 360): ImageBitmap? {
    return try {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) 0xFF060A14.toInt() else 0xFFFFFFFF.toInt()
            }
        }
        Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888).asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private fun copyLinkToClipboard(context: Context, label: String, url: String) {
    try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, url))
    } catch (_: Exception) { }
}

private fun openUrlOrCopyFallback(
    context: Context,
    url: String,
    onFeedback: (String) -> Unit
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        copyLinkToClipboard(context, context.getString(R.string.donate_clipboard_label), url)
        onFeedback(context.getString(R.string.donate_browser_fallback))
    } catch (_: Exception) {
        copyLinkToClipboard(context, context.getString(R.string.donate_clipboard_label), url)
        onFeedback(context.getString(R.string.donate_browser_fallback))
    }
}

@Composable
fun DonationDialog(
    billingState: BillingUiState,
    onSelectPlayTier: (DonationTier) -> Unit,
    onFeedback: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeChannel by remember { mutableStateOf(DonationChannel.GOOGLE_PLAY) }
    val paypalPresets = remember {
        listOf(
            PayPalPreset("$3", 3),
            PayPalPreset("$5", 5),
            PayPalPreset("$10", 10),
            PayPalPreset("Any", null)
        )
    }
    var selectedPayPalPreset by remember { mutableStateOf(paypalPresets[1]) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth(0.94f)
                .testTag("donation_dialog"),
            colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.2.dp, CyanPrimary.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MedicalGlowBlue, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (billingState.isSupporter) Icons.Default.Verified else Icons.Default.Favorite,
                                contentDescription = null,
                                tint = if (billingState.isSupporter) HealthyGreen else CyanPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.donate_dialog_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.donate_settings_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = HealthyGreen
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(44.dp)
                            .tvFocusable(shape = CircleShape)
                            .testTag("donation_dialog_close")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.donate_dismiss),
                            tint = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.donate_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 3-Channel Selector Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChannelTabButton(
                        label = stringResource(R.string.donate_tab_play),
                        selected = activeChannel == DonationChannel.GOOGLE_PLAY,
                        onClick = { activeChannel = DonationChannel.GOOGLE_PLAY },
                        testTag = "donate_tab_play",
                        modifier = Modifier.weight(1f)
                    )
                    ChannelTabButton(
                        label = stringResource(R.string.donate_tab_paypal),
                        selected = activeChannel == DonationChannel.PAYPAL_QR,
                        onClick = { activeChannel = DonationChannel.PAYPAL_QR },
                        testTag = "donate_tab_paypal",
                        modifier = Modifier.weight(1f)
                    )
                    ChannelTabButton(
                        label = stringResource(R.string.donate_tab_kofi),
                        selected = activeChannel == DonationChannel.KOFI,
                        onClick = { activeChannel = DonationChannel.KOFI },
                        testTag = "donate_tab_kofi",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Channel Content
                AnimatedContent(
                    targetState = activeChannel,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                    label = "DonationChannelContent"
                ) { channel ->
                    when (channel) {
                        DonationChannel.GOOGLE_PLAY -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = stringResource(R.string.donate_play_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )

                                // 2x2 Grid of Play Billing Tiers ($1.99, $4.99, $9.99, $19.99)
                                val tiers = billingState.tiers
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    tiers.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEach { tier ->
                                                PlayTierCard(
                                                    tier = tier,
                                                    isBusy = billingState.isPurchasing,
                                                    onClick = { onSelectPlayTier(tier) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        DonationChannel.PAYPAL_QR -> {
                            val currentUrl = selectedPayPalPreset.buildUrl()
                            val qrBitmap by produceState<ImageBitmap?>(initialValue = null, currentUrl) {
                                value = withContext(Dispatchers.Default) { generateQrBitmap(currentUrl, sizePx = 240) }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(R.string.donate_paypal_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )

                                // Preset Chips ($3, $5, $10, Any Amount)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    paypalPresets.forEach { preset ->
                                        val isSelected = selectedPayPalPreset == preset
                                        val label = if (preset.amountUsd == null) {
                                            stringResource(R.string.donate_paypal_any)
                                        } else preset.label
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 42.dp)
                                                .tvClickable(
                                                    shape = RoundedCornerShape(12.dp),
                                                    onClick = { selectedPayPalPreset = preset }
                                                )
                                                .background(
                                                    if (isSelected) CyanPrimary else DeepBackground,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isSelected) CyanPrimary else CardBorderNavy,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .testTag("paypal_preset_${preset.label.lowercase()}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) OnAccentContent else TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Live Scannable QR Code Card
                                Box(
                                    modifier = Modifier
                                        .size(176.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White)
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = qrBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = stringResource(R.string.donate_qr_content_desc),
                                            filterQuality = FilterQuality.None,
                                            modifier = Modifier.size(156.dp)
                                        )
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 2.5.dp,
                                            color = CyanPrimary
                                        )
                                    }
                                }

                                // Direct Link Box
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DeepBackground, RoundedCornerShape(12.dp))
                                        .border(1.dp, CardBorderNavy, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentUrl,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = CyanPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Open PayPal + Copy Link Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            copyLinkToClipboard(context, context.getString(R.string.donate_clipboard_paypal), currentUrl)
                                            onFeedback(context.getString(R.string.donate_link_copied))
                                        },
                                        border = BorderStroke(1.dp, CardBorderNavy),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .tvFocusable(shape = RoundedCornerShape(12.dp))
                                            .testTag("paypal_copy_button")
                                    ) {
                                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = stringResource(R.string.donate_copy_link), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    }

                                    Button(
                                        onClick = { openUrlOrCopyFallback(context, currentUrl, onFeedback) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CyanPrimary,
                                            contentColor = OnAccentContent
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .tvFocusable(shape = RoundedCornerShape(12.dp))
                                            .testTag("paypal_open_button")
                                    ) {
                                        Icon(imageVector = Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = stringResource(R.string.donate_paypal_open), style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }

                        DonationChannel.KOFI -> {
                            val kofiQr by produceState<ImageBitmap?>(initialValue = null, KOFI_URL) {
                                value = withContext(Dispatchers.Default) { generateQrBitmap(KOFI_URL, sizePx = 240) }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Coffee, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = stringResource(R.string.donate_kofi_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.donate_kofi_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )

                                Box(
                                    modifier = Modifier
                                        .size(176.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.White)
                                        .padding(10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = kofiQr
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = stringResource(R.string.donate_qr_content_desc),
                                            filterQuality = FilterQuality.None,
                                            modifier = Modifier.size(156.dp)
                                        )
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 2.5.dp,
                                            color = CyanPrimary
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DeepBackground, RoundedCornerShape(12.dp))
                                        .border(1.dp, CardBorderNavy, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = KOFI_URL,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = CyanPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            copyLinkToClipboard(context, context.getString(R.string.donate_clipboard_kofi), KOFI_URL)
                                            onFeedback(context.getString(R.string.donate_link_copied))
                                        },
                                        border = BorderStroke(1.dp, CardBorderNavy),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .tvFocusable(shape = RoundedCornerShape(12.dp))
                                            .testTag("kofi_copy_button")
                                    ) {
                                        Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = stringResource(R.string.donate_copy_link), style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    }

                                    Button(
                                        onClick = { openUrlOrCopyFallback(context, KOFI_URL, onFeedback) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = WarningAmber,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .tvFocusable(shape = RoundedCornerShape(12.dp), glowColor = WarningAmber)
                                            .testTag("kofi_open_button")
                                    ) {
                                        Icon(imageVector = Icons.Default.Coffee, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(text = stringResource(R.string.donate_kofi_open), style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .tvClickable(shape = RoundedCornerShape(12.dp), onClick = onClick)
            .background(
                color = if (selected) CyanPrimary else DeepBackground,
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = if (selected) CyanPrimary else CardBorderNavy,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OnAccentContent else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayTierCard(
    tier: DonationTier,
    isBusy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .heightIn(min = 84.dp)
            .tvClickable(shape = RoundedCornerShape(16.dp), onClick = { if (!isBusy) onClick() })
            .testTag("play_tier_${tier.productId}"),
        colors = CardDefaults.cardColors(containerColor = DeepBackground),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = CyanPrimary)
            } else {
                Text(
                    text = tier.formattedPrice,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyanPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(tier.titleRes),
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CompactSupportBanner(
    onOpenDonate: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_support_banner"),
        colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MedicalGlowBlue, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Coffee,
                        contentDescription = null,
                        tint = CyanPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.donate_banner_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.donate_banner_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onOpenDonate,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanPrimary,
                        contentColor = OnAccentContent
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .tvFocusable(shape = RoundedCornerShape(10.dp))
                        .testTag("home_support_banner_cta")
                ) {
                    Text(text = stringResource(R.string.donate_banner_cta), style = MaterialTheme.typography.labelLarge)
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(40.dp)
                        .tvFocusable(shape = CircleShape)
                        .testTag("home_support_banner_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.donate_dismiss),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PostOperationSupportCard(
    onOpenDonate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .tvClickable(shape = RoundedCornerShape(14.dp), onClick = onOpenDonate)
            .background(SurfaceElevated.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
            .border(1.dp, CardBorderNavy, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("post_op_support_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.Coffee,
                contentDescription = null,
                tint = WarningAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.donate_post_op_prompt),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.donate_banner_cta),
            style = MaterialTheme.typography.labelLarge,
            color = CyanPrimary
        )
    }
}

@Composable
fun SettingsSupportSection(
    isSupporter: Boolean,
    onOpenDonate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_support_section"),
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            1.dp,
            if (isSupporter) HealthyGreen.copy(alpha = 0.55f) else CyanPrimary.copy(alpha = 0.45f)
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isSupporter) Icons.Default.Verified else Icons.Default.Favorite,
                        contentDescription = null,
                        tint = if (isSupporter) HealthyGreen else CyanPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.donate_settings_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSupporter) HealthyGreen else CyanPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .background(HealthyGreen.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isSupporter) {
                            stringResource(R.string.supporter_badge_label)
                        } else {
                            stringResource(R.string.donate_settings_badge)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = HealthyGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (isSupporter) {
                    stringResource(R.string.donate_settings_supporter_desc)
                } else {
                    stringResource(R.string.donate_settings_desc)
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onOpenDonate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSupporter) SurfaceElevated else CyanPrimary,
                    contentColor = if (isSupporter) CyanPrimary else OnAccentContent
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .tvFocusable(shape = RoundedCornerShape(14.dp))
                    .testTag("settings_donate_button")
            ) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.donate_settings_action),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun MilestoneCelebrationDialog(
    trigger: DonationPromptTrigger,
    onSupportNow: () -> Unit,
    onDismiss: () -> Unit
) {
    if (trigger == DonationPromptTrigger.None) return

    val title = when (trigger) {
        is DonationPromptTrigger.Milestone -> stringResource(R.string.donate_milestone_title, trigger.completedCount)
        DonationPromptTrigger.SmartAutoPrompt -> stringResource(R.string.donate_smart_prompt_title)
        DonationPromptTrigger.None -> ""
    }
    val desc = when (trigger) {
        is DonationPromptTrigger.Milestone -> stringResource(R.string.donate_milestone_desc, trigger.completedCount)
        DonationPromptTrigger.SmartAutoPrompt -> stringResource(R.string.donate_smart_prompt_desc)
        DonationPromptTrigger.None -> ""
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("milestone_donation_dialog"),
            colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.2.dp, HealthyGreen.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(HealthyGreen.copy(alpha = 0.16f), CircleShape)
                        .border(1.5.dp, HealthyGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Coffee,
                        contentDescription = null,
                        tint = HealthyGreen,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, CardBorderNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tvFocusable(shape = RoundedCornerShape(12.dp))
                            .testTag("milestone_later_button")
                    ) {
                        Text(
                            text = stringResource(R.string.donate_maybe_later),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = onSupportNow,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanPrimary,
                            contentColor = OnAccentContent
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tvFocusable(shape = RoundedCornerShape(12.dp))
                            .testTag("milestone_support_button")
                    ) {
                        Text(
                            text = stringResource(R.string.donate_support_now),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
