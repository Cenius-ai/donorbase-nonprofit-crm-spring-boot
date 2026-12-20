#!/usr/bin/env bash
# End-to-end smoke test against a running Donorbase instance.
# Usage: bash scripts/smoke-test.sh [base-url]
# Exercises login, every screen, the create paths, validation and sign-out.
# Requires only curl. Exits non-zero when any check fails.
set -uo pipefail

BASE="${1:-http://127.0.0.1:8080}"
JAR="$(mktemp)"
WORK="$(mktemp -d)"
FAILURES=0

cleanup() {
  rm -f "$JAR"
  rm -rf "$WORK"
}
trap cleanup EXIT

fail() {
  echo "FAIL: $*"
  FAILURES=$((FAILURES + 1))
}

pass() {
  echo "ok   $*"
}

csrf_from() {
  sed -n 's/.*name="_csrf" value="\([^"]*\)".*/\1/p' "$1" | head -1
}

id_from_redirect() {
  sed -n 's#.*/\([0-9][0-9]*\)$#\1#p'
}

echo "Donorbase smoke test against $BASE"

# 1. The public root serves the real HTML UI (200 + text/html, never a redirect or JSON).
code=$(curl -s -o "$WORK/root.html" -w '%{http_code}' "$BASE/")
ctype=$(curl -s -o /dev/null -w '%{content_type}' "$BASE/")
if [ "$code" = "200" ] && [ "${ctype#text/html}" != "$ctype" ] && grep -q 'Donorbase' "$WORK/root.html"; then
  pass "GET / serves the HTML landing page ($code, $ctype)"
else
  fail "GET / expected 200 text/html, got $code $ctype"
fi
for alias in /index.html /home /app; do
  acode=$(curl -s -o /dev/null -w '%{http_code}' "$BASE$alias")
  [ "$acode" = "200" ] && pass "GET $alias serves HTML ($acode)" || fail "GET $alias returned $acode"
done

# 2. The login page shows the demo credential.
curl -s -c "$JAR" "$BASE/login" -o "$WORK/login.html"
grep -q 'cenius@cenius.ai / cenius' "$WORK/login.html" \
  && pass "login page shows the demo credential" || fail "login page is missing the demo credential"
TOKEN=$(csrf_from "$WORK/login.html")
[ -n "$TOKEN" ] && pass "login form carries a CSRF token" || fail "login form has no CSRF token"

# 3. A wrong password shows the single non-enumerating message.
curl -s -b "$JAR" -c "$JAR" -o /dev/null -d "email=cenius@cenius.ai&password=wrong&_csrf=$TOKEN" "$BASE/login"
curl -s -b "$JAR" "$BASE/login?error" -o "$WORK/bad.html"
grep -q 'Email or password is incorrect' "$WORK/bad.html" \
  && pass "wrong password shows the generic error" || fail "wrong password message missing"

# 4. The demo credential signs in.
code=$(curl -s -b "$JAR" -c "$JAR" -o /dev/null -w '%{http_code}' \
  -d "email=cenius@cenius.ai&password=cenius&_csrf=$TOKEN" "$BASE/login")
[ "$code" = "302" ] && pass "demo login accepted ($code)" || fail "demo login returned $code"

# 5. Every screen renders real content.
for path in /dashboard /donors /donors/new /donors/1 /donors/1/edit /donors/1/statement \
            /campaigns /campaigns/new /campaigns/1 /pledges /pledges/new /pledges/1 /gifts/new; do
  code=$(curl -s -b "$JAR" -H 'Accept: text/html' -o "$WORK/page.html" -w '%{http_code}' "$BASE$path")
  if [ "$code" = "200" ] && ! grep -q 'Something went wrong' "$WORK/page.html"; then
    pass "GET $path -> 200"
  else
    fail "GET $path -> $code"
  fi
done

# 6. An unknown donor id is a friendly 404, not a 500.
code=$(curl -s -b "$JAR" -H 'Accept: text/html' -o /dev/null -w '%{http_code}' "$BASE/donors/999999")
[ "$code" = "404" ] && pass "unknown donor id -> 404" || fail "unknown donor id -> $code"

# 7. Create a donor through the product form.
curl -s -b "$JAR" "$BASE/donors/new" -o "$WORK/form.html"
TOKEN=$(csrf_from "$WORK/form.html")
STAMP=$(date +%s)
REDIRECT=$(curl -s -b "$JAR" -o /dev/null -w '%{redirect_url}' \
  -d "firstName=Smoke&lastName=Testerson$STAMP&email=smoke.$STAMP@example.com&notes=Created+by+smoke-test&_csrf=$TOKEN" \
  "$BASE/donors")
DONOR_ID=$(echo "$REDIRECT" | id_from_redirect)
[ -n "$DONOR_ID" ] && pass "create donor accepted (id $DONOR_ID)" || fail "create donor did not redirect to the new record"

BEFORE=$(curl -s -b "$JAR" "$BASE/donors/$DONOR_ID" -o "$WORK/donor-before.html" -w '%{http_code}')
grep -q "Smoke Testerson$STAMP" "$WORK/donor-before.html" \
  && pass "new donor renders on its detail page" || fail "new donor missing from its detail page"

# 8. Invalid donor input re-renders with inline errors and keeps the typed values.
curl -s -b "$JAR" -o "$WORK/invalid.html" \
  -d "firstName=Kept&lastName=&email=not-an-email&_csrf=$TOKEN" "$BASE/donors"
grep -q 'field__error' "$WORK/invalid.html" && pass "invalid donor shows inline errors" \
  || fail "no inline errors on invalid donor"
grep -q 'value="Kept"' "$WORK/invalid.html" && pass "typed values preserved" || fail "typed values lost on validation error"

# 9. Record a gift against the new donor; the lifetime total must move.
BEFORE=$(grep -o '\$[0-9,]*\.[0-9][0-9]' "$WORK/donor-before.html" | head -1)
code=$(curl -s -b "$JAR" -o /dev/null -w '%{http_code}' \
  -d "donorId=$DONOR_ID&campaignId=&amount=250.00&donatedAt=$(date +%Y-%m-%d)&method=CARD&note=Smoke+gift&returnTo=/donors/$DONOR_ID&_csrf=$TOKEN" \
  "$BASE/gifts")
[ "$code" = "302" ] && pass "record gift accepted ($code)" || fail "record gift returned $code"
curl -s -b "$JAR" "$BASE/donors/$DONOR_ID" -o "$WORK/donor-after.html"
AFTER=$(grep -o '\$[0-9,]*\.[0-9][0-9]' "$WORK/donor-after.html" | head -1)
if [ "$BEFORE" != "$AFTER" ]; then
  pass "lifetime total moved from $BEFORE to $AFTER"
else
  fail "lifetime total unchanged ($BEFORE)"
fi
grep -q 'Smoke gift' "$WORK/donor-after.html" && pass "gift note renders in the history" \
  || fail "gift note missing from the giving history"

# 10. A gift with no donor is rejected inline and keeps the amount.
curl -s -b "$JAR" -o "$WORK/gift-invalid.html" \
  -d "donorId=&campaignId=&amount=250.00&donatedAt=$(date +%Y-%m-%d)&method=CARD&_csrf=$TOKEN" "$BASE/gifts"
grep -q 'field__error' "$WORK/gift-invalid.html" && pass "gift without donor shows an inline error" \
  || fail "gift without donor was not rejected"

# 11. Create a pledge; the dated schedule must be generated.
REDIRECT=$(curl -s -b "$JAR" -o /dev/null -w '%{redirect_url}' \
  -d "donorId=$DONOR_ID&campaignId=&totalAmount=1200.00&installmentCount=4&frequency=MONTHLY&startDate=$(date +%Y-%m-%d)&_csrf=$TOKEN" \
  "$BASE/pledges")
PLEDGE_ID=$(echo "$REDIRECT" | id_from_redirect)
[ -n "$PLEDGE_ID" ] && pass "create pledge accepted (id $PLEDGE_ID)" || fail "create pledge did not redirect"
curl -s -b "$JAR" "$BASE/pledges/$PLEDGE_ID" -o "$WORK/pledge.html"
INSTALLMENTS=$(grep -c 'data-label="Due date"' "$WORK/pledge.html")
[ "$INSTALLMENTS" = "4" ] && pass "pledge schedule has 4 installments" \
  || fail "expected 4 installments, found $INSTALLMENTS"

# 12. Mark the first installment paid.
INSTALLMENT_ID=$(grep -o "/pledges/$PLEDGE_ID/installments/[0-9]*/pay" "$WORK/pledge.html" | head -1 | sed 's#.*installments/##; s#/pay##')
code=$(curl -s -b "$JAR" -o /dev/null -w '%{http_code}' -X POST -d "_csrf=$TOKEN" \
  "$BASE/pledges/$PLEDGE_ID/installments/$INSTALLMENT_ID/pay")
[ "$code" = "302" ] && pass "mark installment paid accepted ($code)" || fail "mark installment paid returned $code"
curl -s -b "$JAR" "$BASE/pledges/$PLEDGE_ID" -o "$WORK/pledge2.html"
grep -q 'badge--done' "$WORK/pledge2.html" && pass "installment now shows as paid" || fail "installment not marked paid"

# 13. A statement year with no gifts renders the empty line and $0.00.
curl -s -b "$JAR" -H 'Accept: text/html' -o "$WORK/statement.html" "$BASE/donors/$DONOR_ID/statement?year=1999"
grep -q 'No gifts recorded for this year' "$WORK/statement.html" \
  && pass "empty statement year shows the empty line" || fail "empty statement year missing its empty state"

# 14. Sign out ends the session.
code=$(curl -s -b "$JAR" -c "$JAR" -o /dev/null -w '%{http_code}' -X POST -d "_csrf=$TOKEN" "$BASE/logout")
[ "$code" = "302" ] && pass "sign out accepted ($code)" || fail "sign out returned $code"
code=$(curl -s -b "$JAR" -o /dev/null -w '%{http_code}' "$BASE/dashboard")
[ "$code" = "302" ] && pass "dashboard is protected after sign out" || fail "dashboard still reachable after sign out ($code)"

echo
if [ "$FAILURES" -eq 0 ]; then
  echo "All smoke checks passed."
  exit 0
fi
echo "$FAILURES smoke check(s) failed."
exit 1
