import { test } from 'node:test'
import assert from 'node:assert/strict'
import { createSession } from './src/services/mockApi.mjs'
function demo(scenario = 'copy') {
  const { mock: m } = createSession()
  m('POST', '/auth/demo', { scenario })
  const portal = () => m('GET', '/me/portal')
  const post = (route, data) => m('POST', '/cards/C100/' + route, data)
  const buy = (channel, cents = 1000) =>
    post('simulate', { channel, cents, category: 'Travel', recurring: true })
  return { portal, post, buy }
}
test('activity and balance follow approvals only', () => {
  const { buy, portal, post } = demo()
  assert.equal(buy('International').approved, false)
  assert.equal(portal().bill.balance, 3260)
  const result = buy('POS', 10001)
  assert.ok(result.approved)
  assert.equal(portal().bill.balance, 3360.01)
  assert.equal(portal().daily, 100.01)
  assert.ok(portal().alerts.some((a) => a.title === 'Budget'))
  post('disputes', { id: result.id })
  assert.equal(portal().cases.length, 1)
  assert.throws(() => post('disputes', { id: result.id }))
})
test('channel rules and travel window', () => {
  const { buy, post } = demo()
  post('preferences', { start: '2020-01-01', end: '2099-12-31' })
  assert.ok(buy('International').approved)
  post('preferences', { start: '', end: '' })
  assert.match(buy('International').reason, /International/)
  post('preferences', { pos: false, contactless: false })
  assert.match(buy('POS').reason, /POS/)
  assert.match(buy('Contactless').reason, /Contactless/)
})
test('single, cumulative and available limits', () => {
  const { buy, post } = demo()
  assert.match(buy('Online', 1674001).reason, /Insufficient/)
  post('controls', { daily: 100, single: 80 })
  assert.match(buy('Online', 8001).reason, /Per-transaction/)
  assert.ok(buy('Online', 8000).approved)
  assert.match(buy('Online', 2001).reason, /Daily/)
})
test('disabled cards and frozen cards', () => {
  assert.match(demo('frozen').buy('Online').reason, /frozen/)
  assert.match(demo('disabled').buy('POS').reason, /deactivated/)
})
test('scenario outcomes', () => {
  assert.equal(demo('premium').portal().eligible.length, 3)
  assert.equal(demo('basic').portal().eligible.length, 1)
  assert.equal(demo('docs').portal().score, 50)
  assert.ok(demo('bureau').portal().credit.source === 'retrieved')
})
