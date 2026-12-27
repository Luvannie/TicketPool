// @vitest-environment node
import { existsSync, readFileSync } from 'node:fs';
import path from 'node:path';
import { describe, expect, it } from 'vitest';

const read = (name: string) => readFileSync(path.join(import.meta.dirname, name), 'utf8');
const importsOf = (source: string) => [...source.matchAll(/(?:from|import)\s+['"]([^'"]+)['"]/g)].map((m) => m[1]);

describe('the stream layer', () => {
  it('theParserTheReaderAndTheBackoffImportNothingButEachOther', () => {
    for (const name of ['sseParser.ts', 'seatStream.ts', 'reconnect.ts']) {
      const outside = importsOf(read(name)).filter((specifier) => specifier !== './sseParser' && specifier !== './reconnect');
      expect(outside, name).toEqual([]);
    }
  });

  it('neverReachesTheSignOutPathBecauseThePollingPathOwnsIt', () => {
    for (const name of ['sseParser.ts', 'seatStream.ts', 'reconnect.ts', 'useSeatStream.ts']) {
      if (!existsSync(path.join(import.meta.dirname, name))) continue;
      expect(read(name), name).not.toMatch(/useSessionGuard|signOutLocally|api\/client|ApiError/);
    }
  });
});
