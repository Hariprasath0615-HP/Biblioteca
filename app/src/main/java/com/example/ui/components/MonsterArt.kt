package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MutedGold
import kotlin.math.cos
import kotlin.math.sin

enum class PetReaction { IDLE, HAPPY, HEAL, LEVEL_UP }

@Composable
fun MonsterIllustration(
    species: CreatureSpecies,
    stage: PetStage = PetStage.BABY,
    stars: Int = 1,
    condition: PetCondition = PetCondition.ACTIVE,
    reaction: PetReaction = PetReaction.IDLE,
    isSilhouette: Boolean = false,
    hasAccessory: Boolean = false,
    modifier: Modifier = Modifier.size(120.dp)
) {
    val reducedMotion = LocalReducedMotion.current
    val infiniteTransition = rememberInfiniteTransition(label = "pet_idle")
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura"
    )

    val dy = if (reducedMotion) 0f else when (reaction) {
        PetReaction.HAPPY, PetReaction.LEVEL_UP -> bobOffset * 2.2f
        PetReaction.HEAL -> bobOffset * 1.4f
        PetReaction.IDLE -> bobOffset
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.54f + dy * (h / 120f)
            val outline = if (isSilhouette) Color(0xFF2B2440) else Color(0xFF2D2446)
            val bodyColor = when {
                isSilhouette -> Color(0xFF3E3659)
                condition == PetCondition.ZOMBIE -> Color(0xFF8B84A8)
                else -> species.primaryColor
            }
            val bellyColor = when {
                isSilhouette -> Color(0xFF3E3659)
                condition == PetCondition.ZOMBIE -> Color(0xFFB5AFCF)
                else -> species.secondaryColor
            }
            val accentColor = if (isSilhouette) Color(0xFF3E3659) else species.accentColor

            // Ground shadow
            drawOval(
                color = Color.Black.copy(alpha = 0.14f),
                topLeft = Offset(cx - w * 0.28f, h * 0.84f),
                size = Size(w * 0.56f, h * 0.09f)
            )

            // Rarity / Adult / 4-5 star aura
            if (!isSilhouette && (species.rarity >= PetRarity.EPIC || stage == PetStage.ADULT || stars >= 4)) {
                val auraClr = if (species.rarity == PetRarity.LEGENDARY) MutedGold else species.rarity.color
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(auraClr.copy(alpha = pulseAlpha), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = w * 0.48f
                    ),
                    radius = w * 0.48f,
                    center = Offset(cx, cy)
                )
            }

            // Stage proportions
            val scale = when (stage) {
                PetStage.BABY -> 0.76f
                PetStage.TEEN -> 0.92f
                PetStage.ADULT -> 1.06f
            }
            val bw = w * 0.42f * scale
            val bh = h * (if (stage == PetStage.BABY) 0.36f else 0.42f) * scale
            val strokeW = (w * 0.025f).coerceIn(2f, 5.5f)

            // 1. Tail behind body
            drawTail(species.tailType, cx, cy, bw, bh, bodyColor, accentColor, outline, strokeW, isSilhouette)

            // 2. Wings behind body (more prominent in Teen/Adult)
            if (species.wingType != WingType.NONE && (stage != PetStage.BABY || species.category == CreatureCategory.BIRDS || species.category == CreatureCategory.FAIRIES)) {
                drawWings(species.wingType, cx, cy, bw, bh, stage, bellyColor, accentColor, outline, strokeW)
            }

            // 3. Body silhouette
            drawBody(species.bodySilhouette, cx, cy, bw, bh, bodyColor, bellyColor, accentColor, outline, strokeW, species.markingPattern, isSilhouette)

            // 4. Head + Ears/Horns
            val headR = if (stage == PetStage.BABY) bw * 0.58f else bw * 0.46f
            val headCy = cy - bh * (if (stage == PetStage.BABY) 0.46f else 0.56f)
            drawEarsOrHorns(species.earHornType, cx, headCy, headR, stage, bodyColor, accentColor, outline, strokeW)

            drawCircle(color = bodyColor, radius = headR, center = Offset(cx, headCy))
            drawCircle(color = outline, radius = headR, center = Offset(cx, headCy), style = Stroke(width = strokeW))

            // 5. Face (skip details for undiscovered silhouette, show cute ? glint instead)
            if (!isSilhouette) {
                drawFace(species.eyeStyle, condition, reaction, cx, headCy, headR, accentColor, outline, strokeW)
                if (hasAccessory) {
                    // Velvet Scholar Ribbon
                    drawOval(
                        color = Color(0xFFD65A4F),
                        topLeft = Offset(cx - headR * 0.38f, headCy + headR * 0.65f),
                        size = Size(headR * 0.76f, headR * 0.32f)
                    )
                    drawCircle(color = MutedGold, radius = headR * 0.14f, center = Offset(cx, headCy + headR * 0.8f))
                }
            } else {
                drawCircle(color = Color.White.copy(alpha = 0.25f), radius = headR * 0.14f, center = Offset(cx - headR * 0.3f, headCy - headR * 0.15f))
                drawCircle(color = Color.White.copy(alpha = 0.25f), radius = headR * 0.14f, center = Offset(cx + headR * 0.3f, headCy - headR * 0.15f))
            }

            // Reaction sparkles
            if (!isSilhouette && reaction != PetReaction.IDLE) {
                val sparkColor = when (reaction) {
                    PetReaction.HAPPY -> Color(0xFFF472B6)
                    PetReaction.HEAL -> Color(0xFF4ADE80)
                    PetReaction.LEVEL_UP -> MutedGold
                    else -> Color.White
                }
                for (i in 0..4) {
                    val angle = i * 72f * (Math.PI / 180.0)
                    val sx = cx + (w * 0.38f * cos(angle)).toFloat()
                    val sy = cy - (h * 0.12f) + (h * 0.28f * sin(angle)).toFloat()
                    drawCircle(color = sparkColor, radius = w * 0.032f, center = Offset(sx, sy))
                }
            }
        }
    }
}

private fun DrawScope.drawBody(
    silhouette: BodySilhouette,
    cx: Float,
    cy: Float,
    bw: Float,
    bh: Float,
    bodyColor: Color,
    bellyColor: Color,
    accentColor: Color,
    outline: Color,
    strokeW: Float,
    pattern: MarkingPattern,
    isSilhouette: Boolean
) {
    when (silhouette) {
        BodySilhouette.ROUND_BLOB, BodySilhouette.SPRITE_CHIBI -> {
            drawOval(color = bodyColor, topLeft = Offset(cx - bw * 0.6f, cy - bh * 0.45f), size = Size(bw * 1.2f, bh * 0.95f))
            drawOval(color = outline, topLeft = Offset(cx - bw * 0.6f, cy - bh * 0.45f), size = Size(bw * 1.2f, bh * 0.95f), style = Stroke(width = strokeW))
        }
        BodySilhouette.STOUT_DRAKE, BodySilhouette.SHELL_BEAST -> {
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(cx - bw * 0.56f, cy - bh * 0.48f),
                size = Size(bw * 1.12f, bh * 1.02f),
                cornerRadius = CornerRadius(bw * 0.45f, bw * 0.45f)
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(cx - bw * 0.56f, cy - bh * 0.48f),
                size = Size(bw * 1.12f, bh * 1.02f),
                cornerRadius = CornerRadius(bw * 0.45f, bw * 0.45f),
                style = Stroke(width = strokeW)
            )
        }
        BodySilhouette.LITHE_FELINE, BodySilhouette.AVIAN_OVAL -> {
            drawOval(color = bodyColor, topLeft = Offset(cx - bw * 0.48f, cy - bh * 0.52f), size = Size(bw * 0.96f, bh * 1.06f))
            drawOval(color = outline, topLeft = Offset(cx - bw * 0.48f, cy - bh * 0.52f), size = Size(bw * 0.96f, bh * 1.06f), style = Stroke(width = strokeW))
        }
        BodySilhouette.SERPENT_COIL -> {
            drawOval(color = bodyColor, topLeft = Offset(cx - bw * 0.66f, cy + bh * 0.05f), size = Size(bw * 1.32f, bh * 0.48f))
            drawOval(color = outline, topLeft = Offset(cx - bw * 0.66f, cy + bh * 0.05f), size = Size(bw * 1.32f, bh * 0.48f), style = Stroke(width = strokeW))
            drawOval(color = bodyColor, topLeft = Offset(cx - bw * 0.36f, cy - bh * 0.45f), size = Size(bw * 0.72f, bh * 0.8f))
            drawOval(color = outline, topLeft = Offset(cx - bw * 0.36f, cy - bh * 0.45f), size = Size(bw * 0.72f, bh * 0.8f), style = Stroke(width = strokeW))
        }
        BodySilhouette.SPECTRAL_CLOAK -> {
            val cloak = Path().apply {
                moveTo(cx - bw * 0.46f, cy - bh * 0.35f)
                lineTo(cx + bw * 0.46f, cy - bh * 0.35f)
                lineTo(cx + bw * 0.62f, cy + bh * 0.55f)
                lineTo(cx + bw * 0.22f, cy + bh * 0.38f)
                lineTo(cx, cy + bh * 0.58f)
                lineTo(cx - bw * 0.22f, cy + bh * 0.38f)
                lineTo(cx - bw * 0.62f, cy + bh * 0.55f)
                close()
            }
            drawPath(cloak, color = bodyColor)
            drawPath(cloak, color = outline, style = Stroke(width = strokeW, join = StrokeJoin.Round))
        }
    }

    if (!isSilhouette) {
        when (pattern) {
            MarkingPattern.BELLY_PATCH, MarkingPattern.CHEEK_BLUSH_RUNES -> {
                drawOval(color = bellyColor, topLeft = Offset(cx - bw * 0.32f, cy - bh * 0.16f), size = Size(bw * 0.64f, bh * 0.58f))
            }
            MarkingPattern.STRIPES -> {
                for (i in -1..1) {
                    drawLine(
                        color = accentColor.copy(alpha = 0.65f),
                        start = Offset(cx - bw * 0.34f, cy + i * bh * 0.16f),
                        end = Offset(cx + bw * 0.34f, cy + i * bh * 0.16f),
                        strokeWidth = strokeW * 1.4f,
                        cap = StrokeCap.Round
                    )
                }
            }
            MarkingPattern.STAR_SPOTS, MarkingPattern.CRYSTAL_RUNES -> {
                drawCircle(color = accentColor.copy(alpha = 0.75f), radius = bw * 0.1f, center = Offset(cx - bw * 0.2f, cy + bh * 0.05f))
                drawCircle(color = accentColor.copy(alpha = 0.75f), radius = bw * 0.08f, center = Offset(cx + bw * 0.22f, cy + bh * 0.18f))
                drawCircle(color = bellyColor, radius = bw * 0.12f, center = Offset(cx, cy - bh * 0.02f))
            }
            MarkingPattern.SOLID -> Unit
        }
    }

    // Little paws / feet for grounded charm
    if (silhouette != BodySilhouette.SPECTRAL_CLOAK && silhouette != BodySilhouette.SERPENT_COIL) {
        drawOval(color = bodyColor, topLeft = Offset(cx - bw * 0.42f, cy + bh * 0.36f), size = Size(bw * 0.28f, bh * 0.2f))
        drawOval(color = outline, topLeft = Offset(cx - bw * 0.42f, cy + bh * 0.36f), size = Size(bw * 0.28f, bh * 0.2f), style = Stroke(width = strokeW))
        drawOval(color = bodyColor, topLeft = Offset(cx + bw * 0.14f, cy + bh * 0.36f), size = Size(bw * 0.28f, bh * 0.2f))
        drawOval(color = outline, topLeft = Offset(cx + bw * 0.14f, cy + bh * 0.36f), size = Size(bw * 0.28f, bh * 0.2f), style = Stroke(width = strokeW))
    }
}

private fun DrawScope.drawEarsOrHorns(
    type: EarHornType,
    cx: Float,
    headCy: Float,
    headR: Float,
    stage: PetStage,
    bodyColor: Color,
    accentColor: Color,
    outline: Color,
    strokeW: Float
) {
    when (type) {
        EarHornType.FLUFFY_EARS -> {
            drawOval(color = bodyColor, topLeft = Offset(cx - headR * 0.92f, headCy - headR * 1.35f), size = Size(headR * 0.55f, headR * 0.95f))
            drawOval(color = outline, topLeft = Offset(cx - headR * 0.92f, headCy - headR * 1.35f), size = Size(headR * 0.55f, headR * 0.95f), style = Stroke(strokeW))
            drawOval(color = bodyColor, topLeft = Offset(cx + headR * 0.37f, headCy - headR * 1.35f), size = Size(headR * 0.55f, headR * 0.95f))
            drawOval(color = outline, topLeft = Offset(cx + headR * 0.37f, headCy - headR * 1.35f), size = Size(headR * 0.55f, headR * 0.95f), style = Stroke(strokeW))
        }
        EarHornType.POINTED_FOX -> {
            val left = Path().apply {
                moveTo(cx - headR * 0.85f, headCy - headR * 0.3f)
                lineTo(cx - headR * 1.05f, headCy - headR * 1.45f)
                lineTo(cx - headR * 0.25f, headCy - headR * 0.8f)
                close()
            }
            val right = Path().apply {
                moveTo(cx + headR * 0.85f, headCy - headR * 0.3f)
                lineTo(cx + headR * 1.05f, headCy - headR * 1.45f)
                lineTo(cx + headR * 0.25f, headCy - headR * 0.8f)
                close()
            }
            drawPath(left, bodyColor); drawPath(left, outline, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawPath(right, bodyColor); drawPath(right, outline, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
        EarHornType.HORNS_CURVED, EarHornType.ANTLERS -> {
            val hornH = if (stage == PetStage.ADULT) 1.55f else 1.25f
            val lHorn = Path().apply {
                moveTo(cx - headR * 0.55f, headCy - headR * 0.7f)
                quadraticTo(cx - headR * 1.15f, headCy - headR * hornH, cx - headR * 0.45f, headCy - headR * (hornH + 0.1f))
                lineTo(cx - headR * 0.28f, headCy - headR * 0.8f)
                close()
            }
            val rHorn = Path().apply {
                moveTo(cx + headR * 0.55f, headCy - headR * 0.7f)
                quadraticTo(cx + headR * 1.15f, headCy - headR * hornH, cx + headR * 0.45f, headCy - headR * (hornH + 0.1f))
                lineTo(cx + headR * 0.28f, headCy - headR * 0.8f)
                close()
            }
            drawPath(lHorn, accentColor); drawPath(lHorn, outline, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawPath(rHorn, accentColor); drawPath(rHorn, outline, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
        EarHornType.HALO_CROWN -> {
            drawOval(
                color = MutedGold,
                topLeft = Offset(cx - headR * 0.7f, headCy - headR * 1.45f),
                size = Size(headR * 1.4f, headR * 0.36f),
                style = Stroke(width = strokeW * 1.4f)
            )
        }
        EarHornType.FIN_CREST, EarHornType.FEATHER_PLUME -> {
            val crest = Path().apply {
                moveTo(cx - headR * 0.2f, headCy - headR * 0.85f)
                lineTo(cx, headCy - headR * 1.5f)
                lineTo(cx + headR * 0.25f, headCy - headR * 0.85f)
                close()
            }
            drawPath(crest, accentColor); drawPath(crest, outline, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
        EarHornType.NONE -> Unit
    }
}

private fun DrawScope.drawWings(
    type: WingType,
    cx: Float,
    cy: Float,
    bw: Float,
    bh: Float,
    stage: PetStage,
    wingColor: Color,
    accentColor: Color,
    outline: Color,
    strokeW: Float
) {
    val span = if (stage == PetStage.ADULT) 1.25f else 0.95f
    val leftWing = Path().apply {
        moveTo(cx - bw * 0.35f, cy - bh * 0.1f)
        quadraticTo(cx - bw * 1.25f * span, cy - bh * 0.75f * span, cx - bw * 1.05f * span, cy + bh * 0.18f)
        close()
    }
    val rightWing = Path().apply {
        moveTo(cx + bw * 0.35f, cy - bh * 0.1f)
        quadraticTo(cx + bw * 1.25f * span, cy - bh * 0.75f * span, cx + bw * 1.05f * span, cy + bh * 0.18f)
        close()
    }
    val fill = if (type == WingType.DRAGON_BAT || type == WingType.CRYSTAL_SHARD) accentColor.copy(alpha = 0.85f) else wingColor
    drawPath(leftWing, fill); drawPath(leftWing, outline, style = Stroke(strokeW, join = StrokeJoin.Round))
    drawPath(rightWing, fill); drawPath(rightWing, outline, style = Stroke(strokeW, join = StrokeJoin.Round))
}

private fun DrawScope.drawTail(
    type: TailType,
    cx: Float,
    cy: Float,
    bw: Float,
    bh: Float,
    bodyColor: Color,
    accentColor: Color,
    outline: Color,
    strokeW: Float,
    isSilhouette: Boolean
) {
    when (type) {
        TailType.FLUFFY_PLUME, TailType.FOX_MULTI -> {
            drawCircle(color = if (isSilhouette) bodyColor else accentColor, radius = bw * 0.34f, center = Offset(cx + bw * 0.65f, cy + bh * 0.18f))
            drawCircle(color = outline, radius = bw * 0.34f, center = Offset(cx + bw * 0.65f, cy + bh * 0.18f), style = Stroke(strokeW))
        }
        TailType.DRAGON_SPADE, TailType.LEAF_VINE, TailType.MERMAID_FIN -> {
            val tail = Path().apply {
                moveTo(cx + bw * 0.35f, cy + bh * 0.25f)
                quadraticTo(cx + bw * 1.0f, cy + bh * 0.32f, cx + bw * 0.92f, cy - bh * 0.08f)
                lineTo(cx + bw * 0.72f, cy + bh * 0.12f)
                close()
            }
            drawPath(tail, if (isSilhouette) bodyColor else accentColor)
            drawPath(tail, outline, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
        TailType.LANTERN_ORB -> {
            drawLine(color = outline, start = Offset(cx + bw * 0.4f, cy + bh * 0.2f), end = Offset(cx + bw * 0.85f, cy - bh * 0.05f), strokeWidth = strokeW)
            drawCircle(color = if (isSilhouette) bodyColor else MutedGold, radius = bw * 0.16f, center = Offset(cx + bw * 0.85f, cy - bh * 0.05f))
        }
        TailType.NONE -> Unit
    }
}

private fun DrawScope.drawFace(
    eyeStyle: EyeStyle,
    condition: PetCondition,
    reaction: PetReaction,
    cx: Float,
    headCy: Float,
    headR: Float,
    accentColor: Color,
    outline: Color,
    strokeW: Float
) {
    val eyeDx = headR * 0.38f
    val eyeY = headCy - headR * 0.04f
    val eyeR = headR * 0.16f

    // Rosy cheeks
    drawCircle(color = Color(0xFFF49FB6).copy(alpha = 0.55f), radius = headR * 0.14f, center = Offset(cx - headR * 0.56f, headCy + headR * 0.2f))
    drawCircle(color = Color(0xFFF49FB6).copy(alpha = 0.55f), radius = headR * 0.14f, center = Offset(cx + headR * 0.56f, headCy + headR * 0.2f))

    if (reaction == PetReaction.HAPPY || reaction == PetReaction.LEVEL_UP) {
        // Happy ^ ^ arcs
        drawArc(outline, 190f, 160f, false, Offset(cx - eyeDx - eyeR, eyeY - eyeR * 0.5f), Size(eyeR * 2f, eyeR * 1.4f), style = Stroke(strokeW * 1.2f, cap = StrokeCap.Round))
        drawArc(outline, 190f, 160f, false, Offset(cx + eyeDx - eyeR, eyeY - eyeR * 0.5f), Size(eyeR * 2f, eyeR * 1.4f), style = Stroke(strokeW * 1.2f, cap = StrokeCap.Round))
    } else if (condition == PetCondition.TIRED || condition == PetCondition.DEATH_BED) {
        drawLine(outline, Offset(cx - eyeDx - eyeR, eyeY), Offset(cx - eyeDx + eyeR, eyeY), strokeWidth = strokeW * 1.2f, cap = StrokeCap.Round)
        drawLine(outline, Offset(cx + eyeDx - eyeR, eyeY), Offset(cx + eyeDx + eyeR, eyeY), strokeWidth = strokeW * 1.2f, cap = StrokeCap.Round)
    } else if (condition == PetCondition.ZOMBIE) {
        drawLine(outline, Offset(cx - eyeDx - eyeR * 0.7f, eyeY - eyeR * 0.7f), Offset(cx - eyeDx + eyeR * 0.7f, eyeY + eyeR * 0.7f), strokeWidth = strokeW)
        drawLine(outline, Offset(cx - eyeDx - eyeR * 0.7f, eyeY + eyeR * 0.7f), Offset(cx - eyeDx + eyeR * 0.7f, eyeY - eyeR * 0.7f), strokeWidth = strokeW)
        drawLine(outline, Offset(cx + eyeDx - eyeR * 0.7f, eyeY - eyeR * 0.7f), Offset(cx + eyeDx + eyeR * 0.7f, eyeY + eyeR * 0.7f), strokeWidth = strokeW)
        drawLine(outline, Offset(cx + eyeDx - eyeR * 0.7f, eyeY + eyeR * 0.7f), Offset(cx + eyeDx + eyeR * 0.7f, eyeY - eyeR * 0.7f), strokeWidth = strokeW)
    } else {
        val pupilClr = if (eyeStyle == EyeStyle.GLOW_MYSTIC) accentColor else outline
        drawCircle(pupilClr, radius = eyeR, center = Offset(cx - eyeDx, eyeY))
        drawCircle(pupilClr, radius = eyeR, center = Offset(cx + eyeDx, eyeY))
        drawCircle(Color.White, radius = eyeR * 0.42f, center = Offset(cx - eyeDx - eyeR * 0.25f, eyeY - eyeR * 0.25f))
        drawCircle(Color.White, radius = eyeR * 0.42f, center = Offset(cx + eyeDx - eyeR * 0.25f, eyeY - eyeR * 0.25f))
    }

    // Cute smile
    drawArc(
        color = outline,
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(cx - headR * 0.18f, headCy + headR * 0.14f),
        size = Size(headR * 0.36f, headR * 0.24f),
        style = Stroke(width = strokeW, cap = StrokeCap.Round)
    )
}

@Composable
fun MagicalEggIllustration(
    progressFraction: Float,
    wobble: Boolean = false,
    modifier: Modifier = Modifier.size(140.dp)
) {
    val reducedMotion = LocalReducedMotion.current
    val inf = rememberInfiniteTransition(label = "egg")
    val angle by inf.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "egg_wobble"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFD4A74A).copy(alpha = 0.35f), Color.Transparent), center = Offset(cx, cy), radius = w * 0.48f),
            radius = w * 0.48f,
            center = Offset(cx, cy)
        )
        rotate(degrees = if (reducedMotion || !wobble) 0f else angle, pivot = Offset(cx, h * 0.8f)) {
            val eggW = w * 0.56f
            val eggH = h * 0.72f
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0xFFF3EEFF), Color(0xFFC5B4F0))),
                topLeft = Offset(cx - eggW / 2f, cy - eggH / 2f),
                size = Size(eggW, eggH)
            )
            drawOval(
                color = Color(0xFF2D2446),
                topLeft = Offset(cx - eggW / 2f, cy - eggH / 2f),
                size = Size(eggW, eggH),
                style = Stroke(width = 4f)
            )
            // Golden rune spots
            drawCircle(MutedGold.copy(alpha = 0.85f), radius = w * 0.06f, center = Offset(cx - eggW * 0.16f, cy - eggH * 0.1f))
            drawCircle(Color(0xFF9ACCF5), radius = w * 0.05f, center = Offset(cx + eggW * 0.18f, cy + eggH * 0.08f))
            // Cracks as hatching progresses
            if (progressFraction > 0.3f) {
                drawLine(Color(0xFF2D2446), Offset(cx - eggW * 0.2f, cy - eggH * 0.05f), Offset(cx, cy + eggH * 0.04f), strokeWidth = 3f)
            }
            if (progressFraction > 0.7f) {
                drawLine(Color(0xFF2D2446), Offset(cx, cy + eggH * 0.04f), Offset(cx + eggW * 0.22f, cy - eggH * 0.04f), strokeWidth = 3f)
            }
        }
    }
}

@Composable
fun GemIllustration(gem: GemType, sizeDp: Dp = 36.dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.88f, h * 0.36f)
            lineTo(w * 0.74f, h * 0.9f)
            lineTo(w * 0.26f, h * 0.9f)
            lineTo(w * 0.12f, h * 0.36f)
            close()
        }
        drawPath(path, brush = Brush.verticalGradient(listOf(gem.color.copy(alpha = 0.82f), gem.color)))
        drawPath(path, color = Color(0xFF231D36), style = Stroke(width = 2.4f, join = StrokeJoin.Round))
        val facet = Path().apply {
            moveTo(w * 0.5f, h * 0.2f)
            lineTo(w * 0.7f, h * 0.4f)
            lineTo(w * 0.5f, h * 0.74f)
            lineTo(w * 0.3f, h * 0.4f)
            close()
        }
        drawPath(facet, color = Color.White.copy(alpha = 0.34f))
    }
}

@Composable
fun MessengerAnimalIllustration(animal: MessengerAnimal, sizeDp: Dp = 44.dp) {
    val (primary, accent) = when (animal) {
        MessengerAnimal.OWL -> Color(0xFFD6B98C) to Color(0xFF7D5A3C)
        MessengerAnimal.CROW -> Color(0xFF4A4E69) to Color(0xFF9A8C98)
        MessengerAnimal.FOX -> Color(0xFFE07A5F) to Color(0xFFFFF3E0)
        MessengerAnimal.RABBIT -> Color(0xFFFADCE6) to Color(0xFFC25B7E)
        MessengerAnimal.BABY_DRAGON -> Color(0xFFC5B4F0) to MutedGold
        MessengerAnimal.MAGICAL_CAT -> Color(0xFF9ACCF5) to Color(0xFF6B53A6)
        MessengerAnimal.SPIRIT -> Color(0xFFA5F3FC) to Color(0xFF6366F1)
    }
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.55f
        val r = w * 0.34f
        // Ears
        val lEar = Path().apply { moveTo(cx - r * 0.8f, cy - r * 0.4f); lineTo(cx - r * 0.9f, cy - r * 1.3f); lineTo(cx - r * 0.2f, cy - r * 0.8f); close() }
        val rEar = Path().apply { moveTo(cx + r * 0.8f, cy - r * 0.4f); lineTo(cx + r * 0.9f, cy - r * 1.3f); lineTo(cx + r * 0.2f, cy - r * 0.8f); close() }
        drawPath(lEar, primary); drawPath(lEar, Color(0xFF231D36), style = Stroke(2.2f))
        drawPath(rEar, primary); drawPath(rEar, Color(0xFF231D36), style = Stroke(2.2f))
        drawCircle(primary, radius = r, center = Offset(cx, cy))
        drawCircle(Color(0xFF231D36), radius = r, center = Offset(cx, cy), style = Stroke(2.2f))
        drawCircle(accent, radius = r * 0.45f, center = Offset(cx, cy + r * 0.28f))
        drawCircle(Color(0xFF231D36), radius = r * 0.14f, center = Offset(cx - r * 0.35f, cy - r * 0.1f))
        drawCircle(Color(0xFF231D36), radius = r * 0.14f, center = Offset(cx + r * 0.35f, cy - r * 0.1f))
    }
}

@Composable
fun DungeonMonsterIllustration(monsterType: MonsterType, sizeDp: Dp = 110.dp) {
    val (mainClr, accentClr) = when (monsterType) {
        MonsterType.SHADOW_GOBLIN -> Color(0xFF4C6B53) to Color(0xFFA855F7)
        MonsterType.CRYSTAL_GOLEM -> Color(0xFF60A5FA) to Color(0xFFC4B5FD)
        MonsterType.FOREST_TROLL -> Color(0xFF3E7D5B) to Color(0xFFA3C982)
        MonsterType.CURSED_SPIRIT -> Color(0xFF6366F1) to Color(0xFFF472B6)
        MonsterType.ICE_BEAST -> Color(0xFF7DD3FC) to Color(0xFFE0F2FE)
        MonsterType.FIRE_DRAKE -> Color(0xFFDC574A) to Color(0xFFFBBF24)
        MonsterType.DUNGEON_GUARDIAN -> Color(0xFF64748B) to MutedGold
        MonsterType.ANCIENT_SHADOW_DRAGON -> Color(0xFF3B245A) to Color(0xFFE879F9)
    }
    Canvas(modifier = Modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.56f
        val r = w * 0.33f
        // Spikes / horns
        val horns = Path().apply {
            moveTo(cx - r * 0.7f, cy - r * 0.5f); lineTo(cx - r * 1.1f, cy - r * 1.35f); lineTo(cx - r * 0.25f, cy - r * 0.85f); close()
            moveTo(cx + r * 0.7f, cy - r * 0.5f); lineTo(cx + r * 1.1f, cy - r * 1.35f); lineTo(cx + r * 0.25f, cy - r * 0.85f); close()
        }
        drawPath(horns, accentClr)
        drawPath(horns, Color(0xFF1A1429), style = Stroke(3f))
        drawRoundRect(mainClr, topLeft = Offset(cx - r, cy - r * 0.9f), size = Size(r * 2f, r * 1.85f), cornerRadius = CornerRadius(r * 0.45f, r * 0.45f))
        drawRoundRect(Color(0xFF1A1429), topLeft = Offset(cx - r, cy - r * 0.9f), size = Size(r * 2f, r * 1.85f), cornerRadius = CornerRadius(r * 0.45f, r * 0.45f), style = Stroke(3.5f))
        // Fierce glowing eyes
        drawCircle(accentClr, radius = r * 0.18f, center = Offset(cx - r * 0.36f, cy - r * 0.16f))
        drawCircle(accentClr, radius = r * 0.18f, center = Offset(cx + r * 0.36f, cy - r * 0.16f))
        // Teeth grin
        drawRoundRect(Color.White, topLeft = Offset(cx - r * 0.45f, cy + r * 0.25f), size = Size(r * 0.9f, r * 0.24f), cornerRadius = CornerRadius(8f, 8f))
    }
}
