package com.unsa.busunsa.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unsa.busunsa.data.Occupancy
import com.unsa.busunsa.ui.theme.*

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    contentPadding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun Pill(text: String, icon: ImageVector?, bg: Color, fg: Color) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier.clip(shape).background(bg).border(1.dp, fg.copy(alpha = 0.4f), shape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(12.dp), tint = fg)
            Spacer(Modifier.width(4.dp))
        }
        Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Texto completo que lee TalkBack para un nivel de aforo, ej. "Aforo: casi lleno". */
fun descripcionAforo(occ: Occupancy): String = "Aforo: ${occ.label.lowercase()}"

/**
 * Aforo con ÍCONO + TEXTO + color (WCAG 1.4.1: nunca solo el color).
 * Los colores del chip son fijos (fondo claro) y dan ≥ 5,3:1 también en modo oscuro.
 */
@Composable
fun OccupancyChip(occ: Occupancy, modifier: Modifier = Modifier) {
    // Solo se lee "Aforo: …" una vez: el texto del Pill no se suma a la descripción.
    Box(modifier.clearAndSetSemantics { contentDescription = descripcionAforo(occ) }) {
        when (occ) {
            Occupancy.SEATS -> Pill(occ.label, Icons.Filled.Check, GreenBg, GreenFg)
            Occupancy.ALMOST -> Pill(occ.label, Icons.Filled.Warning, AmberBg, AmberFg)
            Occupancy.FULL -> Pill(occ.label, Icons.Filled.Close, RedBg, RedFg)
        }
    }
}

/**
 * Círculo con el número de ruta. Es decorativo para TalkBack (el número ya está en el texto de al lado),
 * y su número no crece con el tamaño de texto para que siempre quepa en el círculo.
 */
@Composable
fun BusBadge(number: Int, color: Color, size: Dp = 44.dp) {
    val fontSize = with(LocalDensity.current) { (size * 0.4f).toSp() }
    Box(
        Modifier.size(size).clip(CircleShape).background(color)
            .border(3.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center
    ) {
        Text("$number", color = Color.White, fontWeight = FontWeight.Bold, fontSize = fontSize, lineHeight = fontSize)
    }
}

@Composable
fun InfoBanner(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    bg: Color = GreenBg,
    fg: Color = GreenFg,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(bg).border(1.dp, fg.copy(alpha = 0.3f), shape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            if (subtitle != null) Text(subtitle, color = fg, fontSize = 12.sp)
        }
    }
}

@Composable
fun BrandLogo(size: Float = 22f, color: Color = Color.White) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.DirectionsBus, null, tint = color, modifier = Modifier.size((size + 2).dp))
        Spacer(Modifier.width(8.dp))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Normal)) { append("Bus") }
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("UNSA") }
            },
            color = color, fontSize = size.sp
        )
    }
}

@Composable
fun ScreenTopBar(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = if (onBack != null) 4.dp else 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
            }
            Column(Modifier.weight(1f).semantics { heading() }) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                if (subtitle != null) {
                    Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun OutlineButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null,
    color: Color = MaterialTheme.colorScheme.primary
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, color),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color)
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp).semantics { heading() }
    )
}

@Composable
fun AppBottomBar(selected: Int, alertBadge: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        "Mapa" to Icons.Filled.Map,
        "Rutas" to Icons.Filled.SwapHoriz,
        "Avisos" to Icons.Filled.Notifications,
        "Perfil" to Icons.Filled.Person
    )
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        items.forEachIndexed { i, (label, icon) ->
            NavigationBarItem(
                selected = selected == i,
                onClick = { onSelect(i) },
                // Material 3 limpia la semántica del ícono cuando hay label, así que el conteo del Badge no
                // llega a TalkBack: lo ponemos en la propia pestaña ("Avisos, 2 sin leer, tab 3 of 4").
                modifier = if (i == 2 && alertBadge > 0) Modifier.semantics {
                    stateDescription = if (alertBadge == 1) "1 sin leer" else "$alertBadge sin leer"
                } else Modifier,
                // El ícono es decorativo: la etiqueta de texto ya dice "Mapa", "Rutas"...
                icon = {
                    if (i == 2 && alertBadge > 0) {
                        BadgedBox(badge = {
                            Badge(Modifier.semantics { contentDescription = "$alertBadge sin leer" }) { Text("$alertBadge") }
                        }) { Icon(icon, null) }
                    } else Icon(icon, null)
                },
                label = { Text(label, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}
