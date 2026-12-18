insert into venue (id, name) values ('11111111-1111-4111-8111-111111111111', 'Nhà hát Lớn');

insert into section (id, venue_id, code, name, sort_order) values
  ('a0000000-0000-4000-8000-00000000000a', '11111111-1111-4111-8111-111111111111', 'A', 'Khu A', 1),
  ('a0000000-0000-4000-8000-00000000000b', '11111111-1111-4111-8111-111111111111', 'B', 'Khu B', 2),
  ('a0000000-0000-4000-8000-00000000000c', '11111111-1111-4111-8111-111111111111', 'C', 'Ban công', 3);

insert into seat_row (id, section_id, label, seat_count, sort_order)
select gen_random_uuid(), s.id, g::text, 12, g
from section s cross join generate_series(1, 6) g
where s.code in ('A', 'B') and s.venue_id = '11111111-1111-4111-8111-111111111111';

insert into seat_row (id, section_id, label, seat_count, sort_order)
select gen_random_uuid(), s.id, g::text, 16, g
from section s cross join generate_series(1, 4) g
where s.code = 'C' and s.venue_id = '11111111-1111-4111-8111-111111111111';

insert into event (id, venue_id, title, starts_at, status) values
  ('e0000000-0000-4000-8000-000000000001', '11111111-1111-4111-8111-111111111111', 'Hòa nhạc Mùa Xuân', '2027-03-15T19:30:00Z', 'PUBLISHED'),
  ('e0000000-0000-4000-8000-000000000002', '11111111-1111-4111-8111-111111111111', 'Kịch Romeo và Juliet', '2027-04-02T19:00:00Z', 'PUBLISHED'),
  ('e0000000-0000-4000-8000-000000000003', '11111111-1111-4111-8111-111111111111', 'Đêm nhạc Giáng sinh (nháp)', '2027-12-24T19:00:00Z', 'DRAFT');
