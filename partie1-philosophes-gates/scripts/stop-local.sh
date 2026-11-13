#!/usr/bin/env bash
# Arrête les services lancés par start-local.sh.
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PID_FILE="$ROOT/logs/pids.txt"

if [[ ! -f "$PID_FILE" ]]; then
  echo "Aucun service lancé (logs/pids.txt absent)."
  exit 0
fi

while read -r pid; do
  kill "$pid" 2>/dev/null && echo "Arrêté : PID $pid" || echo "Déjà arrêté : PID $pid"
done < "$PID_FILE"
rm -f "$PID_FILE"
