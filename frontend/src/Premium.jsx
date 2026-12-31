import React, { useState, useEffect } from 'react'
import { motion, useReducedMotion } from 'framer-motion'
import { BadgeCheck, CheckCircle2, WalletCards, Landmark } from 'lucide-react'
import { money, Field } from './components'
export function Entrance({ children }) {
  const reduce = useReducedMotion()
  return (
    <motion.div
      initial={reduce ? false : { opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.26 }}
    >
      {children}
    </motion.div>
  )
}
export function Feedback({ busy, notice }) {
  const [visible, set] = useState(false)
  const [slow, delay] = useState(false)
  useEffect(() => {
    if (!busy) {
      delay(false)
      return
    }
    const timer = setTimeout(() => delay(true), 450)
    return () => clearTimeout(timer)
  }, [busy])
  useEffect(() => {
    set(!!notice)
    const id = setTimeout(() => set(false), 3600)
    return () => clearTimeout(id)
  }, [notice, busy])
  return busy && slow ? (
    <div className="pendingLoad" role="status">
      <span>Loading account data…</span>
      <i />
      <i />
      <i />
    </div>
  ) : busy ? (
    <div role="status" className="loading">
      <span aria-hidden="true" className="skeleton">
        <i />
        <i />
      </span>
      Processing…
    </div>
  ) : visible && notice ? (
    <div role="status" className="toast">
      <CheckCircle2 size={20} />
      {notice}
    </div>
  ) : null
}
export function Limit({ min, max, value }) {
  const [limit, set] = useState(value)
  return (
    <div className="rangebox">
      <Field
        id="limit"
        label="Credit limit (USD)"
        type="number"
        min={min}
        max={max}
        value={limit}
        onChange={(e) => set(e.target.value)}
      />
      <input
        aria-label="Adjust credit limit"
        type="range"
        min={min}
        max={max}
        value={limit}
        onChange={(e) => set(e.target.value)}
      />
      <div>
        <span>{money(min)}</span>
        <span>{money(max)}</span>
      </div>
    </div>
  )
}
export function Profile({ portal }) {
  const { credit: r, score, eligible } = portal
  const bureau = r.source === 'retrieved'
  return (
    <Entrance>
      <div className="profile">
        <div className="profileIntro">
          <span>Based on your simulated credit history</span>
          <span>
            <BadgeCheck size={17} />
            {portal.id === 'Sample' || portal.id === 'A100' ? 'Demo profile' : 'Email verified'}
          </span>
        </div>
        <div className="rating">
          <div>
            <span>Mock CIBIL score</span>
            <strong>{r.bureauScore ?? '—'}</strong>
          </div>
          <div>
            <span>Bank eligibility score</span>
            <strong>{score}</strong>
          </div>
          <div>
            <WalletCards />
            <b>
              {r.pending
                ? 'Under review'
                : eligible.length + ' eligible ' + (eligible.length === 1 ? 'card' : 'cards')}
            </b>
          </div>
          <div>
            <Landmark />
            <b>
              {r.usedCount} existing {r.usedCount === 1 ? 'card' : 'cards'}
            </b>
          </div>
        </div>
        {r.pending && (
          <p className="frozen">
            Eligibility pending. The bank has not configured card tiers for bureau scores.
          </p>
        )}
        <div className="profileGrid">
          <section>
            <h2>Existing credit cards</h2>
            {r.cards.map((c, i) => (
              <article key={c.last4}>
                <div className="issuer">
                  <span className={'mini m' + i}>•••• {c.last4}</span>
                  <b>{c.issuer}</b>
                  <span>{c.status || 'On file'}</span>
                </div>
                <div className="figures">
                  <div>
                    Limit <b>{money(c.limit)}</b>
                  </div>
                  <div>
                    Outstanding <b>{money(c.outstanding)}</b>
                  </div>
                </div>
                <p>
                  {c.limit ? ((100 * c.outstanding) / c.limit).toFixed(1) + '% used · ' : ''}Last 12
                  cycles · {c.onTime} on time · {c.late} late · {c.missed} missed
                </p>
              </article>
            ))}
            {!r.cards.length && <p>No card details available for this document.</p>}
          </section>
          <section className="util">
            <h2>Overall credit utilization</h2>
            {r.utilization != null ? (
              <>
                <div className="ring" style={{ '--used': r.utilization + '%' }}>
                  <b>{r.utilization}%</b>
                </div>
                <p>
                  {money(r.outstanding)} of {money(r.limit)} used
                </p>
              </>
            ) : (
              <p>Balance and limit data unavailable.</p>
            )}
          </section>
        </div>
        <section className="factors">
          <h2>How eligibility is determined</h2>
          <p>
            <b>Score source · {r.source}</b> · Last assessment{' '}
            {new Date(r.assessedAt).toLocaleString()}
          </p>
          <p>
            {bureau
              ? 'The stored bank score takes priority. The separate bureau score is never converted.'
              : (r.matched
                  ? 'No stored bank score. The bureau card count takes priority. '
                  : 'No matching bureau record. We used your declared count. ') +
                (r.usedCount >= 2
                  ? 'Two or more cards set your score to 300 regardless of income.'
                  : 'Annual income of ' +
                    money(r.income) +
                    ' falls in the ' +
                    (score === 500
                      ? 'above $200,000'
                      : score === 150
                        ? '$50,000–$200,000'
                        : 'below $50,000') +
                    ' band.')}
          </p>
          <p>
            Declared cards · {r.declared} &nbsp; Bureau cards ·{' '}
            {r.matched ? r.cards.length : 'Unavailable'}
          </p>
          <p>
            Illustrative data from the mock API. Balances and repayment history do not change the
            hackathon score.
          </p>
        </section>
      </div>
    </Entrance>
  )
}
