#!/bin/sh
set -eu
: "${TLS_DOMAIN:?TLS_DOMAIN is required}"
case "$TLS_DOMAIN" in
    ''|*[!a-zA-Z0-9.-]*) echo 'Invalid TLS_DOMAIN' >&2; exit 1 ;;
esac

certificate="/etc/letsencrypt/live/$TLS_DOMAIN/fullchain.pem"
private_key="/etc/letsencrypt/live/$TLS_DOMAIN/privkey.pem"
render_config() {
    envsubst '${TLS_DOMAIN}' < /opt/nginx/http.conf.template > /etc/nginx/conf.d/default.conf
    if [ -s "$certificate" ] && [ -s "$private_key" ]; then
        envsubst '${TLS_DOMAIN}' < /opt/nginx/https.conf.template >> /etc/nginx/conf.d/default.conf
    fi
}
certificate_version() {
    if [ -s "$certificate" ] && [ -s "$private_key" ]; then
        cksum "$certificate" "$private_key"
    else
        printf 'pending'
    fi
}

render_config
nginx -g 'daemon off;' &
nginx_pid=$!
watch_certificates() {
    previous=$(certificate_version)
    while kill -0 "$nginx_pid" 2>/dev/null; do
        sleep 60 &
        wait $! || return
        current=$(certificate_version)
        if [ "$current" != "$previous" ]; then
            render_config
            if nginx -t && nginx -s reload; then
                previous=$current
            fi
        fi
    done
}
watch_certificates &
watcher_pid=$!
cleanup() {
    kill "$watcher_pid" 2>/dev/null || true
    kill -QUIT "$nginx_pid" 2>/dev/null || true
}
trap cleanup EXIT
trap 'exit 0' TERM INT
wait "$nginx_pid"
