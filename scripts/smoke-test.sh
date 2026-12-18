#!/usr/bin/env bash
#
# Smoke test for the Store API.
#
# Runs the checks from the final verification table against a running server.
# It creates its own rows - every name carries a timestamp suffix - so it can
# be run again and again against the same database.
#
#   ./scripts/smoke-test.sh
#   BASE_URL=http://localhost:9090 ./scripts/smoke-test.sh
#
# Prints PASS/FAIL per check and exits non-zero if anything failed.
set -u

BASE="${BASE_URL:-http://localhost:8080}"
STAMP=$(date +%Y%m%d%H%M%S)
CATEGORY_NAME="Smoke Category $STAMP"
SUPPLIER_NAME="Smoke Supplier $STAMP"
PRODUCT_NAME="Smoke Product $STAMP"

PASS=0
FAIL=0
STATUS=""
BODY=""

call() {
    local method="$1" path="$2" body="${3:-}" out rc
    if [ -n "$body" ]; then
        out=$(curl -sSL -X "$method" -H 'Content-Type: application/json' -d "$body" \
            -w $'\n%{http_code}' "$BASE$path" 2>&1)
        rc=$?
    else
        out=$(curl -sSL -X "$method" -w $'\n%{http_code}' "$BASE$path" 2>&1)
        rc=$?
    fi
    if [ "$rc" -ne 0 ]; then
        STATUS="000"
        BODY="$out"
        return
    fi
    STATUS="${out##*$'\n'}"
    BODY="${out%$'\n'*}"
}

expect_status() {
    local desc="$1" want="$2"
    if [ "$STATUS" = "$want" ]; then
        PASS=$((PASS + 1))
        printf 'PASS  %-58s status %s\n' "$desc" "$STATUS"
    else
        FAIL=$((FAIL + 1))
        printf 'FAIL  %-58s status %s, wanted %s | %s\n' "$desc" "$STATUS" "$want" "$BODY"
    fi
}

expect_body() {
    local desc="$1" needle="$2"
    case "$BODY" in
        *"$needle"*)
            PASS=$((PASS + 1))
            printf 'PASS  %-58s contains "%s"\n' "$desc" "$needle"
            ;;
        *)
            FAIL=$((FAIL + 1))
            printf 'FAIL  %-58s missing "%s" | %s\n' "$desc" "$needle" "$BODY"
            ;;
    esac
}

expect_equal() {
    local desc="$1" want="$2" got="$3"
    if [ "$want" = "$got" ]; then
        PASS=$((PASS + 1))
        printf 'PASS  %-58s %s\n' "$desc" "$got"
    else
        FAIL=$((FAIL + 1))
        printf 'FAIL  %-58s got %s, wanted %s\n' "$desc" "$got" "$want"
    fi
}

json_number() {
    local field="$1"
    printf '%s' "$BODY" | grep -o "\"$field\":-*[0-9][0-9]*" | head -1 | cut -d: -f2
}

json_id() {
    json_number id
}

# ---------------------------------------------------------------- preflight
call GET /api/categories
expect_status "GET /api/categories" 200
if [ "$STATUS" != "200" ]; then
    echo
    echo "The API is not answering on $BASE - start it first (./mvnw spring-boot:run)."
    exit 1
fi
expect_body "every category carries productCount" '"productCount"'
expect_body "every category carries stockValue" '"stockValue"'

# ------------------------------------------------------------- categories
call POST /api/categories "{\"name\":\"$CATEGORY_NAME\"}"
expect_status "POST /api/categories" 201
category_id=$(json_id)
expect_body "created category returns its name" "$CATEGORY_NAME"

location_response=$(curl -sS -D - -X POST -H 'Content-Type: application/json' \
    -d "{\"name\":\"$CATEGORY_NAME location $STAMP\"}" "$BASE/api/categories")
location=$(printf '%s' "$location_response" | tr -d '\r' | awk 'tolower($1) == "location:" {print $2}')
location_id=$(printf '%s' "$location_response" | grep -o '"id":[0-9][0-9]*' | head -1 | cut -d: -f2)
expect_equal "POST /api/categories sends Location" "/api/categories/$location_id" "$location"
call DELETE "/api/categories/$location_id"
expect_status "clean up the category created for Location" 204

call POST /api/categories "{\"name\":\"$(printf '%s' "$CATEGORY_NAME" | tr '[:upper:]' '[:lower:]')\"}"
expect_status "POST duplicate category name (case-insensitive)" 409
expect_body "duplicate category message" "already exists"

call POST /api/categories '{"name":""}'
expect_status "POST category with blank name" 400
expect_body "blank name is reported on field name" '"name":"name is required"'

call PUT "/api/categories/$category_id" "{\"name\":\"$CATEGORY_NAME\"}"
expect_status "PUT category with the unchanged name" 200

call GET /api/categories/9999
expect_status "GET unknown category" 404
expect_body "unknown category message" "no category with id 9999"

call GET /api/categories/1/products
expect_status "GET /api/categories/1/products" 200

call GET /api/categories/9999/products
expect_status "GET products of an unknown category" 404

# -------------------------------------------------------------- suppliers
call POST /api/suppliers "{\"name\":\"$SUPPLIER_NAME\",\"phone\":\"01000000000\",\"city\":\"Cairo\"}"
expect_status "POST /api/suppliers" 201
supplier_id=$(json_id)

call POST /api/suppliers "{\"name\":\"$SUPPLIER_NAME no city\"}"
expect_status "POST supplier without city" 400
expect_body "missing city is reported on field city" '"city":"city is required"'

call POST /api/suppliers "{\"name\":\"$(printf '%s' "$SUPPLIER_NAME" | tr '[:upper:]' '[:lower:]')\",\"city\":\"Cairo\"}"
expect_status "POST duplicate supplier name (case-insensitive)" 409
expect_body "duplicate supplier message" "already exists"

call PUT "/api/suppliers/$supplier_id" "{\"name\":\"$SUPPLIER_NAME\",\"phone\":\"01000000001\",\"city\":\"Cairo\"}"
expect_status "PUT supplier with the unchanged name" 200

call GET /api/suppliers/9999
expect_status "GET unknown supplier" 404
expect_body "unknown supplier message" "no supplier with id 9999"

call GET /api/suppliers/1/products
expect_status "GET /api/suppliers/1/products" 200

call GET /api/suppliers/9999/products
expect_status "GET products of an unknown supplier" 404

# --------------------------------------------------------------- products
call POST /api/products "{\"name\":\"$PRODUCT_NAME\",\"price\":1000,\"stock\":5,\"categoryId\":$category_id,\"supplierId\":$supplier_id}"
expect_status "POST /api/products" 201
product_id=$(json_id)
expect_equal "created product is in its category" "$category_id" "$(json_number categoryId)"
expect_equal "created product is in its supplier" "$supplier_id" "$(json_number supplierId)"

call POST /api/products '{"name":"","price":0,"stock":-1,"categoryId":null,"supplierId":null}'
expect_status "POST product with several bad fields" 400
expect_body "bad name is reported" '"name":"name is required"'
expect_body "bad price is reported" '"price":"price must be greater than 0"'
expect_body "bad stock is reported" '"stock":"stock must be 0 or more"'

call POST /api/products "{\"name\":\"$PRODUCT_NAME ghost\",\"price\":10,\"stock\":1,\"categoryId\":9999,\"supplierId\":$supplier_id}"
expect_status "POST product with unknown category" 404
expect_body "unknown category message" "no category with id 9999"

call POST /api/products "{\"name\":\"$(printf '%s' "$PRODUCT_NAME" | tr '[:upper:]' '[:lower:]')\",\"price\":999,\"stock\":1,\"categoryId\":$category_id,\"supplierId\":$supplier_id}"
expect_status "POST duplicate product name (case-insensitive)" 409
expect_body "duplicate product message" "already exists"

call POST /api/products '{"name": "broken",'
expect_status "POST product with broken JSON" 400
expect_body "broken JSON message" "the request body is not valid JSON"

call GET /api/products/abc
expect_status "GET product with a non-numeric id" 400
expect_body "non-numeric id message" "'abc' is not a valid id"

call GET /api/products/9999
expect_status "GET unknown product" 404
expect_body "unknown product message" "no product with id 9999"

# ------------------------------------------------------- sell and restock
call POST "/api/products/$product_id/sell" '{"quantity":2}'
expect_status "sell 2 of the 5 units in stock" 200
expect_equal "stock is 3 after selling 2" "3" "$(json_number stock)"

call POST "/api/products/$product_id/sell" '{"quantity":100}'
expect_status "selling more than the stock" 409
expect_body "oversell message" "only 3 in stock"
call GET "/api/products/$product_id"
expect_equal "stock unchanged after the refused sale" "3" "$(json_number stock)"

call POST "/api/products/$product_id/sell" '{"quantity":0}'
expect_status "sell with quantity 0" 400
call POST "/api/products/$product_id/sell" '{"quantity":1001}'
expect_status "sell with quantity 1001" 400
call POST "/api/products/$product_id/sell" '{}'
expect_status "sell without quantity" 400

call POST "/api/products/$product_id/restock" '{"quantity":10}'
expect_status "restock 10 units" 200
expect_equal "stock is 13 after restocking 10" "13" "$(json_number stock)"

# ------------------------------------------------------------ price rule
product_json() {
    printf '{"name":"%s","price":%s,"stock":13,"categoryId":%s,"supplierId":%s}' \
        "$PRODUCT_NAME" "$1" "$category_id" "$supplier_id"
}

call PUT "/api/products/$product_id" "$(product_json 1500)"
expect_status "price 1000 -> 1500 is allowed" 200

call PUT "/api/products/$product_id" "$(product_json 1000)"
expect_status "price 1500 -> 1000 is allowed" 200

call PUT "/api/products/$product_id" "$(product_json 1501)"
expect_status "price 1000 -> 1501 is refused" 409
expect_body "price change message" "price can change by at most 50%"

call PUT "/api/products/$product_id" "$(product_json 499)"
expect_status "price 1000 -> 499 is refused" 409

call PUT "/api/products/$product_id" "$(product_json 500)"
expect_status "price 1000 -> 500 is allowed" 200

call GET "/api/products/$product_id"
expect_equal "price is 500 after the refused changes" "500" "$(json_number price)"

# ------------------------------------------------- products by parent id
call GET "/api/categories/$category_id/products"
expect_status "GET products of the created category" 200
expect_body "the product is listed under its category" "$PRODUCT_NAME"

call GET "/api/suppliers/$supplier_id/products"
expect_status "GET products of the created supplier" 200
expect_body "the product is listed under its supplier" "$PRODUCT_NAME"

# ---------------------------------------------------------- safe deletes
call DELETE "/api/categories/$category_id"
expect_status "DELETE category that still has products" 409
expect_body "category in use message" "still has 1 products and cannot be deleted"

call DELETE "/api/suppliers/$supplier_id"
expect_status "DELETE supplier that still has products" 409
expect_body "supplier in use message" "still has 1 products and cannot be deleted"

call DELETE "/api/products/$product_id"
expect_status "DELETE product" 204
call GET "/api/products/$product_id"
expect_status "the product is gone after DELETE" 404

call DELETE "/api/categories/$category_id"
expect_status "DELETE the now empty category" 204
call DELETE "/api/suppliers/$supplier_id"
expect_status "DELETE the now empty supplier" 204

# ------------------------------------------------------- errors and routes
call PATCH /api/products/1 '{"name":"partial"}'
expect_status "PATCH /api/products/1" 405

call GET /api/nothing-here
expect_status "GET unknown url" 404

call GET /swagger-ui.html
expect_status "GET /swagger-ui.html (after the redirect)" 200

# --------------------------------------------------------------- summary
echo
echo "passed: $PASS, failed: $FAIL"
if [ "$FAIL" -gt 0 ]; then
    exit 1
fi
echo "smoke test OK"
