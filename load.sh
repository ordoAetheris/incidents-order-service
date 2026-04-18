#!/bin/bash
# Simple load test (no Gatling required)
# For full Gatling test: see gatling/ directory

BASE_URL=${1:-http://localhost:8080}
DURATION=${2:-60}
CONCURRENCY=${3:-10}

echo "Load test: $BASE_URL for ${DURATION}s with $CONCURRENCY workers"
echo "Ctrl+C to stop"

# Seed some orders first
for i in $(seq 1 5); do
  for j in $(seq 1 20); do
    curl -s -X POST "$BASE_URL/api/orders" \
      -H "Content-Type: application/json" \
      -d "{\"userId\": $i, \"product\": \"Product-$j\", \"amount\": $((RANDOM % 1000 + 10))}" > /dev/null &
  done
  wait
done
echo "Seeded 100 orders"

# Continuous load
END=$((SECONDS + DURATION))
REQUEST_COUNT=0
ERROR_COUNT=0

load_worker() {
  local base=$1
  while [ $SECONDS -lt $END ]; do
    local endpoint=$((RANDOM % 4))
    local status
    case $endpoint in
      0) status=$(curl -s -o /dev/null -w "%{http_code}" "$base/api/orders/$((RANDOM % 100 + 1))") ;;
      1) status=$(curl -s -o /dev/null -w "%{http_code}" "$base/api/orders/user/$((RANDOM % 5 + 1))") ;;
      2) status=$(curl -s -o /dev/null -w "%{http_code}" "$base/api/reports/users") ;;
      3) status=$(curl -s -o /dev/null -w "%{http_code}" "$base/api/health") ;;
    esac
    [ "$status" != "200" ] && [ "$status" != "201" ] && ((ERROR_COUNT++))
    ((REQUEST_COUNT++))
    sleep 0.1
  done
}

for i in $(seq 1 $CONCURRENCY); do
  load_worker "$BASE_URL" &
done

# Monitor
while [ $SECONDS -lt $END ]; do
  echo "[$(date +%H:%M:%S)] Requests: $REQUEST_COUNT, Errors: $ERROR_COUNT"
  sleep 5
done

wait
echo "Done. Total: $REQUEST_COUNT requests, $ERROR_COUNT errors"
