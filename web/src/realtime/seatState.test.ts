// @vitest-environment node
import { describe, expect, it } from 'vitest';
import type { SeatDelta } from '../api/types';
import type { SeatStatuses } from './seatState';
import {
  abandonSnapshot,
  applyDelta,
  applySnapshot,
  BUFFER_LIMIT,
  beginSnapshot,
  emptySeatState,
  markStale,
  parseSeatDelta,
  type SeatState,
} from './seatState';

const EVENT = 'e1';
const delta = (status: SeatDelta['status'], seats: string[], version = 1): SeatDelta => ({ eventId: EVENT, status, seats, version });
const held = (...seats: string[]) => delta('HELD', seats);
const sold = (...seats: string[]) => delta('SOLD', seats);
const free = (...seats: string[]) => delta('AVAILABLE', seats);
const seatsOf = (letters: string): SeatStatuses =>
  Object.fromEntries([...letters].map((ch, i) => ['A:1:' + (i + 1), ch === 'H' ? 'held' : ch === 'S' ? 'sold' : 'available'])) as SeatStatuses;

function run(steps: ((s: SeatState) => SeatState)[], from: SeatState = emptySeatState): SeatState {
  return steps.reduce((state, step) => step(state), from);
}

function request(state: SeatState) {
  const begun = beginSnapshot(state);
  return { state: begun.state, mark: begun.mark };
}

describe('seatState: snapshot and deltas', () => {
  it('aDeltaBeforeTheSnapshotIsReplayedAfterIt', () => {
    const begun = request(emptySeatState);
    const withDelta = applyDelta(begun.state, held('A:1:1'));
    expect(withDelta.statuses).toBeUndefined();

    const state = applySnapshot(withDelta, seatsOf('AAA'), begun.mark);

    expect(state.statuses).toEqual(seatsOf('HAA'));
  });

  it('aDeltaOlderThanTheSnapshotIsReplayedAndTheNextDeltaOfThatSeatCorrectsIt', () => {
    const begun = request(emptySeatState);
    const afterOld = applyDelta(begun.state, held('A:1:1'));

    const replayed = applySnapshot(afterOld, seatsOf('SAA'), begun.mark);
    expect(replayed.statuses).toEqual(seatsOf('HAA'));

    const corrected = applyDelta(replayed, sold('A:1:1'));
    expect(corrected.statuses).toEqual(seatsOf('SAA'));
  });

  it('lastWritePerSeatWins', () => {
    const begun = request(emptySeatState);
    const state = run(
      [(s) => applyDelta(s, held('A:1:1', 'A:1:2')), (s) => applyDelta(s, free('A:1:1')), (s) => applyDelta(s, sold('A:1:2'))],
      begun.state,
    );

    expect(applySnapshot(state, seatsOf('AAA'), begun.mark).statuses).toEqual(seatsOf('AS' + 'A'));
  });

  it('versionIsNeverUsedToDrop', () => {
    const begun = request(emptySeatState);
    const snapshot = applySnapshot(begun.state, seatsOf('AAA'), begun.mark);

    const state = run([(s) => applyDelta(s, delta('HELD', ['A:1:1'], 6342)), (s) => applyDelta(s, delta('SOLD', ['A:1:1'], 209))], snapshot);

    expect(state.statuses).toEqual(seatsOf('SAA'));
  });

  it('theBufferIsCappedAt500AndAsksForANewSnapshot', () => {
    const begun = request(emptySeatState);
    let state = begun.state;
    for (let i = 0; i < BUFFER_LIMIT; i++) state = applyDelta(state, i % 2 === 0 ? held('A:1:1') : free('A:1:1'));
    expect(state.buffer).toHaveLength(BUFFER_LIMIT);
    expect(state.stale).toBe(false);

    state = applyDelta(state, held('A:1:2'));

    expect(state.buffer.length).toBeLessThanOrEqual(BUFFER_LIMIT);
    expect(state.stale).toBe(true);
    const again = request(state);
    expect(again.state.stale).toBe(false);
  });

  it('aSnapshotRequestedBeforeAnOverflowIsNotAppliedBecauseItsDeltasAreGone', () => {
    const first = request(emptySeatState);
    let state = applySnapshot(first.state, seatsOf('AAA'), first.mark);
    const second = request(state);
    state = second.state;
    for (let i = 0; i <= BUFFER_LIMIT; i++) state = applyDelta(state, i % 2 === 0 ? held('A:1:1') : free('A:1:1'));
    expect(state.stale).toBe(true);
    const before = state.statuses;

    const ignored = applySnapshot(state, seatsOf('SSS'), second.mark);

    expect(ignored).toBe(state);
    expect(ignored.statuses).toBe(before);
  });
});

describe('seatState: requests in flight', () => {
  it('aLateAnswerOfAnOlderRequestIsIgnoredOnceANewerOneWasApplied', () => {
    const older = request(emptySeatState);
    const newer = request(older.state);
    const applied = applySnapshot(newer.state, seatsOf('HAA'), newer.mark);

    const state = applySnapshot(applied, seatsOf('AAA'), older.mark);

    expect(state).toBe(applied);
    expect(state.statuses).toEqual(seatsOf('HAA'));
  });

  it('theOlderAnswerFirstKeepsTheDeltasTheNewerRequestStillNeeds', () => {
    const older = request(emptySeatState);
    const afterFirstDelta = applyDelta(older.state, held('A:1:1'));
    const newer = request(afterFirstDelta);
    const afterSecondDelta = applyDelta(newer.state, sold('A:1:2'));

    const first = applySnapshot(afterSecondDelta, seatsOf('AAA'), older.mark);
    expect(first.statuses).toEqual(seatsOf('HSA'));

    const second = applySnapshot(first, seatsOf('HAA'), newer.mark);
    expect(second.statuses).toEqual(seatsOf('HSA'));
    expect(second.buffer).toEqual([]);
  });

  it('aSnapshotThatNobodyAskedForIsIgnored', () => {
    const state = applySnapshot(emptySeatState, seatsOf('AAA'), 99);

    expect(state).toBe(emptySeatState);
  });

  it('aFailedRequestStopsHoldingDeltasBack', () => {
    const begun = request(emptySeatState);
    const withDelta = applyDelta(begun.state, held('A:1:1'));
    expect(withDelta.buffer).toHaveLength(1);

    const state = abandonSnapshot(withDelta, begun.mark);

    expect(state.requests).toEqual([]);
    expect(state.buffer).toEqual([]);
  });

  it('withNoRequestInFlightNothingIsBuffered', () => {
    const begun = request(emptySeatState);
    const snapshot = applySnapshot(begun.state, seatsOf('AAA'), begun.mark);

    const state = applyDelta(snapshot, held('A:1:1'));

    expect(state.buffer).toEqual([]);
    expect(state.statuses).toEqual(seatsOf('HAA'));
  });

  it('markStaleDropsWhatItBufferedAndAsksForANewSnapshot', () => {
    const begun = request(emptySeatState);
    const state = markStale(applyDelta(begun.state, held('A:1:1')));

    expect(state.stale).toBe(true);
    expect(state.buffer).toEqual([]);
    expect(applySnapshot(state, seatsOf('AAA'), begun.mark)).toBe(state);
  });
});

describe('seatState: a repair that fails', () => {
  const known = () => {
    const first = request(emptySeatState);
    return applySnapshot(first.state, seatsOf('AAA'), first.mark);
  };
  const stale = () => markStale(known());

  it('aFailedRepairAsksForTheNextOneAgain', () => {
    const repair = request(stale());
    expect(repair.state.stale).toBe(false);

    const state = abandonSnapshot(repair.state, repair.mark);

    expect(state.stale).toBe(true);
  });

  it('aFailedRequestThatWasNotARepairDoesNotAskForOne', () => {
    const plain = request(known());

    const state = abandonSnapshot(plain.state, plain.mark);

    expect(state.stale).toBe(false);
  });

  it('aRepairThatWasReplacedByANewerAnswerLeavesNothingToAskFor', () => {
    const first = request(stale());
    const second = request(first.state);
    const answered = applySnapshot(second.state, seatsOf('AHA'), second.mark);

    const state = abandonSnapshot(answered, first.mark);

    expect(state.stale).toBe(false);
    expect(state.statuses).toEqual(seatsOf('AHA'));
  });

  it('aRepairIsOnlyLostWhenNoOtherRepairIsStillInFlight', () => {
    const first = request(stale());
    const second = request(first.state);

    const afterFirst = abandonSnapshot(second.state, first.mark);
    expect(afterFirst.stale).toBe(false);
    const afterSecond = abandonSnapshot(afterFirst, second.mark);

    expect(afterSecond.stale).toBe(true);
  });

  it('aRepairThatSucceedsLeavesNoFlagAndTheFlagCanBeRaisedAgain', () => {
    const repair = request(stale());
    const repaired = applySnapshot(repair.state, seatsOf('AHA'), repair.mark);
    expect(repaired.stale).toBe(false);

    expect(markStale(repaired).stale).toBe(true);
  });
});

describe('seatState: what a delta may change', () => {
  const ready = () => {
    const begun = request(emptySeatState);
    return applySnapshot(begun.state, seatsOf('AAA'), begun.mark);
  };

  it('neverBuildsAMapBeforeTheFirstSnapshot', () => {
    expect(applyDelta(emptySeatState, held('A:1:1')).statuses).toBeUndefined();
  });

  it('ignoresASeatTheSnapshotDoesNotKnow', () => {
    const state = applyDelta(ready(), held('Z:9:9'));

    expect(state.statuses).toEqual(seatsOf('AAA'));
  });

  it('ignoresKeysThatOnlyExistOnObjectPrototypes', () => {
    const state = applyDelta(ready(), held('constructor', '__proto__', 'toString'));

    expect(Object.keys(state.statuses ?? {})).toEqual(Object.keys(seatsOf('AAA')));
  });

  it('keepsTheSameMapWhenNothingChanges', () => {
    const state = ready();

    expect(applyDelta(state, free('A:1:1')).statuses).toBe(state.statuses);
  });

  it('mapsTheWireStatusesToTheSeatMapStatuses', () => {
    const state = run([(s) => applyDelta(s, held('A:1:1')), (s) => applyDelta(s, sold('A:1:2'))], ready());

    expect(state.statuses).toEqual(seatsOf('HSA'));
    expect(applyDelta(state, free('A:1:1', 'A:1:2')).statuses).toEqual(seatsOf('AAA'));
  });
});

describe('parseSeatDelta', () => {
  const wire = (overrides: Record<string, unknown> = {}) =>
    JSON.stringify({ eventId: EVENT, status: 'HELD', seats: ['A:1:1'], version: 6341, ...overrides });

  it('readsTheGoldenShapes', () => {
    expect(parseSeatDelta(wire())).toEqual({ eventId: EVENT, status: 'HELD', seats: ['A:1:1'], version: 6341 });
    expect(parseSeatDelta(wire({ status: 'AVAILABLE', reason: 'EXPIRED' }))).toEqual({
      eventId: EVENT,
      status: 'AVAILABLE',
      seats: ['A:1:1'],
      version: 6341,
      reason: 'EXPIRED',
    });
  });

  it.each([
    ['not json', 'nope'],
    ['an array', '[]'],
    ['null', 'null'],
    ['no event id', wire({ eventId: undefined })],
    ['an unknown status', wire({ status: 'BROKEN' })],
    ['seats that are not an array', wire({ seats: 'A:1:1' })],
    ['a seat that is not a string', wire({ seats: [1] })],
    ['a version that is not a number', wire({ version: '7' })],
  ])('refuses %s', (_name, data) => {
    expect(parseSeatDelta(data)).toBeNull();
  });

  it('dropsAReasonItDoesNotKnow', () => {
    expect(parseSeatDelta(wire({ status: 'AVAILABLE', reason: 'SOMETHING' }))).toEqual({
      eventId: EVENT,
      status: 'AVAILABLE',
      seats: ['A:1:1'],
      version: 6341,
    });
  });
});
