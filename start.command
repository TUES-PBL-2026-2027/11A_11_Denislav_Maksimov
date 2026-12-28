#!/bin/bash
# Starts the clinic with the demo accounts and opens it in the browser.
# On a Mac: double-click this file. In a terminal: ./start.command
set -euo pipefail
cd "$(dirname "$0")"

PORT="${PORT:-8080}"
URL="http://localhost:$PORT"
JAR="target/clinic-1.0.0.jar"
DATABASE="data/demo"
KEY_FILE="data/demo.key"
MIN_JAVA=21
START_TIMEOUT_SECONDS=60

open_browser() {
    if command -v open > /dev/null; then open "$URL"
    elif command -v xdg-open > /dev/null; then xdg-open "$URL"
    fi
}

is_clinic_running() { [[ "$(curl -s --max-time 2 "$URL/login")" == *"Клиника"* ]]; }

if is_clinic_running; then
    echo "Клиниката вече работи на $URL"
    open_browser
    exit 0
fi
if curl -s -o /dev/null --max-time 2 "$URL"; then
    echo "Порт $PORT се ползва от друга програма. Пусни с друг порт: PORT=8081 ./start.command"
    exit 1
fi

java_version="$(java -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -1 || true)"
if [ -z "$java_version" ] || [ "$java_version" -lt "$MIN_JAVA" ]; then
    echo "Трябва Java $MIN_JAVA или по-нова: https://adoptium.net"
    exit 1
fi

if [ ! -f "$JAR" ] || [ -n "$(find src pom.xml -newer "$JAR" | head -1)" ]; then
    echo "Сглобявам проекта..."
    ./mvnw -q clean package -DskipTests
fi

# The key encrypts the personal numbers, so the same one is needed every time. It stays in data/, outside Git.
mkdir -p data
if [ ! -f "$KEY_FILE" ]; then
    if [ -f "$DATABASE.mv.db" ]; then
        echo "Има база $DATABASE.mv.db, но липсва ключът ѝ $KEY_FILE."
        echo "Запиши в този файл ключа, с който базата е създадена, и пусни пак."
        exit 1
    fi
    (umask 077 && openssl rand -hex 32 > "$KEY_FILE")
fi

cat <<TEXT

  Клиника: $URL

  patient1     demo-patient-2026
  reception1   demo-reception-2026
  doctor1      demo-doctor-2026
  nurse1       demo-nurse-2026
  cashier1     demo-cashier-2026
  admin        demo-admin-2026

  Браузърът ще се отвори сам. Спиране: Ctrl + C или затвори прозореца.

TEXT

(
    for _ in $(seq "$START_TIMEOUT_SECONDS"); do
        if is_clinic_running; then open_browser; exit 0; fi
        sleep 1
    done
) &

export PORT
export CLINIC_BASE_URL="$URL"
CLINIC_CRYPTO_KEY="$(cat "$KEY_FILE")"
export CLINIC_CRYPTO_KEY
export CLINIC_ADMIN_PASSWORD="demo-admin-2026"
exec java -jar "$JAR" --spring.profiles.active=demo --spring.datasource.url="jdbc:h2:file:./$DATABASE" \
    --logging.level.root=WARN
