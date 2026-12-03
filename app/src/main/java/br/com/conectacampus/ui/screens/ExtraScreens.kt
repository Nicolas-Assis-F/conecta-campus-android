package br.com.conectacampus.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.Karma
import br.com.conectacampus.model.Notice
import br.com.conectacampus.model.Profile
import br.com.conectacampus.ui.FocusState
import br.com.conectacampus.ui.Format
import br.com.conectacampus.ui.components.AuroraBackground
import br.com.conectacampus.ui.components.Avatar
import br.com.conectacampus.ui.components.BrandButton
import br.com.conectacampus.ui.components.EmptyState
import br.com.conectacampus.ui.components.GhostButton
import br.com.conectacampus.ui.components.GlassCard
import br.com.conectacampus.ui.components.ItemRow
import br.com.conectacampus.ui.components.TopBar
import br.com.conectacampus.ui.components.pressable
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Display
import br.com.conectacampus.ui.theme.Palette
import kotlinx.coroutines.delay

// ===================================================================== Ranking

@Composable
fun RankingScreen(profiles: Map<String, Profile>, myId: String, onBack: () -> Unit) {
    val ranking = profiles.values.sortedByDescending { it.karma }
    val podium = ranking.take(3)
    AuroraBackground(Modifier.fillMaxSize(), intensity = .8f) {
        LazyColumn(contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { TopBar("Ranking do campus", onBack, subtitle = "Karma = ajuda que você deu") }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.Bottom) {
                    val order = listOf(1, 0, 2)
                    order.forEach { idx ->
                        val p = podium.getOrNull(idx)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (p != null) {
                                Text(listOf("👑", "🥈", "🥉")[idx], fontSize = if (idx == 0) 30.sp else 22.sp)
                                Avatar(p.name, if (idx == 0) 78.dp else 60.dp, ring = listOf(Palette.Amber, Color(0xFFCBD5E1), Color(0xFFD97706))[idx])
                                Spacer(Modifier.height(6.dp))
                                Text(p.name.substringBefore(' '), style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text("${p.karma}", fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(8.dp))
                                Box(
                                    Modifier.fillMaxWidth(.86f).height(listOf(96.dp, 66.dp, 48.dp)[idx])
                                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                        .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.primary.copy(alpha = .45f), MaterialTheme.colorScheme.primary.copy(alpha = .05f)))),
                                    contentAlignment = Alignment.Center,
                                ) { Text("${idx + 1}", fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 30.sp) }
                            }
                        }
                    }
                }
            }
            itemsIndexed(ranking.drop(3)) { i, p ->
                RankRow(i + 4, p, p.uid == myId)
            }
            item {
                GlassCard(Modifier.padding(20.dp).fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Como ganhar karma", style = MaterialTheme.typography.titleMedium)
                        Text("🫶 Ajudar alguém / entrar em algo: +${Karma.JOIN}", style = MaterialTheme.typography.bodyMedium)
                        Text("🏆 Resolver sua publicação: +${Karma.RESOLVED}", style = MaterialTheme.typography.bodyMedium)
                        Text("🧠 25 min em modo foco: +${Karma.FOCUS_PER_25_MIN}", style = MaterialTheme.typography.bodyMedium)
                        Text("✍️ Publicar no campus: +${Karma.PUBLISH}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun RankRow(pos: Int, p: Profile, me: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(18.dp))
            .background(if (me) MaterialTheme.colorScheme.primary.copy(alpha = .14f) else MaterialTheme.colorScheme.surface.copy(alpha = .85f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("$pos", fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.width(32.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Avatar(p.name, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (me) "${p.name} (você)" else p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text("${p.level.emoji} ${p.level.title} · ${p.course}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("${p.karma}", fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
    }
}

// ======================================================================= Focus

@Composable
fun FocusScreen(state: FocusState, squads: List<CampusItem>, onStart: (Int) -> Unit, onStop: () -> Unit, onOpenItem: (CampusItem) -> Unit, onBack: () -> Unit) {
    var minutes by remember { mutableIntStateOf(state.minutes) }
    val now by produceState(System.currentTimeMillis(), state.running) {
        while (state.running) { value = System.currentTimeMillis(); delay(250) }
    }
    val total = state.minutes * 60_000L
    val left = if (state.running) (state.endsAt - now).coerceAtLeast(0) else minutes * 60_000L
    val progress = if (state.running) 1f - left.toFloat() / total else 0f
    val breathe = rememberInfiniteTransition(label = "breathe")
    val scale by breathe.animateFloat(1f, if (state.running) 1.035f else 1f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "s")
    val spin by breathe.animateFloat(0f, 360f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "spin")

    AuroraBackground(Modifier.fillMaxSize(), intensity = if (state.running) 1.3f else .8f) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            TopBar("Modo foco", onBack, subtitle = "Pomodoro que vale karma · ${state.sessionsToday} sessões hoje")
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                val aurora = CampusTheme.colors.aurora
                val track = MaterialTheme.colorScheme.surfaceContainerHigh
                Box(Modifier.size(270.dp).scale(scale), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val s = 14.dp.toPx()
                        drawCircle(track, radius = size.minDimension / 2 - s / 2, style = Stroke(s))
                        rotate(-90f) {
                            drawArc(
                                Brush.sweepGradient(listOf(aurora[1], aurora[2], aurora[0], aurora[1])), 0f, 360f * progress, false,
                                Offset(s / 2, s / 2), Size(size.width - s, size.height - s), style = Stroke(s, cap = StrokeCap.Round),
                            )
                        }
                        if (state.running) rotate(spin) {
                            drawCircle(aurora[1].copy(alpha = .5f), radius = 6.dp.toPx(), center = Offset(size.width / 2, s / 2))
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "%02d:%02d".format(left / 60_000, (left / 1000) % 60),
                            fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 64.sp, letterSpacing = (-2).sp,
                        )
                        Text(if (state.running) "foco total 🔕" else "pronto pra começar?", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(28.dp))
                if (!state.running) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 25, 50, 90).forEach { m -> FilterPill("$m min", minutes == m, MaterialTheme.colorScheme.primary) { minutes = m } }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Vale +${(minutes / 25.0 * Karma.FOCUS_PER_25_MIN).toInt().coerceAtLeast(5)} karma ao concluir", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (squads.isNotEmpty() && !state.running) {
                    Text("Foque junto com um squad", style = MaterialTheme.typography.titleSmall)
                    squads.take(2).forEach { ItemRow(it, { onOpenItem(it) }) }
                }
                if (state.running) GhostButton("Desistir da sessão", onStop, Modifier.fillMaxWidth(), icon = Icons.Filled.Stop, color = MaterialTheme.colorScheme.error)
                else BrandButton("Começar $minutes min", { onStart(minutes) }, Modifier.fillMaxWidth(), icon = Icons.Filled.PlayArrow)
            }
        }
    }
}

// =============================================================== Notifications

@Composable
fun NoticesScreen(notices: List<Notice>, onOpen: (Notice) -> Unit, onMarkRead: () -> Unit, onBack: () -> Unit) {
    LaunchedEffect(Unit) { delay(1200); onMarkRead() }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("Notificações", onBack)
        if (notices.isEmpty()) EmptyState("🔕", "Tudo quieto", "Avisaremos quando alguém responder aos seus posts.")
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(notices, key = { it.id }) { n ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(if (n.read) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.primary.copy(alpha = .10f))
                        .pressable({ onOpen(n) }).padding(14.dp).animateItem(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) { Text(n.icon, fontSize = 20.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text(Format.ago(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

// ================================================================= Onboarding

private data class Slide(val emoji: String, val title: String, val body: String, val color: Color)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val slides = listOf(
        Slide("🛰️", "Seu campus,\nem tempo real.", "Caronas, squads de estudo, eventos, mercado e pedidos de ajuda — tudo num só lugar, ao vivo.", Palette.Lime),
        Slide("✨", "Fale. A IA\norganiza.", "Escreva do seu jeito e o Copiloto monta o post: tipo, horário, rota, vagas e preço. Pergunte e ele busca no campus.", Palette.Violet),
        Slide("🏆", "Ajudar\nvale karma.", "Cada ajuda sobe seu nível, desbloqueia conquistas e coloca você no ranking dos heróis do campus.", Palette.Cyan),
    )
    var page by remember { mutableIntStateOf(0) }
    val s = slides[page]
    val pop = remember(page) { Animatable(.6f) }
    LaunchedEffect(page) { pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .45f, stiffness = 300f)) }

    AuroraBackground(Modifier.fillMaxSize(), intensity = 1.3f) {
        Column(Modifier.fillMaxSize().navigationBarsPadding().padding(24.dp)) {
            Spacer(Modifier.height(60.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("conecta", style = MaterialTheme.typography.titleLarge)
                Text("campus", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                Text("Pular", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clip(CircleShape).pressable(onDone).padding(8.dp))
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(150.dp).scale(pop.value).clip(RoundedCornerShape(44.dp))
                    .background(Brush.linearGradient(listOf(s.color.copy(alpha = .45f), s.color.copy(alpha = .08f)))),
                contentAlignment = Alignment.Center,
            ) { Text(s.emoji, fontSize = 76.sp) }
            Spacer(Modifier.height(36.dp))
            Text(s.title, style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(14.dp))
            Text(s.body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                slides.indices.forEach { i ->
                    Box(
                        Modifier.padding(end = 6.dp).height(8.dp).width(if (i == page) 28.dp else 8.dp).clip(CircleShape)
                            .background(if (i == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest),
                    )
                }
                Spacer(Modifier.weight(1f))
                BrandButton(if (page == slides.lastIndex) "Começar" else "Próximo", { if (page < slides.lastIndex) page++ else onDone() }, Modifier.width(170.dp))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

