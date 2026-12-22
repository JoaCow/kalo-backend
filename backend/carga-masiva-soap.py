#!/usr/bin/env python3
"""Carga masiva de socios ficticios en Kalo por SOAP, como la enviaría SmartFit: una sola carga en varios lotes.

    ./carga-masiva-soap.py            # 100.000 socios
    ./carga-masiva-soap.py 20000      # otra cantidad

Cerca del 1 % de las filas lleva una cédula inválida a propósito, para ver los rechazos. Cada ejecución genera socios
nuevos. La clave sale de KALO_SMARTFIT_CLAVE o del Llavero (servicio kalo-smartfit) y nunca se imprime. La dirección
se cambia con KALO_URL (por defecto, http://localhost:8080).
"""

import os
import random
import subprocess
import sys
import time
import urllib.error
import urllib.request
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from xml.sax.saxutils import escape

SOCIOS_POR_DEFECTO = 100_000
SOCIOS_MAXIMOS = 1_000_000
SOCIOS_POR_LOTE = 5_000  # El máximo que acepta Kalo (CargaService.LOTE_MAXIMO).
PROPORCION_INVALIDA = 0.01
SEGUNDOS_DE_ESPERA = 120
ESPACIO = "http://kalo.ec/smartfit"
NOMBRES = ("Ana", "Luis", "María", "Carlos", "Sofía", "Diego", "Valentina", "Andrés", "Camila", "Mateo", "Lucía", "Pablo")
APELLIDOS = ("Torres", "Andrade", "Vera", "Molina", "Paredes", "Cedeño", "Guamán", "Salazar", "Ortiz", "Quishpe", "Mora", "León")
SEDES = ("UIO-NORTE", "UIO-SUR", "GYE-CENTRO", "CUE-CENTRO", "AMB-CENTRO")


class ErrorDeCarga(Exception):
    """La carga no pudo continuar; el mensaje se muestra tal cual."""


@dataclass(frozen=True)
class ResultadoDeLote:
    carga_id: int
    insertadas: int
    duplicadas: int
    rechazadas: int


def leer_clave() -> str:
    clave = os.environ.get("KALO_SMARTFIT_CLAVE")
    if clave:
        return clave
    llavero = subprocess.run(["security", "find-generic-password", "-s", "kalo-smartfit", "-w"],
                             capture_output=True, text=True)
    if llavero.returncode != 0:
        raise ErrorDeCarga("Falta la clave: guárdala en el Llavero como kalo-smartfit.")
    return llavero.stdout.strip()


def cedula(valida: bool) -> str:
    """Cédula al azar con su dígito verificador (módulo 10); si no es válida, con ese dígito cambiado."""
    base = f"{random.randint(1, 24):02d}{random.randint(0, 5)}{random.randrange(10**6):06d}"
    suma = 0
    for posicion, digito in enumerate(map(int, base)):
        producto = digito * (2 if posicion % 2 == 0 else 1)
        suma += producto - 9 if producto > 9 else producto
    verificador = -suma % 10
    return base + str(verificador if valida else (verificador + 1) % 10)


def socio_xml(linea: int) -> str:
    numero = cedula(valida=random.random() >= PROPORCION_INVALIDA)
    campos = {
        "linea": linea,
        "cedula": numero,
        "nombre": f"{random.choice(NOMBRES)} {random.choice(APELLIDOS)} {random.choice(APELLIDOS)}",
        "correo": f"socio{numero}@example.com",
        "fechaNacimiento": f"{random.randint(1960, 2008)}-{random.randint(1, 12):02d}-{random.randint(1, 28):02d}",
        "sexo": random.choice(("masculino", "femenino")),
        "estaturaCm": random.randint(150, 195),
        "pesoKg": round(random.uniform(48, 110), 1),
        "plan": random.choice(("smart", "black")),
        "sedeCodigo": random.choice(SEDES),
    }
    return "<sf:socio>" + "".join(f"<sf:{c}>{escape(str(v))}</sf:{c}>" for c, v in campos.items()) + "</sf:socio>"


def sobre(clave: str, carga_id: int | None, numero_lote: int, ultimo: bool, lineas: range) -> bytes:
    carga = "" if carga_id is None else f"<sf:cargaId>{carga_id}</sf:cargaId>"
    return (f'<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:sf="{ESPACIO}">'
            f"<soapenv:Header><sf:credencial><sf:sistema>smartfit</sf:sistema><sf:clave>{escape(clave)}</sf:clave>"
            f"</sf:credencial></soapenv:Header><soapenv:Body><sf:enviarLoteRequest>{carga}"
            f"<sf:numeroLote>{numero_lote}</sf:numeroLote><sf:ultimo>{str(ultimo).lower()}</sf:ultimo>"
            f"<sf:socios>{''.join(map(socio_xml, lineas))}</sf:socios></sf:enviarLoteRequest>"
            f"</soapenv:Body></soapenv:Envelope>").encode()


def enviar(url: str, mensaje: bytes) -> ResultadoDeLote:
    peticion = urllib.request.Request(url, mensaje, {"Content-Type": "text/xml; charset=utf-8", "SOAPAction": '""'})
    try:
        with urllib.request.urlopen(peticion, timeout=SEGUNDOS_DE_ESPERA) as respuesta:
            cuerpo = respuesta.read()
    except urllib.error.HTTPError as error:  # Un SOAP Fault llega con HTTP 500.
        try:
            motivo = ET.fromstring(error.read()).findtext(".//faultstring")
        except ET.ParseError:
            motivo = None
        raise ErrorDeCarga(f"Kalo rechazó el lote: {motivo or f'HTTP {error.code}'}") from error
    except OSError as error:
        raise ErrorDeCarga(f"No se pudo conectar con {url}: ¿está encendido el backend? ({error})") from error
    raiz = ET.fromstring(cuerpo)
    return ResultadoDeLote(*(int(raiz.findtext(f".//{{{ESPACIO}}}{campo}"))
                             for campo in ("cargaId", "insertadas", "duplicadas", "rechazadas")))


def cargar(url: str, clave: str, total: int) -> None:
    lotes = [range(inicio, min(inicio + SOCIOS_POR_LOTE, total + 1)) for inicio in range(1, total + 1, SOCIOS_POR_LOTE)]
    print(f"SmartFit envía {total:,} socios en {len(lotes)} lotes por SOAP a {url}\n")
    carga_id, insertadas, duplicadas, rechazadas, segundos = None, 0, 0, 0, 0.0
    for numero, lineas in enumerate(lotes, start=1):
        mensaje = sobre(clave, carga_id, numero, numero == len(lotes), lineas)
        inicio = time.perf_counter()
        lote = enviar(url, mensaje)
        duracion = time.perf_counter() - inicio
        carga_id = lote.carga_id
        insertadas += lote.insertadas
        duplicadas += lote.duplicadas
        rechazadas += lote.rechazadas
        segundos += duracion
        print(f"Lote {numero:>3}/{len(lotes)}  {len(mensaje) / 1_000_000:.1f} MB  {duracion:5.2f} s  "
              f"insertadas {lote.insertadas:>5,}  rechazadas {lote.rechazadas:>3}", flush=True)
    print(f"\nCarga {carga_id} terminada: {insertadas:,} insertadas, {duplicadas:,} duplicadas, {rechazadas:,} rechazadas")
    print(f"{segundos:.1f} s de envío: {total / segundos:,.0f} socios por segundo")


def main() -> int:
    try:
        total = int(sys.argv[1]) if len(sys.argv) > 1 else SOCIOS_POR_DEFECTO
        if not 1 <= total <= SOCIOS_MAXIMOS:
            raise ValueError
    except ValueError:
        print(f"La cantidad debe ser un número entero de 1 a {SOCIOS_MAXIMOS:,}.", file=sys.stderr)
        return 2
    try:
        cargar(os.environ.get("KALO_URL", "http://localhost:8080") + "/ws", leer_clave(), total)
    except ErrorDeCarga as error:
        print(error, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
