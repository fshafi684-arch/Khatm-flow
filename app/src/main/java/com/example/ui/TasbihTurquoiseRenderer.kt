package com.example.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 3D unit-sphere point used to rotate surface cracks, veins, and mineral flecks
 * realistically across a curved bead as it drops along the strand.
 */
internal data class SpherePoint(val x: Float, val y: Float, val z: Float)

internal data class TurquoiseVein(
    val points: List<SpherePoint>,
    val widthFactor: Float,
    val alpha: Float,
    val isPrimary: Boolean
)

internal data class TurquoiseFleck(
    val point: SpherePoint,
    val radiusFactor: Float,
    val alpha: Float
)

internal enum class TurquoiseBeadVariant {
    /** Vivid smooth sky-turquoise with only tiny mineral specks or a hairline mark. */
    SMOOTH_SPECKLED,
    /** Classic turquoise with delicate asymmetric matrix veins across one side. */
    LIGHT_VEINED,
    /** Dramatic cracked spiderweb matrix turquoise with branching charcoal fissures. */
    HEAVY_SPIDERWEB
}

/**
 * Unique deterministic physical traits for a single turquoise bead slot.
 * Every bead along the strand has its own color warmth, vein density, cracks, flecks,
 * and resting rotation so no two beads look identical — matching the reference video.
 */
internal data class TurquoiseBeadSpec(
    val slot: Int,
    val variant: TurquoiseBeadVariant,
    val hueLight: Color,
    val hueMid: Color,
    val hueDeep: Color,
    val restRotY: Float,
    val restRotX: Float,
    val dropTwistY: Float,
    val dropRollX: Float,
    val veins: List<TurquoiseVein>,
    val flecks: List<TurquoiseFleck>
)

internal object TasbihTurquoiseRenderer {

    private const val MAX_CACHED_SPECS = 256
    private val specCache = LinkedHashMap<Int, TurquoiseBeadSpec>(64, 0.75f, true)

    /** Lightweight deterministic PRNG (Mulberry32-style integer mixer). */
    private class SlotRng(seed: Int) {
        private var state: Int = seed xor -0x61c88647
        fun nextFloat(): Float {
            state += -0x61c88647
            var z = state
            z = (z xor (z ushr 15)) * (z or 1)
            z = z xor (z + ((z xor (z ushr 7)) * (z or 61)))
            val u = (z xor (z ushr 14)) ushr 0
            return (u and 0x00FFFFFF) / 16777216f
        }

        fun range(min: Float, max: Float): Float = min + (max - min) * nextFloat()
        fun intRange(min: Int, maxInclusive: Int): Int =
            min + (nextFloat() * (maxInclusive - min + 1)).toInt().coerceAtMost(maxInclusive - min)
    }

    private fun latLonToSphere(lat: Float, lon: Float): SpherePoint {
        val cl = cos(lat)
        return SpherePoint(
            x = cl * sin(lon),
            y = sin(lat),
            z = cl * cos(lon)
        )
    }

    /**
     * Rotates a unit-sphere point around Y then X so bead surface details genuinely
     * roll around the curved sphere while the studio highlight stays fixed overhead.
     */
    internal fun rotateSpherePoint(p: SpherePoint, rotY: Float, rotX: Float): SpherePoint {
        val cy = cos(rotY)
        val sy = sin(rotY)
        val x1 = p.x * cy + p.z * sy
        val z1 = -p.x * sy + p.z * cy

        val cx = cos(rotX)
        val sx = sin(rotX)
        val y2 = p.y * cx - z1 * sx
        val z2 = p.y * sx + z1 * cx
        return SpherePoint(x1, y2, z2)
    }

    fun specForSlot(slot: Int): TurquoiseBeadSpec {
        specCache[slot]?.let { return it }
        val rng = SlotRng(slot * 7919 + 4027)

        // Variant cadence inspired by the user's video: alternating smooth sky-blue & cracked matrix beads!
        val mod = ((slot % 3) + 3) % 3
        val variantRoll = rng.nextFloat()
        val variant = when {
            mod == 0 && variantRoll < 0.72f -> TurquoiseBeadVariant.HEAVY_SPIDERWEB
            mod == 1 && variantRoll < 0.75f -> TurquoiseBeadVariant.SMOOTH_SPECKLED
            variantRoll < 0.35f -> TurquoiseBeadVariant.HEAVY_SPIDERWEB
            variantRoll < 0.70f -> TurquoiseBeadVariant.LIGHT_VEINED
            else -> TurquoiseBeadVariant.SMOOTH_SPECKLED
        }

        // Subtle stone-to-stone natural color variation (sky cyan vs ocean turquoise)
        val hueShift = rng.range(-0.5f, 0.5f)
        val hueLight = Color(
            red = (0.28f + hueShift * 0.08f).coerceIn(0.18f, 0.42f),
            green = (0.82f + hueShift * 0.06f).coerceIn(0.72f, 0.91f),
            blue = (0.97f - hueShift * 0.02f).coerceIn(0.90f, 1.0f)
        )
        val hueMid = Color(
            red = (0.09f + hueShift * 0.04f).coerceIn(0.04f, 0.17f),
            green = (0.61f + hueShift * 0.07f).coerceIn(0.50f, 0.72f),
            blue = (0.82f - hueShift * 0.04f).coerceIn(0.72f, 0.90f)
        )
        val hueDeep = Color(
            red = (0.02f + hueShift * 0.01f).coerceIn(0.01f, 0.05f),
            green = (0.19f + hueShift * 0.04f).coerceIn(0.12f, 0.28f),
            blue = (0.31f - hueShift * 0.02f).coerceIn(0.22f, 0.42f)
        )

        val veins = mutableListOf<TurquoiseVein>()
        val flecks = mutableListOf<TurquoiseFleck>()

        fun addRandomCrackChain(
            startLat: Float,
            startLon: Float,
            heading: Float,
            steps: Int,
            stepAngle: Float,
            widthFactor: Float,
            alpha: Float,
            isPrimary: Boolean,
            branchChance: Float
        ) {
            var lat = startLat
            var lon = startLon
            var ang = heading
            val pts = mutableListOf(latLonToSphere(lat, lon))
            repeat(steps) { idx ->
                ang += rng.range(-0.68f, 0.68f)
                lat = (lat + sin(ang) * stepAngle).coerceIn(-1.32f, 1.32f)
                lon += cos(ang) * stepAngle / maxOf(0.35f, cos(lat))
                pts.add(latLonToSphere(lat, lon))

                if (idx in 1 until steps - 1 && rng.nextFloat() < branchChance) {
                    val branchDir = if (rng.nextFloat() < 0.5f) -1f else 1f
                    addRandomCrackChain(
                        startLat = lat,
                        startLon = lon,
                        heading = ang + branchDir * rng.range(0.75f, 1.45f),
                        steps = rng.intRange(2, 5),
                        stepAngle = stepAngle * 0.85f,
                        widthFactor = widthFactor * 0.68f,
                        alpha = alpha * 0.82f,
                        isPrimary = false,
                        branchChance = 0f
                    )
                }
            }
            if (pts.size >= 2) {
                veins.add(TurquoiseVein(pts, widthFactor, alpha, isPrimary))
            }
        }

        when (variant) {
            TurquoiseBeadVariant.HEAVY_SPIDERWEB -> {
                val primaryCount = rng.intRange(4, 6)
                repeat(primaryCount) {
                    addRandomCrackChain(
                        startLat = rng.range(-0.95f, 0.95f),
                        startLon = rng.range(-PI.toFloat() * 0.72f, PI.toFloat() * 0.72f),
                        heading = rng.range(0f, (PI * 2).toFloat()),
                        steps = rng.intRange(5, 8),
                        stepAngle = rng.range(0.18f, 0.27f),
                        widthFactor = rng.range(0.022f, 0.036f),
                        alpha = rng.range(0.78f, 0.95f),
                        isPrimary = true,
                        branchChance = 0.42f
                    )
                }
                val fleckCount = rng.intRange(5, 10)
                repeat(fleckCount) {
                    flecks.add(
                        TurquoiseFleck(
                            point = latLonToSphere(rng.range(-1.1f, 1.1f), rng.range(-1.4f, 1.4f)),
                            radiusFactor = rng.range(0.012f, 0.030f),
                            alpha = rng.range(0.45f, 0.85f)
                        )
                    )
                }
            }
            TurquoiseBeadVariant.LIGHT_VEINED -> {
                val primaryCount = rng.intRange(2, 3)
                repeat(primaryCount) {
                    addRandomCrackChain(
                        startLat = rng.range(-0.95f, 0.95f),
                        startLon = rng.range(-PI.toFloat() * 0.65f, PI.toFloat() * 0.65f),
                        heading = rng.range(0f, (PI * 2).toFloat()),
                        steps = rng.intRange(3, 6),
                        stepAngle = rng.range(0.17f, 0.25f),
                        widthFactor = rng.range(0.014f, 0.024f),
                        alpha = rng.range(0.58f, 0.82f),
                        isPrimary = true,
                        branchChance = 0.26f
                    )
                }
                val fleckCount = rng.intRange(4, 8)
                repeat(fleckCount) {
                    flecks.add(
                        TurquoiseFleck(
                            point = latLonToSphere(rng.range(-1.05f, 1.05f), rng.range(-1.3f, 1.3f)),
                            radiusFactor = rng.range(0.010f, 0.024f),
                            alpha = rng.range(0.35f, 0.72f)
                        )
                    )
                }
            }
            TurquoiseBeadVariant.SMOOTH_SPECKLED -> {
                // Smooth vivid stone with subtle tiny speckles & occasionally one delicate hairline
                if (rng.nextFloat() < 0.52f) {
                    addRandomCrackChain(
                        startLat = rng.range(-0.85f, 0.85f),
                        startLon = rng.range(-1.0f, 1.0f),
                        heading = rng.range(0f, (PI * 2).toFloat()),
                        steps = rng.intRange(2, 4),
                        stepAngle = rng.range(0.14f, 0.20f),
                        widthFactor = rng.range(0.009f, 0.015f),
                        alpha = rng.range(0.36f, 0.58f),
                        isPrimary = false,
                        branchChance = 0f
                    )
                }
                val fleckCount = rng.intRange(2, 6)
                repeat(fleckCount) {
                    flecks.add(
                        TurquoiseFleck(
                            point = latLonToSphere(rng.range(-0.95f, 0.95f), rng.range(-1.15f, 1.15f)),
                            radiusFactor = rng.range(0.009f, 0.022f),
                            alpha = rng.range(0.28f, 0.65f)
                        )
                    )
                }
            }
        }

        val spec = TurquoiseBeadSpec(
            slot = slot,
            variant = variant,
            hueLight = hueLight,
            hueMid = hueMid,
            hueDeep = hueDeep,
            restRotY = rng.range(-0.35f, 0.35f),
            restRotX = rng.range(-0.22f, 0.22f),
            dropTwistY = (if (rng.nextFloat() < 0.5f) -1f else 1f) * rng.range(0.32f, 0.58f),
            dropRollX = rng.range(0.42f, 0.72f),
            veins = veins,
            flecks = flecks
        )

        if (specCache.size >= MAX_CACHED_SPECS) {
            val oldestKey = specCache.keys.firstOrNull()
            if (oldestKey != null) specCache.remove(oldestKey)
        }
        specCache[slot] = spec
        return spec
    }

    /**
     * Draws a single photorealistic 3D turquoise stone bead with:
     * - Per-bead unique color warmth, spiderweb fissures, and mineral flecks
     * - Real-time 3D spherical rotation ([rotY], [rotX]) while dropping or rebounding
     * - Fixed overhead studio softbox reflection, bottom cyan bounce, & pole AO shadow
     */
    fun DrawScope.drawTurquoiseBead(
        slot: Int,
        cx: Float,
        topY: Float,
        pw: Float,
        ph: Float,
        canvasH: Float,
        extraRotY: Float = 0f,
        extraRotX: Float = 0f,
        tiltDeg: Float = 0f
    ) {
        if (topY >= canvasH + ph || topY + ph <= -ph) return
        val spec = specForSlot(slot)
        val radius = minOf(pw, ph) * 0.492f
        val center = Offset(cx, topY + ph * 0.5f)

        val clipCircle = Path().apply {
            addOval(
                androidx.compose.ui.geometry.Rect(
                    left = center.x - radius,
                    top = center.y - radius,
                    right = center.x + radius,
                    bottom = center.y + radius
                )
            )
        }

        // Contact soft ambient shadow immediately below bead edge
        drawOval(
            color = Color.Black.copy(alpha = 0.45f),
            topLeft = Offset(center.x - radius * 0.72f, center.y + radius * 0.76f),
            size = Size(radius * 1.44f, radius * 0.34f)
        )

        rotate(degrees = tiltDeg, pivot = center) {
            // 1. Base glossy radial sphere shading (light upper-left-front)
            val keyCenter = Offset(center.x - radius * 0.28f, center.y - radius * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to spec.hueLight,
                    0.36f to spec.hueMid,
                    0.78f to spec.hueMid.copy(
                        red = spec.hueMid.red * 0.62f,
                        green = spec.hueMid.green * 0.68f,
                        blue = spec.hueMid.blue * 0.74f
                    ),
                    1.0f to spec.hueDeep,
                    center = keyCenter,
                    radius = radius * 1.42f
                ),
                radius = radius,
                center = center
            )

            // 2. Clipped 3D-rotated organic veins, matrix cracks, and mineral flecks
            clipPath(clipCircle) {
                val rotY = spec.restRotY + extraRotY
                val rotX = spec.restRotX + extraRotX

                // Soft cloudy mineral mottling slightly shifting with rotation
                val cloudX = center.x + sin(rotY * 0.9f) * radius * 0.35f
                val cloudY = center.y + sin(rotX * 0.9f) * radius * 0.35f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF9DF0FF).copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(cloudX, cloudY),
                        radius = radius * 0.85f
                    ),
                    radius = radius,
                    center = center
                )

                // Draw primary warm mineral edge halo first for authentic stone depth
                val haloColor = Color(0xFF2E2A25)
                val crackColor = Color(0xFF0A1014)
                val path = Path()
                for (vein in spec.veins) {
                    var started = false
                    var avgZ = 0f
                    var visCount = 0
                    path.reset()
                    for (pt in vein.points) {
                        val rp = rotateSpherePoint(pt, rotY, rotX)
                        if (rp.z > -0.06f) {
                            val sx = center.x + rp.x * radius * 0.985f
                            val sy = center.y + rp.y * radius * 0.985f
                            if (!started) {
                                path.moveTo(sx, sy)
                                started = true
                            } else {
                                path.lineTo(sx, sy)
                            }
                            avgZ += rp.z.coerceAtLeast(0f)
                            visCount += 1
                        } else if (started) {
                            // Segment went behind horizon
                            val depthFade = (avgZ / maxOf(1, visCount)).coerceIn(0.18f, 1f)
                            val wPx = (radius * vein.widthFactor * (0.65f + 0.35f * depthFade)).coerceAtLeast(0.7f)
                            if (vein.isPrimary) {
                                drawPath(
                                    path = path,
                                    color = haloColor.copy(alpha = vein.alpha * 0.28f * depthFade),
                                    style = Stroke(width = wPx * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                            drawPath(
                                path = path,
                                color = crackColor.copy(alpha = vein.alpha * (0.55f + 0.45f * depthFade)),
                                style = Stroke(width = wPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                            path.reset()
                            started = false
                            avgZ = 0f
                            visCount = 0
                        }
                    }
                    if (started && visCount > 0) {
                        val depthFade = (avgZ / maxOf(1, visCount)).coerceIn(0.18f, 1f)
                        val wPx = (radius * vein.widthFactor * (0.65f + 0.35f * depthFade)).coerceAtLeast(0.7f)
                        if (vein.isPrimary) {
                            drawPath(
                                path = path,
                                color = haloColor.copy(alpha = vein.alpha * 0.28f * depthFade),
                                style = Stroke(width = wPx * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        drawPath(
                            path = path,
                            color = crackColor.copy(alpha = vein.alpha * (0.55f + 0.45f * depthFade)),
                            style = Stroke(width = wPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                // Draw natural dark mineral flecks & micro-pits foreshortened near limb
                for (fleck in spec.flecks) {
                    val rp = rotateSpherePoint(fleck.point, rotY, rotX)
                    if (rp.z > 0.05f) {
                        val sx = center.x + rp.x * radius * 0.96f
                        val sy = center.y + rp.y * radius * 0.96f
                        val fr = (radius * fleck.radiusFactor).coerceAtLeast(0.8f)
                        val ovalW = fr * (0.45f + 0.55f * rp.z)
                        drawOval(
                            color = crackColor.copy(alpha = fleck.alpha * (0.4f + 0.6f * rp.z)),
                            topLeft = Offset(sx - ovalW, sy - fr),
                            size = Size(ovalW * 2f, fr * 2f)
                        )
                    }
                }

                // 3. Soft subsurface cool cyan bounce glow from lower neighboring bead
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF42D6F5).copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(center.x + radius * 0.14f, center.y + radius * 0.92f),
                        radius = radius * 0.68f
                    ),
                    radius = radius,
                    center = center
                )

                // 4. Overhead ambient occlusion around top/bottom drill holes
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent),
                        center = Offset(center.x, center.y - radius * 0.98f),
                        radius = radius * 0.28f
                    ),
                    radius = radius * 0.30f,
                    center = Offset(center.x, center.y - radius * 0.98f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.44f), Color.Transparent),
                        center = Offset(center.x, center.y + radius * 0.98f),
                        radius = radius * 0.30f
                    ),
                    radius = radius * 0.32f,
                    center = Offset(center.x, center.y + radius * 0.98f)
                )

                // 5. Fixed glossy studio highlight (upper-left softbox + crisp specular gleam)
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.52f),
                            Color(0xFFD6F7FF).copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = Offset(center.x - radius * 0.24f, center.y - radius * 0.32f),
                        radius = radius * 0.54f
                    ),
                    topLeft = Offset(center.x - radius * 0.66f, center.y - radius * 0.72f),
                    size = Size(radius * 0.88f, radius * 0.76f)
                )
                drawOval(
                    color = Color.White.copy(alpha = 0.76f),
                    topLeft = Offset(center.x - radius * 0.34f, center.y - radius * 0.44f),
                    size = Size(radius * 0.21f, radius * 0.14f)
                )

                // 6. Subtle rim edge dark falloff for rich spherical separation on pure OLED black
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.Transparent,
                        0.76f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.42f),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }
    }

    /**
     * Unified entry point rendering ANY of the 4 tasbih materials with unique per-slot
     * organic features and live 3D spherical/ellipsoidal rotation as the bead drops or rebounds.
     */
    fun DrawScope.drawMaterialBead3D(
        material: TasbihMaterial,
        slot: Int,
        cx: Float,
        topY: Float,
        pw: Float,
        ph: Float,
        canvasH: Float,
        extraRotY: Float = 0f,
        extraRotX: Float = 0f,
        tiltDeg: Float = 0f
    ) {
        if (topY >= canvasH + ph || topY + ph <= -ph) return
        when (material) {
            TasbihMaterial.TURQUOISE -> drawTurquoiseBead(
                slot = slot,
                cx = cx,
                topY = topY,
                pw = pw,
                ph = ph,
                canvasH = canvasH,
                extraRotY = extraRotY,
                extraRotX = extraRotX,
                tiltDeg = tiltDeg
            )
            TasbihMaterial.KUKA_WOOD -> drawKukaWoodBead(
                slot = slot,
                cx = cx,
                topY = topY,
                pw = pw,
                ph = ph,
                extraRotY = extraRotY,
                extraRotX = extraRotX,
                tiltDeg = tiltDeg
            )
            TasbihMaterial.AMBER -> drawAmberBead(
                slot = slot,
                cx = cx,
                topY = topY,
                pw = pw,
                ph = ph,
                extraRotY = extraRotY,
                extraRotX = extraRotX,
                tiltDeg = tiltDeg
            )
            TasbihMaterial.OLTU_STONE -> drawOltuStoneBead(
                slot = slot,
                cx = cx,
                topY = topY,
                pw = pw,
                ph = ph,
                extraRotY = extraRotY,
                extraRotX = extraRotX,
                tiltDeg = tiltDeg
            )
        }
    }

    private fun DrawScope.drawKukaWoodBead(
        slot: Int,
        cx: Float,
        topY: Float,
        pw: Float,
        ph: Float,
        extraRotY: Float,
        extraRotX: Float,
        tiltDeg: Float
    ) {
        val spec = specForSlot(slot)
        val rng = SlotRng(slot * 3571 + 911)
        val rx = pw * 0.49f
        val ry = ph * 0.49f
        val center = Offset(cx, topY + ph * 0.5f)
        val ovalPath = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(center.x - rx, center.y - ry, center.x + rx, center.y + ry))
        }

        // Subtle warm tone variation per walnut bead
        val warmth = rng.range(-0.06f, 0.06f)
        val woodLight = Color(
            (0.68f + warmth).coerceIn(0.55f, 0.78f),
            (0.42f + warmth * 0.7f).coerceIn(0.32f, 0.52f),
            (0.22f + warmth * 0.4f).coerceIn(0.14f, 0.30f)
        )
        val woodMid = Color(
            (0.40f + warmth * 0.7f).coerceIn(0.30f, 0.50f),
            (0.21f + warmth * 0.5f).coerceIn(0.14f, 0.28f),
            (0.10f + warmth * 0.25f).coerceIn(0.06f, 0.16f)
        )
        val woodDeep = Color(0.13f, 0.06f, 0.025f)
        val rotY = spec.restRotY + extraRotY
        val rotX = spec.restRotX + extraRotX

        drawOval(
            color = Color.Black.copy(alpha = 0.48f),
            topLeft = Offset(center.x - rx * 0.72f, center.y + ry * 0.76f),
            size = Size(rx * 1.44f, ry * 0.32f)
        )

        rotate(degrees = tiltDeg, pivot = center) {
            drawOval(
                brush = Brush.radialGradient(
                    0.0f to woodLight,
                    0.40f to woodMid,
                    0.82f to woodMid.copy(red = woodMid.red * 0.58f, green = woodMid.green * 0.54f, blue = woodMid.blue * 0.50f),
                    1.0f to woodDeep,
                    center = Offset(center.x - rx * 0.26f, center.y - ry * 0.32f),
                    radius = maxOf(rx, ry) * 1.45f
                ),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f)
            )

            clipPath(ovalPath) {
                // Curved 3D walnut grain lines rotating smoothly with (rotY, rotX)
                val grainCount = rng.intRange(7, 11)
                val path = Path()
                for (g in 0 until grainCount) {
                    val latBase = -0.92f + (g / (grainCount - 1f)) * 1.84f + rng.range(-0.08f, 0.08f)
                    val waveAmp = rng.range(0.06f, 0.18f)
                    val waveFreq = rng.range(1.6f, 3.2f)
                    val phase = rng.range(0f, (PI * 2).toFloat())
                    val darkLine = g % 2 == 0
                    path.reset()
                    var started = false
                    var avgZ = 0f
                    var vis = 0
                    for (s in 0..18) {
                        val lon = -1.65f + (s / 18f) * 3.3f
                        val lat = (latBase + sin(lon * waveFreq + phase) * waveAmp).coerceIn(-1.42f, 1.42f)
                        val rp = rotateSpherePoint(latLonToSphere(lat, lon), rotY, rotX)
                        if (rp.z > -0.04f) {
                            val sx = center.x + rp.x * rx * 0.99f
                            val sy = center.y + rp.y * ry * 0.99f
                            if (!started) {
                                path.moveTo(sx, sy)
                                started = true
                            } else {
                                path.lineTo(sx, sy)
                            }
                            avgZ += rp.z.coerceAtLeast(0f)
                            vis += 1
                        }
                    }
                    if (started && vis > 1) {
                        val depth = (avgZ / vis).coerceIn(0.2f, 1f)
                        drawPath(
                            path = path,
                            color = if (darkLine) {
                                Color(0xFF1F0E05).copy(alpha = (0.34f + 0.24f * depth))
                            } else {
                                Color(0xFFC2814C).copy(alpha = (0.14f + 0.14f * depth))
                            },
                            style = Stroke(width = (rx * rng.range(0.024f, 0.052f)).coerceAtLeast(1.0f), cap = StrokeCap.Round)
                        )
                    }
                }

                // Natural dark Kuka pores & tiny wood flecks rotating on the sphere
                repeat(rng.intRange(8, 15)) {
                    val rp = rotateSpherePoint(latLonToSphere(rng.range(-1.0f, 1.0f), rng.range(-1.35f, 1.35f)), rotY, rotX)
                    if (rp.z > 0.08f) {
                        val fr = (rx * rng.range(0.011f, 0.022f)).coerceAtLeast(0.8f)
                        drawOval(
                            color = Color(0xFF180A03).copy(alpha = 0.55f * rp.z),
                            topLeft = Offset(center.x + rp.x * rx * 0.96f - fr, center.y + rp.y * ry * 0.96f - fr * 0.65f),
                            size = Size(fr * 2f, fr * 1.3f)
                        )
                    }
                }

                // Warm lower bounce light + polar string AO
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFBA7940).copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(center.x + rx * 0.12f, center.y + ry * 0.90f),
                        radius = rx * 0.70f
                    ),
                    radius = rx,
                    center = center
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.54f), Color.Transparent),
                        center = Offset(center.x, center.y - ry * 0.98f),
                        radius = rx * 0.30f
                    ),
                    radius = rx * 0.32f,
                    center = Offset(center.x, center.y - ry * 0.98f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(center.x, center.y + ry * 0.98f),
                        radius = rx * 0.30f
                    ),
                    radius = rx * 0.32f,
                    center = Offset(center.x, center.y + ry * 0.98f)
                )

                // Satin wood studio highlight
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFE7C8).copy(alpha = 0.46f),
                            Color(0xFFE0A36A).copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(center.x - rx * 0.24f, center.y - ry * 0.30f),
                        radius = rx * 0.58f
                    ),
                    topLeft = Offset(center.x - rx * 0.68f, center.y - ry * 0.70f),
                    size = Size(rx * 0.90f, ry * 0.74f)
                )
                drawOval(
                    color = Color(0xFFFFF3DF).copy(alpha = 0.52f),
                    topLeft = Offset(center.x - rx * 0.34f, center.y - ry * 0.40f),
                    size = Size(rx * 0.20f, ry * 0.13f)
                )

                // Rich rim vignette
                drawOval(
                    brush = Brush.radialGradient(
                        0.0f to Color.Transparent,
                        0.74f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.45f),
                        center = center,
                        radius = maxOf(rx, ry)
                    ),
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = Size(rx * 2f, ry * 2f)
                )
            }
        }
    }

    private fun DrawScope.drawAmberBead(
        slot: Int,
        cx: Float,
        topY: Float,
        pw: Float,
        ph: Float,
        extraRotY: Float,
        extraRotX: Float,
        tiltDeg: Float
    ) {
        val spec = specForSlot(slot)
        val rng = SlotRng(slot * 6133 + 1777)
        val rx = pw * 0.49f
        val ry = ph * 0.492f
        val center = Offset(cx, topY + ph * 0.5f)
        val ovalPath = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(center.x - rx, center.y - ry, center.x + rx, center.y + ry))
        }

        val shift = rng.range(-0.05f, 0.05f)
        val amberCore = Color(1.0f, (0.76f + shift).coerceIn(0.66f, 0.86f), (0.24f + shift).coerceIn(0.14f, 0.34f))
        val amberMid = Color((0.88f + shift * 0.5f).coerceIn(0.76f, 0.96f), (0.46f + shift).coerceIn(0.36f, 0.56f), 0.05f)
        val amberEdge = Color(0.28f, 0.09f, 0.01f)
        val rotY = spec.restRotY + extraRotY
        val rotX = spec.restRotX + extraRotX

        drawOval(
            color = Color(0xFF280D00).copy(alpha = 0.46f),
            topLeft = Offset(center.x - rx * 0.72f, center.y + ry * 0.80f),
            size = Size(rx * 1.44f, ry * 0.28f)
        )

        rotate(degrees = tiltDeg, pivot = center) {
            // Translucent honey-amber body
            drawOval(
                brush = Brush.radialGradient(
                    0.0f to amberCore,
                    0.46f to amberMid,
                    0.82f to Color(0.56f, 0.22f, 0.02f),
                    1.0f to amberEdge,
                    center = Offset(center.x - rx * 0.10f, center.y - ry * 0.08f),
                    radius = maxOf(rx, ry) * 1.15f
                ),
                topLeft = Offset(center.x - rx, center.y - ry),
                size = Size(rx * 2f, ry * 2f)
            )

            clipPath(ovalPath) {
                // Soft visible golden internal cord passing through the translucent bead
                drawLine(
                    color = Color(0xFF6A2903).copy(alpha = 0.34f),
                    start = Offset(center.x, center.y - ry),
                    end = Offset(center.x, center.y + ry),
                    strokeWidth = (rx * 0.095f).coerceAtLeast(2.0f)
                )

                // Unique rotating internal amber swirls / fossil resin wisps
                repeat(rng.intRange(2, 4)) {
                    val latBase = rng.range(-0.65f, 0.65f)
                    val lonCenter = rng.range(-0.9f, 0.9f)
                    val wispPath = Path()
                    var started = false
                    for (s in 0..8) {
                        val lon = lonCenter + (s - 4) * 0.18f
                        val lat = (latBase + sin(s * 0.7f) * 0.12f).coerceIn(-1.2f, 1.2f)
                        val rp = rotateSpherePoint(latLonToSphere(lat, lon), rotY * 0.85f, rotX * 0.85f)
                        if (rp.z > -0.15f) {
                            val sx = center.x + rp.x * rx * 0.78f
                            val sy = center.y + rp.y * ry * 0.78f
                            if (!started) {
                                wispPath.moveTo(sx, sy)
                                started = true
                            } else {
                                wispPath.lineTo(sx, sy)
                            }
                        }
                    }
                    if (started) {
                        drawPath(
                            path = wispPath,
                            color = Color(0xFFFFE599).copy(alpha = 0.22f),
                            style = Stroke(width = (rx * 0.12f).coerceAtLeast(2.0f), cap = StrokeCap.Round)
                        )
                    }
                }

                // Trapped air bubbles & tiny organic inclusions rotating inside the gem
                repeat(rng.intRange(5, 11)) { idx ->
                    val isDarkInclusion = idx % 4 == 0
                    val rp = rotateSpherePoint(
                        latLonToSphere(rng.range(-0.95f, 0.95f), rng.range(-1.25f, 1.25f)),
                        rotY,
                        rotX
                    )
                    if (rp.z > 0.0f) {
                        val depthScale = 0.5f + 0.5f * rp.z
                        val sx = center.x + rp.x * rx * 0.82f
                        val sy = center.y + rp.y * ry * 0.82f
                        val br = (rx * rng.range(0.018f, 0.048f) * depthScale).coerceAtLeast(1.0f)
                        if (isDarkInclusion) {
                            drawCircle(
                                color = Color(0xFF3E1602).copy(alpha = 0.52f * depthScale),
                                radius = br,
                                center = Offset(sx, sy)
                            )
                        } else {
                            drawCircle(
                                color = Color(0xFFFFF4C4).copy(alpha = 0.42f * depthScale),
                                radius = br,
                                center = Offset(sx, sy)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.55f * depthScale),
                                radius = br * 0.34f,
                                center = Offset(sx - br * 0.28f, sy - br * 0.28f)
                            )
                        }
                    }
                }

                // Warm inner bottom subsurface glow
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFC13E).copy(alpha = 0.44f), Color.Transparent),
                        center = Offset(center.x + rx * 0.12f, center.y + ry * 0.72f),
                        radius = rx * 0.76f
                    ),
                    topLeft = Offset(center.x - rx * 0.72f, center.y + ry * 0.26f),
                    size = Size(rx * 1.56f, ry * 0.78f)
                )

                // Liquid-glass curved specular highlight on upper left
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.62f),
                            Color(0xFFFFF1C2).copy(alpha = 0.22f),
                            Color.Transparent
                        ),
                        center = Offset(center.x - rx * 0.34f, center.y - ry * 0.30f),
                        radius = rx * 0.55f
                    ),
                    topLeft = Offset(center.x - rx * 0.78f, center.y - ry * 0.72f),
                    size = Size(rx * 0.76f, ry * 0.90f)
                )
                drawOval(
                    color = Color.White.copy(alpha = 0.80f),
                    topLeft = Offset(center.x - rx * 0.44f, center.y - ry * 0.46f),
                    size = Size(rx * 0.18f, ry * 0.20f)
                )

                // Polar hole shadows
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF2B0E00).copy(alpha = 0.60f), Color.Transparent),
                        center = Offset(center.x, center.y - ry * 0.98f),
                        radius = rx * 0.26f
                    ),
                    radius = rx * 0.28f,
                    center = Offset(center.x, center.y - ry * 0.98f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF2B0E00).copy(alpha = 0.52f), Color.Transparent),
                        center = Offset(center.x, center.y + ry * 0.98f),
                        radius = rx * 0.26f
                    ),
                    radius = rx * 0.28f,
                    center = Offset(center.x, center.y + ry * 0.98f)
                )
            }
        }
    }

    private fun DrawScope.drawOltuStoneBead(
        slot: Int,
        cx: Float,
        topY: Float,
        pw: Float,
        ph: Float,
        extraRotY: Float,
        extraRotX: Float,
        tiltDeg: Float
    ) {
        val spec = specForSlot(slot)
        val rng = SlotRng(slot * 8297 + 2311)
        val radius = minOf(pw, ph) * 0.492f
        val center = Offset(cx, topY + ph * 0.5f)
        val clipCircle = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
        }

        val coolShift = rng.range(-0.025f, 0.03f)
        val stoneLit = Color((0.28f + coolShift).coerceIn(0.22f, 0.34f), (0.30f + coolShift).coerceIn(0.24f, 0.36f), (0.34f + coolShift).coerceIn(0.28f, 0.40f))
        val stoneMid = Color(0.085f, 0.092f, 0.108f)
        val stoneDeep = Color(0.015f, 0.018f, 0.024f)
        val rotY = spec.restRotY + extraRotY
        val rotX = spec.restRotX + extraRotX

        drawOval(
            color = Color.Black.copy(alpha = 0.54f),
            topLeft = Offset(center.x - radius * 0.72f, center.y + radius * 0.76f),
            size = Size(radius * 1.44f, radius * 0.32f)
        )

        rotate(degrees = tiltDeg, pivot = center) {
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to stoneLit,
                    0.34f to stoneMid,
                    0.82f to Color(0.03f, 0.034f, 0.042f),
                    1.0f to stoneDeep,
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.34f),
                    radius = radius * 1.38f
                ),
                radius = radius,
                center = center
            )

            clipPath(clipCircle) {
                // Unique delicate graphite/silver mineral veins & polished micro-striations rotating in 3D
                val path = Path()
                repeat(rng.intRange(3, 6)) {
                    var lat = rng.range(-0.90f, 0.90f)
                    var lon = rng.range(-1.45f, 1.45f)
                    var ang = rng.range(0f, (PI * 2).toFloat())
                    path.reset()
                    path.moveTo(0f, 0f)
                    var started = false
                    var avgZ = 0f
                    var vis = 0
                    repeat(rng.intRange(4, 7)) {
                        ang += rng.range(-0.55f, 0.55f)
                        lat = (lat + sin(ang) * 0.18f).coerceIn(-1.25f, 1.25f)
                        lon += cos(ang) * 0.18f
                        val rp = rotateSpherePoint(latLonToSphere(lat, lon), rotY, rotX)
                        if (rp.z > -0.04f) {
                            val sx = center.x + rp.x * radius * 0.97f
                            val sy = center.y + rp.y * radius * 0.97f
                            if (!started) {
                                path.reset()
                                path.moveTo(sx, sy)
                                started = true
                            } else {
                                path.lineTo(sx, sy)
                            }
                            avgZ += rp.z.coerceAtLeast(0f)
                            vis += 1
                        }
                    }
                    if (started && vis > 1) {
                        val depth = (avgZ / vis).coerceIn(0.2f, 1f)
                        drawPath(
                            path = path,
                            color = Color(0xFF9AA4B2).copy(alpha = 0.22f * depth),
                            style = Stroke(width = (radius * rng.range(0.008f, 0.018f)).coerceAtLeast(0.7f), cap = StrokeCap.Round)
                        )
                    }
                }

                // Subtle silver mineral sparkles / graphite sheen flecks rotating across obsidian face
                repeat(rng.intRange(5, 10)) {
                    val rp = rotateSpherePoint(latLonToSphere(rng.range(-1.05f, 1.05f), rng.range(-1.35f, 1.35f)), rotY, rotX)
                    if (rp.z > 0.08f) {
                        val fr = (radius * rng.range(0.010f, 0.022f)).coerceAtLeast(0.8f)
                        drawOval(
                            color = Color(0xFFD5DCE6).copy(alpha = 0.26f * rp.z),
                            topLeft = Offset(center.x + rp.x * radius * 0.95f - fr, center.y + rp.y * radius * 0.95f - fr),
                            size = Size(fr * 2f * (0.5f + 0.5f * rp.z), fr * 2f)
                        )
                    }
                }

                // Soft cool silver rim bounce reflection on lower edge (crucial for separation on OLED black!)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF8C96A4).copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(center.x + radius * 0.16f, center.y + radius * 0.94f),
                        radius = radius * 0.62f
                    ),
                    radius = radius,
                    center = center
                )

                // Mirror-glossy studio softbox reflection
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color(0xFFE0E6F0).copy(alpha = 0.20f),
                            Color.Transparent
                        ),
                        center = Offset(center.x - radius * 0.26f, center.y - radius * 0.34f),
                        radius = radius * 0.50f
                    ),
                    topLeft = Offset(center.x - radius * 0.64f, center.y - radius * 0.70f),
                    size = Size(radius * 0.80f, radius * 0.70f)
                )
                drawOval(
                    color = Color.White.copy(alpha = 0.90f),
                    topLeft = Offset(center.x - radius * 0.34f, center.y - radius * 0.44f),
                    size = Size(radius * 0.22f, radius * 0.12f)
                )

                // Subtle silver-grey rim outline so obsidian beads pop sharply against pure black
                drawCircle(
                    color = Color(0xFF6B7380).copy(alpha = 0.20f),
                    radius = radius - 0.8f,
                    center = center,
                    style = Stroke(width = 1.1f)
                )
            }
        }
    }

    /**
     * Evaluates the smooth lateral pendulum sway offset at any vertical position [y] along the strand.
     * Upper and lower ends stay lightly anchored so the cord curves naturally like a held string of beads.
     */
    fun swayAtY(
        y: Float,
        canvasH: Float,
        baseSwayPx: Float
    ): Float {
        if (canvasH <= 1f || baseSwayPx == 0f) return 0f
        val t = (y / canvasH).coerceIn(0f, 1f)
        // Smooth bell curve peaking gently across the middle cord gap and dropping stack
        val envelope = sin(t * PI.toFloat()).let { it * sqrt(it.coerceAtLeast(0f)) }
        return baseSwayPx * envelope
    }

    /**
     * Draws the full-height braided/twisted cord bent gently along the live pendulum sway curve.
     */
    fun DrawScope.drawCurvedCord(
        cordBitmap: ImageBitmap,
        cx: Float,
        canvasH: Float,
        cordWidthPx: Float,
        baseSwayPx: Float
    ) {
        val cw = cordWidthPx.roundToInt().coerceAtLeast(2)
        val safeSrcW = cordBitmap.width.coerceAtLeast(1)
        val sliceH = 14f // Smooth curved ribbon slices with minimal draw calls
        val aspect = cordBitmap.height.toFloat() / safeSrcW.toFloat()
        val fullTileH = (cw * aspect).coerceAtLeast(48f)

        var y = 0f
        while (y < canvasH + sliceH) {
            val midY = y + sliceH * 0.5f
            val sx = cx + swayAtY(midY, canvasH, baseSwayPx)
            val srcOffsetY = (((y % fullTileH) / fullTileH) * cordBitmap.height)
                .roundToInt()
                .coerceIn(0, (cordBitmap.height - 1).coerceAtLeast(0))
            val srcSliceH = ((sliceH / fullTileH) * cordBitmap.height)
                .roundToInt()
                .coerceIn(1, (cordBitmap.height - srcOffsetY).coerceAtLeast(1))
            drawImage(
                image = cordBitmap,
                srcOffset = IntOffset(0, srcOffsetY),
                srcSize = IntSize(safeSrcW, srcSliceH),
                dstOffset = IntOffset((sx - cw / 2f).roundToInt(), y.roundToInt()),
                dstSize = IntSize(cw, sliceH.roundToInt().coerceAtLeast(1) + 1)
            )
            y += sliceH
        }
    }
}
