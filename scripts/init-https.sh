#!/bin/sh
set -eu
if [ "$#" -ne 1 ] || [ -z "$1" ]; then
    echo "Usage: sh scripts/init-https.sh your-email@example.com" >&2
    exit 1
fi
cd "$(dirname "$0")/.."
email=$1

# Before the first certificate exists, Nginx serves HTTP-01 on port 80 only.
docker compose -f compose.yml up -d --build backend frontend nginx
docker compose -f compose.yml run --rm --no-deps --entrypoint /bin/sh certbot -ec '
    exec certbot certonly --non-interactive --agree-tos \
        --email "$1" --webroot --webroot-path /var/www/certbot \
        --domain "$TLS_DOMAIN" --cert-name "$TLS_DOMAIN" --keep-until-expiring
' sh "$email"

# Re-render Nginx config immediately with the issued certificate.
docker compose -f compose.yml restart nginx
docker compose -f compose.yml up -d certbot
printf '\nHTTPS certificate configured. Automatic renewal is running.\n'
