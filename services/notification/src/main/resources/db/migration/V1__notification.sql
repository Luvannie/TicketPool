create table notification (
  booking_id      uuid         primary key,
  event_id        uuid         not null,
  owner           varchar(100) not null,
  seats           text[]       not null check (cardinality(seats) between 1 and 8),
  state           varchar(12)  not null check (state in ('PENDING','SENT','FAILED','NO_RECIPIENT')),
  contact_email   varchar(254),
  attempts        int          not null default 0 check (attempts >= 0),
  next_attempt_at timestamptz,
  lease_until     timestamptz,
  last_error      varchar(40),
  created_at      timestamptz  not null default now(),
  updated_at      timestamptz  not null default now(),
  check ((state = 'PENDING') = (contact_email is not null)),
  check ((state = 'PENDING') = (next_attempt_at is not null)),
  check (state = 'PENDING' or lease_until is null),
  check (state <> 'FAILED' or last_error is not null)
);

create index notification_due on notification (next_attempt_at) where state = 'PENDING';
