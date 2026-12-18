import path from 'node:path';
import { MatchersV3, PactV4 } from '@pact-foundation/pact';
import { describe, expect, it } from 'vitest';
import { ApiError } from './client';
import { createEventsApi } from './events';

const { eachLike, integer, like, regex, string } = MatchersV3;

const UUID = '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}';
const EVENT_ID = 'e0000000-0000-4000-8000-000000000001';
const MISSING_ID = '00000000-0000-4000-8000-000000000000';
const AUTH = { Authorization: 'Bearer token' };

const pact = new PactV4({
  consumer: 'ticketpool-web',
  provider: 'event-catalog',
  dir: path.resolve(import.meta.dirname, '../../../pacts'),
});

describe('event-catalog contract', () => {
  it('lists published events', async () => {
    await pact
      .addInteraction()
      .given('published events exist')
      .uponReceiving('a request for the first page of events')
      .withRequest('GET', '/api/events', (b) => {
        b.query({ page: '0', size: '20' });
        b.headers(AUTH);
      })
      .willRespondWith(200, (b) => {
        b.jsonBody({
          items: eachLike({
            id: regex(UUID, EVENT_ID),
            title: string('Hòa nhạc Mùa Xuân'),
            startsAt: string('2027-03-15T19:30:00Z'),
            venueName: string('Nhà hát Lớn'),
          }),
          page: integer(0),
          size: integer(20),
          total: integer(1),
        });
      })
      .executeTest(async (mockServer) => {
        const page = await createEventsApi(mockServer.url).list('token');
        expect(page.items.length).toBeGreaterThan(0);
        expect(page.items[0].title).toBeTruthy();
      });
  });

  it('gets one event', async () => {
    await pact
      .addInteraction()
      .given('event ' + EVENT_ID + ' exists')
      .uponReceiving('a request for one event')
      .withRequest('GET', '/api/events/' + EVENT_ID, (b) => {
        b.headers(AUTH);
      })
      .willRespondWith(200, (b) => {
        b.jsonBody({
          id: regex(UUID, EVENT_ID),
          title: string('Hòa nhạc Mùa Xuân'),
          startsAt: string('2027-03-15T19:30:00Z'),
          venue: { id: regex(UUID, '11111111-1111-4111-8111-111111111111'), name: string('Nhà hát Lớn') },
        });
      })
      .executeTest(async (mockServer) => {
        const event = await createEventsApi(mockServer.url).get('token', EVENT_ID);
        expect(event.venue.name).toBeTruthy();
      });
  });

  it('gets the layout of one event', async () => {
    await pact
      .addInteraction()
      .given('event ' + EVENT_ID + ' exists')
      .uponReceiving('a request for the layout of one event')
      .withRequest('GET', '/api/events/' + EVENT_ID + '/layout', (b) => {
        b.headers(AUTH);
      })
      .willRespondWith(200, (b) => {
        b.jsonBody({
          eventId: regex(UUID, EVENT_ID),
          sections: eachLike({
            code: string('A'),
            name: string('Khu A'),
            rows: eachLike({ label: string('1'), seatCount: integer(12) }),
          }),
        });
      })
      .executeTest(async (mockServer) => {
        const layout = await createEventsApi(mockServer.url).layout('token', EVENT_ID);
        expect(layout.sections[0].rows[0].seatCount).toBeGreaterThan(0);
      });
  });

  it('reports a missing event with a business code', async () => {
    await pact
      .addInteraction()
      .given('event ' + MISSING_ID + ' does not exist')
      .uponReceiving('a request for an event that does not exist')
      .withRequest('GET', '/api/events/' + MISSING_ID, (b) => {
        b.headers(AUTH);
      })
      .willRespondWith(404, (b) => {
        b.headers({ 'Content-Type': 'application/problem+json' });
        b.jsonBody({ code: like('EVENT_NOT_FOUND') });
      })
      .executeTest(async (mockServer) => {
        const error = await createEventsApi(mockServer.url)
          .get('token', MISSING_ID)
          .catch((e: unknown) => e);
        expect(error).toBeInstanceOf(ApiError);
        expect((error as ApiError).status).toBe(404);
        expect((error as ApiError).body?.code).toBe('EVENT_NOT_FOUND');
      });
  });
});
