export interface SseFrame {
  event: string;
  data: string;
}

/**
 * Turns the text of a Server-Sent Events stream into frames. Lines end with LF or CRLF; a frame ends at a blank line and
 * counts only if it has a data line; comments and unknown fields are skipped. A frame still open when the input ends is dropped.
 */
export function createSseParser(onFrame: (frame: SseFrame) => void): { push(chunk: string): void } {
  let tail = '';
  let event = '';
  let data: string[] = [];

  const readLine = (raw: string) => {
    const line = raw.endsWith('\r') ? raw.slice(0, -1) : raw;
    if (line === '') {
      const frame = data.length > 0 ? { event: event === '' ? 'message' : event, data: data.join('\n') } : null;
      event = '';
      data = [];
      if (frame) onFrame(frame);
      return;
    }
    if (line.startsWith(':')) return;
    const colon = line.indexOf(':');
    const field = colon === -1 ? line : line.slice(0, colon);
    let value = colon === -1 ? '' : line.slice(colon + 1);
    if (value.startsWith(' ')) value = value.slice(1);
    if (field === 'event') event = value;
    else if (field === 'data') data.push(value);
  };

  return {
    push(chunk) {
      let from = 0;
      for (let end = chunk.indexOf('\n'); end !== -1; end = chunk.indexOf('\n', from)) {
        const line = tail + chunk.slice(from, end);
        tail = '';
        from = end + 1;
        readLine(line);
      }
      tail += chunk.slice(from);
    },
  };
}
