package com.unsa.busunsa.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Diálogo de la app que respeta el tamaño de texto elegido (WCAG 1.4.4).
 *
 * Un [Dialog] se dibuja en OTRA ventana: su ComposeView vuelve a poner LocalDensity con la densidad del
 * sistema, así que pierde el `density.fontScale * textScale` que aplica BusUNSATheme. Aquí se lee la
 * densidad ya escalada ANTES de abrir el diálogo y se vuelve a proveer dentro de él.
 *
 * El contenido va en una columna con scroll: con letra al 200 % o en horizontal, nada queda cortado.
 * Usa SIEMPRE este componente (y no Dialog/AlertDialog directamente) para cualquier diálogo nuevo.
 */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable ColumnScope.() -> Unit
) {
    val densidadApp = LocalDensity.current
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        CompositionLocalProvider(LocalDensity provides densidadApp) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}
