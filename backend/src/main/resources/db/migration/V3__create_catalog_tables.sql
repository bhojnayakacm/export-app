-- Product catalog: categories → products → variants.
--
-- Variants use rigid, typed columns (not EAV/JSONB): width/height/thickness/
-- finish/price are the universal, filterable axes of slab commerce, and typed
-- columns are what enable CHECK constraints, the derived-inch guarantee and
-- indexed price queries. If exotic per-category attributes appear later, add a
-- nullable `attributes jsonb` column additively — do not rebuild as EAV.
--
-- Money is stored as integer minor units (cents) + ISO-4217 code.

create table categories (
    id                bigint generated always as identity primary key,
    public_id         uuid         not null default gen_random_uuid(),
    name              varchar(120) not null,
    description       text,
    -- Internal routing target: orders for this material type are handled by
    -- this coordinator. Never exposed on non-admin APIs.
    coordinator_email varchar(254) not null,
    created_at        timestamptz  not null default now(),
    updated_at        timestamptz  not null default now(),
    constraint uq_categories_public_id unique (public_id),
    constraint uq_categories_name unique (name)
);

create table products (
    id             bigint generated always as identity primary key,
    public_id      uuid          not null default gen_random_uuid(),
    category_id    bigint        not null references categories (id),
    name           varchar(200)  not null,
    base_image_url varchar(1024),
    is_active      boolean       not null default true,
    created_at     timestamptz   not null default now(),
    updated_at     timestamptz   not null default now(),
    constraint uq_products_public_id unique (public_id),
    constraint uq_products_category_name unique (category_id, name)
);

create index ix_products_category_id on products (category_id);
create index ix_products_is_active on products (is_active);
-- Trigram index powering fuzzy catalog search (extension enabled in V1).
create index ix_products_name_trgm on products using gin (name gin_trgm_ops);

create table product_variants (
    id               bigint      generated always as identity primary key,
    public_id        uuid        not null default gen_random_uuid(),
    product_id       bigint      not null references products (id) on delete cascade,
    -- Canonical dimensions are millimetres. The inch columns are GENERATED
    -- (derived in the database) so the two unit systems can never drift.
    width_mm         integer     not null,
    height_mm        integer     not null,
    thickness_mm     integer     not null,
    width_inches     numeric(8, 2) generated always as (round(width_mm / 25.4, 2)) stored,
    height_inches    numeric(8, 2) generated always as (round(height_mm / 25.4, 2)) stored,
    finish           varchar(32) not null,
    base_price_cents bigint      not null,
    currency         varchar(3)  not null,
    created_at       timestamptz not null default now(),
    updated_at       timestamptz not null default now(),
    constraint uq_product_variants_public_id unique (public_id),
    constraint uq_product_variants_combination
        unique (product_id, width_mm, height_mm, thickness_mm, finish),
    constraint ck_product_variants_width check (width_mm > 0),
    constraint ck_product_variants_height check (height_mm > 0),
    constraint ck_product_variants_thickness check (thickness_mm > 0),
    constraint ck_product_variants_price check (base_price_cents >= 0),
    constraint ck_product_variants_currency check (currency ~ '^[A-Z]{3}$'),
    constraint ck_product_variants_finish
        check (finish in ('POLISHED', 'MATT', 'HONED', 'LEATHERED', 'FLAMED', 'BRUSHED'))
);

create index ix_product_variants_product_id on product_variants (product_id);
