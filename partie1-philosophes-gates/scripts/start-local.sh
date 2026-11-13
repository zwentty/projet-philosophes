#!/usr/bin/env bash
# Lance le monitor-service (port 8080) et N philosophes (ports 8081..8080+N) en arrière-plan.
# Usage : ./scripts/start-local.sh [N] [--skip-build]
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
N="${1:-5}"
LOGS="$ROOT/logs"
PID_FILE="$LOGS/pids.txt"

if [[ -f "$PID_FILE" ]]; then
  echo "Des services semblent déjà lancés ($PID_FILE). Lancez d'abord ./scripts/stop-local.sh"
  exit 1
fi

if [[ "${2:-}" != "--skip-build" ]]; then
  echo "Construction des jars..."
  "$ROOT/mvnw" -q -B -f "$ROOT/pom.xml" package
fi

mkdir -p "$LOGS"
MONITOR_JAR="$(ls "$ROOT"/monitor-service/target/monitor-service-*.jar | head -1)"
PHILOSOPHER_JAR="$(ls "$ROOT"/philosopher-service/target/philosopher-service-*.jar | head -1)"

start() {
  local name="$1"; shift
  java -Dfile.encoding=UTF-8 -jar "$@" > "$LOGS/$name.log" 2>&1 &
  echo $! >> "$PID_FILE"
  printf "  %-15s PID %s\n" "$name" "$!"
}

echo "Démarrage :"
start monitor "$MONITOR_JAR" --server.port=8080
for i in $(seq 1 "$N"); do
  start "philosopher-$i" "$PHILOSOPHER_JAR" \
    --server.port=$((8080 + i)) --philosopher.id="$i" --philosopher.monitor-url=http://localhost:8080
done

echo
echo "Moniteur        : http://localhost:8080/api/philosophers"
echo "Logs            : $LOGS"
echo "Arrêt           : ./scripts/stop-local.sh"
