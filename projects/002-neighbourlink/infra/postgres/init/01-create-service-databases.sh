#!/usr/bin/env bash
set -euo pipefail

# The official PostgreSQL image runs this script once, after creating POSTGRES_DB.
# Create each service database idempotently; keep the database-per-service boundary.
for database in identity merchant discovery catalog inventory orders payments fulfillment notifications; do
  psql --set=ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" \
    --set=db_name="$database" <<'SQL'
SELECT format('CREATE DATABASE %I OWNER %I', :'db_name', current_user)
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'db_name')\gexec
SQL
done
