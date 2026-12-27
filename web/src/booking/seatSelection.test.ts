import { describe, expect, it } from 'vitest';
import { emptySelection, selectionReducer, type SeatSelection, type SelectionAction } from './seatSelection';

const toggle = (seat: string): SelectionAction => ({ type: 'toggle', seat });
const seatsA = (count: number) => Array.from({ length: count }, (_, i) => 'A:1:' + (i + 1));
const run = (actions: SelectionAction[], from: SeatSelection = emptySelection) => actions.reduce(selectionReducer, from);

function seededRandom(seed: number): () => number {
  let a = seed;
  return () => {
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

describe('selectionReducer', () => {
  it('toggling an unselected seat adds it in click order', () => {
    const state = run([toggle('A:1:3'), toggle('A:1:1'), toggle('B:2:2')]);

    expect(state.seats).toEqual(['A:1:3', 'A:1:1', 'B:2:2']);
    expect(state.notice).toBeNull();
  });

  it('toggling a selected seat removes it', () => {
    const state = run([toggle('A:1:1'), toggle('A:1:2'), toggle('A:1:3'), toggle('A:1:2')]);

    expect(state.seats).toEqual(['A:1:1', 'A:1:3']);
  });

  it('the ninth seat is refused with a limit notice and nothing else changes', () => {
    const eight = run(seatsA(8).map(toggle));
    expect(eight.seats).toHaveLength(8);

    const refused = selectionReducer(eight, toggle('A:1:9'));

    expect(refused.seats).toEqual(eight.seats);
    expect(refused.notice).toEqual({ kind: 'limit' });
    expect(selectionReducer(refused, toggle('A:1:9'))).toBe(refused);
  });

  it('a successful toggle clears the notice, a refused one does not touch the seats', () => {
    const refused = run([...seatsA(8).map(toggle), toggle('A:1:9')]);
    expect(refused.notice).toEqual({ kind: 'limit' });

    const freed = selectionReducer(refused, toggle('A:1:8'));

    expect(freed.notice).toBeNull();
    expect(freed.seats).toEqual(seatsA(7));
    expect(selectionReducer(freed, toggle('A:1:9')).seats).toEqual([...seatsA(7), 'A:1:9']);
  });

  it('prune removes seats no longer available and reports them in a lost notice', () => {
    const state = run([toggle('A:1:1'), toggle('A:1:2'), toggle('A:1:3')]);

    const pruned = selectionReducer(state, { type: 'prune', available: new Set(['A:1:2', 'A:1:3', 'A:1:9']) });

    expect(pruned.seats).toEqual(['A:1:2', 'A:1:3']);
    expect(pruned.notice).toEqual({ kind: 'lost', seats: ['A:1:1'] });
  });

  it('prune with every seat still available returns the same object', () => {
    const state = run([toggle('A:1:1'), toggle('A:1:2')]);

    expect(selectionReducer(state, { type: 'prune', available: new Set(['A:1:1', 'A:1:2', 'A:1:3']) })).toBe(state);
  });

  it('a prune that loses nothing keeps the notice of the earlier prune', () => {
    const state = run([toggle('A:1:1'), toggle('A:1:2')]);
    const pruned = selectionReducer(state, { type: 'prune', available: new Set(['A:1:2']) });

    expect(selectionReducer(pruned, { type: 'prune', available: new Set(['A:1:2']) })).toBe(pruned);
  });

  it('clear empties the selection and leaves an empty one alone', () => {
    const state = run([toggle('A:1:1'), toggle('A:1:2')]);

    expect(selectionReducer(state, { type: 'clear' })).toEqual({ seats: [], notice: null });
    expect(selectionReducer(emptySelection, { type: 'clear' })).toBe(emptySelection);
  });

  it('200 seeded random toggles never exceed 8 seats and agree with a plain model', () => {
    const random = seededRandom(20261227);
    const pool = Array.from({ length: 12 }, (_, i) => 'A:1:' + (i + 1));
    let state = emptySelection;
    let model: string[] = [];
    let mostSeats = 0;
    let refusals = 0;

    for (let step = 0; step < 200; step += 1) {
      const unselected = pool.filter((s) => !model.includes(s));
      const from = random() < 0.75 && unselected.length > 0 ? unselected : pool;
      const seat = from[Math.floor(random() * from.length)];
      if (model.includes(seat)) model = model.filter((s) => s !== seat);
      else if (model.length < 8) model = [...model, seat];
      else refusals += 1;
      state = selectionReducer(state, toggle(seat));

      expect(state.seats.length).toBeLessThanOrEqual(8);
      expect(new Set(state.seats).size).toBe(state.seats.length);
      expect(state.seats).toEqual(model);
      mostSeats = Math.max(mostSeats, state.seats.length);
    }

    expect(mostSeats).toBe(8);
    expect(refusals).toBeGreaterThan(0);
  });
});
