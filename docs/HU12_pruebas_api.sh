#!/bin/bash
# Pruebas manuales de HU12 contra la API en ejecucion. Requiere medico 1 (ADMINISTRADOR) y 2 (MEDICO).
B=http://localhost:8081/api
J='Content-Type: application/json'
OK=0; KO=0
CORRIDA=$(date +%s)   # hace unicos documento, correo y registro: DELETE /medicos es una baja logica

# req METODO URL [cuerpo] [admin]  -> imprime "codigo|cuerpo"
req() {
  local m=$1 u=$2 d=$3 a=$4 args=()
  [ -n "$d" ] && args+=(-H "$J" -d "$d")
  [ -n "$a" ] && args+=(-H "X-Administrador-Id: $a")
  curl -s -o /tmp/hu12_body -w "%{http_code}" -X "$m" "$B$u" "${args[@]}"
  echo "|$(cat /tmp/hu12_body)"
}
check() { # id descripcion esperado obtenido
  if [ "$3" == "$4" ]; then OK=$((OK+1)); echo "PASS | $1 | $2 | esperado $3, obtenido $4"
  else KO=$((KO+1)); echo "FAIL | $1 | $2 | esperado $3, obtenido $4"; fi
}
code() { echo "${1%%|*}"; }
body() { echo "${1#*|}"; }
nueva() {
  curl -s -X POST $B/medicos -H "$J" -d "{\"nombres\":\"Prueba$1\",\"apellidos\":\"Hu12\",\"tipoDocumentoId\":1,\"numeroDocumento\":\"99${CORRIDA}$1\",\"correo\":\"p${CORRIDA}$1@ejemplo.com\",\"paisTelefonoId\":1,\"telefono\":\"300000000$1\",\"registroMedico\":\"PR-${CORRIDA}-$1\",\"formacion\":\"x\"}" | sed -E 's/.*"id":([0-9]+).*/\1/'
}
nauditoria() { curl -s "$B/auditoria/permisos" | grep -o '"id"' | wc -l; }
fuga() { echo "$1" | grep -qiE "exception|sql|at com\.|org\.springframework|stacktrace|jdbc" && echo 1 || echo 0; }

echo "=== Preparacion"
M3=$(nueva 3); M4=$(nueva 4); M5=$(nueva 5)
echo "medicos de prueba: $M3 $M4 $M5"

echo "=== T-60 Acceso"
r=$(req PUT /medicos/2/rol '{"rolId":2}');                  check T60-1 "rol sin encabezado" 400 "$(code "$r")"
r=$(req PUT /medicos/$M4/rol '{"rolId":2}' 2);              check T60-2 "encabezado de medico no administrador" 403 "$(code "$r")"
req PUT /medicos/$M3/rol '{"rolId":1}' 1 >/dev/null
req PATCH /medicos/$M3/acceso '{"activo":false}' 1 >/dev/null
r=$(req PUT /medicos/$M4/rol '{"rolId":2}' $M3);            check T60-3 "administrador desactivado" 403 "$(code "$r")"
r=$(req PUT /medicos/$M4/rol '{"rolId":2}' 999999);         check T60-4 "administrador inexistente" 403 "$(code "$r")"
r=$(req PATCH /medicos/1/acceso '{"activo":false}' 1);      check T60-5 "desactivar al ultimo administrador" 409 "$(code "$r")"
r=$(req PUT /medicos/1/rol '{"rolId":2}' 1);                check T60-6 "quitar rol al ultimo administrador" 409 "$(code "$r")"
r=$(req PATCH /medicos/$M4/acceso '{"activo":true}' 1);     check T60-7 "activar acceso de medico sin rol" 409 "$(code "$r")"
r=$(req PUT /medicos/999999/rol '{"rolId":2}' 1);           check T60-8 "cambiar rol de medico inexistente" 404 "$(code "$r")"
r=$(req PUT /medicos/$M4/rol '{"rolId":1}');                check T60-9 "segundo primer administrador sin encabezado" 400 "$(code "$r")"
req PATCH /medicos/$M3/acceso '{"activo":true}' 1 >/dev/null
r=$(req PATCH /medicos/$M3/acceso '{"activo":false}' 1);    check T60-10 "desactivar a un administrador habiendo otro activo" 200 "$(code "$r")"
req PUT /medicos/$M4/rol '{"rolId":2}' 1 >/dev/null
a=$(nauditoria)
r=$(req PUT /medicos/$M4/rol '{"rolId":2}' 1);              check T60-11a "mismo rol otra vez: respuesta" 200 "$(code "$r")"
check T60-11b "mismo rol otra vez: sin registro nuevo en auditoria" "$a" "$(nauditoria)"

echo "=== T-61 Proteccion de la informacion"
a=$(nauditoria)
req PUT /medicos/$M4/rol '{"rolId":3}' 1 >/dev/null
check T61-1a "cambio valido agrega un registro" $((a+1)) "$(nauditoria)"
ult=$(curl -s "$B/auditoria/permisos?medicoId=$M4" | sed -E 's/\},\{/}\n{/g' | head -1)
echo "$ult" | grep -q '"administradorId":1' && echo "$ult" | grep -q '"valorAnterior":"MEDICO"' && echo "$ult" | grep -q '"valorNuevo":"RECEPCION"' && echo "$ult" | grep -q '"fecha"' && g=ok || g=incompleto
check T61-1b "registro con quien, cuando, valor anterior y nuevo" ok "$g"
a=$(nauditoria)
req PUT /medicos/$M4/rol '{"rolId":2}' $M3 >/dev/null
req PUT /medicos/$M4/rol '{"rolId":99}' 1 >/dev/null
req PATCH /medicos/1/acceso '{"activo":false}' 1 >/dev/null
check T61-2a "intentos rechazados no dejan rastro" "$a" "$(nauditoria)"
r=$(req GET /medicos/1/acceso); echo "$(body "$r")" | grep -q '"activo":true' && g=ok || g=alterado
check T61-2b "intentos rechazados no alteran datos" ok "$g"
for m in PUT DELETE POST PATCH; do r=$(req $m /auditoria/permisos '{}' 1); check T61-3 "$m /auditoria/permisos no existe" 405 "$(code "$r")"; done
r=$(req GET "/auditoria/permisos?medicoId=$M4"); n=$(body "$r" | grep -o '"id"' | wc -l); [ "$n" -ge 2 ] && g=ok || g=pocos
check T61-4a "filtro por medico" ok "$g"
hoy=$(date -u +%F)
r=$(req GET "/auditoria/permisos?desde=$hoy&hasta=$hoy"); n=$(body "$r" | grep -o '"id"' | wc -l); [ "$n" -ge 1 ] && g=ok || g=vacio
check T61-4b "filtro por rango de fechas (hoy)" ok "$g"
r=$(req GET "/auditoria/permisos?desde=2000-01-01&hasta=2000-01-02"); check T61-4c "rango sin cambios devuelve lista vacia" "200|[]" "$(code "$r")|$(body "$r")"
for p in "1'%20OR%20'1'='1" "-1" "0" "99999999999999999999" "abc" "1;DROP%20TABLE%20medicos"; do
  r=$(req GET "/medicos/$p/acceso"); c=$(code "$r"); g=$c; case "$c" in 400|404) g=ok;; 200) case "$p" in 1\;*) g=ok;; esac;; esac
  check T61-5 "id malicioso '$p' sin error 500" ok "$g"
done
for cuerpo in '' '{' '[]' '{"rolId":"x"}' '{"rolId":null}' '{"rolId":-3}' '{"rolId":2,"extra":"x","admin":true}'; do
  r=$(req PUT /medicos/$M4/rol "$cuerpo" 1); c=$(code "$r"); case "$c" in 400|200) g=ok;; *) g=$c;; esac
  check T61-6 "cuerpo '$cuerpo' sin error 500" ok "$g"
done
f=0
for p in "GET /medicos/abc/acceso" "GET /medicos/999999/acceso" "PUT /medicos/$M4/rol"; do
  set -- $p; cuerpo=""; [ "$1" == "PUT" ] && cuerpo='{'
  [ "$(fuga "$(body "$(req $1 $2 "$cuerpo" 1)")")" == "1" ] && f=1
done
check T61-7 "errores sin detalles internos" 0 "$f"
req PUT /medicos/$M5/rol '{"rolId":1}' 1 >/dev/null   # el medico 5 es administrador antes de la baja
a=$(nauditoria)
r=$(req DELETE /medicos/$M5); c=$(code "$r"); case "$c" in 200|204) g=ok;; *) g=$c;; esac
check T61-8a "dar de baja a un medico con acceso" ok "$g"
check T61-8b "auditoria conservada tras la baja del medico" "$a" "$(nauditoria)"
r=$(req PUT /medicos/$M4/rol '{"rolId":2}' $M5); check T61-8c "un medico dado de baja no puede gestionar permisos" 403 "$(code "$r")"
# Concurrencia: dos administradores activos se desactivan a la vez
for i in 1 2 3 4 5; do
  req PATCH /medicos/1/acceso '{"activo":true}' $M3 >/dev/null; req PATCH /medicos/$M3/acceso '{"activo":true}' 1 >/dev/null
  req PUT /medicos/$M3/rol '{"rolId":1}' 1 >/dev/null
  ( req PATCH /medicos/1/acceso '{"activo":false}' $M3 >/dev/null ) &
  ( req PATCH /medicos/$M3/acceso '{"activo":false}' 1 >/dev/null ) &
  wait
  act=0
  for m in 1 $M3; do curl -s $B/medicos/$m/acceso | grep -q '"activo":true' && act=$((act+1)); done
  if [ "$act" -ge 1 ]; then g=ok; else g="0_activos"; req PUT /medicos/1/rol '{"rolId":1}' >/dev/null; req PATCH /medicos/1/acceso '{"activo":true}' 1 >/dev/null; fi
  check T61-9 "concurrencia, intento $i: queda al menos un administrador activo" ok "$g"
done

echo "=== Limpieza"
req PATCH /medicos/1/acceso '{"activo":true}' $M3 >/dev/null
for m in $M3 $M4; do req DELETE /medicos/$m >/dev/null; done
echo "RESUMEN: $OK pasaron, $KO fallaron"
