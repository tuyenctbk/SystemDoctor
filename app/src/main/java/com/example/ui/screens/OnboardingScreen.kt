package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.tvFocusable
import com.example.ui.theme.CardBorderNavy
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DeepBackground
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedicalGlowBlue
import com.example.ui.theme.OnAccentContent
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class OnboardingPage(
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
    val iconColor: Color
)

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val cyan = CyanPrimary
    val green = HealthyGreen
    val pages = remember(cyan, green) {
        listOf(
            OnboardingPage(
                titleRes = R.string.onboarding_title_welcome,
                descRes = R.string.onboarding_desc_welcome,
                icon = Icons.Default.Healing,
                iconColor = cyan
            ),
            OnboardingPage(
                titleRes = R.string.onboarding_title_bento,
                descRes = R.string.onboarding_desc_bento,
                icon = Icons.Default.AutoAwesome,
                iconColor = green
            ),
            OnboardingPage(
                titleRes = R.string.onboarding_title_diagnostics,
                descRes = R.string.onboarding_desc_diagnostics,
                icon = Icons.Default.MonitorHeart,
                iconColor = cyan
            ),
            OnboardingPage(
                titleRes = R.string.onboarding_title_hunter,
                descRes = R.string.onboarding_desc_hunter,
                icon = Icons.Default.Storage,
                iconColor = green
            ),
            OnboardingPage(
                titleRes = R.string.onboarding_title_ready,
                descRes = R.string.onboarding_desc_ready,
                icon = Icons.Default.Tv,
                iconColor = cyan
            )
        )
    }

    var currentPageIndex by remember { mutableIntStateOf(0) }
    val ctaFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try { ctaFocusRequester.requestFocus() } catch (_: Exception) { }
    }

    val pulseTransition = rememberInfiniteTransition(label = "onboardingIconPulse")
    val iconScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "onboardingIconScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(MedicalGlowBlue.copy(alpha = 0.28f), DeepBackground)
                )
            )
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp) {
                    when (event.key) {
                        Key.DirectionRight -> {
                            if (currentPageIndex < pages.size - 1) {
                                currentPageIndex++
                                true
                            } else false
                        }
                        Key.DirectionLeft -> {
                            if (currentPageIndex > 0) {
                                currentPageIndex--
                                true
                            } else false
                        }
                        else -> false
                    }
                } else false
            }
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .background(SurfaceNavy, RoundedCornerShape(28.dp))
                .border(1.2.dp, CardBorderNavy, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Top bar with step counter and Skip action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(MedicalGlowBlue, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_step_format, currentPageIndex + 1, pages.size),
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CyanPrimary
                    )
                }

                TextButton(
                    onClick = onFinished,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .tvFocusable(shape = RoundedCornerShape(10.dp))
                        .testTag("onboarding_skip_button")
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_action_skip),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Hero Illustration Frame with Ambient Telemetry Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, CyanPrimary.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_onboarding_hero),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    SurfaceNavy.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedContent(
                targetState = currentPageIndex,
                transitionSpec = {
                    val forward = targetState >= initialState
                    val slideIn = slideInHorizontally(tween(320)) { width -> if (forward) width / 3 else -width / 3 }
                    val slideOut = slideOutHorizontally(tween(260)) { width -> if (forward) -width / 3 else width / 3 }
                    (slideIn + fadeIn(tween(300))) togetherWith (slideOut + fadeOut(tween(220)))
                },
                label = "onboarding_slide"
            ) { idx ->
                val slide = pages[idx]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .scale(iconScale)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(slide.iconColor.copy(alpha = 0.28f), MedicalGlowBlue)
                                ),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .border(1.5.dp, slide.iconColor, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = slide.icon,
                            contentDescription = null,
                            tint = slide.iconColor,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = stringResource(slide.titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(slide.descRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.forEachIndexed { idx, _ ->
                    val width by animateDpAsState(
                        targetValue = if (idx == currentPageIndex) 28.dp else 8.dp,
                        animationSpec = tween(260),
                        label = "indicatorWidth"
                    )
                    Box(
                        modifier = Modifier
                            .width(width)
                            .height(8.dp)
                            .background(
                                if (idx == currentPageIndex) CyanPrimary else CardBorderNavy,
                                CircleShape
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentPageIndex > 0) {
                    OutlinedButton(
                        onClick = { currentPageIndex-- },
                        border = BorderStroke(1.dp, CardBorderNavy),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.42f)
                            .heightIn(min = 48.dp)
                            .tvFocusable(shape = RoundedCornerShape(14.dp))
                            .testTag("onboarding_back_button")
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_action_back),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                }

                Button(
                    onClick = {
                        if (currentPageIndex < pages.size - 1) {
                            currentPageIndex++
                        } else {
                            onFinished()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanPrimary,
                        contentColor = OnAccentContent
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .focusRequester(ctaFocusRequester)
                        .tvFocusable(shape = RoundedCornerShape(14.dp))
                        .testTag("onboarding_cta_button")
                ) {
                    Text(
                        text = if (currentPageIndex < pages.size - 1) {
                            stringResource(R.string.onboarding_action_next)
                        } else {
                            stringResource(R.string.onboarding_action_start)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
