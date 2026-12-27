#!/usr/bin/env node
// Mở N luồng SSE qua gateway bằng một token Keycloak thật, giữ H giây rồi đóng, và in số liệu. Không phụ thuộc gói nào (Node 20 trở lên).
//   SSE_USER=alice SSE_PASSWORD=... node scripts/sse-connections.mjs <N> <H> [eventId]
//   hoặc SSE_TOKEN=... (không cần user/password; token không bao giờ được in)
// Biến môi trường: GATEWAY (mặc định http://localhost:8080), KEYCLOAK_TOKEN_URL, SSE_USER, SSE_PASSWORD, SSE_TOKEN, SSE_RAMP_PER_STEP (50), SSE_RAMP_STEP_MS (100).
// Một luồng chỉ được tính là "connected" khi có 200 VÀ frame "ready". Mọi thứ khác là "failed" (mã HTTP hoặc mã lỗi mạng).
// Dòng "holding" được in khi mọi kết nối đã ngã ngũ: mốc để lấy mẫu "30 s vào giữ". Thoát 0 khi connected = N, 1 nếu không.
// Chỉ in số đếm: không in token, không in nội dung frame.
import http from 'node:http'

const EVENT_DEFAULT = 'e0000000-0000-4000-8000-000000000001'
const gateway = new URL(process.env.GATEWAY ?? 'http://localhost:8080')
const tokenUrl = process.env.KEYCLOAK_TOKEN_URL ?? 'http://localhost:8180/realms/ticketpool/protocol/openid-connect/token'
const rampPerStep = Number(process.env.SSE_RAMP_PER_STEP ?? 50)
const rampStepMs = Number(process.env.SSE_RAMP_STEP_MS ?? 100)
const SETTLE_MS = 20000

const [countArg, holdArg, eventArg] = process.argv.slice(2)
const count = Number(countArg)
const holdSeconds = Number(holdArg)
const eventId = eventArg ?? EVENT_DEFAULT
if (!Number.isInteger(count) || count < 1 || !Number.isFinite(holdSeconds) || holdSeconds < 0) {
  console.error('usage: node scripts/sse-connections.mjs <connections> <hold seconds> [eventId]')
  process.exit(2)
}
if (!/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/.test(eventId)) {
  console.error('the event id must be a lower-case UUID')
  process.exit(2)
}

async function accessToken() {
  if (process.env.SSE_TOKEN) return process.env.SSE_TOKEN
  const { SSE_USER: user, SSE_PASSWORD: password } = process.env
  if (!user || !password) {
    console.error('set SSE_USER and SSE_PASSWORD (or SSE_TOKEN)')
    process.exit(2)
  }
  const body = new URLSearchParams({ client_id: 'ticketpool-cli', grant_type: 'password', username: user, password })
  const response = await fetch(tokenUrl, { method: 'POST', body, signal: AbortSignal.timeout(20000) })
  const json = await response.json().catch(() => ({}))
  if (!response.ok || typeof json.access_token !== 'string') {
    console.error('no access token from ' + tokenUrl + ' (status ' + response.status + ')')
    process.exit(2)
  }
  return json.access_token
}

function secondsLeft(token) {
  try {
    const exp = JSON.parse(Buffer.from(token.split('.')[1], 'base64url').toString('utf8')).exp
    return typeof exp === 'number' ? exp - Date.now() / 1000 : null
  } catch {
    return null
  }
}

const token = await accessToken()
const left = secondsLeft(token)
if (left !== null && left < holdSeconds + 30) {
  console.error('warning: the token has about ' + Math.round(left) + ' s left; the server closes streams at its expiry, so a hold of ' + holdSeconds + ' s may end early')
}

const agent = new http.Agent({ keepAlive: false, maxSockets: Infinity })
const stats = {
  requested: count,
  connected: 0,
  failed: 0,
  statuses: {},
  problemCodes: {},
  networkErrors: {},
  frames: { ready: 0, seats: 0, ping: 0, resync: 0, other: 0 },
  endedEarly: 0,
  resyncReasons: {},
}
const bump = (map, key) => { map[key] = (map[key] ?? 0) + 1 }
const live = new Set()
let settled = 0
let closing = false

function open() {
  const request = http.request(
    {
      agent,
      hostname: gateway.hostname,
      port: gateway.port || 80,
      path: '/api/realtime/events/' + eventId + '/stream',
      method: 'GET',
      headers: { Authorization: 'Bearer ' + token, Accept: 'text/event-stream, application/problem+json;q=0.9' },
    },
    (response) => {
      response.setEncoding('utf8')
      bump(stats.statuses, response.statusCode)
      if (response.statusCode !== 200) {
        let body = ''
        response.on('data', (chunk) => { if (body.length < 4096) body += chunk })
        response.on('end', () => {
          try { bump(stats.problemCodes, JSON.parse(body).code ?? 'none') } catch { bump(stats.problemCodes, 'not-json') }
          stats.failed++
          settled++
        })
        return
      }
      let pending = ''
      let ready = false
      live.add(request)
      response.on('data', (chunk) => {
        pending += chunk
        let end
        while ((end = pending.indexOf('\n\n')) >= 0) {
          const block = pending.slice(0, end)
          pending = pending.slice(end + 2)
          const match = /^event: (.*)$/m.exec(block)
          const name = match ? match[1] : 'other'
          if (name === 'resync') {
            const reason = /"reason":"([A-Z_]+)"/.exec(block)
            bump(stats.resyncReasons, reason ? reason[1] : 'unknown')
          }
          stats.frames[name in stats.frames ? name : 'other']++
          if (name === 'ready' && !ready) {
            ready = true
            stats.connected++
            settled++
          }
        }
      })
      let done = false
      const ended = () => {
        if (done) return
        done = true
        live.delete(request)
        if (!ready) { stats.failed++; bump(stats.networkErrors, 'closed-before-ready'); settled++ }
        else if (!closing) stats.endedEarly++
      }
      response.on('end', ended)
      response.on('error', ended)
      response.on('aborted', ended)
    },
  )
  request.on('error', (error) => {
    if (closing) return
    if (live.delete(request)) return
    stats.failed++
    bump(stats.networkErrors, error.code ?? error.name ?? 'error')
    settled++
  })
  request.end()
}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms))
const startedAt = Date.now()
for (let opened = 0; opened < count; ) {
  for (let i = 0; i < rampPerStep && opened < count; i++, opened++) open()
  if (opened < count) await sleep(rampStepMs)
}
const rampMs = Date.now() - startedAt
const settleDeadline = Date.now() + SETTLE_MS
while (settled < count && Date.now() < settleDeadline) await sleep(100)
const unsettled = count - settled
console.log('holding ' + new Date().toISOString() + ' requested=' + count + ' connected=' + stats.connected + ' failed=' + stats.failed + ' unsettled=' + unsettled + ' ramp_ms=' + rampMs)
await sleep(holdSeconds * 1000)
const stillOpen = live.size
closing = true
console.log('released ' + new Date().toISOString() + ' still_open_at_end=' + stillOpen)
for (const request of live) request.destroy()
agent.destroy()
console.log('summary ' + JSON.stringify({ ...stats, unsettled, rampMs, stillOpenAtEnd: stillOpen, holdSeconds }))
process.exit(stats.connected === count && unsettled === 0 ? 0 : 1)
