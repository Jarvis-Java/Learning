#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"
echo "[1/4] Static repository checks"
python3 scripts/verify-static.py
echo "[2/4] Dependency-free Java domain smoke tests"
bash scripts/verify-domain-smoke.sh
echo "[3/4] Frontend store-search typecheck and behavior smoke test"
if ! command -v tsc >/dev/null 2>&1 || ! command -v node >/dev/null 2>&1; then
  echo "SKIP: Node.js and TypeScript compiler are required for frontend smoke test"
else
  TMP="$(mktemp -d)"
  trap 'rm -rf "$TMP"' EXIT
  tsc --target ES2022 --module commonjs --strict --skipLibCheck \
    --outDir "$TMP" frontend/src/features/stores/storeSearch.ts
  node - "$TMP/features/stores/storeSearch.js" <<'NODE'
const assert = require('node:assert/strict');
const { filterStores } = require(process.argv[2]);
const stores = [
  {name:'Aundh Fresh Mart',category:'Grocery',address:'Aundh, Pune'},
  {name:'Pune Care Pharmacy',category:'Pharmacy',address:'Pashan, Pune'}
];
assert.equal(filterStores(stores, '  ').length, 2);
assert.deepEqual(filterStores(stores, 'FRESH'), [stores[0]]);
assert.deepEqual(filterStores(stores, 'pharmacy'), [stores[1]]);
assert.deepEqual(filterStores(stores, 'pashan'), [stores[1]]);
assert.equal(filterStores(stores, 'bakery').length, 0);
console.log('FRONTEND STORE SEARCH SMOKE TESTS: 5 assertions passed');
NODE
fi
echo "[4/4] Environment-dependent release checks"
for tool in mvn docker; do
  if command -v "$tool" >/dev/null 2>&1; then
    echo "AVAILABLE: $tool"
  else
    echo "BLOCKED: $tool is not installed; full build/integration checks cannot run here"
  fi
done
echo "LOCAL CHECKS COMPLETED. This is not a release certification."
