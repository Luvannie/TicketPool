create table outbox (
  id          bigint generated always as identity primary key,
  message_id  uuid         not null unique,
  topic       varchar(200) not null,
  message_key varchar(200) not null,
  type        varchar(100) not null,
  envelope    jsonb        not null,
  created_at  timestamptz  not null default now(),
  sent_at     timestamptz
);

create index outbox_unsent on outbox (id) where sent_at is null;

create table processed_messages (
  message_id   uuid         not null,
  consumer     varchar(100) not null,
  processed_at timestamptz  not null default now(),
  primary key (message_id, consumer)
);
