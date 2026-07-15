-- Infrastructure-level PostgreSQL extensions (no business schema yet).
-- pg_trgm: trigram indexes powering fast fuzzy/ILIKE search across the large product catalog.
-- citext: case-insensitive text type for natural keys such as e-mail addresses and SKU codes.
create extension if not exists pg_trgm;
create extension if not exists citext;
