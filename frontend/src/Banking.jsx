import React, { useState } from 'react'
import { money } from './components'
import { api } from './services/api'
const date = (t) => new Date(t).toLocaleString()
export function Banking({ tab, portal, refresh }) {
  const { bill: b, card: c, profile: p, alerts, controls } = portal
  const [pending, set] = useState(null),
    [busy, B] = useState(false),
    [msg, M] = useState('')
  const base = '/cards/' + c.id
  async function save(path, data, success, method = 'PATCH') {
    if (busy) return
    B(true)
    M('')
    try {
      await api(path, data, method)
      set(null)
      await refresh()
      M(success)
    } catch (e) {
      M(e.message)
    } finally {
      B(false)
    }
  }
  const form = (fn) => (e) => {
    e.preventDefault()
    fn(Object.fromEntries(new FormData(e.target)))
  }
  const read = (id) => save('/me/notifications', { id }, 'Marked as read.')
  if (!b || !p || !alerts || !controls)
    return <section>Account data unavailable. Check the portal API.</section>
  return (
    <section className="banking">
      <small>
        {c.tier.toUpperCase()} •••• {c.number.slice(-4)}
      </small>
      <fieldset disabled={busy}>
        {tab === 'Notifications' && (
          <>
            <button disabled={!alerts.some((a) => !a.read)} onClick={() => read()}>
              Mark all as read
            </button>
            {alerts.map((a) => (
              <article className={a.read ? '' : 'fresh'} key={a.id}>
                <b>
                  {a.read ? '' : '● '}
                  {a.title}
                </b>
                <p>{a.text}</p>
                <time>{date(a.at)}</time>
                {!a.read && (
                  <button className="light" onClick={() => read(a.id)}>
                    Mark as read
                  </button>
                )}
              </article>
            ))}
            {!alerts.length && 'No notifications yet.'}
          </>
        )}
        {tab === 'Bill payments' && (
          <>
            <div className="summary">
              <div>
                Outstanding<b>{money(b.balance)}</b>
              </div>
              <div>
                Minimum due<b>{money(b.minimum)}</b>
              </div>
              <div>
                Due date<b>{b.balance ? b.due : 'Paid'}</b>
              </div>
            </div>
            {!!b.balance && !pending && (
              <form
                onSubmit={form((d) =>
                  set({ id: crypto.randomUUID(), cents: Math.round(Number(d.amount) * 100) }),
                )}
              >
                <label>
                  Payment amount (USD)
                  <input
                    required
                    name="amount"
                    type="number"
                    min=".01"
                    max={b.balance}
                    step=".01"
                    defaultValue={b.balance}
                  />
                </label>
                <button>Pay bill</button>
              </form>
            )}
            {pending && (
              <article>
                Apply {money(pending.cents / 100)} to this bill?{' '}
                {!window.API_BASE && 'Simulation only. No money will move.'}
                <button
                  onClick={() => save(base + '/payments', pending, 'Payment received.', 'POST')}
                >
                  Confirm payment
                </button>
                <button className="light" onClick={() => set(null)}>
                  Cancel
                </button>
              </article>
            )}
            <h3>Payment history</h3>
            {b.payments.length ? (
              b.payments.map((v) => (
                <article key={v.id}>
                  <b>{money(v.amount)}</b> · {date(v.at)}
                </article>
              ))
            ) : (
              <p>No payments yet.</p>
            )}
          </>
        )}
        {tab === 'Profile' && (
          <form
            onSubmit={form((d) =>
              save('/me/profile', d, 'Profile saved. Use the updated email at login.'),
            )}
          >
            <h3>{p.name}</h3>
            <p>{p.address}</p>
            <label>
              Email and login username
              <input type="email" required name="email" defaultValue={p.email} />
            </label>
            <label>
              Mobile number
              <input
                required
                name="mobile"
                inputMode="numeric"
                pattern="[0-9]{10}"
                defaultValue={p.mobile}
              />
            </label>
            <button>Save profile</button>
          </form>
        )}
        {tab === 'Spending controls' && (
          <form
            onSubmit={form((d) =>
              save(base + '/controls', { daily: +d.daily, single: +d.single }, 'Limits saved.'),
            )}
          >
            <p>Credit limit · {money(c.limit)}. Set whole-dollar limits for purchases.</p>
            {['daily', 'single'].map((k) => (
              <label key={k}>
                {k === 'daily' ? 'Daily limit' : 'Per-transaction limit'} (USD)
                <input
                  type="number"
                  name={k}
                  min="1"
                  max={c.limit}
                  required
                  defaultValue={controls[k]}
                />
              </label>
            ))}
            <button disabled={c.disabled}>Save limits</button>
          </form>
        )}
      </fieldset>
      <p role="status">{busy ? 'Saving…' : msg}</p>
    </section>
  )
}
