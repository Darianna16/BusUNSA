package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.data.AlertType
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.theme.*

@Composable
fun AlertDetailScreen(alertId: Int, onBack: () -> Unit, onShowMap: () -> Unit) {
    val alert = MockData.alert(alertId)
    val origin = if (alert.type == AlertType.BUS) "MI BUS" else "UNIVERSIDAD"
    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Detalle del aviso", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            AppCard {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (alert.isDelay) RedBg else MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (alert.isDelay) Icons.Filled.Warning else Icons.Filled.Schedule, null,
                        tint = if (alert.isDelay) RedFg else MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("$origin · ${alert.time.uppercase()}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(alert.title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(alert.body, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                InfoBanner("Vibración: ${alert.vibration}", null, Icons.Filled.Vibration, AmberBg, AmberFg)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Este aviso también se muestra en pantalla. La información no depende del sonido.",
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer).padding(12.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            // Dentro del scroll (no fijo abajo): en horizontal o con letra grande deja espacio al aviso.
            Spacer(Modifier.height(16.dp))
            PrimaryButton("Ver bus en el mapa", onShowMap, icon = Icons.Filled.Map)
        }
    }
}
