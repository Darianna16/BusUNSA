"""Error del ETA de BusUNSA a partir de los CSV del simulador.

Reproduce en Python el mismo cálculo que hace la app (domain/Bus.kt +
ui/estado/EstadoBus.kt) y lo compara con la hora real de llegada a cada
paradero que guarda el simulador.

Uso (desde la raíz del repo):
    python simulador/analizar_eta.py simulador/logs/*.csv

Para cada lectura válida (precisión <= 50 m) y para cada paradero que el bus
todavía no alcanza, calcula:
    ETA de la app   = ceil(distancia restante / velocidad promedio / 60)  [min]
    tiempo real     = (hora de llegada al paradero - hora de la lectura) / 60  [min]
    error           = ETA - tiempo real   (positivo: la app sobreestima)
"""
import csv
import glob
import math
import statistics
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from simulador import cargar_ruta, haversine_m  # noqa: E402

# Mismas constantes que domain/Bus.kt y FiltroUbicacion
RADIO_PARADERO_M = 40.0
VENTANA_MS = 180_000         # velocidad promedio de los últimos 3 minutos
VENTANA_LECTURAS = 40
VELOCIDAD_MINIMA_MPS = 1.0
VELOCIDAD_RESPALDO_MPS = 5.0
PRECISION_MAXIMA_M = 50.0
HORIZONTES = [(0, 5), (5, 10), (10, 20), (20, 10_000)]


def ruta_desde_nombre(nombre):
    # bus08_cono_norte_hacia_unsa_20261207_173632.csv
    partes = Path(nombre).stem.split("_")
    return f"{partes[1]}_{partes[2]}", f"{partes[3]}_{partes[4]}"


def leer_csv(ruta_csv):
    posiciones, llegadas = [], {}
    with open(ruta_csv, encoding="utf-8") as f:
        for fila in csv.DictReader(f):
            t = int(fila["timestamp_ms"])
            if fila["evento"] == "llegada":
                llegadas.setdefault(fila["paradero"], t)
            elif fila["evento"] == "posicion":
                posiciones.append({"t": t, "metros": float(fila["metros"]),
                                   "lat": float(fila["lat"]), "lng": float(fila["lng"]),
                                   "acc": float(fila["accuracy"])})
    return posiciones, llegadas


def velocidad_promedio(ventana):
    if len(ventana) < 2:
        return None
    metros = sum(haversine_m((a["lat"], a["lng"]), (b["lat"], b["lng"]))
                 for a, b in zip(ventana, ventana[1:]))
    seg = (ventana[-1]["t"] - ventana[0]["t"]) / 1000
    return metros / seg if seg > 0 else None


def eta_app(paraderos, ventana, progreso, destino_idx):
    """Mismo flujo que calcularEstadoBus + Bus.calcularETA. Devuelve minutos o None."""
    pos = ventana[-1]
    p_pos = (pos["lat"], pos["lng"])
    # 1) paraderos ya pasados según el trazado
    ultimo = -1
    for i, par in enumerate(paraderos):
        if par["metros"] < progreso:
            ultimo = i
        else:
            break
    # 2) las lecturas reales también marcan llegada con la geocerca de 40 m
    for lec in ventana:
        sig = ultimo + 1
        if sig < len(paraderos) and haversine_m(paraderos[sig]["punto"], (lec["lat"], lec["lng"])) <= RADIO_PARADERO_M:
            ultimo = sig
    destino = paraderos[destino_idx]
    if haversine_m(destino["punto"], p_pos) <= RADIO_PARADERO_M:
        return 0
    sig = ultimo + 1
    if sig > destino_idx or sig >= len(paraderos):
        return None                                   # "ya pasó"
    restante = haversine_m(paraderos[sig]["punto"], p_pos)
    for a in range(sig, destino_idx):
        restante += haversine_m(paraderos[a]["punto"], paraderos[a + 1]["punto"])
    v = velocidad_promedio(ventana) or VELOCIDAD_RESPALDO_MPS
    if v < VELOCIDAD_MINIMA_MPS:
        v = VELOCIDAD_RESPALDO_MPS
    return math.ceil(restante / v / 60)


def analizar(ruta_csv):
    ruta, sentido = ruta_desde_nombre(ruta_csv)
    _, _, paraderos = cargar_ruta(ruta, sentido)
    posiciones, llegadas = leer_csv(ruta_csv)
    errores = []          # (horizonte_real_min, error_min)
    ventana = []
    for pos in posiciones:
        if pos["acc"] > PRECISION_MAXIMA_M:
            continue                                  # RF07: la app la descarta
        ventana.append(pos)
        ventana = [v for v in ventana if pos["t"] - v["t"] <= VENTANA_MS][-VENTANA_LECTURAS:]
        for k, par in enumerate(paraderos):
            t_llegada = llegadas.get(par["nombre"])
            if t_llegada is None or t_llegada <= pos["t"]:
                continue                              # ya llegó (o nunca llegó)
            eta = eta_app(paraderos, ventana, pos["metros"], k)
            if eta is None:
                continue
            real = (t_llegada - pos["t"]) / 60000
            errores.append((real, eta - real))
    return f"{ruta} {sentido}", errores


def resumen(nombre, errores):
    e = [x for _, x in errores]
    mae = statistics.mean(abs(x) for x in e)
    sesgo = statistics.mean(e)
    dentro2 = 100 * sum(1 for x in e if abs(x) <= 2) / len(e)
    print(f"{nombre:28s} n={len(e):5d}  MAE={mae:5.2f} min  sesgo={sesgo:+5.2f} min  |error|<=2 min: {dentro2:5.1f} %")
    return mae, sesgo, dentro2


def main():
    archivos = sorted({f for patron in sys.argv[1:] for f in glob.glob(patron)})
    if not archivos:
        print(__doc__)
        sys.exit(1)
    todos = []
    print("Por ruta:")
    for a in archivos:
        try:
            nombre, err = analizar(a)
        except Exception as ex:          # CSV incompleto o de otra versión
            print(f"  {Path(a).name}: se omite ({ex})")
            continue
        if err:
            resumen(nombre, err)
            todos += err
    if not todos:
        sys.exit("Sin datos.")
    print("\nTotal:")
    mae, sesgo, dentro2 = resumen("todas las rutas", todos)
    print("\nPor horizonte (tiempo real que faltaba):")
    for lo, hi in HORIZONTES:
        sub = [(r, x) for r, x in todos if lo <= r < hi]
        if sub:
            etiqueta = f"{lo}-{hi} min" if hi < 10_000 else f"más de {lo} min"
            resumen(etiqueta, sub)
    print(f"\nTexto sugerido: en {len(todos)} estimaciones sobre las cuatro rutas, el error absoluto "
          f"medio del ETA fue de {mae:.1f} min (sesgo {sesgo:+.1f} min) y el {dentro2:.0f} % "
          f"de las estimaciones tuvo un error de 2 minutos o menos.")


if __name__ == "__main__":
    main()
