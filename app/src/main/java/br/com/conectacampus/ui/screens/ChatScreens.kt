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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ChatMessage
import br.com.conectacampus.model.ChatThread
import br.com.conectacampus.ui.Format
import br.com.conectacampus.ui.components.Avatar
import br.com.conectacampus.ui.components.EmptyState
import br.com.conectacampus.ui.components.ItemRow
import br.com.conectacampus.ui.components.TopBar
import br.com.conectacampus.ui.components.pressable
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Palette
import br.com.conectacampus.ui.theme.kindColor

@Composable
fun ChatListScreen(threads: List<ChatThread>, onOpen: (ChatThread) -> Unit, onExplore: () -> Unit) {
    val now = rememberNow()
    LazyColumn(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Column(Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp)) {
                Text("Conversas", style = MaterialTheme.typography.displaySmall)
                Text(
                    threads.sumOf { it.unread }.let { if (it > 0) "$it mensagem${if (it > 1) "s" else ""} nova${if (it > 1) "s" else ""}" else "Tudo lido ✓" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (threads.isEmpty()) {
            item { EmptyState("💬", "Nenhuma conversa ainda", "Quando você responde a um post, o chat com a pessoa aparece aqui.", action = "Explorar o campus", onAction = onExplore) }
        }
        items(threads, key = { it.id }) { t ->
            val c = kindColor(t.itemKind)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(20.dp)).pressable({ onOpen(t) })
                    .background(if (t.unread > 0) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent).padding(12.dp).animateItem(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    Avatar(t.otherName, 52.dp)
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.background).padding(2.dp)
                            .clip(CircleShape).background(c.copy(alpha = .9f)),
                        contentAlignment = Alignment.Center,
                    ) { Text(t.itemKind.emoji, style = MaterialTheme.typography.labelSmall) }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t.otherName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1)
                        Text(Format.ago(t.updatedAt, now), style = MaterialTheme.typography.labelMedium, color = if (t.unread > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(t.itemTitle, style = MaterialTheme.typography.labelMedium, color = c, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            t.lastMessage.ifBlank { "Diga oi 👋" }, style = MaterialTheme.typography.bodyMedium,
                            color = if (t.unread > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                        )
                        if (t.unread > 0) {
                            Box(Modifier.size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                                Text("${t.unread}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatScreen(
    thread: ChatThread?,
    item: CampusItem?,
    messages: List<ChatMessage>,
    myId: String,
    onSend: (String) -> Unit,
    onSuggest: ((List<String>) -> Unit) -> Unit,
    onMarkRead: () -> Unit,
    onOpenItem: () -> Unit,
    onBack: () -> Unit,
) {
    if (thread == null) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            TopBar("Conversa", onBack)
            EmptyState("💬", "Conversa não encontrada", "Ela pode ter sido removida.")
        }
        return
    }
    var input by rememberSaveable { mutableStateOf("") }
    var replies by remember { mutableStateOf<List<String>>(emptyList()) }
    val list = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) list.animateScrollToItem(messages.size - 1)
        onMarkRead()
        onSuggest { replies = it }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        TopBar(thread.otherName, onBack, subtitle = "${thread.itemKind.emoji} ${thread.itemTitle}") {
            Avatar(thread.otherName, 38.dp, Modifier.padding(end = 8.dp))
        }
        if (item != null) ItemRow(item, onOpenItem, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        LazyColumn(
            Modifier.weight(1f),
            state = list,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        "Comece a conversa — seja gentil e combine os detalhes por aqui. 🔒 Seu telefone não é compartilhado.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp),
                    )
                }
            }
            itemsIndexed(messages, key = { _, m -> m.id }) { i, m ->
                val mine = m.senderId == myId
                val prev = messages.getOrNull(i - 1)
                if (prev == null || !Format.sameDay(prev.sentAt, m.sentAt) || m.sentAt - prev.sentAt > 30 * 60_000) {
                    Text(
                        Format.ago(m.sentAt) + " · " + Format.clock(m.sentAt),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                }
                Row(Modifier.fillMaxWidth().animateItem()) {
                    if (mine) Spacer(Modifier.weight(1f))
                    Text(
                        m.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (mine) (if (CampusTheme.colors.isDark) Palette.Night else Color.White) else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.widthIn(max = 290.dp)
                            .clip(if (mine) RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp) else RoundedCornerShape(22.dp, 22.dp, 22.dp, 6.dp))
                            .background(if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 15.dp, vertical = 10.dp),
                    )
                }
            }
        }
        if (replies.isNotEmpty()) {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                item { Icon(Icons.Filled.AutoAwesome, "Sugestões da IA", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp)) }
                items(replies) { r ->
                    Text(
                        r, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)
                            .pressable({ onSend(r); replies = emptyList() }).padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }
        Row(Modifier.navigationBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            SearchField(input, { input = it }, Modifier.weight(1f), placeholder = "Mensagem…", showIcon = false)
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(CampusTheme.colors.brand).pressable({ onSend(input); input = "" }, enabled = input.isNotBlank()),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Filled.Send, "Enviar", tint = if (CampusTheme.colors.isDark) Palette.Night else Color.White) }
        }
    }
}
