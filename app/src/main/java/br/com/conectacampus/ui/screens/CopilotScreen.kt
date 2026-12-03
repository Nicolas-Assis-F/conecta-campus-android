package br.com.conectacampus.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.ui.CopilotMessage
import br.com.conectacampus.ui.components.AuroraBackground
import br.com.conectacampus.ui.components.BrandButton
import br.com.conectacampus.ui.components.ItemRow
import br.com.conectacampus.ui.components.TopBar
import br.com.conectacampus.ui.components.aiGlow
import br.com.conectacampus.ui.components.pressable
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Palette

private val suggestions = listOf(
    "🚗 Tem carona pro campus hoje?",
    "🎉 O que está rolando no campus?",
    "📚 Quero estudar anatomia em grupo",
    "🫶 Como posso ajudar alguém agora?",
    "🔎 Perdi uma chave no RU",
    "🛍️ Alguém vendendo calculadora?",
)

@Composable
fun CopilotScreen(
    messages: List<CopilotMessage>,
    busy: Boolean,
    items: List<CampusItem>,
    aiName: String,
    remote: Boolean,
    onAsk: (String) -> Unit,
    onClear: () -> Unit,
    onOpenItem: (CampusItem) -> Unit,
    onCreateFrom: (String) -> Unit,
    onBack: () -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    LaunchedEffect(messages.size, busy) { list.animateScrollToItem((messages.size + if (busy) 1 else 0).coerceAtLeast(0)) }
    val byId = items.associateBy { it.id }

    AuroraBackground(Modifier.fillMaxSize(), intensity = .6f) {
        Column(Modifier.fillMaxSize().imePadding()) {
            TopBar("Copiloto", onBack, subtitle = if (remote) "✨ $aiName · busca no campus em tempo real" else "✨ $aiName · funciona offline") {
                IconButton(onClick = onClear) { Icon(Icons.Filled.DeleteSweep, "Limpar conversa") }
            }
            LazyColumn(
                Modifier.weight(1f),
                state = list,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(messages) { index, m ->
                    if (m.fromUser) UserBubble(m.text)
                    else AiBubble(m, byId, onOpenItem, onCreateFrom = {
                        onCreateFrom(messages.take(index).lastOrNull { it.fromUser }?.text.orEmpty())
                    })
                }
                if (busy) item { TypingBubble() }
                if (messages.size <= 1) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            Text("Experimente perguntar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            suggestions.forEach { s ->
                                Text(
                                    s, style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = .85f))
                                        .pressable({ onAsk(s.substringAfter(' ')) }).padding(14.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (messages.size > 1) {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(suggestions.take(4)) { s ->
                        Text(
                            s, style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)
                                .pressable({ onAsk(s.substringAfter(' ')) }).padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            Row(
                Modifier.navigationBarsPadding().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).aiGlow(CircleShape)) {
                    Box(Modifier.background(MaterialTheme.colorScheme.surface)) {
                        SearchField(input, { input = it }, placeholder = "Pergunte qualquer coisa…", showIcon = false)
                    }
                }
                Spacer(Modifier.size(10.dp))
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(CampusTheme.colors.brand)
                        .pressable({ onAsk(input); input = "" }, enabled = input.isNotBlank() && !busy),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Filled.Send, "Enviar", tint = if (CampusTheme.colors.isDark) Palette.Night else Color.White) }
            }
        }
    }
}

@Composable
private fun UserBubble(text: String) {
    Row(Modifier.fillMaxWidth()) {
        Spacer(Modifier.weight(1f))
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (CampusTheme.colors.isDark) Palette.Night else Color.White,
            modifier = Modifier.widthIn(max = 290.dp).clip(RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp))
                .background(MaterialTheme.colorScheme.primary).padding(horizontal = 16.dp, vertical = 11.dp),
        )
    }
}

@Composable
private fun AiBubble(m: CopilotMessage, byId: Map<String, CampusItem>, onOpen: (CampusItem) -> Unit, onCreateFrom: () -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Box(Modifier.size(30.dp).clip(CircleShape).background(CampusTheme.colors.brand), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.AutoAwesome, null, tint = if (CampusTheme.colors.isDark) Palette.Night else Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.size(8.dp))
        Column(
            Modifier.widthIn(max = 320.dp).clip(RoundedCornerShape(6.dp, 22.dp, 22.dp, 22.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = .92f)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(m.text, style = MaterialTheme.typography.bodyLarge)
            m.itemIds.mapNotNull { byId[it] }.forEach { ItemRow(it, { onOpen(it) }) }
            if (m.suggestPost) BrandButton("Transformar em publicação", onCreateFrom, Modifier.fillMaxWidth(), icon = Icons.Filled.AutoAwesome)
        }
    }
}

@Composable
private fun TypingBubble() {
    val t = rememberInfiniteTransition(label = "typing")
    Row(
        Modifier.padding(start = 38.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(3) { i ->
            val a by t.animateFloat(.25f, 1f, infiniteRepeatable(tween(500, delayMillis = i * 160), RepeatMode.Reverse), label = "dot$i")
            Box(Modifier.size(8.dp).alpha(a).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        }
    }
}
