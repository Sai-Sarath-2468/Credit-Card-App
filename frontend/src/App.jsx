import { Recommend } from './Lab'
import { integrated, monitorSession, setBackendCredentials } from './services/api'
import './signature.css'
import { Limit, Feedback } from './Premium'
import { Credit } from './Credit'
import { Mailbox, Decision } from './Inbox'
import { Identity } from './components'
import React, { useState, useEffect } from 'react'
import { createRoot } from 'react-dom/client'
import { HashRouter, useNavigate, useLocation } from 'react-router-dom'

import { ArrowRight, UserRound } from 'lucide-react'
import { api } from './services/api'
import { tiers, limits } from './services/mockApi.mjs'
import { logo, Card, Offers, Field, Application, money } from './components'
import './style.css'
import './upgrade.css'
import './next.css'
import './premium.css'
import { Theme, Simulator } from './Extras'
import { Workspace } from './Workspace'
try {
  document.documentElement.classList.toggle('dark', localStorage.getItem('grove-theme') === 'dark')
} catch {}
import { Home, Tracker, Virtual, Gauge } from './Portal'

function App() {
  const go = useNavigate(),
    route = useLocation(),
    path = route.pathname.slice(1) || 'home'
  const [draft, D] = useState({}),
    [receipt, R] = useState({}),
    [challenge, C] = useState({}),
    [portal, P] = useState({}),
    [tx, T] = useState([]),
    [err, E] = useState(''),
    [busy, B] = useState(false),
    [byCard, L] = useState(false),
    [seconds, S] = useState(0),
    [notice, N] = useState(''),
    [backendUser, BU] = useState('user'),
    [backendPassword, BP] = useState('')
  const { card: c, firstName, eligible, score, id } = portal,
    base = '/cards/' + c?.id
  const [expired, expiredFlag] = useState(false)
  useEffect(() => {
    const timer = setInterval(monitorSession, 5000)
    return () => clearInterval(timer)
  }, [])
  useEffect(() => {
    function reset() {
      P({})
      T([])
      R({})
      D({})
      C({})
      expiredFlag(true)
      go('/login', { replace: true })
    }
    window.addEventListener('expired', reset)
    return () => window.removeEventListener('expired', reset)
  }, [])
  useEffect(() => {
    if (!id && ['dashboard', 'eligible', 'issued', 'services', 'pin'].includes(path))
      go(integrated ? '/apply' : '/login', { replace: true })
  }, [path, id])
  const home = () => go('/'),
    link = (p) => () => go('/' + p)
  const page = id
    ? c
      ? c.active || c.disabled
        ? 'dashboard'
        : path === 'pin'
          ? 'pin'
          : 'issued'
      : 'eligible'
    : {
          home: true,
          apply: true,
          review: draft.email,
          submitted: receipt.id,
          login: !integrated,
          otp: challenge.step === 'otp',
          password: challenge.step === 'password',
        }[path]
      ? path
      : 'home'
  useEffect(() => {
    E('')
    N('')
    window.scrollTo(0, 0)
  }, [path, route.search])
  useEffect(() => {
    if (seconds > 0) {
      let t = setTimeout(() => S(seconds - 1), 1000)
      return () => clearTimeout(t)
    }
  }, [seconds])
  async function run(fn) {
    if (busy) return
    B(true)
    E('')
    N('')
    try {
      await fn()
    } catch (e) {
      E(e.message)
    } finally {
      B(false)
    }
  }
  const form = (fn) => (e) => {
    e.preventDefault()
    let data = Object.fromEntries(new FormData(e.currentTarget))
    run(() => fn(data))
  }
  async function load(stay = false) {
    let p = await api('/me/portal'),
      a = p.card
    if (a?.active || a?.disabled) T(await api('/cards/' + a.id + '/transactions'))
    expiredFlag(false)
    P(p)
    C({})
    R({})
    D({})
    if (!stay) go(!a ? '/eligible' : a.active || a.disabled ? '/dashboard' : '/issued')
  }
  const otp = (v) => {
    expiredFlag(false)
    C(v)
    S(v.seconds)
    go('/otp')
  }
  const secret = (id, label, pin = false) => (
    <Field
      id={id}
      label={label}
      type="password"
      pattern={pin ? '[0-9]{4}' : undefined}
      maxLength={pin ? 4 : 100}
      inputMode={pin ? 'numeric' : undefined}
    />
  )
  const number = (
    <Field id="number" label="Card number (16 digits)" pattern="[0-9]{16}" inputMode="numeric" />
  )
  const spend = tx.reduce((s, t) => s + t[1], 0)
  const titles = {
    home: 'Choose your credit card',
    apply: 'Apply for a card',
    review: 'Review your details',
    submitted: 'Application submitted successfully!',
    login: 'Customer login',
    otp: 'Verify your email',
    password: 'Create a password',
    eligible: 'Your credit profile',
    issued: 'Your card is ready',
    pin: c?.active ? 'Change PIN' : 'Set up your PIN',
    dashboard: 'Welcome, ' + firstName,
    services: 'Card services',
  }
  const wide = ['home', 'eligible', 'dashboard'].includes(page)
  const logout = () =>
    run(async () => {
      await api('/auth/logout', {})
      L(false)
      P({})
      T([])
      R({})
      D({})
      C({})
      home()
    })
  if (c?.active || c?.disabled)
    return (
      <Workspace
        {...{ portal, tx, c, logout, err, busy, notice }}
        refresh={() => load(true)}
        freeze={() =>
          confirm(
            c.frozen
              ? 'Unfreeze this card and allow purchases?'
              : 'Freeze this card and pause new purchases?',
          ) &&
          run(async () => {
            await api(base + '/settings', { frozen: !c.frozen }, 'PATCH')
            await load(true)
            N(c.frozen ? 'Card unfrozen.' : 'Card frozen.')
          })
        }
        pin={
          <form
            onSubmit={form(async (d) => {
              if (d.pin !== d.confirm || d.pin === d.current)
                throw Error('Confirm a different PIN.')
              await api(base + '/pin', d)
              await load()
            })}
          >
            {number}
            {secret('current', c.active ? 'Current PIN' : 'Temporary PIN', true)}
            <Identity />
            {secret('pin', 'New four-digit PIN', true)}
            {secret('confirm', 'Confirm PIN', true)}
            <button>Save PIN</button>
          </form>
        }
        services={
          <>
            <form
              onSubmit={form(async (d) => {
                if (
                  +d.limit !== c.limit &&
                  !confirm('Change your credit limit to ' + money(d.limit) + '?')
                )
                  return
                await api(
                  base + '/settings',
                  { limit: +d.limit, online: !!d.online, international: !!d.international },
                  'PATCH',
                )
                await load(true)
                N('Settings saved.')
              })}
            >
              <Limit
                min={Math.max(1, Math.ceil(portal.bill?.balance ?? spend))}
                max={limits[c.tier]}
                value={c.limit}
              />
              {['online', 'international'].map((k) => (
                <label className="switch" key={k}>
                  <input type="checkbox" name={k} defaultChecked={c[k]} /> Allow {k} transactions
                </label>
              ))}
              <button>Save settings</button>
            </form>
            {c.tier !== 'Platinum' && (
              <button
                disabled={c.pending}
                className="light"
                onClick={() =>
                  run(async () => {
                    await api(base + '/upgrade', {})
                    await load(true)
                  })
                }
              >
                {c.pending ? 'Upgrade requested' : 'Request upgrade'}
              </button>
            )}
            <button
              className="danger"
              onClick={() =>
                confirm('Permanently deactivate this card?') &&
                run(async () => {
                  await api(base + '/settings', { disabled: true }, 'PATCH')
                  await load()
                })
              }
            >
              Deactivate card
            </button>
          </>
        }
      />
    )
  return (
    <>
      <header>
        <div>
          <button className="brand" onClick={id ? () => run(() => load()) : home}>
            {logo}
            <span>Bank</span>
          </button>
          <Theme />
          {id ? (
            <nav>
              <button className="text returnPortal" onClick={() => run(() => load())}>
                My portal
              </button>
              <button className="light" onClick={logout}>
                Log out
              </button>
            </nav>
          ) : (
            <nav>
              <button className="text" onClick={home}>
                Credit cards
              </button>
              {!integrated && (
                <button className="light" onClick={link('login')}>
                  <UserRound size={17} />
                  Customer login
                </button>
              )}
            </nav>
          )}
        </div>
      </header>
      <main
        className={wide ? 'wide' : ['apply', 'review'].includes(page) ? 'medium' : 'small'}
        key={page}
      >
        {page === 'home' ? (
          <>
            <Home apply={link('apply')} />
            {!integrated && <Simulator />}
          </>
        ) : (
          <>
            <h1>{titles[page]}</h1>
            {page === 'password' && <p className="verified">Email verified ✓</p>}
            {!(integrated && page === 'submitted') && (
              <Tracker page={page} portal={portal} receipt={receipt} />
            )}
          </>
        )}
        <fieldset disabled={busy} className={wide ? '' : 'panel'}>
          {page === 'apply' && (
            <p>
              {integrated
                ? 'Use fictional data only. This submits the customer application to your local Spring Boot backend.'
                : 'Use fictional data only. Try sam@example.com and PAN MOCKE1005E. All email stays in this browser.'}
            </p>
          )}
          {integrated && ['apply', 'review'].includes(page) && (
            <section className="backend-access" aria-label="Local backend access">
              <h2>Local backend access</h2>
              <p>
                Enter the Spring Boot development credentials shown in the backend terminal. They
                stay in this page and are sent only to the configured backend.
              </p>
              <div className="grid">
                <Field
                  id="backendUsername"
                  label="Backend username"
                  value={backendUser}
                  onChange={(e) => BU(e.target.value)}
                />
                <Field
                  id="backendPassword"
                  label="Backend password"
                  type="password"
                  value={backendPassword}
                  onChange={(e) => BP(e.target.value)}
                />
              </div>
            </section>
          )}
          {['apply', 'review'].includes(page) && (
            <Application
              draft={draft}
              review={page === 'review'}
              edit={link('apply')}
              submit={form(async (data) => {
                if (page === 'apply') {
                  D({ ...data, count: +data.count, income: +data.income })
                  go('/review')
                } else {
                  L(false)
                  expiredFlag(false)
                  setBackendCredentials({ username: backendUser, password: backendPassword })
                  const result = await api('/applications', draft)
                  R(result)
                  BP('')
                  setBackendCredentials({ username: backendUser, password: '' })
                  D({})
                  go('/submitted')
                }
              })}
            />
          )}
          {!window.API_BASE && ['submitted', 'login', 'otp'].includes(page) && (
            <Mailbox page={page} onExpire={() => S(0)} />
          )}
          {page === 'submitted' && (
            <>
              <h2>Application ID: {receipt.id}</h2>
              {integrated ? (
                <>
                  <p>Customer ID: {receipt.customerId}</p>
                  <p>Application status: {receipt.status}</p>
                  {receipt.rating && (
                    <section className="rating-result" aria-live="polite">
                      <h2>Credit assessment</h2>
                      <p>Score: {receipt.rating.creditScore}</p>
                      <p>
                        Decision: {receipt.rating.outcome?.replaceAll('_', ' ').toLowerCase()}
                      </p>
                      {receipt.rating.approvedLimit != null && (
                        <p>Approved limit: {money(receipt.rating.approvedLimit)}</p>
                      )}
                    </section>
                  )}
                  <p>Card issuance and customer sign-in are not connected to this backend yet.</p>
                  <button onClick={home}>Return to home</button>
                </>
              ) : (
                <>
                  <p>Simulated email ready for {receipt.email}.</p>
                  <button onClick={link('login')}>Continue to login</button>
                </>
              )}
            </>
          )}
          {page === 'login' && expired && <p role="alert">Session expired. Sign in again.</p>}
          {page === 'login' && (
            <form
              onSubmit={form(async (d) => {
                const v = await api('/auth/login', d)
                if (v.step === 'otp') otp(v)
                else await load()
              })}
            >
              <button type="button" className="light" onClick={() => L(!byCard)}>
                Use {byCard ? 'username and password' : 'card number and PIN'}
              </button>
              {byCard ? (
                <>
                  {number}
                  {secret('pin', 'PIN', true)}
                </>
              ) : (
                <>
                  <Field id="username" label="Username (email)" defaultValue={receipt.email} />
                  {secret('password', 'Password')}
                </>
              )}

              {!window.API_BASE && (
                <div className="demoBox">
                  <button
                    className="light"
                    type="button"
                    onClick={() =>
                      run(async () => {
                        await api('/auth/demo', {})
                        await load()
                      })
                    }
                  >
                    Try Demo Account
                  </button>
                </div>
              )}
              <button>Log in</button>
            </form>
          )}
          {page === 'otp' && (
            <form
              onSubmit={form(async (d) => {
                await api('/auth/verify-otp', d)
                C({ step: 'password' })
                go('/password')
              })}
            >
              <Field id="code" label="Six-digit OTP" pattern="[0-9]{6}" maxLength={6} />
              <p>
                {window.API_BASE ? 'Check your registered email. ' : 'Check simulated email. '}
                {seconds ? seconds + 's left' : 'Expired'}
              </p>
              <button disabled={!seconds}>Verify OTP</button>
              <button
                type="button"
                className="light"
                onClick={() => run(async () => otp(await api('/auth/resend-otp', {})))}
              >
                Resend OTP
              </button>
            </form>
          )}
          {page === 'password' && (
            <form
              onSubmit={form(async (d) => {
                if (
                  d.password !== d.confirm ||
                  !/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/.test(d.password)
                )
                  throw Error('Match both entries and meet the password requirements.')
                await api('/auth/change-password', { password: d.password })
                await load()
              })}
            >
              <p>Use 8 or more characters with uppercase, lowercase and a number.</p>
              {secret('password', 'New password')}
              {secret('confirm', 'Confirm password')}
              <button>Save password</button>
            </form>
          )}
          {page === 'eligible' && !c && (
            <Decision
              portal={portal}
              select={(tier) =>
                run(async () => {
                  await api('/applications/' + id + '/card', { tier, confirmed: true })
                  await load()
                })
              }
            />
          )}
          {page === 'issued' && (
            <>
              <Virtual c={c} holder={firstName} />
              {id === 'Sample' && (
                <p>
                  Scenario {portal.documentType} · {portal.scenarioIdentity}
                </p>
              )}
              <h2>
                {c.tier} · {money(c.limit)}
              </h2>
              <p>Temporary PIN · {c.temporary}</p>
              <button onClick={link('pin')}>Set up PIN</button>
            </>
          )}
          {page === 'pin' && (
            <form
              onSubmit={form(async (d) => {
                if (d.pin !== d.confirm || d.pin === d.current)
                  throw Error('Confirm a different PIN.')
                await api(base + '/pin', d)
                await load()
              })}
            >
              {number}
              {secret('current', c.active ? 'Current PIN' : 'Temporary PIN', true)}
              <Identity />
              {secret('pin', 'New four-digit PIN', true)}
              {secret('confirm', 'Confirm PIN', true)}
              <button>Save PIN</button>
            </form>
          )}
          {busy && page === 'review' && (
            <p role="status">Checking credit history and assessing eligibility…</p>
          )}
          {err && <p role="alert">{err}</p>}
          <Feedback busy={busy} notice={notice} />
        </fieldset>
      </main>
      {!window.API_BASE && (
        <footer>Mock banking · Fictional details only. Refresh resets the demo.</footer>
      )}
    </>
  )
}
createRoot(document.getElementById('root')).render(
  <HashRouter>
    <App />
  </HashRouter>,
)
