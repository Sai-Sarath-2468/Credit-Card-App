import { Timeline } from './Lab'
import { motion, useReducedMotion } from 'framer-motion'
import React, { useState, useEffect } from 'react'
import {
  ArrowRight,
  Check,
  Copy,
  RotateCw,
  Eye,
  EyeOff,
  SlidersHorizontal,
  KeyRound,
  ShoppingBag,
  Plane,
  Utensils,
  Wallet,
} from 'lucide-react'
import { Card, Offers, money } from './components'
import { tiers } from './services/mockApi.mjs'
import {
  BarChart,
  Bar,
  ResponsiveContainer,
  XAxis,
  YAxis,
  Tooltip,
  Cell,
  CartesianGrid,
} from 'recharts'

export function Home({ apply }) {
  return (
    <>
      <div className="hero">
        <div>
          <small>GROVE CREDIT CARDS</small>
          <h1>
            One application.
            <br />
            Three possibilities.
          </h1>
          <p>Compare rewards and find out which cards you qualify for with a single application.</p>
          <button onClick={apply}>
            Apply now <ArrowRight size={20} />
          </button>
        </div>
        <div className="fan" aria-hidden="true">
          {['Platinum', 'Gold', 'Visa'].map((t) => (
            <Card key={t} tier={t} />
          ))}
        </div>
      </div>
      <h2 className="compare">Compare cards</h2>
      <motion.div initial={false} whileInView={{ opacity: 1 }} viewport={{ once: true }}>
        <Offers list={tiers} />
      </motion.div>
    </>
  )
}
export function Tracker({ page, portal, receipt }) {
  const { card, id, eligible } = portal
  if (!id && !receipt.id) return null
  const pending = portal.status === 'Rejected'
  const docs = id && !card && !eligible.length
  const done =
    card?.active || card?.disabled
      ? 4
      : card
        ? 3
        : id
          ? docs
            ? 2
            : 3
          : page === 'password'
            ? 2
            : 1
  return (
    <details className="track" open={page !== 'dashboard' && page !== 'services'}>
      <summary>
        Application {id || receipt.id} ·{' '}
        {pending
          ? 'Rejected'
          : docs
            ? 'Documents needed'
            : card?.disabled
              ? 'Deactivated'
              : done === 4
                ? 'Activated'
                : card
                  ? 'Card issued'
                  : id
                    ? 'Eligible'
                    : done === 2
                      ? 'Verified'
                      : 'Submitted'}
      </summary>
      <ol>
        {[
          'Submitted',
          'Email verified',
          pending ? 'Rejected' : docs ? 'Documents' : 'Approved',
          'Activated',
        ].map((s, i) => (
          <li key={s} className={i < done ? 'ok' : i === done ? 'next' : ''}>
            <i>{i < done ? <Check size={14} /> : i + 1}</i>
            {s}
          </li>
        ))}
      </ol>
      <Timeline events={(portal.events || receipt.events)?.filter((e) => e.journey)} />
    </details>
  )
}
export function Gauge({ score }) {
  const [v, set] = useState(0)
  useEffect(() => {
    let frame,
      start = performance.now()
    function tick(t) {
      const progress = Math.min(1, Math.max(0, (t - start) / 900))
      set(Math.round(score * (1 - (1 - progress) ** 3)))
      if (progress < 1) frame = requestAnimationFrame(tick)
    }
    if (matchMedia('(prefers-reduced-motion: reduce)').matches) set(score)
    else frame = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(frame)
  }, [score])
  return (
    <div className="gauge" aria-label={'Credit score ' + score + ' out of 500'}>
      <svg viewBox="0 0 180 102" aria-hidden="true">
        {['#e2ebe6', score === 50 ? '#b16b19' : '#12836a'].map((s, i) => (
          <path
            key={s}
            d="M12 90 A78 78 0 0 1 168 90"
            fill="none"
            stroke={s}
            strokeWidth="13"
            strokeLinecap="round"
            pathLength="500"
            strokeDasharray={i ? v + ' 500' : undefined}
          />
        ))}
      </svg>
      <b>{v}</b>
      <span>Credit score / 500</span>
    </div>
  )
}
export function Virtual({ c, holder }) {
  const [flip, F] = useState(false),
    [shown, V] = useState(false),
    [msg, M] = useState('')
  useEffect(() => {
    if (!shown) return
    const hide = () => {
      V(false)
      M('')
    }
    const timer = setTimeout(hide, 30000)
    window.addEventListener('blur', hide)
    return () => {
      clearTimeout(timer)
      window.removeEventListener('blur', hide)
    }
  }, [shown])
  const n = shown ? c.number : '•••• •••• •••• ' + c.number.slice(-4)
  return (
    <div
      className="virtual"
      onKeyDown={(e) => {
        if (e.key === 'Escape') {
          V(false)
          M('')
        }
      }}
    >
      <div className={'rotate ' + (flip ? 'turned' : '')}>
        <Card tier={c.tier} number={n} holder={holder} />
        <div className={'plastic back ' + c.tier}>
          <div className="stripe" />
          <strong>Grove {c.tier}</strong>
          <span>{n}</span>
          <span>
            {c.disabled
              ? 'Deactivated'
              : c.frozen
                ? 'Frozen'
                : c.active
                  ? 'Active'
                  : 'Awaiting activation'}{' '}
            · {money(c.limit)} limit
          </span>
        </div>
      </div>
      <div className="tools">
        <button title="Flip" aria-label="Flip" onClick={() => F(!flip)}>
          <RotateCw />
        </button>
        <button
          title={shown ? 'Hide' : 'Reveal'}
          aria-label={shown ? 'Hide' : 'Reveal'}
          onClick={() => {
            V(!shown)
            M('')
          }}
        >
          {shown ? <EyeOff /> : <Eye />}
        </button>
        <button
          aria-label="Copy"
          title={shown ? 'Copy' : 'Reveal to copy'}
          disabled={!shown}
          onClick={async () => {
            try {
              await navigator.clipboard.writeText(c.number)
              M('Number copied')
            } catch {
              M('Select the visible number to copy it manually.')
            }
          }}
        >
          <Copy />
        </button>
      </div>
      {shown && <div>Card number · {c.number}</div>}
      <div role="status">{msg}</div>
    </div>
  )
}
export function Counter({ value }) {
  const reduced = useReducedMotion()
  const [v, set] = useState(0)
  useEffect(() => {
    let t = performance.now(),
      frame
    function tick(n) {
      let x = Math.min(1, Math.max(0, (n - t) / 330))
      set(x === 1 ? value : Math.round(value * x))
      if (x < 1) frame = requestAnimationFrame(tick)
    }
    if (reduced) set(value)
    else frame = requestAnimationFrame(tick)
    return () => cancelAnimationFrame(frame)
  }, [value, reduced])
  return money(v)
}
