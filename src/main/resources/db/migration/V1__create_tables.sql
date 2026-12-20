create table payment (
    id             uuid primary key,
    customer_id    varchar(50)    not null,
    country        varchar(2)     not null,
    amount         numeric(12, 2) not null check (amount > 0),
    currency       varchar(3)     not null,
    method         varchar(20)    not null,
    fee            numeric(12, 2) not null,
    status         varchar(20)    not null,
    refunded       numeric(12, 2) not null,
    bank_reference varchar(100),
    decline_reason varchar(200),
    created_at     timestamptz    not null,
    -- last protection if the java code has a bug
    constraint refund_not_over_amount check (refunded >= 0 and refunded <= amount)
);

-- for the "too many payments" fraud check
create index payment_customer_date on payment (customer_id, created_at);

create table idempotency_key (
    key        varchar(100) primary key,
    request    text not null,
    payment_id uuid not null
);

create table audit_log (
    id         bigint generated always as identity primary key,
    payment_id uuid        not null references payment (id),
    action     varchar(20) not null,
    detail     varchar(200),
    at         timestamptz not null default now()
);

create index audit_log_payment on audit_log (payment_id);
