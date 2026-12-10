#!/usr/bin/env bash
# End to end check against running services (for example after "docker compose up").
# Borrows the only copy of a book, checks that a second borrow is refused, then returns it.
# Needs curl and jq.
set -euo pipefail

BOOKS=${BOOKS_URL:-http://localhost:8081}
LOANS=${LOANS_URL:-http://localhost:8082}

wait_for() {
  for _ in $(seq 1 60); do
    if curl -fs "$1/actuator/health" > /dev/null; then
      return 0
    fi
    sleep 2
  done
  echo "Timed out waiting for $1" >&2
  exit 1
}

fail() {
  echo "FAILED: $1" >&2
  exit 1
}

wait_for "$BOOKS"
wait_for "$LOANS"

echo "Member M-1 borrows book 3 (Clean Code, one copy)"
loan=$(curl -fs -X POST "$LOANS/api/loans" -H 'Content-Type: application/json' -d '{"bookId": 3, "memberId": "M-1"}')
echo "$loan" | jq .
loan_id=$(echo "$loan" | jq -r '.id')

available=$(curl -fs "$BOOKS/api/books/3" | jq -r '.availableCopies')
[ "$available" = "0" ] || fail "expected 0 copies left, got $available"

echo "Member M-2 tries to borrow the same book"
status=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$LOANS/api/loans" \
  -H 'Content-Type: application/json' -d '{"bookId": 3, "memberId": "M-2"}')
[ "$status" = "409" ] || fail "expected 409, got $status"

echo "Member M-1 returns loan $loan_id"
curl -fs -X POST "$LOANS/api/loans/$loan_id/return" | jq .

available=$(curl -fs "$BOOKS/api/books/3" | jq -r '.availableCopies')
[ "$available" = "1" ] || fail "expected the copy back, got $available"

echo "Smoke test passed"
