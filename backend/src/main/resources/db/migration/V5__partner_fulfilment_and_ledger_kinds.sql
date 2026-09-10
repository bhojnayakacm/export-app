-- Partner fulfilment (order state machine) + richer ledger semantics.
--
-- lc_ledgers gains a categorical entry_kind alongside the CREDIT/DEBIT
-- direction; a CHECK binds kind to direction so the two can never disagree.
-- margin_amount_cents becomes amount_cents (settlements are not margins).
-- reversal_of_id links a compensating entry to the entry it reverses, and its
-- UNIQUE constraint makes double-reversal impossible at the database level.

alter table orders drop constraint ck_orders_status;
alter table orders add constraint ck_orders_status
    check (status in ('PENDING_PARTNER_APPROVAL', 'IN_TRANSIT', 'DELIVERED', 'REJECTED_BY_PARTNER'));

alter table lc_ledgers rename column margin_amount_cents to amount_cents;

alter table lc_ledgers add column entry_kind varchar(32);
update lc_ledgers set entry_kind = 'MARGIN_CREDIT' where entry_type = 'CREDIT';
update lc_ledgers set entry_kind = 'SETTLEMENT' where entry_type = 'DEBIT';
alter table lc_ledgers alter column entry_kind set not null;

-- Operator-supplied external reference (e.g. bank transfer id) — distinct from
-- the system-generated description.
alter table lc_ledgers add column reference_note varchar(120);

alter table lc_ledgers add column reversal_of_id bigint references lc_ledgers (id);
alter table lc_ledgers add constraint uq_lc_ledgers_reversal_of unique (reversal_of_id);

alter table lc_ledgers add constraint ck_lc_ledgers_kind
    check (entry_kind in ('MARGIN_CREDIT', 'MARGIN_REVERSAL', 'SETTLEMENT'));
alter table lc_ledgers add constraint ck_lc_ledgers_kind_direction
    check (
        (entry_kind = 'MARGIN_CREDIT' and entry_type = 'CREDIT')
        or (entry_kind in ('MARGIN_REVERSAL', 'SETTLEMENT') and entry_type = 'DEBIT')
    );
