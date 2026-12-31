import React, { useState } from 'react'
import {
  AreaChart,
  Area,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  ResponsiveContainer,
} from 'recharts'
import {
  Banknote,
  ShoppingBag,
  Plane,
  Utensils,
  ShoppingBasket,
  Zap,
  Ticket,
  CreditCard,
  ArrowUpRight,
  CalendarDays,
  Snowflake,
  SlidersHorizontal,
  ArrowRight,
  Wallet,
} from 'lucide-react'
import { Virtual, Counter } from './Portal'
import { money } from './components'
export function Purchases({ rows }) {
  return (
    <ul className="purchases">
      {rows.length ? (
        rows.map(([n, v, m], i) => {
          const Icon =
            {
              Shopping: ShoppingBag,
              Travel: Plane,
              Dining: Utensils,
              Groceries: ShoppingBasket,
              Utilities: Zap,
              Entertainment: Ticket,
            }[n] || CreditCard
          return (
            <li key={m?.id || i}>
              <span className={'vendor ' + n}>
                <Icon size={18} />
              </span>
              <div>
                <b>{m?.merchant || n}</b>
                <span>
                  {n} ·{' '}
                  {m?.at
                    ? new Date(m.at).toLocaleDateString('en-US', {
                        month: 'short',
                        day: 'numeric',
                        timeZone: 'UTC',
                      })
                    : 'Date unavailable'}
                </span>
              </div>
              <div>
                <b>−{money(v)}</b>
                <span className="posted">{m?.status || 'Posted'}</span>
              </div>
            </li>
          )
        })
      ) : (
        <li>No purchases yet.</li>
      )}
    </ul>
  )
}
function Spending({ tx, history = [] }) {
  const [offset, choose] = useState(0)
  const now = new Date()
  const months = Array.from(
    { length: 3 },
    (_, i) => new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth() - i, 1)),
  )
  const label = (i) =>
    months[i].toLocaleDateString('en-US', { month: 'long', year: 'numeric', timeZone: 'UTC' })
  const select = (i) =>
    [...tx, ...history].filter((t) =>
      t[2]?.at
        ? new Date(t[2].at).toISOString().slice(0, 7) === months[i].toISOString().slice(0, 7)
        : i === 0,
    )
  const rows = select(offset),
    previous = select(offset + 1)
  const total = (list, d = 31) =>
    list.reduce((s, [, v, m]) => s + (!m?.at || new Date(m.at).getUTCDate() <= d ? v : 0), 0)
  const current = total(rows),
    prior = total(previous),
    diff = prior ? 100 * (current / prior - 1) : null
  const days = new Date(
    Date.UTC(months[offset].getUTCFullYear(), months[offset].getUTCMonth() + 1, 0),
  ).getUTCDate()
  const series = Array.from({ length: days }, (_, i) => ({
    day: i + 1,
    spend: !offset && i + 1 > now.getUTCDate() ? null : total(rows, i + 1),
  }))
  return (
    <section className="chartbox">
      <div className="line">
        <h2>Spending</h2>
        <select
          aria-label="Spending month"
          value={offset}
          onChange={(e) => choose(+e.target.value)}
        >
          {[0, 1].map((i) => (
            <option key={i} value={i}>
              {label(i)}
            </option>
          ))}
        </select>
      </div>
      <div className="total">{money(current)}</div>
      <p>
        {diff === null
          ? 'No prior month data'
          : Math.abs(diff).toFixed(1) +
            '% ' +
            (diff > 0 ? 'more' : diff < 0 ? 'less' : 'change') +
            ' vs ' +
            label(offset + 1) +
            ' · ' +
            money(prior)}
      </p>
      {rows.length ? (
        <div
          className="spendgraph"
          role="img"
          aria-label={'Cumulative spending in ' + label(offset) + ' ' + money(current)}
        >
          <ResponsiveContainer width="100%" height="100%">
            <AreaChart data={series} margin={{ left: 0, right: 12, top: 10, bottom: 0 }}>
              <defs>
                <linearGradient id="groveFill" x1="0" x2="0" y1="0" y2="1">
                  <stop stopColor="#10b981" stopOpacity=".32" />
                  <stop offset="1" stopColor="#10b981" stopOpacity=".02" />
                </linearGradient>
              </defs>
              <CartesianGrid vertical={false} stroke="var(--edge)" strokeDasharray="3 4" />
              <XAxis
                tickLine={false}
                axisLine={false}
                dataKey="day"
                ticks={[1, 7, 14, 21, days]}
                tickMargin={8}
              />
              <YAxis
                width={60}
                tickFormatter={(v) => (v >= 1000 ? '$' + v / 1000 + 'k' : money(v))}
                tickLine={false}
                axisLine={false}
              />
              <Tooltip
                contentStyle={{
                  background: 'var(--tile)',
                  border: '1px solid var(--edge)',
                  borderRadius: 10,
                }}
                formatter={(v) => [money(v), 'Spent']}
                labelFormatter={(d) => label(offset) + ' · Day ' + d}
              />
              <Area
                dataKey="spend"
                type="stepAfter"
                stroke="#0aa578"
                strokeWidth={2.6}
                fill="url(#groveFill)"
                isAnimationActive={false}
                dot={false}
              />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      ) : (
        <p className="empty">No purchases in {label(offset)}.</p>
      )}
    </section>
  )
}
export function Overview({ portal: p, tx, open, freeze }) {
  const c = p.card,
    b = p.bill,
    used = b?.balance ?? tx.reduce((s, t) => s + t[1], 0),
    pct = (used * 100) / c.limit
  return (
    <div className="matrix">
      <section className="cardpanel">
        <div className="line">
          <h2>My card</h2>
          <span className={'tag ' + (c.disabled || c.frozen ? 'off' : '')}>
            {c.disabled ? 'Deactivated' : c.frozen ? 'Frozen' : 'Active'}
          </span>
        </div>
        <Virtual c={c} holder={p.profile?.name || p.firstName} />
        <div className="fast">
          <button onClick={() => open('Bills & Payments')}>
            <Wallet />
            Pay Bill
          </button>
          <button disabled={c.disabled} onClick={freeze}>
            <Snowflake />
            {c.frozen ? 'Unfreeze Card' : 'Freeze Card'}
          </button>
          <button onClick={() => open('Card Management')}>
            <SlidersHorizontal />
            Manage Card
          </button>
        </div>
      </section>
      <section className="creditbox">
        <div>
          <p>Available credit</p>
          <div className="amount">
            <Counter value={c.disabled ? 0 : c.limit - used} />
          </div>
        </div>
        <div className="fig">
          <div>
            Total credit limit<b>{money(c.limit)}</b>
          </div>
          <div>
            Outstanding balance<b>{money(used)}</b>
          </div>
        </div>
        <div>
          <div className="line">
            <span>Credit utilization</span>
            <b>{pct.toFixed(1)}%</b>
          </div>
          <div
            className="meter"
            role="progressbar"
            aria-label="Utilization"
            aria-valuenow={Math.round(pct)}
          >
            <i style={{ width: Math.min(100, pct) + '%' }} />
          </div>
        </div>
        <button className="payment" onClick={() => open('Bills & Payments')}>
          <CalendarDays />
          <span>
            {used ? 'Upcoming payment' : 'No payment due'}
            <b>
              {used && b
                ? 'Minimum ' +
                  money(b.minimum) +
                  ' · Due ' +
                  new Date(b.due + 'T00:00:00').toLocaleDateString('en-US', {
                    month: 'short',
                    day: 'numeric',
                    year: 'numeric',
                  })
                : 'View bill details'}
            </b>
          </span>
          <ArrowUpRight />
        </button>
      </section>
      <Spending tx={tx} history={p.history} />
      <section>
        <div className="line">
          <h2>Recent transactions</h2>
          <button className="inline" onClick={() => open('Transactions')}>
            View all <ArrowRight size={15} />
          </button>
        </div>
        <Purchases rows={tx.slice(0, 4)} />
      </section>
    </div>
  )
}
