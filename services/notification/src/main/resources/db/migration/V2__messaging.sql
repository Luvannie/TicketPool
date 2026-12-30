create table processed_messages (
  message_id   uuid         not null,
  consumer     varchar(100) not null,
  processed_at timestamptz  not null default now(),
  primary key (message_id, consumer)
);
