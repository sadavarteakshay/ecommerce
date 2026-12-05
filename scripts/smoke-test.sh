#!/usr/bin/env bash
# Walks one customer through the whole stack: signup, login, product, cart, order, welcome email.
# Needs a running stack (docker compose up --build), curl and jq. Run: ./scripts/smoke-test.sh
# Without Stripe test keys the order stays CREATED; with them it becomes PENDING_PAYMENT and has a paymentUrl.
set -euo pipefail

USER_URL=${USER_URL:-http://localhost:8082}
PRODUCT_URL=${PRODUCT_URL:-http://localhost:8081}
ORDER_URL=${ORDER_URL:-http://localhost:8083}
GATEWAY_URL=${GATEWAY_URL:-http://localhost:8080}
MAILPIT_URL=${MAILPIT_URL:-http://localhost:8025}
SERVICE_SECRET=${OAUTH_SERVICE_CLIENT_SECRET:-service-secret}
EMAIL="smoke-$(date +%s)@example.com"
PASSWORD='Passw0rd!123'

step() { printf '\n==> %s\n' "$1"; }
fail() { printf 'FAILED: %s\n' "$1" >&2; exit 1; }
json() { curl -fsS -H 'Content-Type: application/json' "$@"; }

step "Waiting for every service to be healthy"
for url in "$PRODUCT_URL" "$USER_URL" "$ORDER_URL" "http://localhost:8084" "http://localhost:8085" "$GATEWAY_URL"; do
  for i in $(seq 1 60); do
    curl -fs "$url/actuator/health" >/dev/null 2>&1 && break
    [ "$i" = 60 ] && fail "$url did not become healthy"
    sleep 3
  done
  echo "up: $url"
done

step "Service token (client credentials) to create a product"
SERVICE_TOKEN=$(curl -fsS -u "service-client:$SERVICE_SECRET" -d grant_type=client_credentials \
  "$USER_URL/oauth2/token" | jq -r .access_token)
[ -n "$SERVICE_TOKEN" ] && [ "$SERVICE_TOKEN" != null ] || fail "no service token"

PRODUCT_ID=$(json -X POST "$PRODUCT_URL/products" -H "Authorization: Bearer $SERVICE_TOKEN" \
  -d '{"title":"Smoke test backpack","description":"from smoke-test.sh","price":19.99,"image":"http://x/y.png","category":"smoke"}' \
  | jq -r .id)
[ -n "$PRODUCT_ID" ] && [ "$PRODUCT_ID" != null ] || fail "product was not created"
echo "product $PRODUCT_ID"

step "Signup and login as $EMAIL"
json -X POST "$USER_URL/auth/signup" -d "{\"name\":\"Smoke Test\",\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}" >/dev/null
TOKEN=$(json -X POST "$USER_URL/auth/login" -d "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}" | jq -r .token)
[ -n "$TOKEN" ] && [ "$TOKEN" != null ] || fail "login returned no token"

step "Cart and order (X-Request-Id lets you grep the logs of every service for this one request)"
REQUEST_ID="smoke-$(date +%s)"
json -X POST "$ORDER_URL/cart/items" -H "Authorization: Bearer $TOKEN" \
  -d "{\"productId\":\"$PRODUCT_ID\",\"quantity\":2}" | jq -e '.total == 39.98' >/dev/null || fail "cart total is not 39.98"
ORDER=$(json -X POST "$ORDER_URL/orders" -H "Authorization: Bearer $TOKEN" -H "X-Request-Id: $REQUEST_ID")
echo "$ORDER" | jq '{id, status, totalAmount, paymentUrl}'
echo "$ORDER" | jq -e '.status == "CREATED" or .status == "PENDING_PAYMENT"' >/dev/null || fail "unexpected order status"
echo "request id: $REQUEST_ID"

step "Through the gateway: products are public, orders need a token, internal APIs are not reachable"
curl -fsS "$GATEWAY_URL/products" >/dev/null || fail "gateway did not forward GET /products"
[ "$(curl -s -o /dev/null -w '%{http_code}' "$GATEWAY_URL/orders")" = 401 ] || fail "gateway let /orders through without a token"
[ "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $TOKEN" "$GATEWAY_URL/orders")" = 200 ] || fail "gateway rejected a valid token on /orders"
[ "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $SERVICE_TOKEN" "$GATEWAY_URL/internal/orders/x/payment-status")" = 404 ] || fail "internal API is reachable through the gateway"

step "Welcome email in Mailpit (sent by notification-service after the Kafka event)"
for i in $(seq 1 20); do
  if curl -fsS "$MAILPIT_URL/api/v1/messages" | jq -e --arg e "$EMAIL" '.messages[]? | select(.To[]?.Address == $e)' >/dev/null; then
    echo "email received"; echo; echo "SMOKE TEST PASSED"; exit 0
  fi
  sleep 3
done
fail "no email for $EMAIL after 60 s (is Kafka up and notification-service consuming?)"
