package br.com.conectacampus.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.Karma
import br.com.conectacampus.model.Profile
import br.com.conectacampus.model.ReportReason
import br.com.conectacampus.model.Urgency
import br.com.conectacampus.ui.Format
import br.com.conectacampus.ui.components.Avatar
import br.com.conectacampus.ui.components.BrandButton
import br.com.conectacampus.ui.components.CapacityBar
import br.com.conectacampus.ui.components.DriverCard
import br.com.conectacampus.ui.components.RateCard
import br.com.conectacampus.ui.components.ReportDialog
import br.com.conectacampus.ui.components.RideSafetyCard
import br.com.conectacampus.ui.components.TrustPill
import br.com.conectacampus.ui.components.ratingLabel
import br.com.conectacampus.ui.components.EmptyState
import br.com.conectacampus.ui.components.GhostButton
import br.com.conectacampus.ui.components.GlassCard
import br.com.conectacampus.ui.components.LiveDot
import br.com.conectacampus.ui.components.Pill
import br.com.conectacampus.ui.components.TopBar
import br.com.conectacampus.ui.components.pressable
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Palette
import br.com.conectacampus.ui.theme.kindColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemDetailScreen(
    item: CampusItem?,
    myId: String,
    author: Profile?,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onFavorite: () -> Unit,
    onJoin: () -> Unit,
    onLeave: () -> Unit,
    onChat: (otherId: String, otherName: String) -> Unit,
    onEdit: () -> Unit,
    onDone: (Boolean) -> Unit,
    onDelete: () -> Unit,
    joinBlock: String? = null,
    canRate: Boolean = false,
    onRate: (Int) -> Unit = {},
    onReport: (ReportReason, String, Boolean) -> Unit = { _, _, _ -> },
    onVerify: () -> Unit = {},
) {
    if (item == null) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            TopBar("Publicação", onBack)
            EmptyState("🫥", "Essa publicação saiu do ar", "Ela pode ter sido excluída pelo autor.")
        }
        return
    }
    val c = kindColor(item.kind)
    val mine = item.authorId == myId
    val joined = myId in item.participants
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var reporting by remember { mutableStateOf(false) }
    val now = rememberNow(15_000)

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 130.dp)) {
            // ----------------------------------------------------- hero
            Box(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(c.copy(alpha = .38f), c.copy(alpha = .10f), MaterialTheme.colorScheme.background))),
            ) {
                Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleAction(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", onBack)
                        Spacer(Modifier.weight(1f))
                        CircleAction(Icons.Filled.Share, "Compartilhar", onClick = {
                            val text = "${item.kind.emoji} ${item.title}\n${item.description}\n📍 ${item.location}\n\nVi no Conecta Campus"
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Compartilhar"))
                        })
                        Spacer(Modifier.width(8.dp))
                        CircleAction(if (isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, "Salvar", onFavorite, tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(item.kind.emoji, fontSize = 54.sp, modifier = Modifier.padding(start = 4.dp))
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill(item.kind.label, c)
                        if (!item.isOpen) Pill("✓ Resolvido", CampusTheme.colors.success)
                        if (item.urgency == Urgency.NOW && item.isOpen) Pill("Urgente", Palette.Coral, leading = { LiveDot(Palette.Coral, 5.dp) })
                        if (item.urgency == Urgency.SOON && item.isOpen) Pill("Para hoje", CampusTheme.colors.warning)
                        Format.price(item)?.let { Pill(it, c) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(item.title, style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(6.dp))
                    Text("Publicado ${Format.ago(item.createdAt, now)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // ------------------------------------------------- author
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(item.authorName, 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(if (mine) "Você" else item.authorName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                listOfNotNull(author?.let { "${it.level.emoji} ${it.level.title}" }, author?.course?.ifBlank { null }, ratingLabel(author) ?: author?.let { "${it.karma} karma" }).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            TrustPill(author)
                        }
                        if (!mine) {
                            IconButton(onClick = { reporting = true }) {
                                Icon(Icons.Outlined.Flag, "Denunciar ou bloquear", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onChat(item.authorId, item.authorName) }, modifier = Modifier.clip(CircleShape).background(c.copy(alpha = .16f))) {
                                Icon(Icons.AutoMirrored.Filled.Chat, "Conversar", tint = c)
                            }
                        }
                    }
                }

                if (item.kind == ItemKind.RIDE) {
                    if (canRate) RateCard(item.authorName, onRate)
                    RouteCard(item, c)
                    DriverCard(item.authorName, author)
                    RideSafetyCard(item, author, onBoard = joined || mine)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (item.startsAt > 0 && item.kind != ItemKind.RIDE) {
                        InfoTile("⏰", "Quando", Format.whenLabel(item.startsAt, now), Format.fullDate(item.startsAt), Modifier.weight(1f), c)
                    }
                    if (item.kind != ItemKind.RIDE && item.location.isNotBlank()) {
                        InfoTile("📍", "Onde", item.location, null, Modifier.weight(1f), c)
                    }
                }

                if (item.capacity > 0) {
                    GlassCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Lotação", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text("${item.participants.size}/${item.capacity}", style = MaterialTheme.typography.titleLarge, color = c)
                            }
                            CapacityBar(item.participants.size, item.capacity, c)
                            Text(
                                if (item.isFull) "Sem vagas no momento" else "Restam ${Format.spots(item)} — garanta a sua",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Text("Detalhes", style = MaterialTheme.typography.titleLarge)
                Text(item.description, style = MaterialTheme.typography.bodyLarge)
                if (item.tags.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item.tags.forEach { Pill("#$it") }
                    }
                }

                if (item.participants.isNotEmpty()) {
                    Text(
                        when (item.kind) {
                            ItemKind.RIDE -> "A bordo"; ItemKind.SQUAD -> "No squad"; ItemKind.EVENT -> "Confirmados"; else -> "Quem respondeu"
                        } + " (${item.participants.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    item.participants.forEach { (uid, name) ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(name, 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(if (uid == myId) "$name (você)" else name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            if (mine && uid != myId) {
                                Text(
                                    "Conversar", style = MaterialTheme.typography.labelLarge, color = c,
                                    modifier = Modifier.clip(CircleShape).pressable({ onChat(uid, name) }).padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // ------------------------------------------------------- action bar
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)))
                .navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 14.dp),
        ) {
            when {
                mine -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircleAction(Icons.Filled.Delete, "Excluir", { confirmDelete = true }, tint = MaterialTheme.colorScheme.error, big = true)
                    CircleAction(Icons.Filled.Edit, "Editar", onEdit, big = true)
                    if (item.isOpen) BrandButton("Marcar resolvido · +${Karma.RESOLVED}", { onDone(true) }, Modifier.weight(1f), icon = Icons.Filled.CheckCircle)
                    else GhostButton("Reabrir", { onDone(false) }, Modifier.weight(1f), icon = Icons.Filled.Replay)
                }
                joined && !item.isOpen -> BrandButton("Abrir chat", { onChat(item.authorId, item.authorName) }, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Filled.Chat)
                joined -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("Sair", onLeave, Modifier.weight(.8f))
                    BrandButton("Abrir chat", { onChat(item.authorId, item.authorName) }, Modifier.weight(1.4f), icon = Icons.AutoMirrored.Filled.Chat)
                }
                !item.isOpen -> GhostButton("Esta publicação já foi resolvida", {}, Modifier.fillMaxWidth())
                joinBlock != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🔒  $joinBlock", style = MaterialTheme.typography.labelLarge, color = CampusTheme.colors.warning)
                    BrandButton("Abrir central de segurança", onVerify, Modifier.fillMaxWidth())
                }
                item.isFull -> GhostButton("Lotado — falar com ${item.authorName.substringBefore(' ')}", { onChat(item.authorId, item.authorName) }, Modifier.fillMaxWidth())
                else -> BrandButton("${item.kind.action}  ·  +${Karma.JOIN} karma", onJoin, Modifier.fillMaxWidth(), brush = Brush.linearGradient(listOf(c, c.copy(alpha = .75f))), contentColor = if (CampusTheme.colors.isDark) Palette.Night else Color.White)
            }
        }
    }

    if (reporting) {
        ReportDialog(item.authorName, onDismiss = { reporting = false }) { reason, details, block ->
            reporting = false
            onReport(reason, details, block)
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Excluir publicação?") },
            text = { Text("“${item.title}” sai do campus para todo mundo. Não dá para desfazer.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Excluir", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun CircleAction(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit, tint: Color = MaterialTheme.colorScheme.onSurface, big: Boolean = false) {
    Box(
        Modifier.size(if (big) 52.dp else 42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).pressable(onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = tint, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun InfoTile(emoji: String, label: String, value: String, sub: String?, modifier: Modifier, color: Color) {
    GlassCard(modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("$emoji  ${label.uppercase()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, color = color)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Linha do tempo origem → destino com trilha tracejada. */
@Composable
private fun RouteCard(item: CampusItem, color: Color) {
    GlassCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.width(18.dp).height(70.dp)) {
                val x = size.width / 2
                drawLine(color.copy(alpha = .6f), Offset(x, 10f), Offset(x, size.height - 10f), strokeWidth = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                drawCircle(color, 14f, Offset(x, 10f))
                drawCircle(color, 14f, Offset(x, size.height - 10f), style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                Column {
                    Text("SAÍDA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(item.origin, style = MaterialTheme.typography.titleMedium)
                }
                Column {
                    Text("DESTINO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(item.destination, style = MaterialTheme.typography.titleMedium)
                }
            }
            if (item.startsAt > 0) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(Format.clock(item.startsAt), style = MaterialTheme.typography.headlineMedium, color = color)
                    Text(Format.whenLabel(item.startsAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
