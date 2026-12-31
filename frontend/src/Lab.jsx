import React, { useState } from 'react'
import { AreaChart, Area, XAxis, Tooltip, ResponsiveContainer, Legend } from 'recharts'
import { money } from './components'
import { api } from './services/api'
import { channels, categories } from './services/lab.mjs'
const date = (t) => new Date(t).toLocaleString()
export function Timeline({ events = [], recent = false }) {
  return (
    <div className="trail">
      {(recent ? events.slice(-5).reverse() : events).map((e, i) => (
        <div key={i}>
          <b>{e.title}</b>
          <time title={e.id}>
            {date(e.at)} · {e.result}
          </time>
        </div>
      ))}
    </div>
  )
}
export function Recommend({ portal }) {
  const [interest, set] = useState('Travel')
  const pick = portal.decision?.preferred?.[interest]
  const match = portal.decision?.recommendations?.[interest] || portal.eligible[0]
  const benefit = Object.fromEntries(
    (portal.decision?.cards || []).map((c) => [c.tier, c.benefits[0]]),
  )
  if (!portal.eligible.includes(match)) return null
  return (
    <section className="recommend">
      <label>
        Favorite spending category
        <select value={interest} onChange={(e) => set(e.target.value)}>
          {['Travel', 'Dining', 'Shopping'].map((n) => (
            <option key={n}>{n}</option>
          ))}
        </select>
      </label>
      <div>
        <small>{pick === match ? 'YOUR MATCH' : 'AVAILABLE ALTERNATIVE'}</small>
        <h3>
          {match} · {benefit[match]}
        </h3>
        <p>
          {portal.card &&
            benefit[portal.card.tier] &&
            'Current ' + portal.card.tier + ': ' + benefit[portal.card.tier] + '. '}
          {pick === match
            ? 'Based on your chosen interest.'
            : pick + ' is outside your current offers. Showing your highest eligible tier.'}
        </p>
      </div>
    </section>
  )
}
export function Lab({ portal: p, tab, tx, refresh, c, open, initial }) {
  const [msg, M] = useState(''),
    [busy, B] = useState(false),
    view = initial
  const { prefs: q, events, controls, bill, daily, travel, cases } = p
  if (!q) return <section>Demo services unavailable.</section>
  const spent = tx.reduce((s, t) => s + t[1], 0),
    available = c.disabled ? 0 : c.limit - bill.balance
  async function send(action, data) {
    if (busy) return
    B(true)
    M('')
    try {
      const result = await api('/cards/' + c.id + '/' + action, data, 'POST')
      await refresh()
      M(
        action === 'simulate'
          ? result.approved
            ? 'Approved · ' + money(data.cents / 100) + ' · ' + data.channel
            : 'Declined · ' + result.reason
          : 'Saved successfully.',
      )
    } catch (e) {
      M(e.message)
    } finally {
      B(false)
    }
  }
  const submit = (fn) => (e) => {
    e.preventDefault()
    fn(Object.fromEntries(new FormData(e.target)))
  }
  const trend = [
    ...new Set(
      [...tx.map((t) => t[2]?.at), ...bill.payments.map((t) => t.at)]
        .filter(Boolean)
        .map((t) => new Date(t).toISOString().slice(0, 10)),
    ),
  ]
    .sort()
    .map((day) => ({
      day,
      Purchases: tx
        .filter((t) => t[2]?.at && new Date(t[2].at).toISOString().startsWith(day))
        .reduce((s, t) => s + t[1], 0),
      Payments: bill.payments
        .filter((t) => new Date(t.at).toISOString().startsWith(day))
        .reduce((s, t) => s + t.amount, 0),
    }))
  return (
    <section className="lab">
      <fieldset disabled={busy}>
        {tab === 'Test payment' ? (
          <>
            <div className="summary">
              <div>
                Available<b>{money(available)}</b>
              </div>
              <div>
                Single limit<b>{money(controls.single)}</b>
              </div>
              <div>
                Daily remaining<b>{money(Math.max(0, controls.daily - daily))}</b>
              </div>
            </div>
            <form
              onSubmit={submit((d) =>
                send('simulate', {
                  ...d,
                  cents: Math.round(+d.amount * 100),
                  recurring: !!d.recurring,
                }),
              )}
            >
              <div className="grid">
                <label>
                  Payment channel
                  <select name="channel">
                    {channels.map((n) => (
                      <option key={n}>{n}</option>
                    ))}
                  </select>
                </label>
                <label>
                  Merchant category
                  <select name="category">
                    {categories.map((n) => (
                      <option key={n}>{n}</option>
                    ))}
                  </select>
                </label>
              </div>
              <label>
                Amount (USD)
                <input
                  type="number"
                  name="amount"
                  min=".01"
                  step=".01"
                  required
                  defaultValue="125"
                />
              </label>
              <label>
                <input type="checkbox" name="recurring" /> Mark as a monthly subscription
              </label>
              <button>Simulate payment</button>
            </form>
            <p>No money moves. Daily totals reset at midnight UTC.</p>
          </>
        ) : (
          <>
            {view === 'Summary' && (
              <>
                <div className="summary">
                  <div>
                    Utilization<b>{((100 * bill.balance) / c.limit).toFixed(1)}%</b>
                  </div>
                  <div>
                    Spent<b>{money(spent)}</b>
                  </div>
                  <div>
                    Repaid<b>{money(spent - bill.balance)}</b>
                  </div>
                </div>
                <h3>Purchases and repayments · USD</h3>
                {trend.length ? (
                  <ResponsiveContainer width="100%" height={210}>
                    <AreaChart data={trend}>
                      <XAxis dataKey="day" />
                      <Tooltip formatter={money} />
                      <Legend />
                      {['Purchases', 'Payments'].map((k, i) => (
                        <Area
                          key={k}
                          dataKey={k}
                          stroke={i ? '#bb8820' : '#10b981'}
                          fill={i ? '#d4af37' : '#10b981'}
                          fillOpacity={0.2}
                          dot
                        />
                      ))}
                    </AreaChart>
                  </ResponsiveContainer>
                ) : (
                  <p>Simulate a payment to start your chart.</p>
                )}
                <progress value={spent} max={q.budget} />
                <p>{Math.round((100 * spent) / q.budget)}% of budget used · Alerts start at 80%.</p>
                <form onSubmit={submit((d) => send('preferences', { budget: +d.budget }))}>
                  <label>
                    Monthly budget (USD)
                    <input type="number" required min="1" name="budget" defaultValue={q.budget} />
                  </label>
                  <button>Save budget</button>
                </form>
              </>
            )}
            {view === 'Subscriptions' && (
              <>
                <p>Payments marked as recurring are listed here. No automatic charges.</p>
                {tx
                  .filter((t) => t[2]?.recurring)
                  .map(([n, v, m]) => (
                    <article key={m.id}>
                      {n} · {money(v)} monthly · {date(m.at)}
                    </article>
                  ))}
                <button onClick={() => open('Test payment')}>Simulate a subscription</button>
              </>
            )}
            {view === 'Rewards' && (
              <>
                <p>
                  {q.consent
                    ? 'Recommendations enabled. Choose an interest below.'
                    : 'Enable rewards personalization in Settings → Privacy.'}
                </p>
                {q.consent && <Recommend portal={p} />}
              </>
            )}
            {view === 'Security' && (
              <>
                <h3>Payment channels</h3>
                <p>
                  Online · {c.online ? 'On' : 'Off'} &nbsp; International ·{' '}
                  {c.international || travel ? 'On' : 'Off'} &nbsp;{' '}
                  {c.disabled ? 'Deactivated' : c.frozen ? 'Frozen' : 'Active'}
                </p>
                <form
                  onSubmit={submit((d) =>
                    send('preferences', { pos: !!d.pos, contactless: !!d.contactless }),
                  )}
                >
                  {['pos', 'contactless'].map((k) => (
                    <label key={k} className="switch">
                      <input type="checkbox" name={k} defaultChecked={c[k] !== false} />
                      {k === 'pos' ? 'POS' : 'Contactless'}
                    </label>
                  ))}
                  <button disabled={c.disabled}>Update channels</button>
                </form>
                <h3>Recent logins</h3>
                <Timeline events={events.filter((e) => e.title.includes('Login'))} recent />
                <h3>Security alerts</h3>
                {p.alerts
                  .filter((a) => a.title === 'Security')
                  .map((a) => (
                    <article key={a.id}>
                      {a.text} · {date(a.at)}
                    </article>
                  ))}
              </>
            )}
            {view === 'Travel' && (
              <>
                <p>
                  {travel ? 'Active' : q.start ? q.start + ' to ' + q.end : 'No trip scheduled'} ·
                  Allows international payments during these UTC dates. Your normal international
                  setting applies outside the trip.
                </p>
                <form onSubmit={submit((d) => send('preferences', d))}>
                  {['start', 'end'].map((k) => (
                    <label key={k}>
                      {k === 'start' ? 'Departure' : 'Return'}
                      <input required type="date" name={k} defaultValue={q[k]} />
                    </label>
                  ))}
                  <button disabled={c.disabled}>Schedule trip</button>
                </form>
                {q.start && (
                  <button
                    className="light"
                    onClick={() => send('preferences', { start: '', end: '' })}
                  >
                    Clear trip
                  </button>
                )}
              </>
            )}
            {view === 'Privacy' && (
              <>
                <p>
                  {p.profile.email.replace(/^(.).*@/, '$1•••@')} · •••• {p.profile.mobile.slice(-4)}
                </p>
                <label className="switch">
                  <input
                    type="checkbox"
                    checked={q.consent}
                    onChange={(e) => send('preferences', { consent: e.target.checked })}
                  />
                  Personalized rewards
                </label>
              </>
            )}
            {view === 'Activity' && <Timeline events={[...events].reverse()} />}
            {view === 'Disputes' && (
              <>
                {!tx.length && <p>No payments to dispute.</p>}
                {tx.map(([n, v, m]) => {
                  const item = cases.find((a) => a.id === m.id)
                  return (
                    <article key={m.id}>
                      {n} · {money(v)} · {date(m.at)}
                      {item ? (
                        <p>
                          Case {m.id.slice(0, 8)} ·{' '}
                          {Date.now() - item.at > 60000 ? 'Under review' : 'Submitted'} ·{' '}
                          {date(item.at)}
                        </p>
                      ) : (
                        <button
                          className="light"
                          onClick={() =>
                            confirm('Report this simulated payment as suspicious?') &&
                            send('disputes', { id: m.id })
                          }
                        >
                          Report payment
                        </button>
                      )}
                    </article>
                  )
                })}
              </>
            )}
          </>
        )}
      </fieldset>
      <div role="status" className={msg.startsWith('Declined') ? 'decline' : 'outcome'}>
        {busy ? 'Processing…' : msg}
      </div>
    </section>
  )
}
