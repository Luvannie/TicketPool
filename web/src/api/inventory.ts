import { apiGet } from './client';
import type { SeatSnapshot } from './types';

export function createInventoryApi(baseUrl = '') {
  return {
    snapshot: (token: string, eventId: string, signal?: AbortSignal) =>
      apiGet<SeatSnapshot>(baseUrl + '/api/inventory/events/' + eventId + '/seats', token, signal),
  };
}

export const inventoryApi = createInventoryApi();
