#!/bin/sh
set -eu
trap 'exit 0' TERM INT
while :; do
    # Certbot only renews certificates that are due. Nginx detects changed files.
    certbot renew --non-interactive --webroot --webroot-path /var/www/certbot || {
        echo 'Certificate renewal failed; retrying in 12 hours.' >&2
    }
    sleep 43200 &
    wait $! || true
done
