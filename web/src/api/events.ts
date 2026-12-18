import { apiGet } from './client';
import type { EventDetail, EventLayout, EventSummary, Page } from './types';

export function createEventsApi(baseUrl = '') {
  return {
    list: (token: string, page = 0, size = 20, signal?: AbortSignal) =>
      apiGet<Page<EventSummary>>(baseUrl + '/api/events?page=' + page + '&size=' + size, token, signal),
    get: (token: string, id: string, signal?: AbortSignal) =>
      apiGet<EventDetail>(baseUrl + '/api/events/' + id, token, signal),
    layout: (token: string, id: string, signal?: AbortSignal) =>
      apiGet<EventLayout>(baseUrl + '/api/events/' + id + '/layout', token, signal),
  };
}

export const eventsApi = createEventsApi();
