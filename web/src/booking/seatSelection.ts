export const MAX_SEATS = 8;

export type SelectionNotice = { kind: 'limit' } | { kind: 'lost'; seats: string[] };

export interface SeatSelection {
  seats: readonly string[];
  notice: SelectionNotice | null;
}

export type SelectionAction =
  | { type: 'toggle'; seat: string }
  | { type: 'prune'; available: ReadonlySet<string> }
  | { type: 'clear' };

export const emptySelection: SeatSelection = { seats: [], notice: null };

export function selectionReducer(state: SeatSelection, action: SelectionAction): SeatSelection {
  switch (action.type) {
    case 'toggle': {
      if (state.seats.includes(action.seat)) {
        return { seats: state.seats.filter((seat) => seat !== action.seat), notice: null };
      }
      if (state.seats.length >= MAX_SEATS) {
        return state.notice?.kind === 'limit' ? state : { seats: state.seats, notice: { kind: 'limit' } };
      }
      return { seats: [...state.seats, action.seat], notice: null };
    }
    case 'prune': {
      const lost = state.seats.filter((seat) => !action.available.has(seat));
      if (lost.length === 0) return state;
      return { seats: state.seats.filter((seat) => action.available.has(seat)), notice: { kind: 'lost', seats: lost } };
    }
    case 'clear':
      return state.seats.length === 0 && state.notice === null ? state : emptySelection;
  }
}
