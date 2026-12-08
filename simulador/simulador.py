"""
Simulador de GPS de BusUNSA.

Recorre una ruta GeoJSON de la carpeta `rutas/` y publica la posicion del bus
en Firebase Realtime Database siguiendo docs/CONTRATO_JSON.md.

Ejemplos (desde la raiz del repo):
    python simulador/simulador.py --ruta cono_norte --sentido hacia_unsa
    python simulador/simulador.py --ruta cono_sur --sentido desde_unsa --bus bus12 --acelerar 10
    python simulador/simulador.py --ruta cono_norte --sentido hacia_unsa --sin-firebase   # solo imprime
    python simulador/simulador.py --ruta cono_norte --sentido hacia_unsa --sin-firebase --reloj-simulado  # CSV en segundos

Detener con Ctrl+C: el bus se marca como fuera de servicio antes de salir.
"""

import argparse
import csv
import json
import math
import random
import sys
import time
from datetime import datetime
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
URL_POR_DEFECTO = "https://busunsa-default-rtdb.firebaseio.com/"
RADIO_TIERRA_M = 6_371_000


# ---------------------------------------------------------------- geometria

def haversine_m(a, b):
    """Distancia en metros entre dos puntos (lat, lng)."""
    lat1, lng1 = map(math.radians, a)
    lat2, lng2 = map(math.radians, b)
    h = (math.sin((lat2 - lat1) / 2) ** 2
         + math.cos(lat1) * math.cos(lat2) * math.sin((lng2 - lng1) / 2) ** 2)
    return 2 * RADIO_TIERRA_M * math.asin(math.sqrt(h))


class Recorrido:
    """LineString de la ruta con distancias acumuladas, para ubicar al bus por metros recorridos."""

    def __init__(self, puntos):
        self.puntos = puntos                      # lista de (lat, lng)
        self.acum = [0.0]
        for a, b in zip(puntos, puntos[1:]):
            self.acum.append(self.acum[-1] + haversine_m(a, b))
        self.largo = self.acum[-1]

    def punto_en(self, metros):
        """Posicion (lat, lng) despues de recorrer `metros` desde el inicio."""
        metros = max(0.0, min(metros, self.largo))
        for i in range(1, len(self.acum)):
            if metros <= self.acum[i]:
                tramo = self.acum[i] - self.acum[i - 1]
                t = 0.0 if tramo == 0 else (metros - self.acum[i - 1]) / tramo
                (la1, ln1), (la2, ln2) = self.puntos[i - 1], self.puntos[i]
                return la1 + (la2 - la1) * t, ln1 + (ln2 - ln1) * t
        return self.puntos[-1]

    def metros_de(self, punto, desde=0.0):
        """Metros desde el inicio hasta el punto de la linea mas cercano a `punto` (proyeccion).
        Solo busca a partir de `desde` metros, porque la linea puede pasar dos veces cerca del mismo lugar."""
        mejor, mejor_d = desde, float("inf")
        lat0 = math.radians(punto[0])
        for i in range(1, len(self.puntos)):
            (la1, ln1), (la2, ln2) = self.puntos[i - 1], self.puntos[i]
            # proyeccion en un plano local (suficiente para distancias cortas)
            ax, ay = ln1 * math.cos(lat0), la1
            bx, by = ln2 * math.cos(lat0), la2
            px, py = punto[1] * math.cos(lat0), punto[0]
            dx, dy = bx - ax, by - ay
            l2 = dx * dx + dy * dy
            t = 0.0 if l2 == 0 else max(0.0, min(1.0, ((px - ax) * dx + (py - ay) * dy) / l2))
            q = (la1 + (la2 - la1) * t, ln1 + (ln2 - ln1) * t)
            d = haversine_m(q, punto)
            pos = self.acum[i - 1] + (self.acum[i] - self.acum[i - 1]) * t
            if pos < desde:
                continue
            if d < mejor_d:
                mejor_d = d
                mejor = pos
        return mejor


def cargar_ruta(ruta, sentido):
    archivo = RAIZ / "rutas" / f"{ruta}_{sentido}.geojson"
    if not archivo.exists():
        sys.exit(f"No existe {archivo}")
    datos = json.loads(archivo.read_text(encoding="utf-8"))
    linea, paraderos, rutaId = None, [], None
    for f in datos["features"]:
        p = f["properties"]
        if p.get("tipo") == "recorrido":
            # GeoJSON guarda [lng, lat]; aqui se usa (lat, lng)
            linea = [(c[1], c[0]) for c in f["geometry"]["coordinates"]]
            rutaId = p["rutaId"]
        elif p.get("tipo") == "paradero":
            lng, lat = f["geometry"]["coordinates"]
            paraderos.append({"orden": p["orden"], "nombre": p["nombre"],
                              "campus": p.get("campus", False), "punto": (lat, lng)})
    if linea is None:
        sys.exit(f"{archivo.name} no tiene un LineString con tipo = recorrido")
    recorrido = Recorrido(linea)
    paraderos.sort(key=lambda x: x["orden"])
    anterior = 0.0
    for par in paraderos:
        par["metros"] = recorrido.metros_de(par["punto"], anterior)
        anterior = par["metros"]
    return rutaId, recorrido, paraderos


# ---------------------------------------------------------------- simulacion

def con_ruido_gps(lat, lng, accuracy_m):
    """Desplaza la posicion al azar segun la precision, como un GPS real."""
    d = random.gauss(0, accuracy_m / 2)
    ang = random.uniform(0, 2 * math.pi)
    dlat = (d * math.cos(ang)) / RADIO_TIERRA_M
    dlng = (d * math.sin(ang)) / (RADIO_TIERRA_M * math.cos(math.radians(lat)))
    return lat + math.degrees(dlat), lng + math.degrees(dlng)


def main():
    ap = argparse.ArgumentParser(description="Simulador de GPS de BusUNSA")
    ap.add_argument("--ruta", choices=["cono_norte", "cono_sur"], required=True)
    ap.add_argument("--sentido", choices=["hacia_unsa", "desde_unsa"], required=True)
    ap.add_argument("--bus", default=None, help="busId (por defecto bus08 en norte, bus12 en sur)")
    ap.add_argument("--intervalo", type=float, default=5.0, help="segundos reales entre envios (contrato: 5)")
    ap.add_argument("--acelerar", type=float, default=1.0, help="factor de tiempo; 10 = el viaje dura 10 veces menos")
    ap.add_argument("--capacidad", type=int, default=45)
    ap.add_argument("--vel-min", type=float, default=15.0, help="km/h")
    ap.add_argument("--vel-max", type=float, default=30.0, help="km/h")
    ap.add_argument("--prob-error", type=float, default=0.10, help="proporcion de lecturas con accuracy > 50 m")
    ap.add_argument("--semilla", type=int, default=None, help="para repetir exactamente la misma simulacion")
    ap.add_argument("--cred", default=str(RAIZ / "simulador" / "serviceAccount.json"))
    ap.add_argument("--url", default=URL_POR_DEFECTO)
    ap.add_argument("--sin-firebase", action="store_true", help="no escribe en Firebase, solo imprime")
    ap.add_argument("--reloj-simulado", action="store_true",
                    help="sin esperar: las horas del CSV avanzan con el tiempo simulado (requiere --sin-firebase). "
                         "Una ruta completa termina en segundos y sirve para medir el error del ETA")
    args = ap.parse_args()

    if args.semilla is not None:
        random.seed(args.semilla)
    bus_id = args.bus or ("bus08" if args.ruta == "cono_norte" else "bus12")
    ruta_id, recorrido, paraderos = cargar_ruta(args.ruta, args.sentido)

    ref = None
    if not args.sin_firebase:
        try:
            import firebase_admin
            from firebase_admin import credentials, db
        except ImportError:
            sys.exit("Falta firebase-admin: pip install -r simulador/requirements.txt")
        if not Path(args.cred).exists():
            sys.exit(f"No encuentro la clave en {args.cred} (ver paso 2 de la guia)")
        firebase_admin.initialize_app(credentials.Certificate(args.cred), {"databaseURL": args.url})
        ref = db.reference(f"buses/{bus_id}")

    # registro CSV: sirve para comparar el ETA predicho con la llegada real (Tabla III)
    carpeta_logs = RAIZ / "simulador" / "logs"
    carpeta_logs.mkdir(exist_ok=True)
    log_path = carpeta_logs / f"{bus_id}_{args.ruta}_{args.sentido}_{datetime.now():%Y%m%d_%H%M%S_%f}.csv"
    log = open(log_path, "w", newline="", encoding="utf-8")
    escritor = csv.writer(log)
    escritor.writerow(["timestamp_ms", "evento", "metros", "lat", "lng", "accuracy", "velocidad", "ingresos", "paradero"])

    print(f"{bus_id} | {args.ruta} {args.sentido} | {recorrido.largo / 1000:.2f} km | "
          f"{len(paraderos)} paraderos | x{args.acelerar} | {'SIN Firebase' if ref is None else args.url}")
    print(f"Registro: {log_path.relative_to(RAIZ)}\n")

    if args.reloj_simulado and not args.sin_firebase:
        sys.exit("--reloj-simulado solo se puede usar con --sin-firebase")
    if args.reloj_simulado and args.acelerar != 1.0:
        sys.exit("--reloj-simulado ya no espera; no lo combines con --acelerar")
    reloj = {"t": time.time()}      # segundos; con --reloj-simulado avanza con dt simulado

    def ahora_ms():
        return int((reloj["t"] if args.reloj_simulado else time.time()) * 1000)

    metros = 0.0
    velocidad = random.uniform(args.vel_min, args.vel_max)
    ingresos = 0
    siguiente = 0                 # indice del proximo paradero
    espera_s = 0.0                # segundos simulados que le quedan detenido en un paradero

    def publicar(lat, lng, accuracy, vel, en_servicio):
        datos = {
            "rutaId": ruta_id,
            "lat": round(lat, 6), "lng": round(lng, 6),
            "accuracy": round(accuracy, 1),
            "velocidad": round(vel, 1),
            "sentido": args.sentido,
            "ingresos": ingresos,
            "capacidad": args.capacidad,
            "enServicio": en_servicio,
            "timestamp": ahora_ms(),
        }
        if ref is not None:
            ref.set(datos)
        return datos

    def llegar_a(par):
        nonlocal ingresos, espera_s
        if par["campus"]:
            suben = random.randint(8, 18)        # en el campus sube la mayoria
        elif args.sentido == "hacia_unsa":
            suben = random.randint(0, 7)
        else:
            suben = random.randint(0, 2)         # de regreso casi nadie sube
        ingresos = min(args.capacidad, ingresos + suben)
        espera_s = random.uniform(20, 45)
        lat, lng = par["punto"]
        escritor.writerow([ahora_ms(), "llegada", round(par["metros"]), lat, lng, "", 0, ingresos, par["nombre"]])
        log.flush()
        print(f"  >> {par['orden']:>2}. {par['nombre']}  (+{suben}, {ingresos}/{args.capacidad})")

    try:
        while True:
            dt = args.intervalo * args.acelerar        # segundos simulados de este paso
            reloj["t"] += dt

            if espera_s > 0:
                espera_s -= dt
                vel_envio = 0.0
            else:
                # la velocidad cambia poco a poco, como en el trafico real
                velocidad += random.uniform(-4, 4)
                velocidad = max(args.vel_min, min(args.vel_max, velocidad))
                avance = velocidad / 3.6 * dt
                limite = paraderos[siguiente]["metros"] if siguiente < len(paraderos) else recorrido.largo
                if metros + avance >= limite and siguiente < len(paraderos):
                    metros = limite
                    llegar_a(paraderos[siguiente])
                    siguiente += 1
                else:
                    metros = min(metros + avance, recorrido.largo)
                vel_envio = velocidad

            lat, lng = recorrido.punto_en(metros)
            if random.random() < args.prob_error:
                accuracy = random.uniform(60, 120)      # lectura mala: la app debe descartarla (RF07)
            else:
                accuracy = random.uniform(4, 20)
            lat_r, lng_r = con_ruido_gps(lat, lng, accuracy)
            datos = publicar(lat_r, lng_r, accuracy, vel_envio, True)
            escritor.writerow([datos["timestamp"], "posicion", round(metros), datos["lat"], datos["lng"],
                               datos["accuracy"], datos["velocidad"], ingresos, ""])
            if not args.reloj_simulado:
                print(f"{datetime.now():%H:%M:%S}  {metros / 1000:6.2f}/{recorrido.largo / 1000:.2f} km  "
                      f"{vel_envio:4.1f} km/h  acc {accuracy:5.1f} m{'  (mala)' if accuracy > 50 else ''}")

            if metros >= recorrido.largo and siguiente >= len(paraderos) and espera_s <= 0:
                print("\nFin del recorrido.")
                break
            if not args.reloj_simulado:
                time.sleep(args.intervalo)
    except KeyboardInterrupt:
        print("\nDetenido por el usuario.")
    finally:
        lat, lng = recorrido.punto_en(metros)
        publicar(lat, lng, 10.0, 0.0, False)          # enServicio = false: la app oculta el bus
        log.close()
        print(f"{bus_id} marcado fuera de servicio. Registro guardado en {log_path.relative_to(RAIZ)}")


if __name__ == "__main__":
    main()
