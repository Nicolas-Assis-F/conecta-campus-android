package br.com.conectacampus.ui.components

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.conectacampus.model.CampusItem
import br.com.conectacampus.model.DriverStatus
import br.com.conectacampus.model.Profile
import br.com.conectacampus.model.ReportReason
import br.com.conectacampus.model.Safety
import br.com.conectacampus.model.TrustLevel
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Palette
import java.util.Calendar

/** Perfis públicos disponíveis para qualquer card mostrar selo de verificação e nota. */
val LocalProfiles = compositionLocalOf<Map<String, Profile>> { emptyMap() }

@Composable
fun trustColor(level: TrustLevel): Color = when (level) {
    TrustLevel.BASIC -> MaterialTheme.colorScheme.onSurfaceVariant
    TrustLevel.STUDENT -> Palette.Cyan
    TrustLevel.DRIVER -> CampusTheme.colors.success
}

@Composable
fun TrustPill(profile: Profile?, modifier: Modifier = Modifier) {
    val level = profile?.trust ?: TrustLevel.BASIC
    val text = when (level) {
        TrustLevel.BASIC -> "Não verificado"
        TrustLevel.STUDENT -> "🎓 Estudante verificado"
        TrustLevel.DRIVER -> "🛡️ Motorista verificado"
    }
    Pill(text, trustColor(level), modifier)
}

fun ratingLabel(p: Profile?): String? = p?.rating?.let { "★ %.1f".format(it) + " (${p.ratingCount})" }

/** Placa no estilo Mercosul: faixa azul com BRASIL e caracteres grandes. */
@Composable
fun PlateView(plate: String, modifier: Modifier = Modifier) {
    Column(
        modifier.width(IntrinsicSize.Max).clip(RoundedCornerShape(8.dp)).background(Color.White).border(2.dp, Color(0xFF1B1B1B), RoundedCornerShape(8.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().background(Color(0xFF1F4FA8)).padding(vertical = 1.dp), contentAlignment = Alignment.Center) {
            Text("BRASIL", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        }
        Text(
            Safety.formatPlate(plate), color = Color(0xFF111111), fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
        )
    }
}

/** Cartão do motorista: selo, nota, CNH e o carro com a placa para conferir. */
@Composable
fun DriverCard(name: String, driver: Profile?, modifier: Modifier = Modifier) {
    val ok = driver?.driverStatus == DriverStatus.APPROVED
    val accent = if (ok) CampusTheme.colors.success else CampusTheme.colors.danger
    GlassCard(modifier.fillMaxWidth(), border = accent.copy(alpha = .45f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
                    Text(if (ok) "🛡️" else "⚠️", fontSize = 18.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (ok) "Motorista verificado" else "Motorista não verificado", style = MaterialTheme.typography.titleMedium, color = accent)
                    Text(
                        listOfNotNull(
                            name.substringBefore(' '),
                            driver?.cnhCategory?.ifBlank { null }?.let { "CNH cat. $it" },
                            ratingLabel(driver) ?: "sem avaliações",
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val v = driver?.vehicle
            if (v != null && v.isComplete) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("🚘  ${v.model}", style = MaterialTheme.typography.titleSmall)
                        Text("Cor: ${v.color.lowercase()} · confira antes de entrar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    PlateView(v.plate)
                }
            }
            if (ok) {
                Text(
                    "✓ Maior de 18  ✓ CNH válida  ✓ +1 ano de habilitação  ✓ E-mail institucional",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Dicas e ações de segurança durante a carona. */
@Composable
fun RideSafetyCard(item: CampusItem, driver: Profile?, onBoard: Boolean, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Segurança na carona", style = MaterialTheme.typography.titleMedium)
            Safety.RIDE_TIPS.forEach { (emoji, tip) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(emoji, fontSize = 15.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(tip, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (onBoard) {
                Spacer(Modifier.height(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton("📤  Compartilhar viagem", { shareTrip(context, item, driver) }, Modifier.weight(1.3f))
                    GhostButton("🚨  190", { dial(context, "190") }, Modifier.weight(.7f), color = CampusTheme.colors.danger)
                }
            }
        }
    }
}

fun shareTrip(context: Context, item: CampusItem, driver: Profile?) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Safety.shareTripText(item, driver))
    context.startActivity(Intent.createChooser(send, "Compartilhar viagem com…"))
}

fun dial(context: Context, number: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))) }
}

@Composable
fun RateCard(driverName: String, onRate: (Int) -> Unit, modifier: Modifier = Modifier) {
    var stars by remember { mutableIntStateOf(0) }
    GlassCard(modifier.fillMaxWidth(), border = Palette.Amber.copy(alpha = .5f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Como foi a carona com ${driverName.substringBefore(' ')}?", style = MaterialTheme.typography.titleMedium)
            Text("Sua nota aparece no perfil do motorista e ajuda os próximos passageiros.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                (1..5).forEach { n ->
                    Text(
                        if (n <= stars) "★" else "☆", fontSize = 34.sp, color = if (n <= stars) Palette.Amber else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clip(CircleShape).pressable({ stars = n }).padding(2.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (stars > 0) BrandButton("Enviar", { onRate(stars) })
            }
        }
    }
}

@Composable
fun ReportDialog(targetName: String, onDismiss: () -> Unit, onSend: (ReportReason, String, Boolean) -> Unit) {
    var reason by remember { mutableStateOf<ReportReason?>(null) }
    var details by remember { mutableStateOf("") }
    var block by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Denunciar ${targetName.substringBefore(' ')}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("A denúncia é anônima para a outra pessoa e vai para a equipe de moderação.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ReportReason.entries.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).selectable(reason == r, onClick = { reason = r }).padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = reason == r, onClick = { reason = r })
                        Text(r.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                OutlinedTextField(details, { details = it.take(500) }, placeholder = { Text("Conte o que aconteceu (opcional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(RoundedCornerShape(12.dp)).pressable({ block = !block })) {
                    Checkbox(block, { block = it })
                    Text("Bloquear também", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { reason?.let { onSend(it, details, block) } }, enabled = reason != null) {
                Text("Enviar denúncia", color = if (reason != null) CampusTheme.colors.danger else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

/** Seletor de data nativo, limitado ao passado (nascimento) ou ao futuro (validade). */
fun pickDate(context: Context, initial: Long, past: Boolean, onPick: (Long) -> Unit) {
    val cal = Calendar.getInstance().apply {
        if (initial > 0) timeInMillis = initial else if (past) add(Calendar.YEAR, -20) else add(Calendar.YEAR, 2)
    }
    DatePickerDialog(context, { _, y, m, d ->
        onPick(Calendar.getInstance().apply { set(y, m, d, 12, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis)
    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
        if (past) datePicker.maxDate = System.currentTimeMillis() else datePicker.minDate = System.currentTimeMillis()
    }.show()
}
