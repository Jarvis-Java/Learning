#!/usr/bin/env python3
"""Offline structural checks for the NeighbourLink repository (no network required)."""
from pathlib import Path
import json
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
errors = []
ns = {'m': 'http://maven.apache.org/POM/4.0.0'}

poms = sorted(ROOT.rglob('pom.xml'))
for pom in poms:
    try:
        ET.parse(pom)
    except ET.ParseError as exc:
        errors.append(f'{pom.relative_to(ROOT)}: invalid XML: {exc}')

root_pom = ET.parse(ROOT / 'pom.xml').getroot()
modules = [node.text for node in root_pom.findall('./m:modules/m:module', ns)]
support_modules = {'shared-security'}
for module in modules:
    module_path = ROOT / module
    if not (module_path / 'pom.xml').is_file():
        errors.append(f'Aggregator module missing POM: {module}')
    if module in support_modules:
        if not list((module_path / 'src/main/java').rglob('*.java')):
            errors.append(f'Support module missing Java source: {module}')
        continue
    if not list((module_path / 'src/main/java').rglob('*Application.java')):
        errors.append(f'Aggregator module missing Spring Boot application: {module}')
    for relative in ('Dockerfile', 'src/main/resources/application.yml'):
        if not (module_path / relative).is_file():
            errors.append(f'{module}: missing {relative}')
    if not list((module_path / 'src/main/resources/db/migration').glob('V*__*.sql')) and module.split('/')[-1] not in ('identity-service', 'api-gateway'):
        errors.append(f'{module}: missing Flyway migration')

for path in sorted(ROOT.rglob('*.json')):
    try:
        json.loads(path.read_text(encoding='utf-8'))
    except Exception as exc:
        errors.append(f'{path.relative_to(ROOT)}: invalid JSON: {exc}')

# Database bootstrap must be a single idempotent source of database creation.
init_dir = ROOT / 'infra/postgres/init'
init_scripts = list(init_dir.glob('*.sh'))
if len(init_scripts) != 1:
    errors.append(f'Expected exactly one PostgreSQL init shell script, found {len(init_scripts)}')
if list(init_dir.glob('*.sql')):
    errors.append('Duplicate SQL init scripts exist; PostgreSQL init would risk duplicate CREATE DATABASE failures')
for db in ('identity', 'merchant', 'discovery', 'catalog', 'inventory', 'orders', 'payments', 'fulfillment', 'notifications'):
    if db not in (init_scripts[0].read_text(encoding='utf-8') if init_scripts else ''):
        errors.append(f'PostgreSQL bootstrap does not create {db} database')

# Security must be present at the public gateway and service boundaries.
gateway = (ROOT / 'services/api-gateway/src/main/java/com/neighbourlink/gateway/GatewaySecurityConfiguration.java').read_text()
for required in ('oauth2ResourceServer', 'hasAnyRole', 'denyAll', 'audienceValidator', 'CorsWebFilter'):
    if required not in gateway:
        errors.append(f'Gateway security missing expected control: {required}')
for service in ('merchant-service', 'discovery-service', 'catalog-service', 'inventory-service', 'order-service', 'payment-service', 'fulfillment-service', 'notification-service'):
    pom = (ROOT / f'services/{service}/pom.xml').read_text()
    config = (ROOT / f'services/{service}/src/main/resources/application.yml').read_text()
    main = next((ROOT / f'services/{service}/src/main/java').rglob('*Application.java'))
    if 'neighbourlink-shared-security' not in pom:
        errors.append(f'{service}: shared security dependency missing')
    if 'jwk-set-uri:' not in config or 'OIDC_AUDIENCE' not in config:
        errors.append(f'{service}: JWT issuer/JWK/audience configuration missing')
    if 'scanBasePackages = "com.neighbourlink"' not in main.read_text():
        errors.append(f'{service}: shared security configuration is not component-scanned')

# Browser app must use OIDC and gateway APIs rather than hard-coded demo store results.
for relative in ('frontend/src/auth/oidc.ts', 'frontend/src/api/gateway.ts', 'frontend/src/vite-env.d.ts', 'frontend/src/features/stores/storeSearch.test.ts'):
    if not (ROOT / relative).is_file(): errors.append(f'Frontend missing {relative}')
frontend_app = (ROOT / 'frontend/src/App.tsx').read_text()
for required in ('completeLogin', 'getNearbyStores', 'getStoreProducts', '/api/v1/checkout', 'Idempotency-Key', 'tenant_id'):
    if required not in frontend_app: errors.append(f'Frontend missing expected integration: {required}')

# Internal services must not publish host ports; only gateway is public for app APIs.
compose = (ROOT / 'docker-compose.yml').read_text()
for port in ('8091:8091','8092:8092','8093:8093','8094:8094','8095:8095','8096:8096','8097:8097','8098:8098','8099:8099'):
    if port in compose: errors.append(f'Internal service port is published to host: {port}')
if '5173:80' not in compose or '8080:8080' not in compose:
    errors.append('Compose must publish frontend and gateway ports')
if 'MERCHANT_URL: "http://merchant-service:8092"' not in compose:
    errors.append('Catalog service merchant ownership integration is not configured')
if 'CATALOG_URL: "http://catalog-service:8094"' not in compose or 'DISCOVERY_URL: "http://discovery-service:8093"' not in compose:
    errors.append('Checkout authoritative catalogue/store integration is not configured')

if errors:
    print('STATIC VERIFICATION: FAILED')
    for error in errors: print(f'- {error}')
    sys.exit(1)

print('STATIC VERIFICATION: PASSED')
print(f'- Maven POMs parsed: {len(poms)}')
print(f'- Spring Boot services: {len(modules) - len(support_modules)}')
print(f'- Shared modules: {len(support_modules)}')
print(f'- JSON files parsed: {len(list(ROOT.rglob("*.json")))}')
print('- Service Dockerfiles and application configs present')
print('- JWT issuer/JWK/audience checks configured for gateway and service boundaries')
print('- Internal service ports are not published to the host')
print('- Frontend OIDC/API/checkout integration source is present')
