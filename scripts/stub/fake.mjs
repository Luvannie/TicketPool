// Docker và curl giả cho scripts/test-verify-phase5b-stub.sh: một container notification trong một file JSON ($FAKE_STATE), không mạng, không container thật.
// Gọi: node fake.mjs docker|curl ARGS... Mỗi lần gọi đọc và ghi state dưới một khóa thư mục; $FAKE_STATE.events ghi lại stop/up để test chờ đúng lúc.
import crypto from 'node:crypto';
import fs from 'node:fs';

const STATE = process.env.FAKE_STATE;
const SLOW_MS = Number(process.env.FAKE_SLOW || 0);
const DEFAULT_BACKOFF = '1s,5s,30s,2m,10m';
const DEFAULT_MODE = 'NONE';
// What compose resolves for the notification service: an exported value first, then the fake .env, then the default of compose.yaml.
const resolved = {
  NOTIFICATION_DELIVERY_BACKOFF: () => process.env.NOTIFICATION_DELIVERY_BACKOFF || process.env.FAKE_DOTENV_BACKOFF || DEFAULT_BACKOFF,
  NOTIFICATION_MAIL_FAIL_MODE: () => process.env.NOTIFICATION_MAIL_FAIL_MODE || process.env.FAKE_DOTENV_MODE || DEFAULT_MODE,
};
const [tool, ...args] = process.argv.slice(2);

const sleep = (ms) => Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, ms);
const finish = (text, code = 0) => {
  if (text !== '') process.stdout.write(text);
  process.exit(code);
};
const note = (line) => fs.appendFileSync(STATE + '.events', line + '\n');

function transact(change) {
  const lock = STATE + '.lock';
  for (let tries = 0; ; tries++) {
    try {
      fs.mkdirSync(lock);
      break;
    } catch {
      if (tries > 2000) throw new Error('state lock');
      sleep(5);
    }
  }
  try {
    const state = JSON.parse(fs.readFileSync(STATE));
    const result = change(state);
    fs.writeFileSync(STATE, JSON.stringify(state));
    return result;
  } finally {
    fs.rmdirSync(lock);
  }
}
const read = () => transact((state) => state);

function store(state, id, owner, email) {
  if (state.rows[id]) return;
  if (email === null) {
    state.rows[id] = { owner, row: 'NO_RECIPIENT:0:-:true' };
    return;
  }
  const failing = state.mode === 'ALWAYS' || /@fail\./.test(email || '');
  for (let attempt = 1; attempt <= (failing ? 6 : 1); attempt++) state.log.push('INFO ticket mail bookingId=' + id + ' attempt=' + attempt);
  state.rows[id] = { owner, row: failing ? 'FAILED:6:INJECTED:true' : 'SENT:1:-:true' };
}

function docker() {
  const line = args.join(' ');
  if (args[0] === 'inspect') {
    const state = read();
    if (!state.exists) finish('Error: No such object\n', 1);
    const format = args[2];
    if (format === 'x') finish('x\n');
    if (format === '{{.State.Running}}') finish(state.running + '\n');
    if (format === '{{.State.Health.Status}}') finish((state.running ? state.health : 'unhealthy') + '\n');
    if (format.includes('.Config.Env'))
      finish('NOTIFICATION_DELIVERY_BACKOFF=' + state.backoff + '\nNOTIFICATION_MAIL_FAIL_MODE=' + state.mode + '\nNOTIFICATION_MAIL_SMTP_HOST=' + state.smtp + '\n');
    finish('fake docker: unknown inspect format ' + format + '\n', 9);
  }
  if (args[0] === 'exec') finish(new Date().toISOString().slice(0, 19) + 'Z\n');
  if (args[0] === 'logs') finish(read().log.join('\n') + '\n');
  if (args[0] === 'compose') {
    if (line.includes(' config ')) {
      const environment = Object.fromEntries(Object.entries(resolved).map(([name, value]) => [name, value()]));
      finish(JSON.stringify({ name: 'ticketpool', services: { notification: { environment } } }) + '\n');
    }
    if (line.includes(' ps ')) {
      const state = read();
      finish(state.core === false ? '' : 'postgres\nkafka\nredis\n' + (state.running ? 'notification\n' : ''));
    }
    if (line.includes('psql')) {
      if (read().core === false) finish('', 1);
      const query = args.at(-1);
      finish(
        transact((state) => {
          if (/^delete/.test(query)) {
            for (const id in state.rows) if (state.rows[id].owner === 'verify-5b') delete state.rows[id];
            return 'DELETE\n';
          }
          if (/count/.test(query)) return (state.pending || 0) + '\n';
          const found = query.match(/'([0-9a-f-]{36})'/);
          const row = found && state.rows[found[1]];
          if (/md5/.test(query)) return row ? crypto.createHash('md5').update(row.row).digest('hex') + '\n' : '';
          return row ? row.row + '\n' : '';
        }),
      );
    }
    if (line.includes('producer')) {
      const input = fs.readFileSync(0, 'utf8');
      transact((state) => {
        const payload = JSON.parse(input.slice(input.indexOf('#') + 1)).payload;
        store(state, payload.bookingId, payload.owner, payload.contactEmail);
      });
      finish('');
    }
    if (line.includes(' stop ')) {
      transact((state) => void (state.running = false));
      note('stop begin');
      sleep(SLOW_MS);
      note('stop end');
      finish('');
    }
    if (line.includes(' up ')) {
      const mode = resolved.NOTIFICATION_MAIL_FAIL_MODE();
      note('up begin mode=' + mode);
      sleep(SLOW_MS);
      if (process.env.FAKE_UP_FAIL) finish('', 1);
      const bookings = transact((state) => {
        Object.assign(state, {
          exists: true,
          running: true,
          health: state.core === false ? 'starting' : 'healthy',
          log: [],
          backoff: resolved.NOTIFICATION_DELIVERY_BACKOFF(),
          mode,
          smtp: process.env.NOTIFICATION_MAIL_SMTP_HOST || '',
        });
        return state.bookings.length;
      });
      note('up end mode=' + mode + ' smtp=[' + (process.env.NOTIFICATION_MAIL_SMTP_HOST || '') + '] bookings=' + bookings);
      finish('');
    }
  }
  finish('fake docker: unknown ' + line.slice(0, 80) + '\n', 9);
}

function curl() {
  const url = args.find((a) => a.startsWith('http'));
  const headers = args.filter((_, i) => args[i - 1] === '-H').join('|');
  const answer = (code, body) => finish(body + (args.includes('-w') ? '\n' + code : ''));
  if (url.includes('openid-connect')) finish(JSON.stringify({ access_token: 'tok-' + args.join(' ').match(/username=(\w+)/)[1] }));
  if (url.endsWith('/open')) answer(200, '{}');
  if (url.endsWith('/seats')) answer(200, JSON.stringify({ sections: [{ code: 'C', rows: [{ label: '1', seats: 'AAAA' }] }] }));
  if (url.endsWith('/api/bookings')) {
    const id = crypto.randomUUID();
    transact((state) => {
      state.bookings.push(id);
      store(state, id, 'alice', 'a@example.test');
    });
    answer(202, JSON.stringify({ id }));
  }
  if (/bookings\/[0-9a-f-]+$/.test(url)) answer(200, '{"state":"CONFIRMED"}');
  const ticket = url.match(/notifications\/([0-9a-f-]+)\/ticket/);
  if (ticket) {
    const state = read();
    if (!state.running) answer(500, '{}');
    if (!headers.includes('Bearer')) answer(401, '');
    if (headers.includes('text/html')) answer(406, '');
    if (headers.includes('tok-alice') && state.bookings.includes(ticket[1]) && state.rows[ticket[1]])
      answer(200, JSON.stringify({ ticketCode: 'TP-' + ticket[1].slice(0, 8).toUpperCase(), seats: ['C:1:4'] }));
    answer(404, '{"code":"TICKET_NOT_FOUND"}');
  }
  if (url.includes(':18025')) answer(200, JSON.stringify({ messages: read().bookings.map((id) => ({ Subject: 'TP-' + id.slice(0, 8).toUpperCase() })) }));
  answer(404, '{}');
}

if (tool === 'docker') docker();
else if (tool === 'curl') curl();
else finish('fake: unknown tool ' + tool + '\n', 9);
