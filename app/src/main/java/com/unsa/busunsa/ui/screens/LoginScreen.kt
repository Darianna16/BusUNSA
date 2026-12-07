package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.BrandLogo
import com.unsa.busunsa.ui.components.PrimaryButton
import com.unsa.busunsa.ui.theme.Maroon
import com.unsa.busunsa.ui.theme.RedBg
import com.unsa.busunsa.ui.theme.RedFg

private const val MENSAJE_ERROR = "El correo debe terminar en @unsa.edu.pe. Ejemplo: 2023123@unsa.edu.pe"

@Composable
fun LoginScreen(vm: AppViewModel, onLoggedIn: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var showError by rememberSaveable { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(18.dp)
    val entrar = {
        if (vm.isValidEmail(email)) {
            vm.userEmail = email.trim()
            onLoggedIn()
        } else showError = true
    }

    // Con scroll y sin alturas fijas: funciona en horizontal y con texto al 200 %.
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        // Cabecera guinda
        Column(Modifier.fillMaxWidth().background(Maroon).padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 64.dp)) {
            BrandLogo(size = 22f)
            Spacer(Modifier.height(6.dp))
            Text("Tu bus, a tiempo y sin sorpresas", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
        }

        // Tarjeta de login (se monta un poco sobre la cabecera)
        Column(
            Modifier.offset(y = (-40).dp).padding(horizontal = 20.dp)
                .widthIn(max = 560.dp).align(Alignment.CenterHorizontally).fillMaxWidth()
                .shadow(6.dp, cardShape)
                .background(MaterialTheme.colorScheme.surface, cardShape).padding(20.dp)
        ) {
            Text("Iniciar sesión", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            Text("Solo para la comunidad UNSA", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; showError = false },
                // WCAG 3.3.1: el campo queda marcado con error y TalkBack lee el motivo.
                modifier = Modifier.fillMaxWidth().semantics { if (showError) error(MENSAJE_ERROR) },
                label = { Text("Correo institucional") },
                placeholder = { Text("2023123@unsa.edu.pe") },
                leadingIcon = { Icon(Icons.Filled.Email, null) },
                singleLine = true,
                isError = showError,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { entrar() })
            )
            Spacer(Modifier.height(4.dp))
            Text("Ejemplo: 2023123@unsa.edu.pe", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (showError) {
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().background(RedBg, RoundedCornerShape(10.dp))
                        .border(1.dp, RedFg.copy(alpha = 0.5f), RoundedCornerShape(10.dp)).padding(10.dp)
                        .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Assertive }
                ) {
                    Icon(Icons.Filled.Warning, null, tint = RedFg, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Error: $MENSAJE_ERROR", color = RedFg, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Iniciar sesión", onClick = entrar)
        }

        Row(
            Modifier.align(Alignment.CenterHorizontally).padding(bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Check, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            Text("Tu información está protegida", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
