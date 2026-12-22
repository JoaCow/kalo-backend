#!/bin/zsh
# Demostración del servicio SOAP de SmartFit: contrato (WSDL), rechazo sin credencial, envío de un lote y consulta.
# Crea una carga real en la base del backend. Los socios son ficticios.
#
#   ./demo-soap.sh                          usa http://localhost:8080
#   KALO_URL=http://otra:8080 ./demo-soap.sh
#
# La clave sale de KALO_SMARTFIT_CLAVE o del Llavero (servicio kalo-smartfit) y nunca se imprime.
set -eu

URL="${KALO_URL:-http://localhost:8080}/ws"
CLAVE="${KALO_SMARTFIT_CLAVE:-$(security find-generic-password -s kalo-smartfit -w 2>/dev/null || true)}"
[[ -n "$CLAVE" ]] || { print -u2 "Falta la clave: guárdala en el Llavero como kalo-smartfit."; exit 1 }

titulo() { print "\n\033[1m=== $1 ===\033[0m" }
pausa() { [[ ! -t 0 ]] || read -r "?(Enter para seguir) " }

# sobre <clave> <cuerpo>: el mensaje SOAP completo; sin clave va sin encabezado.
sobre() {
  local encabezado=""
  [[ -z "$1" ]] || encabezado="<sf:credencial><sf:sistema>smartfit</sf:sistema><sf:clave>$1</sf:clave></sf:credencial>"
  print -r -- "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:sf=\"http://kalo.ec/smartfit\"><soapenv:Header>$encabezado</soapenv:Header><soapenv:Body>$2</soapenv:Body></soapenv:Envelope>"
}

# enviar <clave> <cuerpo>: muestra la petición (con la clave oculta) y deja la respuesta en RESPUESTA.
enviar() {
  print -r -- "--> POST $URL"
  sobre "${1:+********}" "$2" | xmllint --encode UTF-8 --format -
  # Un SOAP Fault llega con HTTP 500: es una respuesta válida, no un fallo de conexión. El mensaje va por la entrada
  # estándar para que la clave no aparezca en la lista de procesos.
  RESPUESTA="$(sobre "$1" "$2" | curl -sS -H 'Content-Type: text/xml; charset=utf-8' -H 'SOAPAction: ""' --data-binary @- "$URL")"
  print "\n<-- Respuesta"
  print -r -- "$RESPUESTA" | xmllint --encode UTF-8 --format -
}

# socio <línea> <cédula> <nombre> <correo> <nacimiento> <sexo> <estatura> <peso> <plan> <sede>
socio() {
  print -r -- "<sf:socio><sf:linea>$1</sf:linea><sf:cedula>$2</sf:cedula><sf:nombre>$3</sf:nombre><sf:correo>$4</sf:correo><sf:fechaNacimiento>$5</sf:fechaNacimiento><sf:sexo>$6</sf:sexo><sf:estaturaCm>$7</sf:estaturaCm><sf:pesoKg>$8</sf:pesoKg><sf:plan>$9</sf:plan><sf:sedeCodigo>${10}</sf:sedeCodigo></sf:socio>"
}

# La tercera cédula tiene mal el dígito verificador, para mostrar que Kalo rechaza solo esa fila.
LOTE="<sf:enviarLoteRequest><sf:numeroLote>1</sf:numeroLote><sf:ultimo>true</sf:ultimo><sf:socios>\
$(socio 1 0102030400 'Ana Torres' ana.torres@example.com 1998-04-12 femenino 165 60.5 smart UIO-NORTE)\
$(socio 2 2400000002 'Luis Andrade' luis.andrade@example.com 1990-11-03 masculino 178 82.3 black GYE-CENTRO)\
$(socio 3 0102030407 'Cedula Invalida' invalida@example.com 1995-01-20 femenino 160 55 smart UIO-SUR)\
</sf:socios></sf:enviarLoteRequest>"

titulo "1. El contrato: operaciones publicadas en $URL/smartfit.wsdl"
curl -sSf "$URL/smartfit.wsdl" | xmllint --xpath '//*[local-name()="portType"]' -
print
pausa

titulo "2. Sin credencial: Kalo responde un SOAP Fault"
enviar "" "$LOTE"
pausa

titulo "3. Con credencial: SmartFit envía un lote de 3 socios"
enviar "$CLAVE" "$LOTE"
CARGA="$(print -r -- "$RESPUESTA" | xmllint --xpath 'string(//*[local-name()="cargaId"])' -)"
[[ -n "$CARGA" ]] || { print -u2 "Kalo rechazó el envío: ¿arrancaste el backend con esta misma KALO_SMARTFIT_CLAVE?"; exit 1 }
pausa

titulo "4. SmartFit consulta la carga $CARGA"
enviar "$CLAVE" "<sf:consultarCargaRequest><sf:cargaId>$CARGA</sf:cargaId></sf:consultarCargaRequest>"
print "\nAhora abre Kalo en el iPhone: Ajustes → Cargas de SmartFit → Carga $CARGA."
