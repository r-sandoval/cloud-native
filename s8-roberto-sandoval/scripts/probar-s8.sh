#!/usr/bin/env zsh
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
TOKEN_ADMIN="${TOKEN_ADMIN:-}"
TOKEN_DOWNLOAD="${TOKEN_DOWNLOAD:-}"
EVENTO_ID="${EVENTO_ID:-EVT-2026-01}"
USUARIO_ID="${USUARIO_ID:-USR-001}"

echo "=== 1. Sin token (esperado: 401) ==="
curl -s -o /dev/null -w "POST /api/tickets -> HTTP %{http_code}\n" -X POST "${BASE_URL}/api/tickets"

if [[ -z "${TOKEN_ADMIN}" || -z "${TOKEN_DOWNLOAD}" ]]; then
  echo "Exporta TOKEN_ADMIN y TOKEN_DOWNLOAD antes de ejecutar las pruebas autenticadas."
  exit 0
fi

echo "=== 2. Rol ADMIN: crear ticket valido hacia Cola 1 (esperado: 201) ==="
RESP_OK=$(curl -s -w "\n%{http_code}" -X POST "${BASE_URL}/api/tickets" \
  -H "Authorization: Bearer ${TOKEN_ADMIN}" \
  -H "Content-Type: application/json" \
  -d "{\"eventoId\":\"${EVENTO_ID}\",\"usuarioId\":\"${USUARIO_ID}\",\"asiento\":\"VIP-10\",\"precio\":25000,\"forzarError\":false}")
CODE_OK=$(echo "${RESP_OK}" | tail -n1)
BODY_OK=$(echo "${RESP_OK}" | sed '$d')
echo "HTTP ${CODE_OK} -> ${BODY_OK}"
TICKET_ID=$(echo "${BODY_OK}" | python3 -c "import sys,json; print(json.load(sys.stdin).get('id',''))")

echo "=== 3. Rol ADMIN: crear ticket con error hacia Cola 2 (esperado: 201) ==="
curl -s -o /dev/null -w "POST /api/tickets (forzarError=true) -> HTTP %{http_code}\n" \
  -X POST "${BASE_URL}/api/tickets" \
  -H "Authorization: Bearer ${TOKEN_ADMIN}" \
  -H "Content-Type: application/json" \
  -d "{\"eventoId\":\"${EVENTO_ID}\",\"usuarioId\":\"${USUARIO_ID}\",\"asiento\":\"VIP-11\",\"precio\":-500,\"forzarError\":true}"

echo "=== 4. Rol ADMIN: consumir Cola 1 y guardar en Oracle Cloud (esperado: 200) ==="
curl -s -w "\nHTTP %{http_code}\n" -X POST "${BASE_URL}/api/tickets/cola1/consumir?maxMensajes=20" \
  -H "Authorization: Bearer ${TOKEN_ADMIN}"

echo "=== 5. Control cruzado 403 Forbidden ==="
curl -s -o /dev/null -w "ADMIN en GET /api/tickets/download -> HTTP %{http_code}\n" \
  -H "Authorization: Bearer ${TOKEN_ADMIN}" \
  "${BASE_URL}/api/tickets/download?usuarioId=${USUARIO_ID}&eventoId=${EVENTO_ID}"

curl -s -o /dev/null -w "DOWNLOAD en POST /api/tickets -> HTTP %{http_code}\n" \
  -X POST -H "Authorization: Bearer ${TOKEN_DOWNLOAD}" \
  -H "Content-Type: application/json" \
  -d "{\"eventoId\":\"${EVENTO_ID}\",\"usuarioId\":\"${USUARIO_ID}\",\"asiento\":\"A1\",\"precio\":10000,\"forzarError\":false}" \
  "${BASE_URL}/api/tickets"

echo "=== 6. Rol DOWNLOAD: descargar ZIP de tickets (esperado: 200) ==="
curl -s -o /tmp/tickets.zip -w "DOWNLOAD en GET /api/tickets/download -> HTTP %{http_code}\n" \
  -H "Authorization: Bearer ${TOKEN_DOWNLOAD}" \
  "${BASE_URL}/api/tickets/download?usuarioId=${USUARIO_ID}&eventoId=${EVENTO_ID}"
echo "Ticket creado en la prueba: ${TICKET_ID}"
