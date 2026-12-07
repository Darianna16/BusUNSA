package com.unsa.busunsa.data

/**
 * Avisos de ejemplo (no forman parte del contrato JSON).
 * Las rutas salen de assets/rutas/ (GeoJSON) y los buses del BusRepository.
 */
object MockData {
    val alerts = listOf(
        AlertItem(
            1, AlertType.BUS, "Tu bus está a 5 min de tu paradero",
            "La Ruta 1 llegará a Av. Venezuela aproximadamente a las 7:35.",
            "Ahora", "2 pulsos cortos"
        ),
        AlertItem(
            2, AlertType.BUS, "Ruta 2 con retraso de 10 min",
            "El tráfico está lento en la Av. Dolores.",
            "Hace 8 min", "1 pulso largo", isDelay = true
        ),
        AlertItem(
            3, AlertType.UNIVERSITY, "Servicio especial por feriado",
            "El sábado el servicio funcionará con horario reducido de 7:00 a 14:00.",
            "Ayer", "1 pulso corto"
        ),
        AlertItem(
            4, AlertType.UNIVERSITY, "Nuevo paradero en Área de Ingenierías",
            "Desde la próxima semana la Ruta 1 tendrá parada frente a Ingenierías.",
            "Hace 2 días", "1 pulso corto"
        )
    )

    fun alert(id: Int) = alerts.first { it.id == id }
}
