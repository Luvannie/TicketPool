create table booking (
  id              uuid         primary key,
  owner           varchar(100) not null,
  idempotency_key varchar(100) not null,
  request_hash    char(64)     not null,
  event_id        uuid         not null,
  seats           text[]       not null check (cardinality(seats) between 1 and 8),
  payment_token   varchar(50),
  amount_minor    bigint       not null check (amount_minor > 0),
  currency        varchar(3)   not null,
  contact_email   varchar(254),
  trace_id        varchar(100) not null,
  state           varchar(16)  not null check (state in ('PENDING','PAYMENT_PENDING','CONFIRMING','REFUNDING','CONFIRMED','FAILED','EXPIRED','CANCELLED')),
  outcome         varchar(10)  check (outcome in ('EXPIRED','CANCELLED','FAILED')),
  failure_code    varchar(40),
  hold_expires_at timestamptz,
  deadline_at     timestamptz,
  attempts        int          not null default 0 check (attempts between 0 and 5),
  attention       boolean      not null default false,
  created_at      timestamptz  not null default now(),
  updated_at      timestamptz  not null default now(),
  unique (owner, idempotency_key),
  check ((state = 'REFUNDING') = (outcome is not null)),
  check (state not in ('CONFIRMED','FAILED','EXPIRED','CANCELLED') or (deadline_at is null and not attention)),
  check (state <> 'FAILED' or failure_code is not null),
  check (outcome is distinct from 'FAILED' or failure_code is not null)
);

create index booking_due on booking (deadline_at) where deadline_at is not null and not attention;
