package br.com.conectacampus.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.conectacampus.model.CampusUser
import br.com.conectacampus.model.DriverApplication
import br.com.conectacampus.model.DriverStatus
import br.com.conectacampus.model.Profile
import br.com.conectacampus.model.Safety
import br.com.conectacampus.model.TrustLevel
import br.com.conectacampus.model.Vehicle
import br.com.conectacampus.ui.Format
import br.com.conectacampus.ui.components.Avatar
import br.com.conectacampus.ui.components.BrandButton
import br.com.conectacampus.ui.components.DriverCard
import br.com.conectacampus.ui.components.GhostButton
import br.com.conectacampus.ui.components.GlassCard
import br.com.conectacampus.ui.components.LevelRing
import br.com.conectacampus.ui.components.Pill
import br.com.conectacampus.ui.components.TopBar
import br.com.conectacampus.ui.components.dial
import br.com.conectacampus.ui.components.pickDate
import br.com.conectacampus.ui.components.pressable
import br.com.conectacampus.ui.components.trustColor
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Palette
import java.util.Calendar

/** Central de segurança: os 3 níveis, o que falta para subir, regras e bloqueios. */
@Composable
fun SafetyScreen(
    user: CampusUser,
    profile: Profile,
    blocked: Set<String>,
    profiles: Map<String, Profile>,
    onBack: () -> Unit,
    onBirthDate: (Long) -> Unit,
    onVerifyStudent: () -> Unit,
    onDriver: () -> Unit,
    onUnblock: (String) -> Unit,
) {
    val context = LocalContext.current
    val level = profile.trust
    val age = Safety.age(profile.birthDate)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("Central de segurança", onBack, subtitle = "Quem dirige e quem embarca é verificado")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ------------------------------------------------- resumo
            GlassCard(Modifier.fillMaxWidth(), border = trustColor(level).copy(alpha = .5f)) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    LevelRing(level.step / 3f, size = 84.dp, stroke = 7.dp) {
                        Text(level.emoji, fontSize = 32.sp)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("NÍVEL ${level.step} DE 3", style = MaterialTheme.typography.labelSmall, color = trustColor(level))
                        Text(level.title, style = MaterialTheme.typography.headlineSmall)
                        Text("Libera: ${level.unlocks.replaceFirstChar { it.lowercase() }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // ------------------------------------------------- nível 1
            LevelStep(TrustLevel.BASIC, level) {
                Check(true, "Conta criada", user.email.ifBlank { "modo demonstração" })
            }

            // ------------------------------------------------- nível 2
            LevelStep(TrustLevel.STUDENT, level) {
                val institutional = Safety.isInstitutionalEmail(user.email)
                Check(
                    profile.studentVerified, "E-mail institucional confirmado",
                    when {
                        profile.studentVerified -> user.email
                        !institutional -> "Seu e-mail não é .edu.br — use o da universidade"
                        else -> "Toque para conferir se você já clicou no link"
                    },
                    action = if (!profile.studentVerified && institutional) "Verificar" else null, onAction = onVerifyStudent,
                )
                Check(
                    profile.birthDate > 0, "Data de nascimento",
                    if (profile.birthDate > 0) "$age anos · não pode ser alterada" else "Necessária para caronas (18+)",
                    action = if (profile.birthDate <= 0) "Informar" else null,
                    onAction = { pickDate(context, 0L, past = true, onBirthDate) },
                )
                if (profile.birthDate > 0 && age < Safety.MIN_RIDE_PASSENGER_AGE) {
                    Text("Menores de 18 podem usar squads, mercado e eventos, mas não caronas.", style = MaterialTheme.typography.bodySmall, color = CampusTheme.colors.warning)
                }
            }

            // ------------------------------------------------- nível 3
            LevelStep(TrustLevel.DRIVER, level) {
                Check(age >= Safety.MIN_DRIVER_AGE, "18 anos ou mais", if (age >= 0) "$age anos" else "Informe a data de nascimento")
                Check(profile.driverStatus == DriverStatus.APPROVED, "CNH e veículo aprovados", "Status: ${profile.driverStatus.label}")
                when (profile.driverStatus) {
                    DriverStatus.APPROVED -> DriverCard(user.name, profile)
                    DriverStatus.PENDING -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = CampusTheme.colors.warning)
                        Spacer(Modifier.width(10.dp))
                        Text("Analisando sua CNH… normalmente leva até 24 h.", style = MaterialTheme.typography.bodyMedium, color = CampusTheme.colors.warning)
                    }
                    else -> BrandButton("Quero oferecer caronas", onDriver, Modifier.fillMaxWidth())
                }
            }

            // ------------------------------------------------- regras
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Regras que o app garante", style = MaterialTheme.typography.titleMedium)
                    listOf(
                        "🚗" to "Só motorista verificado consegue publicar carona — o banco de dados recusa as outras",
                        "🔞" to "Motorista e passageiro de carona precisam ter 18 anos ou mais",
                        "🪪" to "CNH conferida: dígitos verificadores, categoria B+, validade e 1 ano de habilitação",
                        "🚘" to "Carro e placa aparecem na carona para o passageiro conferir",
                        "⭐" to "Só quem estava a bordo avalia, uma vez por carona",
                        "🚫" to "Quem você bloqueia some do seu feed e não entra nos seus posts",
                        "🔒" to "Número da CNH e data de nascimento ficam em área privada",
                    ).forEach { (e, t) ->
                        Row {
                            Text(e, fontSize = 15.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(t, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // ------------------------------------------------- emergência
            GlassCard(Modifier.fillMaxWidth(), border = CampusTheme.colors.danger.copy(alpha = .4f)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Emergência", style = MaterialTheme.typography.titleMedium, color = CampusTheme.colors.danger)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton("🚓  Polícia 190", { dial(context, "190") }, Modifier.weight(1f))
                        GhostButton("🚑  SAMU 192", { dial(context, "192") }, Modifier.weight(1f))
                    }
                }
            }

            // ------------------------------------------------- bloqueados
            Text("Pessoas bloqueadas", style = MaterialTheme.typography.titleLarge)
            if (blocked.isEmpty()) {
                Text("Ninguém bloqueado. Você pode bloquear e denunciar pela página de qualquer publicação.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            blocked.forEach { uid ->
                val name = profiles[uid]?.name ?: uid
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(name, 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(
                        "Desbloquear", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clip(CircleShape).pressable({ onUnblock(uid) }).padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelStep(step: TrustLevel, current: TrustLevel, content: @Composable () -> Unit) {
    val done = current.step >= step.step
    val next = current.step + 1 == step.step
    val color = if (done) trustColor(step) else MaterialTheme.colorScheme.onSurfaceVariant
    GlassCard(Modifier.fillMaxWidth().alpha(if (done || next) 1f else .6f), border = if (next) MaterialTheme.colorScheme.primary.copy(alpha = .5f) else MaterialTheme.colorScheme.outlineVariant) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
                    Text(if (done) "✓" else "${step.step}", style = MaterialTheme.typography.titleMedium, color = color)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("${step.emoji}  ${step.title}", style = MaterialTheme.typography.titleMedium)
                    Text("Libera: ${step.unlocks}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (next) Pill("Próximo", MaterialTheme.colorScheme.primary)
            }
            content()
        }
    }
}

@Composable
private fun Check(ok: Boolean, title: String, body: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (ok) "✅" else "⬜", fontSize = 16.sp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (action != null) {
            Text(
                action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = .12f)).pressable(onAction).padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

/** Cadastro de motorista: idade, CNH e veículo, com validação ao vivo de cada campo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DriverScreen(
    user: CampusUser,
    profile: Profile,
    onBack: () -> Unit,
    onBirthDate: (Long) -> Unit,
    onSubmit: (DriverApplication) -> String?,
    onOfferRide: () -> Unit,
) {
    val context = LocalContext.current
    var cnh by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var expiry by rememberSaveable { mutableStateOf(0L) }
    val thisYear = Calendar.getInstance().get(Calendar.YEAR)
    var firstYear by rememberSaveable { mutableStateOf(thisYear - 3) }
    var model by rememberSaveable { mutableStateOf("") }
    var color by rememberSaveable { mutableStateOf("") }
    var plate by rememberSaveable { mutableStateOf("") }
    var terms by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // Qualquer correção apaga o erro antigo.
    LaunchedEffect(cnh, category, expiry, firstYear, model, color, plate, terms) { error = null }
    val age = Safety.age(profile.birthDate)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        TopBar("Cadastro de motorista", onBack, subtitle = "Nível 3 · libera oferecer caronas")

        when (profile.driverStatus) {
            DriverStatus.APPROVED -> {
                Column(Modifier.weight(1f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🛡️", fontSize = 64.sp)
                    Text("Você é motorista verificado", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Text("Seu carro e sua placa aparecem em cada carona para o passageiro conferir.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    DriverCard(user.name, profile)
                    BrandButton("Oferecer uma carona", onOfferRide, Modifier.fillMaxWidth())
                }
                return@Column
            }
            DriverStatus.PENDING -> {
                Column(Modifier.weight(1f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(30.dp))
                    CircularProgressIndicator(Modifier.size(56.dp), color = CampusTheme.colors.warning)
                    Text("Cadastro em análise", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Estamos conferindo sua CNH e o veículo. Você recebe uma notificação assim que for aprovado.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                    )
                    GhostButton("Voltar", onBack, Modifier.fillMaxWidth())
                }
                return@Column
            }
            else -> Unit
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ------------------------------------------------- requisitos
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Para dirigir no Conecta Campus", style = MaterialTheme.typography.titleMedium)
                    Req(profile.studentVerified, "Estudante verificado (e-mail institucional)")
                    Req(age >= Safety.MIN_DRIVER_AGE, "18 anos ou mais${if (age >= 0) " · você tem $age" else ""}")
                    Req(Safety.isValidCnh(cnh), "CNH válida com 11 dígitos")
                    Req(category in Safety.CAR_CATEGORIES, "Categoria B ou superior (carro)")
                    Req(expiry > System.currentTimeMillis(), "CNH dentro da validade")
                    Req(thisYear - firstYear >= Safety.MIN_LICENSE_YEARS, "Pelo menos 1 ano de habilitação")
                    Req(model.isNotBlank() && color.isNotBlank() && Safety.isValidPlate(plate), "Carro e placa cadastrados")
                }
            }

            Section("1 · Você")
            if (profile.birthDate > 0) {
                InfoLine("🎂", "Nascimento", "${Format.date(profile.birthDate)} · $age anos")
            } else {
                GhostButton("🎂  Informar data de nascimento", { pickDate(context, 0L, past = true, onBirthDate) }, Modifier.fillMaxWidth())
            }

            Section("2 · CNH")
            CampusField(
                cnh, { cnh = it.filter(Char::isDigit).take(11) }, "Número de registro da CNH", "11 dígitos",
                keyboardType = KeyboardType.Number,
                counter = when {
                    cnh.length < 11 -> "${cnh.length}/11"
                    Safety.isValidCnh(cnh) -> "✓ Número válido"
                    else -> "✗ Dígitos verificadores não conferem"
                },
            )
            Text("Categoria", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Safety.ALL_CATEGORIES.forEach { cat ->
                    FilterPill(cat, category == cat, if (cat == "A") CampusTheme.colors.danger else MaterialTheme.colorScheme.primary) { category = cat }
                }
            }
            if (category == "A") Text("Categoria A é só para moto. Caronas exigem B ou superior.", style = MaterialTheme.typography.bodySmall, color = CampusTheme.colors.danger)
            GhostButton(
                if (expiry > 0) "📅  Validade: ${Format.date(expiry)}" else "📅  Informar validade da CNH",
                { pickDate(context, expiry, past = false) { expiry = it } }, Modifier.fillMaxWidth(),
            )
            YearStepper("Primeira habilitação", firstYear, 1960..thisYear) { firstYear = it }

            Section("3 · Carro")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CampusField(model, { model = it.take(30) }, "Modelo", "Ex.: Onix", Modifier.weight(1.3f))
                CampusField(color, { color = it.take(15) }, "Cor", "Prata", Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CampusField(
                    plate, { plate = Safety.normalizePlate(it) }, "Placa", "ABC1D23", Modifier.weight(1f),
                    counter = if (plate.length == 7) (if (Safety.isValidPlate(plate)) "✓ Placa válida" else "✗ Formato inválido") else "Mercosul ou antiga",
                )
                if (Safety.isValidPlate(plate)) br.com.conectacampus.ui.components.PlateView(plate)
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer).pressable({ terms = !terms }).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(terms, { terms = it })
                Text(
                    "Declaro que os dados são verdadeiros, que o carro está em dia e autorizo a conferência da CNH. Informação falsa leva ao banimento.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text("🔒 O número da CNH vai para uma área privada, visível só para a equipe de verificação. No seu perfil aparecem só a categoria, o carro e a placa.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
        }

        Column(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 8.dp)) }
            BrandButton(
                "Enviar para análise",
                {
                    error = if (!profile.studentVerified) "Verifique seu e-mail institucional primeiro (Central de segurança)."
                    else onSubmit(DriverApplication(cnh, category, expiry, firstYear, Vehicle(model.trim(), color.trim(), plate), terms))
                },
                Modifier.fillMaxWidth(), icon = Icons.AutoMirrored.Filled.Send,
            )
        }
    }
}

@Composable
private fun Req(ok: Boolean, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(20.dp).clip(CircleShape).background(if (ok) CampusTheme.colors.success else Color.Transparent)
                .border(1.5.dp, if (ok) CampusTheme.colors.success else MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (ok) Text("✓", fontSize = 11.sp, color = if (CampusTheme.colors.isDark) Palette.Night else Color.White) }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = if (ok) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Section(title: String) = Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))

@Composable
private fun InfoLine(emoji: String, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, fontSize = 18.sp)
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun YearStepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange((value - 1).coerceIn(range)) }) { Icon(Icons.Filled.Remove, "Ano anterior") }
        Text("$value", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(64.dp), textAlign = TextAlign.Center)
        IconButton(onClick = { onChange((value + 1).coerceIn(range)) }) { Icon(Icons.Filled.Add, "Próximo ano") }
    }
}
