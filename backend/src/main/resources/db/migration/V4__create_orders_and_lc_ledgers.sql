-- Ordering engine + Letter-of-Credit margin ledger.
--
-- order_items snapshots the exact specs AND price as JSONB/columns at order
-- time: the catalog may change or variants may be retired, but historical
-- orders must stay word-for-word accurate.
--
-- lc_ledgers is an IMMUTABLE append-only audit trail (no updated_at, rows are
-- never updated or deleted). Each entry persists the margin amount, the rate
-- in force at transaction time, and a running balance snapshot; appends are
-- serialized per partner with an advisory lock in the service layer.

create table orders (
    id                    bigint      generated always as identity primary key,
    public_id             uuid        not null default gen_random_uuid(),
    organization_id       bigint      not null references organizations (id),
    delivery_partner_id   bigint      not null references organizations (id),
    -- Snapshot of the partner's name at order time (orders are historical documents).
    delivery_partner_name varchar(200) not null,
    status                varchar(32) not null,
    currency              varchar(3)  not null,
    total_cents           bigint      not null,
    created_at            timestamptz not null default now(),
    updated_at            timestamptz not null default now(),
    constraint uq_orders_public_id unique (public_id),
    constraint ck_orders_status
        check (status in ('PENDING_PARTNER_APPROVAL', 'IN_TRANSIT', 'DELIVERED')),
    constraint ck_orders_total check (total_cents >= 0),
    constraint ck_orders_currency check (currency ~ '^[A-Z]{3}$'),
    constraint ck_orders_partner_not_buyer check (delivery_partner_id <> organization_id)
);

create index ix_orders_organization_id on orders (organization_id);
create index ix_orders_delivery_partner_id on orders (delivery_partner_id);
create index ix_orders_status on orders (status);

create table order_items (
    id                   bigint      generated always as identity primary key,
    order_id             bigint      not null references orders (id) on delete cascade,
    -- Plain FK (no ON DELETE action): a variant with order history cannot be
    -- hard-deleted — the 409 on delete is intentional history protection.
    product_variant_id   bigint      not null references product_variants (id),
    quantity             integer     not null,
    snapshot_price_cents bigint      not null,
    -- Exact mm/inches/finish/product wording at order time.
    snapshot_specs       jsonb       not null,
    created_at           timestamptz not null default now(),
    constraint ck_order_items_quantity check (quantity between 1 and 10000),
    constraint ck_order_items_price check (snapshot_price_cents >= 0)
);

create index ix_order_items_order_id on order_items (order_id);
create index ix_order_items_variant_id on order_items (product_variant_id);

create table lc_ledgers (
    id                     bigint        generated always as identity primary key,
    public_id              uuid          not null default gen_random_uuid(),
    delivery_partner_id    bigint        not null references organizations (id),
    -- Nullable: future settlement entries are not tied to a single order.
    order_id               bigint        references orders (id),
    entry_type             varchar(16)   not null,
    currency               varchar(3)    not null,
    -- Rate in force when the entry was written; makes every row self-auditing.
    margin_rate_percent    numeric(5, 2),
    margin_amount_cents    bigint        not null,
    balance_snapshot_cents bigint        not null,
    description            varchar(255)  not null,
    created_at             timestamptz   not null default now(),
    constraint uq_lc_ledgers_public_id unique (public_id),
    constraint ck_lc_ledgers_entry_type check (entry_type in ('CREDIT', 'DEBIT')),
    constraint ck_lc_ledgers_amount check (margin_amount_cents >= 0),
    constraint ck_lc_ledgers_currency check (currency ~ '^[A-Z]{3}$')
);

-- Balance reads = newest row per partner; statement reads = scan per partner.
create index ix_lc_ledgers_partner_id on lc_ledgers (delivery_partner_id, id);
