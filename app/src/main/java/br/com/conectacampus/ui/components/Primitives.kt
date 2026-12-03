package br.com.conectacampus.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.ui.Format
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Display
import br.com.conectacampus.ui.theme.Palette
import br.com.conectacampus.ui.theme.kindColor
import kotlin.math.absoluteValue

/** Escala suave ao pressionar — dá tato a qualquer superfície clicável. */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.965f else 1f, spring(dampingRatio = .55f, stiffness = 700f), label = "press")
    return this.scale(scale).clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

private val avatarPalettes = listOf(
    listOf(Palette.Violet, Palette.Pink), listOf(Palette.Lime, Palette.Teal), listOf(Palette.Cyan, Palette.Violet),
    listOf(Palette.Amber, Palette.Coral), listOf(Palette.Pink, Palette.Amber), listOf(Palette.Teal, Palette.Cyan),
)

@Composable
fun Avatar(name: String, size: Dp = 40.dp, modifier: Modifier = Modifier, ring: Color? = null) {
    val colors = avatarPalettes[name.hashCode().absoluteValue % avatarPalettes.size]
    Box(
        modifier = modifier
            .size(size)
            .then(if (ring != null) Modifier.border(2.dp, ring, CircleShape).padding(3.dp) else Modifier)
            .clip(CircleShape)
            .background(Brush.linearGradient(colors)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            Format.initials(name),
            color = Palette.Night,
            fontFamily = Display,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * .36f).sp,
        )
    }
}

@Composable
fun KindIcon(kind: ItemKind, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val c = kindColor(kind)
    Box(
        modifier = modifier.size(size).clip(RoundedCornerShape(size * .32f)).background(c.copy(alpha = .16f)),
        contentAlignment = Alignment.Center,
    ) { Text(kind.emoji, fontSize = (size.value * .46f).sp) }
}

@Composable
fun Pill(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(if (filled) color else color.copy(alpha = .14f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        leading?.invoke()
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (filled) Palette.Night else color,
            maxLines = 1,
        )
    }
}

@Composable
fun KindPill(kind: ItemKind, modifier: Modifier = Modifier) = Pill("${kind.emoji}  ${kind.label}", kindColor(kind), modifier)

@Composable
fun LiveDot(color: Color = Palette.Coral, size: Dp = 8.dp) {
    val t = rememberInfiniteTransition(label = "live")
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "pulse")
    Canvas(Modifier.size(size * 2.2f)) {
        val r = size.toPx() / 2
        drawCircle(color.copy(alpha = (1f - pulse) * .45f), radius = r + r * 1.6f * pulse)
        drawCircle(color, radius = r)
    }
}

/** Fundo com manchas de luz que flutuam devagar — a assinatura visual do app. */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, intensity: Float = 1f, content: @Composable BoxScope.() -> Unit = {}) {
    val colors = CampusTheme.colors
    val t = rememberInfiniteTransition(label = "aurora")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(19000, easing = LinearEasing), RepeatMode.Reverse), label = "b")
    val alpha = (if (colors.isDark) .34f else .22f) * intensity
    Box(
        modifier
            .background(MaterialTheme.colorScheme.background)
            .drawBehind {
                val w = size.width; val h = size.height
                val blobs = listOf(
                    Offset(w * (.1f + .5f * a), h * (.08f + .1f * b)) to colors.aurora.getOrElse(0) { Palette.Violet },
                    Offset(w * (.95f - .4f * b), h * (.22f + .12f * a)) to colors.aurora.getOrElse(1) { Palette.Lime },
                    Offset(w * (.3f + .3f * b), h * (.55f + .2f * a)) to colors.aurora.getOrElse(2) { Palette.Cyan },
                )
                blobs.forEach { (center, c) ->
                    val radius = w * .75f
                    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = alpha), Color.Transparent), center, radius), radius, center)
                }
            },
        content = content,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    color: Color = MaterialTheme.colorScheme.surface,
    border: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.pressable(onClick) else Modifier),
        shape = shape,
        color = color,
        border = BorderStroke(1.dp, border),
        content = content,
    )
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onAction).padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

/** Botão principal: pílula com gradiente da marca. */
@Composable
fun BrandButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
    brush: Brush = CampusTheme.colors.brand,
    contentColor: Color = if (CampusTheme.colors.isDark) Palette.Night else Color.White,
) {
    Box(
        modifier = modifier
            .height(56.dp)
            .clip(CircleShape)
            .background(if (enabled) brush else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.surfaceContainerHigh)))
            .pressable(onClick, enabled = enabled && !loading),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = contentColor, strokeWidth = 2.5.dp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 20.dp)) {
                if (icon != null) Icon(icon, null, tint = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Text(text, style = MaterialTheme.typography.titleMedium, color = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            .pressable(onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, null, tint = color, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
    }
}

/** Anel de progresso de nível com gradiente que "enche" ao aparecer. */
@Composable
fun LevelRing(progress: Float, modifier: Modifier = Modifier, size: Dp = 92.dp, stroke: Dp = 7.dp, content: @Composable BoxScope.() -> Unit) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(progress) { anim.animateTo(progress, tween(1200, easing = FastOutSlowInEasing)) }
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val colors = CampusTheme.colors.aurora
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            drawCircle(track, style = Stroke(s), radius = this.size.minDimension / 2 - s / 2)
            rotate(-90f) {
                drawArc(
                    Brush.sweepGradient(listOf(colors[1], colors[2], colors[0], colors[1])),
                    startAngle = 0f, sweepAngle = 360f * anim.value, useCenter = false,
                    topLeft = Offset(s / 2, s / 2), size = androidx.compose.ui.geometry.Size(this.size.width - s, this.size.height - s),
                    style = Stroke(s, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/** Número que conta até o valor final. */
@Composable
fun CountUp(value: Int, style: androidx.compose.ui.text.TextStyle, color: Color = Color.Unspecified, suffix: String = "") {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(value) { anim.animateTo(value.toFloat(), tween(900, easing = FastOutSlowInEasing)) }
    Text("${anim.value.toInt()}$suffix", style = style, color = color)
}

/** Borda com gradiente girando — marca tudo que é feito pela IA. */
@Composable
fun Modifier.aiGlow(shape: Shape = RoundedCornerShape(26.dp), width: Dp = 1.5.dp): Modifier {
    val t = rememberInfiniteTransition(label = "ai")
    val angle by t.animateFloat(0f, 360f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "angle")
    val c = CampusTheme.colors.aurora
    return this
        .clip(shape)
        .drawBehind {
            rotate(angle) {
                drawCircle(Brush.sweepGradient(listOf(c[0], c[1], c[2], c[3], c[0])), radius = size.maxDimension)
            }
        }
        .padding(width)
        .clip(shape)
}

@Composable
fun EmptyState(emoji: String, title: String, body: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(84.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
            Text(emoji, fontSize = 38.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(8.dp))
            BrandButton(action, onAction)
        }
    }
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, modifier: Modifier = Modifier, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.padding(end = 2.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar")
            }
            Spacer(Modifier.width(10.dp))
        } else Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        actions()
    }
}

@Composable
fun IconBubble(icon: ImageVector, contentDescription: String, onClick: () -> Unit, badge: Int = 0, modifier: Modifier = Modifier) {
    Box(modifier) {
        IconButton(onClick = onClick, modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)) {
            Icon(icon, contentDescription)
        }
        if (badge > 0) {
            Box(
                Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(Palette.Coral),
                contentAlignment = Alignment.Center,
            ) { Text(if (badge > 9) "9+" else "$badge", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        }
    }
}

val ScreenPadding = PaddingValues(horizontal = 20.dp)
