# Contrato de datos · BusUNSA

Este documento fija **la forma exacta de los datos** que comparten:

- el **simulador en Python**, que escribe en Firebase,
- **Firebase Realtime Database**, que guarda y sincroniza,
- la **app Android**, que lee.

> Regla: si alguien necesita cambiar un campo, lo cambia **aquí primero** y avisa a los otros dos. Lo que no está en este documento no existe.

---

## 1. Estructura en Firebase Realtime Database

URL de la base: `https://busunsa-default-rtdb.firebaseio.com/` (proyecto Firebase `busunsa`).

```json
{
  "buses": {
    "bus08": {
      "rutaId": 1,
      "lat": -16.3989,
      "lng": -71.5369,
      "accuracy": 12.0,
      "velocidad": 22.5,
      "sentido": "hacia_unsa",
      "ingresos": 34,
      "capacidad": 45,
      "enServicio": true,
      "timestamp": 1764900000000
    },
    "bus12": { "...": "mismos campos" }
  }
}
```

Ruta en la base de datos: `/buses/{busId}`. El simulador **sobrescribe** el nodo completo del bus en cada envío (no se guarda historial en Firebase).

## 2. Campos de cada bus

| Campo | Tipo | Unidad / valores | Obligatorio | Descripción |
|---|---|---|---|---|
| *(clave)* `busId` | string | `bus` + 2 dígitos, ej. `bus08` | Sí | Identificador del bus. Es la clave del nodo, no un campo. |
| `rutaId` | int | `1` = Cono Norte, `2` = Cono Sur | Sí | Debe coincidir con `rutaId` del GeoJSON. |
| `lat` | double | grados decimales (WGS84) | Sí | Latitud. En Arequipa ≈ −16.3 a −16.5. |
| `lng` | double | grados decimales (WGS84) | Sí | Longitud. En Arequipa ≈ −71.5 a −71.6. |
| `accuracy` | double | **metros** | Sí | Precisión de la lectura GPS. La app **descarta** lecturas con `accuracy > 50` (RF07). |
| `velocidad` | double | **km/h** | Sí | Velocidad instantánea (informativa). Para el ETA la app no usa este campo: calcula la velocidad promedio con la distancia recorrida entre las lecturas válidas de los **últimos 3 minutos**. |
| `sentido` | string | `"hacia_unsa"` o `"desde_unsa"` | Sí | `hacia_unsa` = salida de la mañana (06:00), de la zona de origen a la UNSA. `desde_unsa` = regreso (13:00, 18:00, 21:00), de la UNSA a la zona de origen. **Cada sentido tiene su propia lista de paraderos** (ver sección 3). |
| `ingresos` | int | conteo ≥ 0 | Sí | Personas que registraron su entrada en este recorrido. **Solo el número**, sin identidad (RNF05). |
| `capacidad` | int | asientos > 0 | Sí | Capacidad del bus. |
| `enServicio` | boolean | `true` / `false` | Sí | `false` cuando el recorrido terminó; la app oculta el bus. |
| `timestamp` | long | **milisegundos** desde 1970 (epoch, UTC) | Sí | Momento de la lectura en el simulador. Sirve para medir la latencia (RNF01 ≤ 10 s). |

### Reglas derivadas (las aplica la app, no se guardan)

- **Aforo** (RF04): `pct = ingresos / capacidad`
  - `pct < 0.50` → `Hay asientos`
  - `0.50 ≤ pct < 0.90` → `Casi lleno`
  - `pct ≥ 0.90` → `Lleno`
- **Lectura obsoleta:** si `ahora − timestamp > 60 000 ms`, la app muestra "Sin señal del bus".
- **Sentido y paradero del estudiante:** en `hacia_unsa` el paradero favorito está *antes* de la UNSA, y en `desde_unsa` está *después*. El ETA usa la lista del archivo que corresponde a `rutaId` + `sentido` y suma los tramos desde el bus hasta ese paradero siguiendo `siguiente`. Si el bus ya pasó el paradero en su sentido actual, la app muestra "Ya pasó".
- **Frecuencia de envío del simulador:** cada **5 s** (deja margen para cumplir RNF01).

## 3. Rutas y paraderos (archivos GeoJSON)

Las rutas **no** van en Firebase: son fijas y viven en archivos del repositorio. **Hay un archivo por ruta y por sentido**, porque el recorrido de regreso no es el de la mañana al revés (tiene otras calles y otros paraderos):

| Archivo | Recorrido | Salidas |
|---|---|---|
| `cono_norte_hacia_unsa.geojson` | Hospital Docente UNSA → … → Área de Ingenierías (14 paraderos) | 06:00 |
| `cono_norte_desde_unsa.geojson` | 3 puntos del campus → … → Puente peatonal de Ciudad de Dios (15 paraderos) | 13:00, 18:00, 21:00 |
| `cono_sur_hacia_unsa.geojson` | Cruce del Penal de Socabaya → … → Área de Ingenierías (13 paraderos) | 06:00 |
| `cono_sur_desde_unsa.geojson` | 3 puntos del campus → … → Cruce del Penal de Socabaya (20 paraderos) | 18:00, 21:00 (**sin salida de 13:00**) |

Ubicación: `rutas/` en la raíz del repo (para el simulador en Python) y una copia en `app/src/main/assets/rutas/` (para la app).

Cada archivo es un `FeatureCollection` con **un** `LineString` (`tipo = "recorrido"`, el trazado) y **varios** `Point` (`tipo = "paradero"`, los nodos de la lista doblemente enlazada de ese sentido). Cada sentido es **su propia lista**: el bus siempre avanza con `siguiente`, de `orden = 1` al último.

| Propiedad | En | Tipo | Ejemplo |
|---|---|---|---|
| `tipo` | ambos | string | `"recorrido"` / `"paradero"` |
| `rutaId` | ambos | int | `1` |
| `sentido` | ambos | string | `"hacia_unsa"` / `"desde_unsa"` (igual al campo del bus) |
| `nombre` | ambos | string | `"Av. Venezuela"` |
| `color` | recorrido | string hex | `"#7A0C0F"` |
| `salidas` | recorrido | lista de `H:mm` | `["13:00","18:00","21:00"]` |
| `orden` | paradero | int (1, 2, 3…) | `4`: posición en la lista de ese sentido |
| `campus` | paradero | boolean | `true` en los 3 puntos del campus del regreso (Biomédicas → Sociales → Ingenierías); el bus pasa por ellos en ese orden antes de salir a la calle |

No se guarda hora por paradero: las horas intermedias las calcula el ETA. Las propiedades `stroke`, `stroke-width` y `marker-color` solo sirven para que geojson.io pinte la ruta; la app y el simulador las ignoran.

> ⚠️ **GeoJSON guarda las coordenadas como `[longitud, latitud]`**, al revés que osmdroid (`GeoPoint(lat, lng)`) y que este contrato (`lat`, `lng`). Conviértanlas al leer el archivo.

## 4. Ejemplo de escritura desde Python

```python
from firebase_admin import db
import time

db.reference("buses/bus08").set({
    "rutaId": 1,
    "lat": -16.3989, "lng": -71.5369,
    "accuracy": 12.0,
    "velocidad": 22.5,
    "sentido": "hacia_unsa",
    "ingresos": 34, "capacidad": 45,
    "enServicio": True,
    "timestamp": int(time.time() * 1000),
})
```

## 5. Reglas de seguridad sugeridas (Firebase)

Para el prototipo: lectura pública y escritura solo para el simulador (cuenta de servicio de `firebase-admin`, que ignora estas reglas).

```json
{
  "rules": {
    "buses": { ".read": true, ".write": false }
  }
}
```
