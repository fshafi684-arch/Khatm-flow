package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalKhatmDarkTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Soft luminous pastel aura stops inspired by the floating Upgrade pill halo:
 * sky blue on the left/bottom-left, gentle lavender/coral and warm amber across
 * the top edge, and fresh mint/aqua wrapping the right/bottom-right edge.
 */
private object NavAmbientGlowColors {
    val SoftMint = Color(0xFF7FD995)
    val SoftAqua = Color(0xFF6CD6BE)
    val SoftSkyCyan = Color(0xFF66B9F8)
    val SoftBlue = Color(0xFF629FF8)
    val SoftLavender = Color(0xFFA8AEF8)
    val SoftCoral = Color(0xFFF69B86)
    val SoftAmber = Color(0xFFFBD970)
    val SoftLimeMint = Color(0xFFBAE28E)
    val CrispWhiteSurface = Color(0xFFFFFFFF)

    fun sweepStops(alpha: Float): Array<Pair<Float, Color>> = arrayOf(
        0.00f to SoftMint.copy(alpha = alpha),
        0.14f to SoftAqua.copy(alpha = alpha),
        0.30f to SoftSkyCyan.copy(alpha = alpha),
        0.50f to SoftBlue.copy(alpha = alpha),
        0.62f to SoftLavender.copy(alpha = alpha),
        0.72f to SoftCoral.copy(alpha = alpha),
        0.83f to SoftAmber.copy(alpha = alpha),
        0.94f to SoftLimeMint.copy(alpha = alpha),
        1.00f to SoftMint.copy(alpha = alpha)
    )
}

/**
 * Navigation destination entry rendered by [CurvedFloatingBottomBar].
 */
data class CurvedNavItem(
    val label: String,
    val contentDescription: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

/**
 * Floating rounded bottom navigation bar featuring a smooth animated concave notch
 * and elevated circular accent ring cradling the active icon, with concise one-word
 * labels under every tab. Respects RTL layout direction and bottom system insets.
 */
@Composable
fun CurvedFloatingBottomBar(
    items: List<CurvedNavItem>,
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val isDark = LocalKhatmDarkTheme.current
    val layoutDirection = LocalLayoutDirection.current
    val isRtl = layoutDirection == LayoutDirection.Rtl
    val density = LocalDensity.current

    val barBaseColor = if (isDark) MaterialTheme.colorScheme.surface else NavAmbientGlowColors.CrispWhiteSurface
    val barColor = barBaseColor.copy(alpha = if (isDark) 0.86f else 0.90f)
    val bubbleFillColor = barBaseColor.copy(alpha = if (isDark) 0.92f else 0.95f)
    val ringColor = MaterialTheme.colorScheme.primary
    val activeIconColor = MaterialTheme.colorScheme.primary
    val activeBadgeFill = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f)
    val activeLabelColor = MaterialTheme.colorScheme.onSurface
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = if (isDark) {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    } else {
        NavAmbientGlowColors.CrispWhiteSurface.copy(alpha = 0.88f)
    }

    // Spring-animated active slot index for smooth notch & circle travel
    val animatedIndex by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "curved_nav_active_index"
    )

    // Layout geometry
    val outerHorizontalMargin = 12.dp
    val innerHorizontalPadding = 6.dp
    val barHeight = 64.dp
    val circleDiameter = 50.dp
    val circleOverhang = 24.dp // space reserved above the bar top edge for the floating circle
    val totalHeight = barHeight + circleOverhang
    val cornerRadiusDp = 24.dp
    val notchHalfWidthDp = 34.dp
    val notchDepthDp = 28.dp
    val ringStrokeDp = 3.2.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = outerHorizontalMargin)
            .padding(bottom = 10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
        ) {
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val barTopPx = with(density) { circleOverhang.toPx() }
            val barHeightPx = with(density) { barHeight.toPx() }
            val totalHeightPx = barTopPx + barHeightPx
            val innerPadPx = with(density) { innerHorizontalPadding.toPx() }
            val cornerPx = with(density) { cornerRadiusDp.toPx() }
            val notchHalfPx = with(density) { notchHalfWidthDp.toPx() }
            val notchDepthPx = with(density) { notchDepthDp.toPx() }
            val circleRadiusPx = with(density) { (circleDiameter / 2).toPx() }
            val circleCenterOffsetY = with(density) { 1.dp.toPx() }

            val usableWidthPx = (totalWidthPx - innerPadPx * 2f).coerceAtLeast(1f)
            val slotWidthPx = usableWidthPx / items.size

            // Mirror slot center in RTL so the notch follows Compose Row ordering
            val visualIndex = if (isRtl) (items.lastIndex - animatedIndex) else animatedIndex
            val rawCenterX = innerPadPx + slotWidthPx * (visualIndex + 0.5f)
            val centerX = rawCenterX.coerceIn(
                min(cornerPx + 8f, totalWidthPx / 2f),
                max(totalWidthPx - cornerPx - 8f, totalWidthPx / 2f)
            )

            val glowCenter = Offset(x = totalWidthPx / 2f, y = barTopPx + barHeightPx / 2f)
            val bubbleCenter = Offset(x = centerX, y = barTopPx - circleCenterOffsetY)

            // 1. Luminous soft rainbow halo & crisp translucent pill surface (Upgrade-button style)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barPath = buildCurvedNotchBarPath(
                    width = size.width,
                    barTop = barTopPx,
                    bottom = totalHeightPx,
                    cornerRadius = cornerPx,
                    notchCenterX = centerX,
                    notchHalfWidth = notchHalfPx,
                    notchDepth = notchDepthPx
                )

                // Multi-ring feathered ambient aura wrapping the entire curved bar silhouette
                val maxGlowWidthPx = 28.dp.toPx()
                val minGlowWidthPx = 3.dp.toPx()
                val haloLayers = 12
                val peakAlpha = if (isDark) 0.105f else 0.135f
                for (i in 0 until haloLayers) {
                    val t = i.toFloat() / (haloLayers - 1).toFloat() // 0 (outer) -> 1 (inner)
                    val strokeWidth = maxGlowWidthPx + (minGlowWidthPx - maxGlowWidthPx) * t
                    val layerAlpha = peakAlpha * (0.20f + 0.80f * t.pow(1.9f))
                    val sweepBrush = Brush.sweepGradient(
                        colorStops = NavAmbientGlowColors.sweepStops(layerAlpha),
                        center = glowCenter
                    )
                    drawPath(
                        path = barPath,
                        brush = sweepBrush,
                        style = Stroke(
                            width = strokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // Soft matching ambient halo around the elevated active bubble so it blends cleanly
                val bubbleHaloBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.00f to NavAmbientGlowColors.SoftAmber.copy(alpha = if (isDark) 0.18f else 0.22f),
                        0.55f to NavAmbientGlowColors.SoftCoral.copy(alpha = if (isDark) 0.11f else 0.14f),
                        0.78f to NavAmbientGlowColors.SoftBlue.copy(alpha = if (isDark) 0.06f else 0.08f),
                        1.00f to Color.Transparent
                    ),
                    center = bubbleCenter,
                    radius = circleRadiusPx + 14.dp.toPx()
                )
                drawCircle(
                    brush = bubbleHaloBrush,
                    radius = circleRadiusPx + 14.dp.toPx(),
                    center = bubbleCenter
                )

                // Crisp translucent pill fill sitting cleanly above the rainbow glow
                drawPath(path = barPath, color = barColor)

                // Delicate luminous rim stroke
                drawPath(
                    path = barPath,
                    color = borderColor,
                    style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
                )
            }

            // 2. Elevated circular floating bubble cradling the active icon
            val bubbleLeftPx = centerX - circleRadiusPx
            val bubbleTopPx = barTopPx - circleRadiusPx - circleCenterOffsetY
            val activeItem = items[safeIndex]

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = bubbleLeftPx.roundToInt(),
                            y = bubbleTopPx.roundToInt()
                        )
                    }
                    .size(circleDiameter)
                    .clip(CircleShape)
                    .background(bubbleFillColor)
                    .border(width = ringStrokeDp, color = ringColor, shape = CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = ringColor),
                        onClick = activeItem.onClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Soft duotone aura circle behind active icon
                Box(
                    modifier = Modifier
                        .size(circleDiameter - 15.dp)
                        .clip(CircleShape)
                        .background(activeBadgeFill),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = activeItem,
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.72f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )) togetherWith (fadeOut(tween(110)) + scaleOut(targetScale = 0.72f))
                        },
                        label = "curved_nav_active_icon"
                    ) { item ->
                        Icon(
                            imageVector = item.selectedIcon,
                            contentDescription = item.contentDescription,
                            tint = activeIconColor,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }
            }

            // 3. Clickable tab slots with inactive icons & always-visible one-word labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = innerHorizontalPadding),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == safeIndex
                    val iconAlpha by animateFloatAsState(
                        targetValue = if (isSelected) 0f else 1f,
                        animationSpec = tween(durationMillis = 150),
                        label = "nav_icon_alpha_$index"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 0.65f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "nav_icon_scale_$index"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) activeLabelColor else inactiveColor,
                        animationSpec = tween(durationMillis = 180),
                        label = "nav_label_color_$index"
                    )
                    val labelOffsetY by animateDpAsState(
                        targetValue = if (isSelected) (-2).dp else 0.dp,
                        animationSpec = spring(
                            dampingRatio = 0.75f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "nav_label_offset_$index"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(barHeight)
                            .clip(CircleShape)
                            .testTag(item.testTag)
                            .semantics {
                                this.selected = isSelected
                                this.role = Role.Tab
                                this.contentDescription = item.contentDescription
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(
                                    bounded = false,
                                    radius = 28.dp,
                                    color = ringColor.copy(alpha = 0.35f)
                                ),
                                onClick = item.onClick
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier.size(26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.unselectedIcon,
                                contentDescription = null,
                                tint = inactiveColor,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        alpha = iconAlpha
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            color = labelColor,
                            fontSize = 10.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .offset(y = labelOffsetY)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Constructs a continuous rounded-rectangle path with a smooth cubic-Bézier concave
 * cradle carved into the top edge at [notchCenterX]. Handles edge clamping gracefully
 * so even the first and last tabs keep clean, non-overlapping shoulder curves.
 */
private fun buildCurvedNotchBarPath(
    width: Float,
    barTop: Float,
    bottom: Float,
    cornerRadius: Float,
    notchCenterX: Float,
    notchHalfWidth: Float,
    notchDepth: Float
): Path {
    val r = cornerRadius.coerceAtMost(min(width / 2f, (bottom - barTop) / 2f))
    val notchBottomY = barTop + notchDepth

    // Keep the outer shoulders smoothly blended even when the active tab sits near an edge
    val leftShoulderX = (notchCenterX - notchHalfWidth).coerceAtLeast(r * 0.25f)
    val rightShoulderX = (notchCenterX + notchHalfWidth).coerceAtMost(width - r * 0.25f)

    val leftSpan = (notchCenterX - leftShoulderX).coerceAtLeast(1f)
    val rightSpan = (rightShoulderX - notchCenterX).coerceAtLeast(1f)

    return Path().apply {
        // Start along top edge just after top-left corner (or blend directly if notch overlaps corner)
        if (leftShoulderX > r) {
            moveTo(0f, barTop + r)
            cubicTo(
                0f, barTop + r * 0.42f,
                r * 0.42f, barTop,
                r, barTop
            )
            lineTo(leftShoulderX, barTop)
        } else {
            // Near left edge: smooth upward corner rise directly into the notch shoulder
            moveTo(0f, barTop + r)
            cubicTo(
                0f, barTop + r * 0.15f,
                leftShoulderX * 0.65f, barTop,
                leftShoulderX, barTop
            )
        }

        // Left half of concave U-cradle
        cubicTo(
            leftShoulderX + leftSpan * 0.42f, barTop,
            notchCenterX - leftSpan * 0.56f, notchBottomY,
            notchCenterX, notchBottomY
        )

        // Right half of concave U-cradle
        cubicTo(
            notchCenterX + rightSpan * 0.56f, notchBottomY,
            rightShoulderX - rightSpan * 0.42f, barTop,
            rightShoulderX, barTop
        )

        // Continue top edge into top-right corner
        if (rightShoulderX < width - r) {
            lineTo(width - r, barTop)
            cubicTo(
                width - r * 0.42f, barTop,
                width, barTop + r * 0.42f,
                width, barTop + r
            )
        } else {
            // Near right edge: blend shoulder smoothly down into right edge
            cubicTo(
                width - (width - rightShoulderX) * 0.65f, barTop,
                width, barTop + r * 0.15f,
                width, barTop + r
            )
        }

        // Right edge → bottom-right corner
        lineTo(width, bottom - r)
        cubicTo(
            width, bottom - r * 0.42f,
            width - r * 0.42f, bottom,
            width - r, bottom
        )

        // Bottom edge → bottom-left corner
        lineTo(r, bottom)
        cubicTo(
            r * 0.42f, bottom,
            0f, bottom - r * 0.42f,
            0f, bottom - r
        )

        close()
    }
}
