package br.com.conectacampus.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.ItemDraft
import br.com.conectacampus.model.ItemKind
import br.com.conectacampus.model.Karma
import br.com.conectacampus.model.Urgency
import br.com.conectacampus.model.toDraft
import br.com.conectacampus.ui.Format
import br.com.conectacampus.ui.components.BrandButton
import br.com.conectacampus.ui.components.ItemCard
import br.com.conectacampus.ui.components.Pill
import br.com.conectacampus.ui.components.TopBar
import br.com.conectacampus.ui.components.aiGlow
import br.com.conectacampus.ui.components.pressable
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Palette
import br.com.conectacampus.ui.theme.kindColor
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComposerScreen(
    editing: CampusItem?,
    initialKind: ItemKind?,
    prefill: String,
    myId: String,
    myName: String,
    aiName: String,
    onBack: () -> Unit,
    onCompose: (String, (ItemDraft) -> Unit) -> Unit,
    onPublish: (ItemDraft) -> String?,
    canDrive: Boolean = true,
    onVerifyDriver: () -> Unit = {},
) {
    var draft by remember { mutableStateOf(editing?.toDraft() ?: ItemDraft(kind = initialKind ?: ItemKind.REQUEST, capacity = defaultCapacity(initialKind ?: ItemKind.REQUEST))) }
    var rough by rememberSaveable { mutableStateOf(prefill) }
    var aiBusy by remember { mutableStateOf(false) }
    var aiFilled by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var tagInput by remember { mutableStateOf("") }
    val c = kindColor(draft.kind)

    val focus = LocalFocusManager.current
    fun runAi() {
        if (rough.isBlank()) return
        focus.clearFocus()
        aiBusy = true; error = null
        onCompose(rough) { d -> draft = d; aiBusy = false; aiFilled = true }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        TopBar(if (editing == null) "Nova publicação" else "Editar publicação", onBack, subtitle = if (editing == null) "Publicar rende +${Karma.PUBLISH} karma" else null)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // --------------------------------------------------------- IA
            if (editing == null) {
                Box(Modifier.fillMaxWidth().aiGlow()) {
                    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Escreva do seu jeito", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(aiName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedTextField(
                            value = rough,
                            onValueChange = { rough = it.take(600) },
                            placeholder = { Text("Ex.: “saindo do terminal norte pro campus amanhã 7h, tenho 3 vagas, 5 reais cada”") },
                            minLines = 3,
                            shape = RoundedCornerShape(18.dp),
                            colors = fieldColors(),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        BrandButton(if (aiFilled) "Refazer com IA" else "Organizar com IA", ::runAi, Modifier.fillMaxWidth(), icon = Icons.Filled.AutoAwesome, loading = aiBusy, enabled = rough.isNotBlank())
                        AnimatedVisibility(aiFilled) {
                            Text("✓ Preenchi tudo abaixo. Revise e publique!", style = MaterialTheme.typography.labelMedium, color = CampusTheme.colors.success)
                        }
                    }
                }
            }

            // ------------------------------------------------------ tipo
            Text("Tipo", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 8.dp)) {
                items(ItemKind.entries) { k ->
                    FilterPill("${k.emoji} ${k.label}", draft.kind == k, kindColor(k)) {
                        draft = draft.copy(kind = k, capacity = if (draft.capacity == 0 || draft.capacity == defaultCapacity(draft.kind)) defaultCapacity(k) else draft.capacity)
                    }
                }
            }

            CampusField(draft.title, { draft = draft.copy(title = it.take(80)) }, "Título", "Curto e direto", counter = "${draft.title.length}/80")
            CampusField(draft.description, { draft = draft.copy(description = it.take(500)) }, "Descrição", "Conte os detalhes que ajudam alguém a responder", minLines = 3, counter = "${draft.description.length}/500")

            when (draft.kind) {
                ItemKind.RIDE -> {
                    if (!canDrive) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CampusTheme.colors.warning.copy(alpha = .12f))
                                .border(1.dp, CampusTheme.colors.warning.copy(alpha = .5f), RoundedCornerShape(18.dp)).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("🛡️ Só motoristas verificados oferecem carona", style = MaterialTheme.typography.titleSmall)
                                Text("Precisa ter 18+, CNH válida e carro cadastrado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "Verificar", style = MaterialTheme.typography.labelLarge, color = CampusTheme.colors.warning,
                                modifier = Modifier.clip(CircleShape).pressable(onVerifyDriver).padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CampusField(draft.origin, { draft = draft.copy(origin = it) }, "Saindo de", "Terminal Norte", Modifier.weight(1f))
                        CampusField(draft.destination, { draft = draft.copy(destination = it) }, "Indo para", "Campus Centro", Modifier.weight(1f))
                    }
                    TimePickerRow("Horário de saída", draft.startsAt, c) { draft = draft.copy(startsAt = it) }
                    Stepper("Vagas no carro", draft.capacity, 1..8, c) { draft = draft.copy(capacity = it) }
                    PriceField("Valor por vaga (0 = grátis)", draft.price) { draft = draft.copy(price = it) }
                }
                ItemKind.SQUAD -> {
                    CampusField(draft.location, { draft = draft.copy(location = it) }, "Onde", "Biblioteca, sala, online…")
                    TimePickerRow("Primeiro encontro", draft.startsAt, c) { draft = draft.copy(startsAt = it) }
                    Stepper("Tamanho do squad", draft.capacity, 2..30, c) { draft = draft.copy(capacity = it) }
                }
                ItemKind.EVENT -> {
                    CampusField(draft.location, { draft = draft.copy(location = it) }, "Onde", "Auditório, pátio…")
                    TimePickerRow("Começa", draft.startsAt, c) { draft = draft.copy(startsAt = it) }
                    Stepper("Lotação (0 = livre)", draft.capacity, 0..500, c, step = 10) { draft = draft.copy(capacity = it) }
                }
                ItemKind.MARKET -> {
                    CampusField(draft.location, { draft = draft.copy(location = it) }, "Retirada", "Onde entregar no campus")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("🎁 É doação", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Switch(checked = draft.price <= 0, onCheckedChange = { draft = draft.copy(price = if (it) 0.0 else 10.0) })
                    }
                    if (draft.price > 0) PriceField("Preço", draft.price) { draft = draft.copy(price = it) }
                }
                else -> {
                    CampusField(draft.location, { draft = draft.copy(location = it) }, "Onde", "Prédio, sala, campus…")
                    Text("Urgência", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Urgency.entries.forEach { u ->
                            val col = when (u) { Urgency.NOW -> Palette.Coral; Urgency.SOON -> CampusTheme.colors.warning; else -> MaterialTheme.colorScheme.primary }
                            FilterPill(when (u) { Urgency.NOW -> "🔥 Urgente"; Urgency.SOON -> "⏳ Hoje"; else -> "🙂 Sem pressa" }, draft.urgency == u, col) { draft = draft.copy(urgency = u) }
                        }
                    }
                }
            }

            // ------------------------------------------------------ tags
            Text("Tags", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                draft.tags.forEach { t ->
                    Pill("#$t  ✕", c, Modifier.pressable({ draft = draft.copy(tags = draft.tags - t) }))
                }
            }
            CampusField(
                tagInput,
                { v ->
                    if (v.endsWith(",") || v.endsWith(" ")) {
                        val t = v.trim(',', ' ').lowercase()
                        if (t.isNotEmpty() && t !in draft.tags && draft.tags.size < 5) draft = draft.copy(tags = draft.tags + t)
                        tagInput = ""
                    } else tagInput = v
                },
                "Adicionar tag", "cálculo, prova…",
                imeAction = ImeAction.Done,
                onIme = {
                    val t = tagInput.trim().lowercase()
                    if (t.isNotEmpty() && t !in draft.tags && draft.tags.size < 5) draft = draft.copy(tags = draft.tags + t)
                    tagInput = ""
                },
            )

            // ---------------------------------------------------- prévia
            Text("Prévia", style = MaterialTheme.typography.titleSmall)
            ItemCard(
                CampusItem(
                    id = "preview", kind = draft.kind, authorId = myId, authorName = myName,
                    title = draft.title.ifBlank { "Seu título aparece aqui" },
                    description = draft.description.ifBlank { "E a descrição aqui embaixo." },
                    location = draft.location, tags = draft.tags, createdAt = System.currentTimeMillis(), urgency = draft.urgency,
                    startsAt = draft.startsAt, capacity = draft.capacity, price = draft.price, origin = draft.origin, destination = draft.destination,
                ),
                myId, false, {}, {},
            )
            Spacer(Modifier.height(8.dp))
        }

        Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 8.dp))
            }
            BrandButton(
                if (editing == null) "Publicar no campus" else "Salvar alterações",
                { error = onPublish(draft); if (error == null) onBack() },
                Modifier.fillMaxWidth(),
                icon = Icons.AutoMirrored.Filled.Send,
            )
        }
    }
}

private fun defaultCapacity(kind: ItemKind) = when (kind) { ItemKind.RIDE -> 3; ItemKind.SQUAD -> 6; else -> 0 }

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
)

@Composable
fun CampusField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    counter: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Default,
    onIme: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = minLines == 1,
        minLines = minLines,
        shape = RoundedCornerShape(18.dp),
        colors = fieldColors(),
        supportingText = counter?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onIme?.invoke() }),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun PriceField(label: String, value: Double, onChange: (Double) -> Unit) {
    fun fmt(v: Double) = if (v > 0) "%.2f".format(v).replace('.', ',') else ""
    var text by remember { mutableStateOf(fmt(value)) }
    // Mantém o campo em sincronia quando a IA (ou o switch de doação) muda o valor por fora.
    LaunchedEffect(value) { if ((text.replace(',', '.').toDoubleOrNull() ?: 0.0) != value) text = fmt(value) }
    CampusField(
        text,
        { v -> text = v.filter { it.isDigit() || it == ',' || it == '.' }.take(8); onChange(text.replace(',', '.').toDoubleOrNull() ?: 0.0) },
        label, "R$ 0,00", keyboardType = KeyboardType.Decimal,
    )
}

@Composable
private fun Stepper(label: String, value: Int, range: IntRange, color: Color, step: Int = 1, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange((value - step).coerceIn(range)) }) { Icon(Icons.Filled.Remove, "Menos") }
        Text(if (value == 0) "livre" else "$value", style = MaterialTheme.typography.headlineSmall, color = color, modifier = Modifier.width(56.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        IconButton(onClick = { onChange((if (value < range.first) range.first else value + step).coerceIn(range)) }) { Icon(Icons.Filled.Add, "Mais") }
    }
}

/** Atalhos rápidos de horário + seletor completo do sistema. */
@Composable
private fun TimePickerRow(label: String, value: Long, color: Color, onChange: (Long) -> Unit) {
    val context = LocalContext.current
    fun at(dayOffset: Int, h: Int, m: Int = 0) = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, dayOffset); set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val quick = listOf(
        "Em 30 min" to System.currentTimeMillis() + 30 * 60_000,
        "Hoje 18h" to at(0, 18), "Hoje 19h" to at(0, 19),
        "Amanhã 8h" to at(1, 8), "Amanhã 14h" to at(1, 14),
    ).filter { it.second > System.currentTimeMillis() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (value > 0) Text(Format.fullDate(value), style = MaterialTheme.typography.labelMedium, color = color)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quick) { (text, ts) -> FilterPill(text, value > 0 && kotlin.math.abs(value - ts) < 60_000, color) { onChange(ts) } }
            item {
                FilterPill("📅 Escolher…", false, color) {
                    val cal = Calendar.getInstance().apply { if (value > 0) timeInMillis = value }
                    DatePickerDialog(context, { _, y, mo, d ->
                        TimePickerDialog(context, { _, h, mi ->
                            onChange(Calendar.getInstance().apply { set(y, mo, d, h, mi, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis)
                        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
                        datePicker.minDate = System.currentTimeMillis() - 1000
                    }.show()
                }
            }
        }
    }
}
