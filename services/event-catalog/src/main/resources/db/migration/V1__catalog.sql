create table venue (
  id   uuid primary key,
  name varchar(200) not null
);

create table section (
  id         uuid primary key,
  venue_id   uuid not null references venue (id),
  code       varchar(20) not null,
  name       varchar(200) not null,
  sort_order int not null,
  unique (venue_id, code)
);

create table seat_row (
  id         uuid primary key,
  section_id uuid not null references section (id),
  label      varchar(20) not null,
  seat_count int not null check (seat_count between 1 and 100),
  sort_order int not null,
  unique (section_id, label)
);

create table event (
  id        uuid primary key,
  venue_id  uuid not null references venue (id),
  title     varchar(200) not null,
  starts_at timestamptz not null,
  status    varchar(20) not null check (status in ('DRAFT', 'PUBLISHED'))
);

create index event_status_starts_at on event (status, starts_at);
create index section_venue on section (venue_id);
create index seat_row_section on seat_row (section_id);
