package com.unsa.busunsa.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.data.AlertItem
import com.unsa.busunsa.data.AlertType
import com.unsa.busunsa.data.MockData
import com.unsa.busunsa.ui.AppViewModel
import com.unsa.busunsa.ui.components.*
import com.unsa.busunsa.ui.theme.*

@Composable
fun AlertsScreen(vm: AppViewModel, onAlertClick: (Int) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val type = if (tab == 0) AlertType.BUS else AlertType.UNIVERSITY
    val unread = MockData.alerts.count { it.type == AlertType.BUS && it.id !in vm.readAlerts }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Avisos", "Información importante para tu viaje")
        TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mi bus", fontWeight = FontWeight.SemiBold)
                    if (unread > 0) {
                        Spacer(Modifier.width(6.dp))
                        Badge { Text("$unread") }
                    }
                }
            })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Universidad", fontWeight = FontWeight.SemiBold) })
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MockData.alerts.filter { it.type == type }.forEach { AlertCard(it, it.id !in vm.readAlerts, onAlertClick) }
            if (type == AlertType.BUS) {
                TextButton(onClick = {
                    MockData.alerts.forEach { if (it.id !in vm.readAlerts) vm.readAlerts.add(it.id) }
                }, modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
                    Text("Marcar todos como leídos", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AlertCard(alert: AlertItem, unread: Boolean, onClick: (Int) -> Unit) {
    val (icon, tint) = if (alert.isDelay) Icons.Filled.Warning to RedFg else Icons.Filled.Schedule to MaterialTheme.colorScheme.primary
    AppCard(onClick = { onClick(alert.id) }) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (alert.isDelay) RedBg else MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) { Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(alert.title, fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp)
                Text(alert.body, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(alert.time, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Pill("Vibración: ${alert.vibration}", Icons.Filled.Vibration, AmberBg, AmberFg)
            }
            Icon(Icons.Filled.ChevronRight, null)
        }
    }
}
