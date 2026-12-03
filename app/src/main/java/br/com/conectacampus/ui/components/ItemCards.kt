package br.com.conectacampus.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.Urgency
import br.com.conectacampus.ui.Format
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Palette
import br.com.conectacampus.ui.theme.kindColor

@Composable
fun InfoChip(icon: ImageVector?, text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant, emoji: String? = null) {
    Row(
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(13.dp), tint = color)
        if (emoji != null) Text(emoji, fontSize = 11.sp)
        Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun AvatarStack(names: List<String>, size: androidx.compose.ui.unit.Dp = 24.dp, max: Int = 4) {
    val ring = MaterialTheme.colorScheme.surface
    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
        names.take(max).forEach { n ->
            Box(Modifier.border(2.dp, ring, CircleShape)) { Avatar(n, size) }
        }
        if (names.size > max) {
            Box(
                Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).border(2.dp, ring, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text("+${names.size - max}", fontSize = 9.sp, style = MaterialTheme.typography.labelSmall) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemCard(
    item: CampusItem,
    myId: String,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = kindColor(item.kind)
    val urgent = item.urgency == Urgency.NOW && item.isOpen
    GlassCard(
        modifier = modifier.fillMaxWidth().alpha(if (item.isOpen) 1f else .62f),
        onClick = onClick,
        border = if (urgent) Palette.Coral.copy(alpha = .55f) else MaterialTheme.colorScheme.outlineVariant,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KindIcon(item.kind, 42.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.kind.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = c)
                        if (urgent) {
                            Spacer(Modifier.width(6.dp)); LiveDot(Palette.Coral, 6.dp)
                            Text("URGENTE", style = MaterialTheme.typography.labelSmall, color = Palette.Coral)
                        } else if (item.urgency == Urgency.SOON && item.isOpen) {
                            Text("  ·  HOJE", style = MaterialTheme.typography.labelSmall, color = CampusTheme.colors.warning)
                        }
                    }
                    Text(
                        "${if (item.authorId == myId) "Você" else item.authorName} · ${Format.ago(item.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                if (!item.isOpen) Pill("✓ Resolvido", CampusTheme.colors.success)
                IconButton(onClick = onFavorite, modifier = Modifier.size(36.dp)) {
                    Icon(
                        if (isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        if (isFavorite) "Remover dos salvos" else "Salvar",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(item.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                item.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (item.kind == ItemKind.RIDE) {
                    InfoChip(null, "${item.origin} → ${item.destination}", emoji = "🧭")
                    LocalProfiles.current[item.authorId]?.takeIf { it.isDriver }?.let { d ->
                        InfoChip(null, listOfNotNull("Verificado", d.rating?.let { "★ %.1f".format(it) }).joinToString(" · "), CampusTheme.colors.success, emoji = "🛡️")
                    }
                }
                else if (item.location.isNotBlank()) InfoChip(Icons.Filled.LocationOn, item.location)
                if (item.startsAt > 0) InfoChip(Icons.Filled.Schedule, Format.whenLabel(item.startsAt), c)
                Format.price(item)?.let { InfoChip(null, it, c, emoji = "💸") }
                item.tags.take(2).forEach { InfoChip(null, "#$it") }
            }
            if (item.capacity > 0 || item.participants.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.participants.isNotEmpty()) {
                        AvatarStack(item.participants.values.toList(), 22.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        when (item.kind) {
                            ItemKind.RIDE -> "${item.participants.size} a bordo"
                            ItemKind.EVENT -> "${item.participants.size} confirmados"
                            ItemKind.SQUAD -> "${item.participants.size} no squad"
                            else -> "${item.participants.size} responderam"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Format.spots(item)?.let { Pill(it, if (item.isFull) Palette.Coral else c) }
                }
                if (item.capacity > 0) CapacityBar(item.participants.size, item.capacity, c)
            }
        }
    }
}

@Composable
fun CapacityBar(filled: Int, capacity: Int, color: Color, modifier: Modifier = Modifier) {
    val p by animateFloatAsState((filled.toFloat() / capacity).coerceIn(0f, 1f), tween(800), label = "cap")
    Box(modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(color.copy(alpha = .6f), color))))
    }
}

/** Card compacto do carrossel "Agora no campus". */
@Composable
fun LiveCard(item: CampusItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = kindColor(item.kind)
    GlassCard(modifier = modifier.width(232.dp).height(176.dp), onClick = onClick, border = c.copy(alpha = .35f)) {
        Box(Modifier.background(Brush.linearGradient(listOf(c.copy(alpha = .22f), Color.Transparent)))) {
            Column(Modifier.padding(16.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.kind.emoji, fontSize = 26.sp)
                    Spacer(Modifier.weight(1f))
                    val label = when {
                        item.urgency == Urgency.NOW -> "AGORA"
                        item.startsAt > 0 -> Format.whenLabel(item.startsAt).uppercase()
                        else -> Format.ago(item.createdAt).uppercase()
                    }
                    Row(
                        Modifier.clip(CircleShape).background(c.copy(alpha = .18f)).padding(start = 2.dp, end = 9.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LiveDot(c, 5.dp)
                        Text(label, style = MaterialTheme.typography.labelSmall, color = c, maxLines = 1)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    if (item.kind == ItemKind.RIDE) "${item.origin} → ${item.destination}" else item.location,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.capacity > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CapacityBar(item.participants.size, item.capacity, c, Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text(Format.spots(item).orEmpty(), style = MaterialTheme.typography.labelSmall, color = c)
                    }
                }
            }
        }
    }
}

/** Linha compacta para listas (perfil, chat, resultados da IA). */
@Composable
fun ItemRow(item: CampusItem, onClick: () -> Unit, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainer).pressable(onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KindIcon(item.kind, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(
                    item.startsAt.takeIf { it > 0 }?.let { Format.whenLabel(it) },
                    if (item.kind == ItemKind.RIDE) "${item.origin} → ${item.destination}" else item.location,
                    Format.price(item),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}
