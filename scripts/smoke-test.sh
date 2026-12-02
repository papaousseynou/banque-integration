#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
key=${BANQUE_API_KEY:-classe-banque-local}
webhook_key=${N8N_WEBHOOK_KEY:-classe-webhook-local}
base=http://127.0.0.1:8000
webhook=http://127.0.0.1:5678/webhook/virement

balance() {
  curl -fsS -H "X-API-Key: $key" "$base/banque/clients/$1/solde" |
    python3 -c 'import json,sys; print(json.load(sys.stdin)["solde"])'
}

status=$(curl -sS -o /dev/null -w '%{http_code}' "$base/banque/clients/C001/solde")
test "$status" = 401
ref="VIR-$(date +%s)-$RANDOM"
before=$(balance C001)
receiver=$(balance C002)
payload=$(printf '{"reference":"%s","source":"C001","destination":"C002","montant":1000}' "$ref")
transfer() {
  curl -fsS -H "X-API-Key: $webhook_key" -H 'Content-Type: application/json' -d "$payload" "$webhook" |
    python3 -c 'import json,sys; r=json.load(sys.stdin); assert r["statut"]=="EXECUTE", r; print(r["reference"])'
}
test "$(transfer)" = "$ref"
test "$(balance C001)" = "$((before-1000))"
test "$(balance C002)" = "$((receiver+1000))"
test "$(transfer)" = "$ref"
test "$(balance C001)" = "$((before-1000))"
test "$(balance C002)" = "$((receiver+1000))"
status=$(curl -sS -o /dev/null -w '%{http_code}' -H "X-API-Key: $webhook_key" -H 'Content-Type: application/json' \
  -d '{"reference":"VIR-REFUS","source":"C003","destination":"C002","montant":1000}' "$webhook")
test "$status" = 422
test "$(balance C003)" = 0
curl -fsS http://127.0.0.1:8025/api/v1/messages | python3 -c 'import json,sys; subjects={i["Subject"] for i in json.load(sys.stdin)["messages"]}; assert {"Virement exécuté","Virement refusé"} <= subjects, subjects'
echo "OK · accès, soldes, virement, rejeu, refus et notifications"
