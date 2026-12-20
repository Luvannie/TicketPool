create sequence seat_change_seq;

create table seat (
  event_id        uuid        not null,
  section_code    varchar(20) not null,
  row_label       varchar(20) not null,
  seat_number     int         not null check (seat_number >= 1),
  section_order   int         not null,
  row_order       int         not null,
  status          varchar(10) not null check (status in ('AVAILABLE', 'HELD', 'SOLD')),
  hold_id         uuid,
  hold_expires_at timestamptz,
  updated_seq     bigint      not null default nextval('seat_change_seq'),
  primary key (event_id, section_code, row_label, seat_number),
  check (
    (status = 'AVAILABLE' and hold_id is null and hold_expires_at is null)
    or (status = 'HELD' and hold_id is not null and hold_expires_at is not null)
    or (status = 'SOLD' and hold_id is not null and hold_expires_at is null)
  )
);

create index seat_event_seq on seat (event_id, updated_seq);
create index seat_hold on seat (hold_id) where hold_id is not null;

create table hold (
  hold_id    uuid primary key,
  event_id   uuid         not null,
  owner      varchar(100) not null,
  seat_keys  text[]       not null,
  status     varchar(10)  not null check (status in ('ACTIVE', 'CONFIRMED', 'RELEASED')),
  expires_at timestamptz  not null,
  created_at timestamptz  not null default now()
);
