"""Analiza la latencia (RNF01 / CP11) a partir del Logcat de la app.

Uso:
  1. En Android Studio > Logcat, filtra por la etiqueta  BusUNSA_LAT
  2. Selecciona todas las líneas (Ctrl+A), cópialas y guárdalas en un .txt
     (por ejemplo simulador/logs/latencia.txt)
  3. python simulador/analizar.py simulador/logs/latencia.txt

Cada línea útil tiene la forma:
  ... LATENCIA,busId,timestamp_envio_ms,recibido_ms,latencia_ms
La primera lectura de cada bus se descarta: al abrir la app, Firebase entrega
el último valor guardado, que puede tener minutos de antigüedad. También se
descartan los primeros 60 s (arranque de la app y conexión a Firebase).

Si hay latencias negativas, el reloj del dispositivo y el de la PC difieren.
Se estima ese desfase como la latencia mínima y se informa también la latencia
corregida (latencia - desfase), que es una cota superior de la latencia real.
"""
import re
import statistics
import sys

LIMITE_MS = 10_000          # RNF01: 10 segundos
ARRANQUE_MS = 60_000        # se ignoran los primeros 60 s
PATRON = re.compile(r"LATENCIA,([^,]+),(\d+),(\d+),(-?\d+)")


def leer(ruta):
    vistos, lecturas = set(), []
    with open(ruta, encoding="utf-8", errors="ignore") as f:
        for linea in f:
            m = PATRON.search(linea)
            if not m:
                continue
            bus, envio, recibido, lat = m.group(1), int(m.group(2)), int(m.group(3)), int(m.group(4))
            clave = (bus, envio)
            if clave in vistos:
                continue                     # línea repetida al copiar
            primera = not any(b == bus for b, _ in vistos)
            vistos.add(clave)
            if primera:
                continue                     # valor viejo al abrir la app
            lecturas.append((bus, envio, lat))
    if lecturas:
        t0 = min(e for _, e, _ in lecturas)
        lecturas = [(b, l) for b, e, l in lecturas if e - t0 > ARRANQUE_MS]
    return lecturas


def main():
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(1)
    lecturas = leer(sys.argv[1])
    if not lecturas:
        print("No se encontraron líneas LATENCIA (o solo la primera de cada bus).")
        sys.exit(1)

    seg = [l / 1000 for _, l in lecturas]
    n = len(seg)
    desfase = min(seg) if min(seg) < 0 else 0.0
    corr = [x - desfase for x in seg]
    dentro = sum(1 for x in corr if x <= LIMITE_MS / 1000)

    print(f"Lecturas analizadas : {n}  (sin los primeros 60 s; buses: {', '.join(sorted({b for b, _ in lecturas}))})")
    print(f"Latencia medida     : promedio {statistics.mean(seg):.2f} s, mediana {statistics.median(seg):.2f} s, "
          f"mín {min(seg):.2f} s, máx {max(seg):.2f} s")
    if desfase:
        print(f"Desfase de relojes  : {-desfase:.2f} s (estimado con la latencia mínima)")
    print(f"Latencia corregida  : promedio {statistics.mean(corr):.2f} s, mediana {statistics.median(corr):.2f} s, "
          f"máx {max(corr):.2f} s" + (f", desv. est. {statistics.stdev(corr):.2f} s" if n > 1 else ""))
    print(f"Dentro de 10 s      : {dentro} de {n} ({100 * dentro / n:.1f} %)")
    if n < 30:
        print(f"\nAviso: RNF01 pide al menos 30 lecturas; tienes {n}. Deja correr más tiempo.")

    estado = "Conforme" if dentro == n and n >= 30 else "No conforme / incompleto"
    print("\nTexto para CP11:")
    print(f"{estado}: {dentro} de {n} lecturas se mostraron en 10 s o menos; latencia "
          f"promedio de {statistics.mean(corr):.1f} s y máxima de {max(corr):.1f} s.")


if __name__ == "__main__":
    main()
