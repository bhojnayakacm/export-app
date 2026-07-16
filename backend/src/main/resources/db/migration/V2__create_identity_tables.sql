-- B2B identity: companies are the tenant unit; users always belong to exactly
-- one organization. Enums are varchar + CHECK (cheaper to evolve than native
-- pg enums). Addresses are deliberately 3NF, not JSONB: logistics needs typed,
-- indexable queries (partner selection by city/state); orders will *snapshot*
-- an address as JSONB at order time for immutable history — that is where the
-- denormalized copy belongs.

create table organizations (
    id             bigint generated always as identity primary key,
    -- Public identifier exposed via the API/JWT so URLs never leak row counts.
    public_id      uuid         not null default gen_random_uuid(),
    name           varchar(200) not null,
    tax_number     varchar(50)  not null,
    license_number varchar(50)  not null,
    type           varchar(32)  not null,
    status         varchar(32)  not null default 'PENDING',
    created_at     timestamptz  not null default now(),
    updated_at     timestamptz  not null default now(),
    constraint uq_organizations_public_id unique (public_id),
    constraint uq_organizations_tax_number unique (tax_number),
    constraint ck_organizations_type
        check (type in ('EXPORTER', 'STANDARD_FABRICATOR', 'DELIVERY_PARTNER')),
    constraint ck_organizations_status
        check (status in ('PENDING', 'APPROVED', 'REJECTED'))
);

-- Admin approval queue ("show all pending applications").
create index ix_organizations_status on organizations (status);

create table users (
    id              bigint generated always as identity primary key,
    public_id       uuid         not null default gen_random_uuid(),
    organization_id bigint       not null references organizations (id),
    -- Normalized to lower case at write time by the service layer.
    email           varchar(254) not null,
    password_hash   varchar(255) not null,
    first_name      varchar(100) not null,
    last_name       varchar(100) not null,
    role            varchar(32)  not null,
    created_at      timestamptz  not null default now(),
    updated_at      timestamptz  not null default now(),
    constraint uq_users_public_id unique (public_id),
    constraint uq_users_email unique (email),
    constraint ck_users_role check (role in ('ORG_ADMIN', 'PURCHASING_AGENT'))
);

create index ix_users_organization_id on users (organization_id);

create table addresses (
    id              bigint generated always as identity primary key,
    organization_id bigint       not null references organizations (id),
    type            varchar(32)  not null,
    street          varchar(255) not null,
    city            varchar(120) not null,
    state           varchar(120) not null,
    zip             varchar(20)  not null,
    -- ISO 3166-1 alpha-2, upper case.
    country         varchar(2)   not null,
    created_at      timestamptz  not null default now(),
    updated_at      timestamptz  not null default now(),
    constraint ck_addresses_type check (type in ('BILLING', 'DELIVERY')),
    constraint ck_addresses_country check (country ~ '^[A-Z]{2}$')
);

create index ix_addresses_organization_id on addresses (organization_id);
