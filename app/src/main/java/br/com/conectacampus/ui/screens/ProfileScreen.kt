package br.com.conectacampus.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.conectacampus.model.Badges
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.CampusUser
import br.com.conectacampus.model.Profile
import br.com.conectacampus.ui.ThemeMode
import br.com.conectacampus.ui.components.AuroraBackground
import br.com.conectacampus.ui.components.Avatar
import br.com.conectacampus.ui.components.CountUp
import br.com.conectacampus.ui.components.GhostButton
import br.com.conectacampus.ui.components.GlassCard
import br.com.conectacampus.ui.components.IconBubble
import br.com.conectacampus.ui.components.ItemRow
import br.com.conectacampus.ui.components.LevelRing
import br.com.conectacampus.ui.components.Pill
import br.com.conectacampus.ui.components.SectionHeader
import br.com.conectacampus.ui.components.TrustPill
import br.com.conectacampus.ui.components.trustColor
import br.com.conectacampus.ui.theme.CampusTheme

@Composable
fun ProfileScreen(
    user: CampusUser,
    profile: Profile,
    items: List<CampusItem>,
    threadsCount: Int,
    theme: ThemeMode,
    aiName: String,
    aiRemote: Boolean,
    firebase: Boolean,
    onTheme: (ThemeMode) -> Unit,
    onEdit: (String, String) -> Unit,
    onOpenItem: (CampusItem) -> Unit,
    onRanking: () -> Unit,
    onLogout: () -> Unit,
    onSafety: () -> Unit = {},
) {
    val mine = items.filter { it.authorId == user.uid }
    val joined = items.filter { user.uid in it.participants }
    val badges = Badges.of(profile, mine, joined.size, threadsCount)
    var showDone by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    val level = profile.level

    AuroraBackground(Modifier.fillMaxSize(), intensity = .7f) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Você", style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
                IconBubble(Icons.Filled.Edit, "Editar perfil", { editing = true })
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                LevelRing(level.progress(profile.karma), size = 132.dp, stroke = 8.dp) { Avatar(profile.name.ifBlank { user.name }, 100.dp) }
                Spacer(Modifier.height(12.dp))
                Text(profile.name.ifBlank { user.name }, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(profile.course.ifBlank { "Adicione seu curso" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Pill("${level.emoji}  ${level.title}  ·  ${level.next?.let { "${it.minKarma - profile.karma} para ${it.title}" } ?: "nível máximo"}", MaterialTheme.colorScheme.primary)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("Karma", profile.karma, "✨", Modifier.weight(1f))
                Stat("Ajudas", maxOf(profile.helped, joined.size), "🫶", Modifier.weight(1f))
                Stat("Min foco", profile.focusMinutes, "🧠", Modifier.weight(1f))
                Stat("Dias", profile.streak, "🔥", Modifier.weight(1f))
            }

            GlassCard(Modifier.fillMaxWidth(), onClick = onSafety, border = trustColor(profile.trust).copy(alpha = .5f)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).clip(CircleShape).background(trustColor(profile.trust).copy(alpha = .15f)), contentAlignment = Alignment.Center) {
                        Text(profile.trust.emoji, fontSize = 22.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Central de segurança", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Nível ${profile.trust.step} de 3 · " + (profile.trust.let { t -> br.com.conectacampus.model.TrustLevel.entries.getOrNull(t.step)?.let { "próximo: ${it.title}" } ?: "verificação completa" }),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TrustPill(profile)
                    }
                    Text("›", fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            GlassCard(Modifier.fillMaxWidth(), onClick = onRanking) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionHeader("Conquistas", subtitle = "${badges.count { it.unlocked }} de ${badges.size} desbloqueadas")
                    badges.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { b ->
                                Column(
                                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                                        .background(if (b.unlocked) MaterialTheme.colorScheme.primary.copy(alpha = .12f) else MaterialTheme.colorScheme.surfaceContainer)
                                        .padding(vertical = 12.dp, horizontal = 6.dp).alpha(if (b.unlocked) 1f else .45f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(if (b.unlocked) b.emoji else "🔒", fontSize = 26.sp)
                                    Text(b.title, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1)
                                    Text(b.description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Minhas publicações", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                FilterPill("Ativas", !showDone, MaterialTheme.colorScheme.primary) { showDone = false }
                Spacer(Modifier.width(6.dp))
                FilterPill("Resolvidas", showDone, CampusTheme.colors.success) { showDone = true }
            }
            val shown = mine.filter { it.isOpen != showDone }
            if (shown.isEmpty()) {
                Text(if (showDone) "Nada resolvido ainda." else "Você não tem publicações ativas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            shown.forEach { item ->
                ItemRow(item, { onOpenItem(item) }) {
                    if (item.participants.isNotEmpty()) Pill("${item.participants.size} 👥", MaterialTheme.colorScheme.primary)
                }
            }

            if (joined.isNotEmpty()) {
                Text("Participando", style = MaterialTheme.typography.titleLarge)
                joined.forEach { item -> ItemRow(item, { onOpenItem(item) }) }
            }

            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Preferências", style = MaterialTheme.typography.titleLarge)
                    Text("Tema", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterPill("🌙 Escuro", theme == ThemeMode.DARK, MaterialTheme.colorScheme.primary) { onTheme(ThemeMode.DARK) }
                        FilterPill("☀️ Claro", theme == ThemeMode.LIGHT, MaterialTheme.colorScheme.primary) { onTheme(ThemeMode.LIGHT) }
                        FilterPill("📱 Sistema", theme == ThemeMode.SYSTEM, MaterialTheme.colorScheme.primary) { onTheme(ThemeMode.SYSTEM) }
                    }
                    SettingRow("✨", "Copiloto", if (aiRemote) "$aiName conectado" else "$aiName · adicione XAI_API_KEY para usar o Grok")
                    SettingRow(
                        if (user.isDemo) "🧪" else "☁️",
                        if (user.isDemo) "Modo demonstração" else "Sincronizado",
                        if (user.isDemo) "Dados simulados neste aparelho${if (!firebase) " · Firebase não configurado" else ""}" else "Firebase em tempo real · ${user.email}",
                    )
                }
            }
            GhostButton("Sair da conta", onLogout, Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Filled.Logout, color = MaterialTheme.colorScheme.error)
        }
    }

    if (editing) {
        var name by remember { mutableStateOf(profile.name.ifBlank { user.name }) }
        var course by remember { mutableStateOf(profile.course) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Editar perfil") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CampusField(name, { name = it.take(40) }, "Nome", "Seu nome")
                    CampusField(course, { course = it.take(50) }, "Curso", "Ex.: Engenharia de Software")
                }
            },
            confirmButton = { TextButton(onClick = { if (name.trim().length >= 3) { onEdit(name, course); editing = false } }) { Text("Salvar") } },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Stat(label: String, value: Int, emoji: String, modifier: Modifier) {
    GlassCard(modifier) {
        Column(Modifier.padding(vertical = 14.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 18.sp)
            CountUp(value, MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun SettingRow(emoji: String, title: String, body: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) { Text(emoji) }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

