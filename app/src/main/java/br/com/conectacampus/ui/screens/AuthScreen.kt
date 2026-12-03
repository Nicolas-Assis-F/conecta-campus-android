package br.com.conectacampus.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import br.com.conectacampus.ui.AuthState
import br.com.conectacampus.ui.components.AuroraBackground
import br.com.conectacampus.ui.components.BrandButton
import br.com.conectacampus.ui.components.GhostButton
import br.com.conectacampus.ui.components.GlassCard
import br.com.conectacampus.ui.components.LiveDot
import br.com.conectacampus.ui.components.pressable
import br.com.conectacampus.ui.theme.CampusTheme
import br.com.conectacampus.ui.theme.Palette

@Composable
fun AuthScreen(
    state: AuthState,
    firebaseConfigured: Boolean,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, String) -> Unit,
    onReset: (String) -> Unit,
    onDemo: () -> Unit,
    onClearError: () -> Unit,
) {
    var register by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var course by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf(false) }

    AuroraBackground(Modifier.fillMaxSize(), intensity = 1.2f) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(CampusTheme.colors.brand), contentAlignment = Alignment.Center) {
                    Text("cc", style = MaterialTheme.typography.headlineSmall, color = if (CampusTheme.colors.isDark) Palette.Night else androidx.compose.ui.graphics.Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Conecta Campus", style = MaterialTheme.typography.titleLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiveDot(MaterialTheme.colorScheme.primary, 4.dp)
                        Text("o campus inteiro, ao vivo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(
                if (register) "Bora fazer\nparte. 🚀" else "Que bom te\nver de novo.",
                style = MaterialTheme.typography.displayMedium,
            )

            GlassCard(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface.copy(alpha = .9f)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer).padding(4.dp)) {
                        listOf(false to "Entrar", true to "Criar conta").forEach { (isReg, label) ->
                            Box(
                                Modifier.weight(1f).clip(CircleShape)
                                    .background(if (register == isReg) MaterialTheme.colorScheme.surfaceContainerHighest else androidx.compose.ui.graphics.Color.Transparent)
                                    .pressable({ register = isReg; onClearError() }).padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(label, style = MaterialTheme.typography.labelLarge) }
                        }
                    }
                    AnimatedVisibility(register) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CampusField(name, { name = it }, "Nome completo", "Como te chamam no campus")
                            CampusField(course, { course = it }, "Curso", "Ex.: Medicina, ADS, Direito…")
                        }
                    }
                    CampusField(email, { email = it.trim() }, "E-mail", "voce@universidade.edu.br", keyboardType = KeyboardType.Email)
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Senha") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = fieldColors(),
                        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { show = !show }) {
                                Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (show) "Ocultar senha" else "Mostrar senha")
                            }
                        },
                        supportingText = if (register) ({ Text("Mínimo de 6 caracteres") }) else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge) }
                    BrandButton(
                        if (register) "Criar minha conta" else "Entrar",
                        { if (register) onRegister(name, email, password, course) else onLogin(email, password) },
                        Modifier.fillMaxWidth(),
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        loading = state.loading,
                        enabled = firebaseConfigured,
                    )
                    if (!register && firebaseConfigured) {
                        Text(
                            "Esqueci minha senha",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.CenterHorizontally).clip(CircleShape).pressable({ onReset(email) }).padding(8.dp),
                        )
                    }
                    if (!firebaseConfigured) {
                        Text(
                            "Firebase ainda não configurado neste build — use o modo demonstração abaixo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
                Text("  ou  ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outline)
            }
            GhostButton("Explorar o campus demo", onDemo, Modifier.fillMaxWidth(), icon = Icons.Filled.Science)
            Text(
                "Demo com dados simulados, chat que responde e eventos ao vivo. Funciona sem internet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}
