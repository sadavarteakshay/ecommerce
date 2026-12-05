#!/usr/bin/env bash
# Copies the compose file to the instance and starts the services. Not yet run against a real account.
set -euo pipefail

: "${EC2_HOST:?set EC2_HOST}"
: "${RDS_ENDPOINT:?set RDS_ENDPOINT}"
: "${DB_PASSWORD:?set DB_PASSWORD}"
KEY_FILE="$HOME/.ssh/ecommerce-key.pem"
SSH="ssh -i $KEY_FILE -o StrictHostKeyChecking=accept-new ec2-user@$EC2_HOST"

OAUTH_WEB_CLIENT_SECRET="${OAUTH_WEB_CLIENT_SECRET:-$(openssl rand -hex 16)}"
OAUTH_SERVICE_CLIENT_SECRET="${OAUTH_SERVICE_CLIENT_SECRET:-$(openssl rand -hex 16)}"

scp -i "$KEY_FILE" "$(dirname "$0")/compose.prod.yml" "ec2-user@$EC2_HOST:/opt/ecommerce/docker-compose.yml"

$SSH "umask 077 && cat > /opt/ecommerce/.env" <<ENV
RDS_ENDPOINT=$RDS_ENDPOINT
EC2_HOST=$EC2_HOST
DB_PASSWORD=$DB_PASSWORD
OAUTH_WEB_CLIENT_SECRET=$OAUTH_WEB_CLIENT_SECRET
OAUTH_SERVICE_CLIENT_SECRET=$OAUTH_SERVICE_CLIENT_SECRET
ENV

$SSH "cd /opt/ecommerce && docker compose pull && docker compose up -d"
echo "Deployed. Try: curl http://$EC2_HOST:8081/products"
