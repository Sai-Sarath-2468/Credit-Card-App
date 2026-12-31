import test from 'node:test'
import assert from 'node:assert/strict'
import { rate, eligible, mock } from './src/services/mockApi.mjs'
for (const [salary, count, score, n] of [
  [0, 0, 50, 0],
  [49999, 1, 50, 0],
  [50000, 0, 150, 1],
  [200000, 1, 150, 1],
  [200001, 1, 500, 3],
  [210000, 2, 300, 2],
  [1, 3, 300, 2],
]) {
  test('income ' + salary + ' with ' + count + ' cards', () => {
    assert.equal(rate(salary, count), score)
    assert.equal(eligible(score).length, n)
  })
}
test('portal and limit checks', () => {
  assert.throws(() => mock('GET', '/me/portal'))
  mock('POST', '/auth/login', { username: 'alex@example.com', password: 'Grove123!' })
  assert.throws(() => mock('PATCH', '/cards/C100/settings', { limit: 20001 }))
  assert.throws(() => mock('PATCH', '/cards/C100/settings', { limit: 1000 }))
  mock('POST', '/auth/logout')
  assert.throws(() => mock('GET', '/me/portal'))
})
test('payments are idempotent and reduce the minimum without deleting purchases', () => {
  mock('POST', '/auth/demo')
  const pay = (d) => mock('POST', '/cards/C100/payments', d)
  assert.throws(() => pay({ id: 'a', cents: 400000 }))
  pay({ id: 'b', cents: 10000 })
  pay({ id: 'b', cents: 10000 })
  const { bill } = mock('GET', '/me/portal')
  assert.equal(bill.balance, 3160)
  assert.equal(bill.minimum, 63)
  assert.equal(mock('GET', '/cards/C100/transactions').length, 3)
})
test('controls and contact validation', () => {
  mock('POST', '/auth/demo')
  assert.throws(() => mock('PATCH', '/cards/C100/controls', { daily: 500, single: 501 }))
  assert.throws(() => mock('PATCH', '/me/profile', { mobile: '123', email: 'no' }))
  mock('PATCH', '/cards/C100/controls', { daily: 500, single: 100 })
  assert.equal(mock('GET', '/me/portal').controls.single, 100)
  mock('PATCH', '/me/notifications', {})
  assert.ok(mock('GET', '/me/portal').alerts.every((a) => a.read))
})
