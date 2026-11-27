package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.DocTab
import com.example.R
import com.example.model.RemoteInfo
import com.example.ui.theme.CardBorderNavy
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MedicalGlowBlue
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceNavy
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

/**
 * Applies Android TV focus ring + scale highlight to an already-focusable/clickable Material3
 * component (Button, IconButton, NavigationBarItem, NavigationRailItem) without injecting a
 * competing outer .focusable() target that would intercept D-pad OK/Enter clicks.
 */
@Composable
fun Modifier.tvFocusable(
    shape: Shape = RoundedCornerShape(14.dp),
    glowColor: Color = CyanPrimary,
    scaleOnFocus: Float = 1.04f
): Modifier {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) scaleOnFocus else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tvFocusScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.dp else 0.dp,
        animationSpec = tween(160),
        label = "tvFocusBorder"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) glowColor else Color.Transparent,
        animationSpec = tween(160),
        label = "tvFocusColor"
    )
    return this
        .onFocusChanged { isFocused = it.hasFocus }
        .scale(scale)
        .border(width = borderWidth, color = borderColor, shape = shape)
}

@Composable
fun Modifier.tvClickable(
    shape: Shape = RoundedCornerShape(14.dp),
    glowColor: Color = CyanPrimary,
    scaleOnFocus: Float = 1.03f,
    onClick: () -> Unit
): Modifier {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) scaleOnFocus else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "tvClickScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.dp else 0.dp,
        animationSpec = tween(160),
        label = "tvClickBorder"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) glowColor else Color.Transparent,
        animationSpec = tween(160),
        label = "tvClickColor"
    )
    return this
        .onFocusChanged { isFocused = it.isFocused }
        .scale(scale)
        .border(width = borderWidth, color = borderColor, shape = shape)
        .clip(shape)
        .clickable(onClick = onClick)
}

@Composable
fun HeaderWidget(
    remoteInfo: RemoteInfo,
    isSupporter: Boolean = false,
    onOpenDonate: () -> Unit = {},
    onRefresh: () -> Unit
) {
    var refreshSpinTarget by remember { mutableFloatStateOf(0f) }
    val refreshRotation by animateFloatAsState(
        targetValue = refreshSpinTarget,
        animationSpec = tween(durationMillis = 520),
        label = "headerRefreshSpin"
    )

    val pulseTransition = rememberInfiniteTransition(label = "liveDotPulse")
    val liveDotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveDotAlpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Brand Identity with custom app emblem
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .border(1.2.dp, CyanPrimary.copy(alpha = 0.7f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_system_doctor_emblem),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    ),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(HealthyGreen.copy(alpha = liveDotAlpha), CircleShape)
                    )
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Remote Battery Capsule + Refresh Button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .background(SurfaceNavy, RoundedCornerShape(14.dp))
                    .border(1.dp, CardBorderNavy, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SettingsRemote,
                    contentDescription = stringResource(R.string.remote_signal),
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.remote_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                val batteryText = if (remoteInfo.batteryPct >= 0) {
                    "${remoteInfo.batteryPct}%"
                } else {
                    stringResource(R.string.remote_ac_power)
                }
                Text(
                    text = batteryText,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        remoteInfo.batteryPct < 0 -> CyanPrimary
                        remoteInfo.batteryPct > 50 -> HealthyGreen
                        remoteInfo.batteryPct > 20 -> WarningAmber
                        else -> CriticalRed
                    }
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(
                            if (remoteInfo.isConnected) HealthyGreen else CriticalRed,
                            CircleShape
                        )
                )
            }

            // Persistent Support Action OR Active Supporter Badge
            if (isSupporter) {
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .tvClickable(
                            shape = RoundedCornerShape(14.dp),
                            glowColor = HealthyGreen,
                            onClick = onOpenDonate
                        )
                        .background(HealthyGreen.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                        .border(1.dp, HealthyGreen.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp)
                        .testTag("header_supporter_badge"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = stringResource(R.string.supporter_badge_label),
                        tint = HealthyGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.supporter_badge_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = HealthyGreen
                    )
                }
            } else {
                IconButton(
                    onClick = onOpenDonate,
                    modifier = Modifier
                        .size(48.dp)
                        .tvFocusable(shape = CircleShape, glowColor = WarningAmber)
                        .background(SurfaceNavy, CircleShape)
                        .border(1.dp, CardBorderNavy, CircleShape)
                        .testTag("header_donate_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = stringResource(R.string.donate_header_action),
                        tint = WarningAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = {
                    refreshSpinTarget += 360f
                    onRefresh()
                },
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusable(shape = CircleShape)
                    .background(SurfaceNavy, CircleShape)
                    .border(1.dp, CardBorderNavy, CircleShape)
                    .testTag("header_refresh_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.refresh_stats),
                    tint = CyanPrimary,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(refreshRotation)
                )
            }
        }
    }
}

@Composable
fun BentoCard(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconColor: Color = CyanPrimary,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val cardModifier = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .tvClickable(shape = shape, onClick = onClick)
    } else {
        modifier.fillMaxWidth()
    }

    Card(
        modifier = cardModifier,
        colors = CardDefaults.cardColors(containerColor = SurfaceNavy),
        shape = shape,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(CardBorderNavy.copy(alpha = 0.95f), CardBorderNavy.copy(alpha = 0.4f))
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(iconColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    content()
                }
            }
        }
    }
}

private data class NavTabSpec(
    val tab: DocTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTabSpec(DocTab.DASHBOARD, R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    NavTabSpec(DocTab.STORAGE_HUNTER, R.string.nav_hunter, Icons.Filled.Storage, Icons.Outlined.Storage, "nav_storage"),
    NavTabSpec(DocTab.APP_MANAGER, R.string.nav_apps, Icons.Filled.Apps, Icons.Outlined.Apps, "nav_apps"),
    NavTabSpec(DocTab.DIAGNOSTICS, R.string.nav_lab, Icons.Filled.MonitorHeart, Icons.Outlined.MonitorHeart, "nav_diagnostics")
)

@Composable
fun SystemDoctorBottomBar(
    currentTab: DocTab,
    onTabSelected: (DocTab) -> Unit
) {
    NavigationBar(
        containerColor = SurfaceNavy,
        tonalElevation = 0.dp,
        modifier = Modifier
            .border(BorderStroke(1.dp, CardBorderNavy))
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        navTabs.forEach { spec ->
            val selected = currentTab == spec.tab
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelected(spec.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                        contentDescription = stringResource(spec.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(spec.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CyanPrimary,
                    selectedTextColor = CyanPrimary,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = MedicalGlowBlue
                ),
                modifier = Modifier
                    .tvFocusable(shape = RoundedCornerShape(16.dp), scaleOnFocus = 1.06f)
                    .testTag(spec.testTag)
            )
        }
    }
}

@Composable
fun SystemDoctorNavigationRail(
    currentTab: DocTab,
    onTabSelected: (DocTab) -> Unit
) {
    NavigationRail(
        containerColor = SurfaceNavy,
        modifier = Modifier
            .fillMaxHeight()
            .border(BorderStroke(1.dp, CardBorderNavy)),
        header = {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .border(1.2.dp, CyanPrimary.copy(alpha = 0.7f), RoundedCornerShape(13.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_system_doctor_emblem),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            navTabs.forEach { spec ->
                val selected = currentTab == spec.tab
                NavigationRailItem(
                    selected = selected,
                    onClick = { onTabSelected(spec.tab) },
                    icon = {
                        Icon(
                            imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                            contentDescription = stringResource(spec.labelRes),
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(spec.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = CyanPrimary,
                        selectedTextColor = CyanPrimary,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = SurfaceElevated
                    ),
                    modifier = Modifier
                        .tvFocusable(shape = RoundedCornerShape(16.dp), scaleOnFocus = 1.06f)
                        .testTag(spec.testTag)
                )
            }
        }
    }
}
