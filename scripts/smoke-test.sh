#!/usr/bin/env bash
# Checks a running instance end to end, using the real image sites.
# Usage: ./scripts/smoke-test.sh [base-url]
set -euo pipefail

BASE_URL="${1:-http://127.0.0.1:8080}"
body=$(mktemp)
trap 'rm -f "$body"' EXIT
failures=0

# check <description> <expected status> <curl arguments...>
check() {
    local description=$1 expected=$2 status
    shift 2
    status=$(curl -sS -m 60 -o "$body" -w '%{http_code}' "$@") || status="no response"
    if [[ "$status" == "$expected" ]]; then
        echo "PASS  $description"
    else
        echo "FAIL  $description (expected $expected, got $status): $(head -c 300 "$body")"
        failures=$((failures + 1))
    fi
}

check "health is up" 200 "$BASE_URL/actuator/health"
check "web page loads" 200 "$BASE_URL/"
for animal in cat dog bear; do
    check "fetch and save 2 $animal pictures" 201 -H 'Content-Type: application/json' \
        -d "{\"animal\":\"$animal\",\"count\":2}" "$BASE_URL/api/pictures"
    check "read the latest $animal picture" 200 "$BASE_URL/api/pictures/$animal/latest"
done
check "unknown animal is rejected" 400 "$BASE_URL/api/pictures/fox/latest"

if ((failures > 0)); then
    echo "$failures check(s) failed"
    exit 1
fi
echo "All checks passed"
