package br.com.conectacampus.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.Profile
import br.com.conectacampus.model.Urgency
import br.com.conectacampus.ui.components.Avatar
import br.com.conectacampus.ui.components.AuroraBackground
import br.com.conectacampus.ui.components.CountUp
import br.com.conectacampus.ui.components.EmptyState
import br.com.conectacampus.ui.components.GlassCard
import br.com.conectacampus.ui.components.IconBubble
import br.com.conectacampus.ui.components.ItemCard
import br.com.conectacampus.ui.components.LevelRing
import br.com.conectacampus.ui.components.LiveCard
import br.com.conectacampus.ui.components.LiveDot
import br.com.conectacampus.ui.components.SectionHeader
import br.com.conectacampus.ui.components.aiGlow
import br.com.conectacampus.ui.components.pressable
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Display
import br.com.conectacampus.ui.theme.Palette
import br.com.conectacampus.ui.theme.kindColor
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun rememberNow(periodMs: Long = 20_000): Long {
    val now by produceState(System.currentTimeMillis()) {
        while (true) { delay(periodMs); value = System.currentTimeMillis() }
    }
    return now
}

enum class Module(val emoji: String, val label: String, val kind: ItemKind?) {
    RIDES("🚗", "Caronas", ItemKind.RIDE),
    SQUADS("📚", "Squads", ItemKind.SQUAD),
    MARKET("🛍️", "Mercado", ItemKind.MARKET),
    EVENTS("🎉", "Eventos", ItemKind.EVENT),
    HELP("🙋", "Pedidos", ItemKind.REQUEST),
    LOST("🔎", "Achados", ItemKind.LOST_FOUND),
    FOCUS("🧠", "Foco", null),
    RANKING("🏆", "Ranking", null),
}

@Composable
fun HomeScreen(
    myId: String,
    profile: Profile,
    items: List<CampusItem>,
    profiles: Map<String, Profile>,
    favorites: Set<String>,
    unreadNotices: Int,
    aiName: String,
    onOpenItem: (CampusItem) -> Unit,
    onFavorite: (String) -> Unit,
    onModule: (Module) -> Unit,
    onCopilot: () -> Unit,
    onNotices: () -> Unit,
    onProfile: () -> Unit,
    onSeeAll: (ItemKind?) -> Unit,
) {
    val now = rememberNow()
    val open = items.filter { it.isOpen }
    val live = open.filter {
        (it.urgency == Urgency.NOW && now - it.createdAt < 6 * 3_600_000) ||
            (it.startsAt > now - 30 * 60_000 && it.startsAt < now + 8 * 3_600_000)
    }.sortedWith(compareByDescending<CampusItem> { it.urgency == Urgency.NOW }.thenBy { if (it.startsAt > 0) it.startsAt else Long.MAX_VALUE })
    val needYou = open.filter { it.kind == ItemKind.REQUEST && it.authorId != myId && myId !in it.participants }
        .sortedWith(compareByDescending<CampusItem> { it.urgency.ordinal }.thenByDescending { it.createdAt }).take(3)
    val ranking = profiles.values.sortedByDescending { it.karma }
    val myRank = ranking.indexOfFirst { it.uid == myId } + 1

    AuroraBackground(Modifier.fillMaxSize(), intensity = .9f) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 16.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.pressable(onProfile)) { Avatar(profile.name, 46.dp, ring = MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(greeting(now), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(profile.name.substringBefore(' ').ifBlank { "estudante" }, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
                    }
                    IconBubble(Icons.Filled.Notifications, "Notificações", onNotices, badge = unreadNotices)
                }
            }
            item { KarmaHero(profile, myRank, ranking.size, Modifier.padding(horizontal = 20.dp), onClick = { onModule(Module.RANKING) }) }
            item { CopilotBar(aiName, onCopilot, Modifier.padding(horizontal = 20.dp)) }
            item { ModuleGrid(items, onModule, Modifier.padding(horizontal = 20.dp)) }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        LiveDot(Palette.Coral)
                        Spacer(Modifier.width(4.dp))
                        SectionHeader("Agora no campus", Modifier.weight(1f), action = "Ver tudo", onAction = { onSeeAll(null) })
                    }
                    if (live.isEmpty()) {
                        Text("Tudo calmo por aqui. Que tal criar um evento? 🌙", Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(live, key = { it.id }) { LiveCard(it, { onOpenItem(it) }) }
                        }
                    }
                }
            }

            item { SectionHeader("Precisam de você", Modifier.padding(horizontal = 20.dp), subtitle = "Ajudar rende +10 de karma", action = "Ver pedidos", onAction = { onSeeAll(ItemKind.REQUEST) }) }
            if (needYou.isEmpty()) {
                item { EmptyState("🙌", "Ninguém precisando agora", "Você está em dia com o campus!") }
            } else {
                items(needYou, key = { "need-" + it.id }) {
                    ItemCard(it, myId, it.id in favorites, { onOpenItem(it) }, { onFavorite(it.id) }, Modifier.padding(horizontal = 20.dp))
                }
            }

            item { MiniLeaderboard(ranking.take(3), myId, Modifier.padding(horizontal = 20.dp)) { onModule(Module.RANKING) } }
        }
    }
}

private fun greeting(now: Long): String = when (Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Bom dia ☀️"
    in 12..17 -> "Boa tarde 🌤️"
    else -> "Boa noite 🌙"
}

@Composable
private fun KarmaHero(profile: Profile, rank: Int, total: Int, modifier: Modifier, onClick: () -> Unit) {
    val level = profile.level
    val next = level.next
    GlassCard(modifier.fillMaxWidth(), onClick = onClick, color = MaterialTheme.colorScheme.surface.copy(alpha = .82f)) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            LevelRing(level.progress(profile.karma), size = 96.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(level.emoji, fontSize = 26.sp)
                    Text("NÍVEL ${level.ordinal + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(level.title.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.Bottom) {
                    CountUp(profile.karma, MaterialTheme.typography.displaySmall)
                    Text("  karma", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 5.dp))
                }
                Text(
                    if (next != null) "Faltam ${next.minKarma - profile.karma} para ${next.title} ${next.emoji}" else "Nível máximo. Você é história! 👑",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatChip("🔥", "${profile.streak} dias")
                    if (rank > 0) StatChip("🏆", "#$rank de $total")
                }
            }
        }
    }
}

@Composable
private fun StatChip(emoji: String, text: String) {
    Row(
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 12.sp)
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun CopilotBar(aiName: String, onClick: () -> Unit, modifier: Modifier) {
    Box(modifier.fillMaxWidth().aiGlow(CircleShape).pressable(onClick)) {
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(CampusTheme.colors.brand), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.AutoAwesome, null, tint = if (CampusTheme.colors.isDark) Palette.Night else Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Pergunte ao campus…", style = MaterialTheme.typography.titleSmall)
                Text("“tem carona pro centro às 18h?”", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(aiName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ModuleGrid(items: List<CampusItem>, onModule: (Module) -> Unit, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Module.entries.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { m ->
                    val color = m.kind?.let { kindColor(it) } ?: if (m == Module.FOCUS) Palette.Violet else CampusTheme.colors.warning
                    val count = m.kind?.let { k -> items.count { it.kind == k && it.isOpen } }
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = .8f))
                            .pressable({ onModule(m) }).padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(Brush.linearGradient(listOf(color.copy(alpha = .28f), color.copy(alpha = .08f)))), contentAlignment = Alignment.Center) {
                            Text(m.emoji, fontSize = 21.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(m.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        Text(
                            if (count != null) "$count ativos" else if (m == Module.FOCUS) "pomodoro" else "semana",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniLeaderboard(top: List<Profile>, myId: String, modifier: Modifier, onClick: () -> Unit) {
    if (top.isEmpty()) return
    GlassCard(modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeader("🏆 Heróis do campus", subtitle = "Quem mais ajudou esta semana")
            top.forEachIndexed { i, p ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(listOf("🥇", "🥈", "🥉")[i], fontSize = 22.sp)
                    Spacer(Modifier.width(10.dp))
                    Avatar(p.name, 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (p.uid == myId) "${p.name} (você)" else p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text("${p.level.emoji} ${p.level.title} · ${p.course}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("${p.karma}", fontFamily = Display, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
