import { apiGet } from './client';
import type { TicketView } from './types';

export const notificationApi = {
  ticket: (token: string, bookingId: string, signal?: AbortSignal): Promise<TicketView> =>
    apiGet<TicketView>('/api/notifications/' + encodeURIComponent(bookingId) + '/ticket', token, signal),
};
