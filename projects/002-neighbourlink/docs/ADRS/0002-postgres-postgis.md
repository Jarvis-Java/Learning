# ADR-0002: PostgreSQL + PostGIS
Status: Accepted
Store discovery needs indexed distance/radius queries and reliable spatial semantics. Use PostGIS geography and GiST indexes. Do not calculate full candidate sets in application memory in production.
