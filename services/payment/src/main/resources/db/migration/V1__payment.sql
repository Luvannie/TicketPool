create table payment (
  booking_id    uuid         primary key,
  status        varchar(10)  not null check (status in ('PENDING', 'CHARGED', 'DECLINED', 'VOIDED', 'REFUNDED')),
  amount_minor  bigint       check (amount_minor > 0),
  currency      varchar(3),
  payment_token varchar(50),
  payment_ref   varchar(20),
  failure_code  varchar(40),
  trace_id      varchar(100),
  complete_at   timestamptz,
  created_at    timestamptz  not null default now(),
  updated_at    timestamptz  not null default now(),
  check ((amount_minor is null and currency is null) or (amount_minor is not null and currency is not null)),
  check (status not in ('CHARGED', 'REFUNDED') or payment_ref is not null),
  check (status <> 'DECLINED' or failure_code is not null),
  check (status <> 'PENDING' or (amount_minor is not null and complete_at is not null))
);

create index payment_due on payment (complete_at) where status = 'PENDING';
