#!/usr/bin/env bash
# Pruebas de humo (smoke) contra local o producción.
# Uso:  ./scripts/smoke.sh http://localhost:8080
#       ./scripts/smoke.sh https://TU-APP.onrender.com
# Requiere: curl y python3. Crea UN pedido de prueba (cliente "QA Smoke").
BASE="${1:?Falta la URL base}"; BASE="${BASE%/}"
OUT="evidencias/smoke-$(date +%Y%m%d-%H%M%S).txt"; mkdir -p evidencias
PASS=0; FAIL=0
log(){ echo "$*" | tee -a "$OUT"; }
check(){ # id, descripcion, esperado, obtenido
  if [ "$3" = "$4" ]; then PASS=$((PASS+1)); log "PASS  $1  $2  (HTTP $4)";
  else FAIL=$((FAIL+1)); log "FAIL  $1  $2  (esperado $3, obtenido $4)"; fi; }
code(){ curl -s -o /dev/null -m 90 -w '%{http_code}' "$@"; }

log "== Smoke test $(date -Is)  BASE=$BASE =="
check CP-01 "Catalogo GET /"                200 "$(code "$BASE/")"
check CP-02 "Checkout GET /checkout"        200 "$(code "$BASE/checkout")"
check CP-03 "Login GET /login"              200 "$(code "$BASE/login")"
check CP-04 "API productos GET /api/products" 200 "$(code "$BASE/api/products")"

PRODUCTS="$(curl -s -m 90 "$BASE/api/products")"
BODY="$(printf '%s' "$PRODUCTS" | python3 -c '
import sys,json
ps=json.load(sys.stdin)
p=ps[0]
it={"productId":p["id"],"quantity":1}
if p.get("colors"): it["color"]=p["colors"][0]
if p.get("sizes"):  it["size"]=p["sizes"][0]
print(json.dumps({"name":"QA Smoke","phone":"3000000000","email":"qa@example.com",
 "city":"Bogota","address":"Calle de prueba 1","notes":"smoke test","items":[it]}))')"
log "productos devueltos: $(printf '%s' "$PRODUCTS" | python3 -c 'import sys,json;print(len(json.load(sys.stdin)))')"

H='Content-Type: application/json'
check CP-05 "Pedido valido POST /api/orders"      201 "$(code -X POST "$BASE/api/orders" -H "$H" -d "$BODY")"
check CP-06 "Pedido sin datos -> 400"             400 "$(code -X POST "$BASE/api/orders" -H "$H" -d '{}')"
check CP-07 "Producto inexistente -> 400"         400 "$(code -X POST "$BASE/api/orders" -H "$H" -d "${BODY//\"productId\": \"/\"productId\": \"zzz}")"
check CP-08 "Panel admin sin sesion -> 302"       302 "$(code "$BASE/admin")"
check CP-09 "Panel productos sin sesion -> 302"   302 "$(code "$BASE/admin/products")"

log "== Resultado: $PASS PASS, $FAIL FAIL  (log: $OUT) =="
[ "$FAIL" -eq 0 ]
