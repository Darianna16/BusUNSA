package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.unsa.busunsa.data.repo.Sentido
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.theme.*

@Composable
fun ProfileScreen(
    vm: AppViewModel,
    onAccessibility: () -> Unit,
    onHelp: () -> Unit,
    onEditRoute: () -> Unit,
    onLogout: () -> Unit
) {
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    val route = vm.ruta(vm.favoriteRouteId, Sentido.HACIA_UNSA) ?: vm.rutas.first()
    val initials = vm.userName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().toString() }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Perfil")
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tarjeta azul del usuario
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primary).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sobrePrimario = MaterialTheme.colorScheme.onPrimary
                Box(
                    Modifier.size(46.dp).clip(CircleShape).background(sobrePrimario).clearAndSetSemantics { },
                    contentAlignment = Alignment.Center
                ) {
                    // Decorativo (el nombre está al lado): tamaño fijo para que quepa en el círculo.
                    val tam = with(LocalDensity.current) { 18.dp.toSp() }
                    Text(initials, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = tam, lineHeight = tam)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(vm.userName, color = sobrePrimario, fontWeight = FontWeight.Bold)
                    Text(vm.userEmail.ifBlank { "correo@unsa.edu.pe" }, color = sobrePrimario, fontSize = 12.sp)
                    Text(vm.userCareer, color = sobrePrimario, fontSize = 12.sp)
                }
            }
            // Mi ruta y paradero
            AppCard {
                Text("MI RUTA Y PARADERO", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BusBadge(route.rutaId, Color(route.colorArgb), size = 30.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Ruta ${route.rutaId} · ${route.nombre}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = onEditRoute) { Icon(Icons.Filled.Edit, "Editar ruta", Modifier.size(18.dp)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.StarBorder, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Subes en ${vm.favoriteStopHacia}", fontSize = 13.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.StarBorder, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Bajas en ${vm.favoriteStopDesde}", fontSize = 13.sp)
                }
            }
            SwitchRow("Abrir directo en mi paradero", "Verás tu bus al abrir la app", vm.openAtStop) { vm.openAtStop = it }

            SectionLabel("CONFIGURACIÓN")
            ClickRow(Icons.Filled.TextFields, "Accesibilidad", "Tamaño de texto, voz y vibración", onAccessibility)
            SwitchRow("Modo oscuro", null, vm.darkMode) { vm.darkMode = it }
            SwitchRow("Alto contraste en el mapa", null, vm.highContrast) { vm.highContrast = it }

            SectionLabel("AYUDA")
            ClickRow(Icons.Filled.Help, "Tutorial corto y preguntas frecuentes", "Aprende a usar BusUNSA", onHelp)
            // (El perfil del conductor no se incluye en esta versión.)

            OutlineButton(
                "Cerrar sesión", onClick = { confirmLogout = true },
                icon = Icons.AutoMirrored.Filled.Logout, color = ColoresEstado.rojo
            )
        }
    }

    if (confirmLogout) {
        Dialog(onDismissRequest = { confirmLogout = false }) {
            Column(
                Modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(RedBg), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = RedFg)
                }
                Spacer(Modifier.height(12.dp))
                Text("¿Cerrar sesión?", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tendrás que ingresar tu correo institucional nuevamente.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { confirmLogout = false; onLogout() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RedFg, contentColor = Color.White)
                ) { Text("Sí, cerrar sesión", fontWeight = FontWeight.SemiBold) }
                Spacer(Modifier.height(8.dp))
                OutlineButton("Cancelar", onClick = { confirmLogout = false })
            }
        }
    }
}

/**
 * Fila con switch: se puede tocar en CUALQUIER parte (objetivo grande, WCAG 2.5.8) y TalkBack la lee
 * como un solo elemento: "Alto contraste, Bordes y mapa más definidos, interruptor, activado".
 */
@Composable
fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    AppCard(
        modifier = Modifier.fillMaxWidth().toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        contentPadding = 12.dp
    ) {
        Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                if (subtitle != null) Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = checked, onCheckedChange = null) // null: el toque lo maneja toda la fila
        }
    }
}

@Composable
private fun ClickRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    AppCard(onClick = onClick, contentPadding = 12.dp) {
        Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, null)
        }
    }
}
