import test from 'node:test'
import assert from 'node:assert/strict'
import { createSession, eligible, rate } from './src/services/mockApi.mjs'
import { assess } from './src/services/bureau.mjs'
const data = {
  firstName: 'Sam',
  lastName: 'Test',
  mobile: '0000000000',
  address: 'Test',
  postal: '000000',
  occupation: 'Student',
  email: 'sam@example.com',
  documentType: 'PAN',
  documentNumber: 'MOCKE1005E',
  income: 250000,
  count: 0,
}
function setup(extra = {}, opts = {}) {
  const s = createSession(opts),
    m = s.mock
  const app = m('POST', '/applications', { ...data, ...extra })
  const password = s.mail()[0].value
  const login = () => m('POST', '/auth/login', { username: app.email, password })
  const verify = () => m('POST', '/auth/verify-otp', { code: s.mail()[0].value })
  const change = () => m('POST', '/auth/change-password', { password: 'ValidPass123!' })
  const read = () => m('GET', '/me/portal')
  return {
    s,
    m,
    app,
    login,
    verify,
    change,
    read,
    auth: () => {
      login()
      verify()
      change()
      return read()
    },
  }
}
for (const [value, score] of [
  [49999.99, 50],
  [50000, 150],
  [200000, 150],
  [200000.01, 500],
]) {
  test('boundary ' + value, () => {
    assert.equal(rate(value, 1), score)
    assert.equal(rate(value, 2), 300)
  })
}
for (const [doc, expected, source, bureau] of [
  ['MOCKA1001A', 500, 'retrieved', 782],
  ['MOCKB1002B', 150, 'retrieved', 612],
  ['MOCKC1003C', 300, 'calculated', null],
  ['MOCKD1004D', 50, 'calculated', 500],
  ['MOCKE1005E', 50, 'calculated', null],
  ['000000000001', 300, 'retrieved', 746],
]) {
  test('Independent scores ' + doc, () => {
    const { auth } = setup({
      documentNumber: doc,
      documentType: doc.length === 12 ? 'Aadhaar' : 'PAN',
      income: 1,
    })
    const p = auth()
    assert.equal(p.score, expected)
    assert.equal(p.credit.source, source)
    assert.equal(p.credit.bureauScore, bureau)
    assert.deepEqual(p.eligible, eligible(expected))
    assert.ok(p.credit.assessedAt)
  })
}
test('record retained and updated', () => {
  const store = new Map()
  assert.equal(assess(data, store).score, 500)
  assert.equal(assess({ ...data, income: 300 }, store).credit.source, 'retrieved')
  assert.equal(store.get(data.documentNumber).bank, 500)
})
test('reject bad inputs and duplicate identity', () => {
  const { m } = setup()
  for (const bad of [
    { income: -1 },
    { count: 1.5 },
    { postal: 'invalid' },
    { documentNumber: 'wrong' },
    { documentType: 'Aadhaar' },
    { occupation: 'Employed' },
    { firstName: '' },
  ]) {
    assert.throws(() => createSession().mock('POST', '/applications', { ...data, ...bad }))
  }
  assert.throws(() => m('POST', '/applications', { ...data, email: 'two@example.com' }))
})
test('otp gates, expiry, lockout, resend, old password and session expiry', () => {
  let now = 0
  const { s, m, login, verify, change, read } = setup({}, { now: () => now })
  assert.throws(read)
  login()
  assert.throws(read)
  assert.throws(change)
  now = 120001
  assert.throws(verify, /expired/)
  const resend = () => m('POST', '/auth/resend-otp')
  const old = s.mail()[0].value
  resend()
  assert.throws(() => m('POST', '/auth/verify-otp', { code: old }))
  for (let i = 0; i < 2; i++) assert.throws(() => m('POST', '/auth/verify-otp', { code: 'bad' }))
  assert.throws(verify, /limit/)
  resend()
  verify()
  assert.throws(read)
  assert.throws(() => m('POST', '/auth/change-password', { password: 'weak' }))
  change()
  assert.ok(read().id)
  now += 1800001
  assert.throws(read, /sign in/)
  assert.throws(login)
})
for (const [name, override, status] of [
  ['reject', { documentNumber: 'MOCKR1006R' }, 'Rejected'],
  ['documents', { income: 100 }, 'Additional documents required'],
]) {
  test(name + ' cannot issue', () => {
    const { m, auth } = setup(override),
      p = auth()
    assert.equal(p.status, status)
    assert.ok(p.decision.reason)
    for (const tier of ['Visa', 'Gold', 'Platinum'])
      assert.throws(() => m('POST', '/applications/' + p.id + '/card', { tier, confirmed: true }))
  })
}
test('exact policy, access checks, duplicate issue, PIN validation, audit redaction', () => {
  const { m, auth, read } = setup(
    { documentType: 'Aadhaar', documentNumber: '000000000001' },
    { mode: 'exact' },
  )
  const p = auth(),
    base = '/applications/' + p.id
  assert.deepEqual(p.eligible, ['Gold'])
  assert.throws(() => m('GET', '/applications/other/audit'))
  assert.throws(() => m('GET', '/cards/other/transactions'))
  const issue = (tier, confirmed) => m('POST', base + '/card', { tier, confirmed })
  assert.throws(() => issue('Visa', true))
  assert.throws(() => issue('Gold', false))
  issue('Gold', true)
  assert.throws(() => issue('Gold', true))
  const c = read().card
  const pin = c.temporary === '9876' ? '9875' : '9876'
  const details = {
    number: c.number,
    current: c.temporary,
    pin,
    confirm: pin,
    documentType: 'Aadhaar',
    documentNumber: '000000000001',
  }
  const activate = (bad) => m('POST', '/cards/' + c.id + '/pin', { ...details, ...bad })
  for (const bad of [
    { current: 'bad' },
    { documentType: 'PAN' },
    { documentNumber: '000000000002' },
    { confirm: '0000' },
    { pin: '123', confirm: '123' },
    { number: 'bad' },
    { pin: c.temporary, confirm: c.temporary },
  ])
    assert.throws(() => activate(bad))
  assert.equal(read().status, 'Card generated')
  activate({})
  assert.equal(read().status, 'Activated')
  const events = m('GET', base + '/audit')
  assert.ok(
    events.every((e) => e.id && e.action && e.reference === p.id && e.result && e.timestamp),
  )
  assert.doesNotMatch(JSON.stringify(events), /000000000001|Start!|0000\d{12}/)
  assert.ok(events.some((e) => e.action === 'Card activated'))
  m('POST', '/auth/logout')
  m('POST', '/auth/login', { number: c.number, pin })
  assert.ok(read().card.active)
})
