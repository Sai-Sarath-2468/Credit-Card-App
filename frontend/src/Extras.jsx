import { Purchases } from './Overview'
import React, { useState } from 'react'
import { Sun, Moon, Download } from 'lucide-react'
import { rate, eligible } from './services/mockApi.mjs'
import { money } from './components'
import { Gauge } from './Portal'

export function Theme() {
  const [dark, set] = useState(() => document.documentElement.classList.contains('dark'))
  return (
    <button
      className="theme"
      title={dark ? 'Light mode' : 'Dark mode'}
      aria-label={dark ? 'Light mode' : 'Dark mode'}
      onClick={() => {
        document.documentElement.classList.toggle('dark', !dark)
        set(!dark)
        try {
          localStorage.setItem('grove-theme', dark ? 'light' : 'dark')
        } catch {}
      }}
    >
      {dark ? <Sun /> : <Moon />}
    </button>
  )
}
export function Simulator() {
  const [income, I] = useState(125000),
    [count, C] = useState(0)
  const score = rate(income, count)
  return (
    <section className="sim">
      <div>
        <small>ELIGIBILITY SIMULATOR</small>
        <h2>Estimate your credit score</h2>
        <label>
          Annual income · {money(income)}
          <input
            type="range"
            min="0"
            max="350000"
            step="1000"
            value={income}
            onChange={(e) => I(+e.target.value)}
          />
        </label>
        <label>
          Existing credit cards · {count}
          <input type="range" min="0" max="10" value={count} onChange={(e) => C(+e.target.value)} />
        </label>
        <p>
          {count >= 2
            ? 'Holding two or more cards sets the demo score to 300.'
            : 'Estimates use the sample bank’s income bands.'}{' '}
          Your application stays unchanged.
        </p>
      </div>
      <div aria-live="polite">
        <Gauge score={score} />
        <b>{eligible(score, window.GROVE_POLICY).join(' · ') || 'Additional documents required'}</b>
      </div>
    </section>
  )
}
export function Transactions({ tx }) {
  const [query, Q] = useState(''),
    [category, C] = useState(''),
    [min, M] = useState('')
  const rows = tx.filter(
    ([n, v, m]) =>
      (!category || category === n) &&
      v >= +min &&
      (n + ' ' + v + ' ' + (m?.merchant || '')).toLowerCase().includes(query.trim().toLowerCase()),
  )
  function download() {
    const csv = [
      'Category,Debit (USD)',
      ...rows.map(
        ([n, v]) =>
          '"' +
          String(n)
            .replace(/^[\s=+@-]/, "'$&")
            .replaceAll('"', '""') +
          '",' +
          Number(v).toFixed(2),
      ),
    ].join('\r\n')
    const a = document.createElement('a')
    a.href = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }))
    a.download = 'Grove-monthly-statement.csv'
    a.click()
    setTimeout(() => URL.revokeObjectURL(a.href), 5000)
  }
  return (
    <section className="history">
      <form className="filters" onSubmit={(e) => e.preventDefault()}>
        <label>
          Search
          <input
            type="search"
            placeholder="Merchant or category"
            value={query}
            onChange={(e) => Q(e.target.value)}
          />
        </label>
        <label>
          Category
          <select value={category} onChange={(e) => C(e.target.value)}>
            <option value="">All categories</option>
            {[...new Set(tx.map((t) => t[0]))].map((n) => (
              <option key={n}>{n}</option>
            ))}
          </select>
        </label>
        <label>
          Minimum USD
          <input type="number" min="0" value={min} onChange={(e) => M(e.target.value)} />
        </label>
      </form>
      <Purchases rows={rows} />
      <div>
        {rows.length
          ? rows.length + ' matching · ' + money(rows.reduce((s, t) => s + t[1], 0))
          : 'No matching transactions'}
      </div>
      <button onClick={download} disabled={!rows.length}>
        <Download size={18} />
        Download statement (CSV)
      </button>
    </section>
  )
}
