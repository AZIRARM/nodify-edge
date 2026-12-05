#!/bin/sh
set -e

echo "🔐 Installing htpasswd tool..."
apk add --no-cache apache2-utils > /dev/null 2>&1

echo "🔐 Generating .htpasswd for user: $AUTH_USER"
htpasswd -cb /etc/nginx/.htpasswd "$AUTH_USER" "$AUTH_PASSWORD"

echo "✅ Auth file created."

exec nginx -g 'daemon off;'