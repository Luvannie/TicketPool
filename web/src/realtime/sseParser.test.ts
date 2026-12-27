// @vitest-environment node
import { describe, expect, it } from 'vitest';
import { goldenFrames, goldenText } from './frames.fixture';
import { createSseParser, type SseFrame } from './sseParser';

function parse(chunks: readonly string[]): SseFrame[] {
  const frames: SseFrame[] = [];
  const parser = createSseParser((frame) => frames.push(frame));
  for (const chunk of chunks) parser.push(chunk);
  return frames;
}

const crlf = (text: string) => text.replace(/\n/g, '\r\n');

/** Every way to cut the text into two chunks, the empty first and the empty last included. */
function splitPointsThatChangeTheFrames(text: string, expected: readonly SseFrame[]): number[] {
  const bad: number[] = [];
  for (let i = 0; i <= text.length; i++) {
    if (JSON.stringify(parse([text.slice(0, i), text.slice(i)])) !== JSON.stringify(expected)) bad.push(i);
  }
  return bad;
}

describe('createSseParser', () => {
  it('parsesTheGoldenFileIntoFiveFramesInOrder', () => {
    const frames = parse([goldenText]);

    expect(frames.map((f) => f.event)).toEqual(['ready', 'seats', 'seats', 'ping', 'resync']);
    expect(frames).toEqual(goldenFrames);
    expect(frames[1] && JSON.parse(frames[1].data)).toEqual({
      eventId: 'e0000000-0000-4000-8000-000000000001',
      status: 'HELD',
      seats: ['A:1:1'],
      version: 6341,
    });
  });

  it('acceptsAFrameSplitAtEveryCharacterBoundary', () => {
    expect(parse(goldenText.split(''))).toEqual(goldenFrames);
    expect(splitPointsThatChangeTheFrames(goldenText, goldenFrames)).toEqual([]);
  });

  it('handlesCrLf', () => {
    const text = crlf(goldenText);

    expect(text).toContain('\r\n');
    expect(parse([text])).toEqual(goldenFrames);
    expect(parse(text.split(''))).toEqual(goldenFrames);
    expect(splitPointsThatChangeTheFrames(text, goldenFrames)).toEqual([]);
  });

  it('ignoresCommentLinesAndUnknownFields', () => {
    const text = [': keep-alive', 'id: 7', 'retry: 3000', 'foo: bar', 'event: seats', ': another comment', 'data: {"a":1}', '', ''].join('\n');

    expect(parse([text])).toEqual([{ event: 'seats', data: '{"a":1}' }]);
    expect(parse(text.split(''))).toEqual([{ event: 'seats', data: '{"a":1}' }]);
  });

  it('joinsMultiLineData', () => {
    const text = 'event: note\ndata: first\ndata: second\ndata:\ndata: fourth\n\n';

    expect(parse([text])).toEqual([{ event: 'note', data: 'first\nsecond\n\nfourth' }]);
    expect(parse(text.split(''))).toEqual([{ event: 'note', data: 'first\nsecond\n\nfourth' }]);
  });

  it('acceptsDataWithAndWithoutTheSpaceAfterTheColon', () => {
    expect(parse(['event:a\ndata:x\n\n', 'event: b\ndata: x\n\n'])).toEqual([
      { event: 'a', data: 'x' },
      { event: 'b', data: 'x' },
    ]);
    expect(parse(['data:  two spaces\n\n'])).toEqual([{ event: 'message', data: ' two spaces' }]);
    expect(parse(['data: a:b\n\n'])).toEqual([{ event: 'message', data: 'a:b' }]);
  });

  it('aFrameIsDeliveredAtItsBlankLineAndNotBefore', () => {
    const frames: SseFrame[] = [];
    const parser = createSseParser((frame) => frames.push(frame));

    parser.push('event: ping\ndata: {}\n');
    expect(frames).toEqual([]);
    parser.push('\n');
    expect(frames).toEqual([{ event: 'ping', data: '{}' }]);
  });

  it('aBlockWithoutDataIsNotAFrameAndItsEventNameDoesNotLeakIntoTheNextOne', () => {
    expect(parse(['event: ghost\n\ndata: x\n\n'])).toEqual([{ event: 'message', data: 'x' }]);
  });

  it('anUnterminatedFrameAtTheEndIsDropped', () => {
    expect(parse(['event: ready\ndata: {}\n\nevent: seats\ndata: {"half":'])).toEqual([{ event: 'ready', data: '{}' }]);
  });
});
