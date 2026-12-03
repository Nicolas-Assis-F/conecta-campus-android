package br.com.conectacampus.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.Search
import br.com.conectacampus.model.Urgency
import br.com.conectacampus.ui.components.EmptyState
import br.com.conectacampus.ui.components.ItemCard
import br.com.conectacampus.ui.components.pressable
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Palette
import br.com.conectacampus.ui.theme.kindColor

private enum class Sort(val label: String) { RECENT("Recentes"), SOON("Em breve"), URGENT("Urgentes") }

@Composable
fun ExploreScreen(
    initialKind: ItemKind?,
    myId: String,
    items: List<CampusItem>,
    favorites: Set<String>,
    onOpenItem: (CampusItem) -> Unit,
    onFavorite: (String) -> Unit,
    onCreate: (ItemKind?) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var kindName by rememberSaveable(initialKind) { mutableStateOf(initialKind?.name) }
    var savedOnly by rememberSaveable { mutableStateOf(false) }
    var showDone by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableStateOf(Sort.RECENT) }
    val kind = kindName?.let { ItemKind.valueOf(it) }
    val now = rememberNow()

    val base = items.filter { (showDone || it.isOpen) && (kind == null || it.kind == kind) && (!savedOnly || it.id in favorites) }
    val visible = if (query.isNotBlank()) Search.rank(base, query) else when (sort) {
        Sort.RECENT -> base.sortedByDescending { it.createdAt }
        Sort.SOON -> base.sortedBy { if (it.startsAt > now - 30 * 60_000) it.startsAt else Long.MAX_VALUE }
        Sort.URGENT -> base.sortedWith(compareByDescending<CampusItem> { it.urgency.ordinal }.thenByDescending { it.createdAt })
    }

    LazyColumn(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(Modifier.statusBarsPadding().padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text("Explorar", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "${items.count { it.isOpen }} coisas acontecendo no campus",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SearchField(query, { query = it }, Modifier.padding(horizontal = 20.dp))
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { FilterPill("✨ Tudo", kind == null && !savedOnly, MaterialTheme.colorScheme.primary) { kindName = null; savedOnly = false } }
                    item { FilterPill("🔖 Salvos", savedOnly, MaterialTheme.colorScheme.primary) { savedOnly = !savedOnly } }
                    items(ItemKind.entries) { k ->
                        FilterPill("${k.emoji} ${k.plural}", kind == k, kindColor(k)) { kindName = if (kind == k) null else k.name }
                    }
                }
                Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${visible.size} ${if (visible.size == 1) "item" else "itens"}",
                        maxLines = 1,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (query.isBlank()) {
                        Sort.entries.forEach { s ->
                            Text(
                                s.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (sort == s) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clip(CircleShape)
                                    .background(if (sort == s) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                                    .pressable({ sort = s }).padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (showDone) "✓ resolvidos" else "resolvidos",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (showDone) CampusTheme.colors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clip(CircleShape).pressable({ showDone = !showDone }).padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
        if (visible.isEmpty()) {
            item {
                EmptyState(
                    if (query.isBlank()) "🌱" else "🔍",
                    if (query.isBlank()) "Nada por aqui ainda" else "Nenhum resultado para “$query”",
                    "Seja a primeira pessoa a publicar — leva 10 segundos com a IA.",
                    action = "Publicar agora",
                    onAction = { onCreate(kind) },
                )
            }
        } else {
            items(visible, key = { it.id }) { item ->
                ItemCard(
                    item, myId, item.id in favorites, { onOpenItem(item) }, { onFavorite(item.id) },
                    Modifier.padding(horizontal = 20.dp).animateItem(),
                )
            }
        }
    }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "Buscar matéria, pessoa, lugar…", showIcon: Boolean = true) {
    Row(
        modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape).padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier.weight(1f).padding(vertical = 15.dp),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                inner()
            },
        )
        if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Close, "Limpar") }
    }
}

@Composable
fun FilterPill(text: String, selected: Boolean, color: Color, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) (if (CampusTheme.colors.isDark) Palette.Night else Color.White) else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.clip(CircleShape)
            .background(if (selected) color else MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, if (selected) color else MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .pressable(onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

