import { expireSession } from './services/api'
import React, { useEffect, useState, useRef } from 'react'
import { useNavigate, useLocation } from 'react-router-dom'
import {
  LayoutGrid,
  ChartNoAxesCombined,
  ArrowLeftRight,
  Wallet,
  CreditCard,
  Settings,
  Bell,
  LogOut,
  PanelLeftClose,
  PanelLeftOpen,
  ShieldCheck,
  Menu,
  X,
} from 'lucide-react'
import { logo } from './components'
import { Theme, Transactions, Simulator } from './Extras'
import { Credit } from './Credit'
import { Recommend, Lab, Timeline } from './Lab'
import { Banking } from './Banking'
import { Entrance, Feedback } from './Premium'
import { Overview } from './Overview'
import './workspace.css'
const groups = [
  ['Overview', LayoutGrid, []],
  ['Credit Profile', ChartNoAxesCombined, ['Credit history', 'Simulator', 'Decision timeline']],
  ['Transactions', ArrowLeftRight, ['Purchases', 'Disputes', 'Subscriptions']],
  ['Bills & Payments', Wallet, ['Bill payments', 'Financial health', 'Rewards']],
  [
    'Card Management',
    CreditCard,
    ['Card services', 'Spending controls', 'Test payment', 'Travel', 'Change PIN'],
  ],
  ['Settings', Settings, ['Security', 'Privacy', 'Activity']],
]
const routes = groups
  .flatMap(([parent, , children]) => [parent, ...children])
  .concat(['Notifications', 'Profile'])
export function Workspace(props) {
  const { portal: p, tx, c, logout, services, pin, err, busy, notice, freeze } = props
  const navigate = useNavigate(),
    loc = useLocation()
  const requested = new URLSearchParams(loc.search).get('view')
  const name = routes.includes(requested) ? requested : 'Overview'
  const [group, , children] = groups.find(([g, , list]) => g === name || list.includes(name)) || [
    name,
    null,
    [],
  ]
  const tab = name === group && children.length ? children[0] : name
  const [small, collapse] = useState(false),
    drawer = useRef(),
    title = useRef()
  const open = (v) => {
    if (busy) return
    drawer.current?.close()
    navigate('/dashboard?view=' + encodeURIComponent(v))
  }
  useEffect(() => {
    title.current.focus({ preventScroll: true })
    window.scrollTo(0, 0)
  }, [name])
  const menu = (
    <>
      <div className="wordmark">
        {logo}
        <span>Bank</span>
      </div>
      <nav aria-label="Banking">
        {groups.map(([g, Icon]) => (
          <button
            key={g}
            aria-label={g}
            title={g}
            aria-current={g === group ? 'page' : undefined}
            onClick={() => open(g)}
          >
            <Icon />
            <span>{g}</span>
          </button>
        ))}
      </nav>
      <div className="railfoot">
        <ShieldCheck size={19} />
        <span>Grove Bank · Demo</span>
      </div>
    </>
  )
  const shared = { ...props, open }
  let body
  if (tab === 'Overview') body = <Overview {...shared} />
  else if (tab === 'Credit history')
    body = (
      <>
        <Credit portal={p} />
        {p.eligible?.length > 0 && <Recommend portal={p} />}
      </>
    )
  else if (tab === 'Decision timeline')
    body = (
      <section>
        <Timeline events={p.events?.filter((e) => e.journey)} />
      </section>
    )
  else if (tab === 'Simulator') body = <Simulator />
  else if (tab === 'Purchases') body = <Transactions tx={tx} />
  else if (['Notifications', 'Profile', 'Bill payments', 'Spending controls'].includes(tab))
    body = <Banking {...shared} tab={tab} />
  else if (tab === 'Card services' || tab === 'Change PIN')
    body = (
      <section className="panel servicePanel">
        {c.disabled ? (
          <p>
            This card has been deactivated. You can still review activity and simulate a decline.
          </p>
        ) : tab === 'Change PIN' ? (
          pin
        ) : (
          <>
            {services}
            <button className="light" onClick={freeze}>
              {c.frozen ? 'Unfreeze Card' : 'Freeze Card'}
            </button>
          </>
        )}
      </section>
    )
  else
    body = (
      <Lab
        {...shared}
        tab={
          tab === 'Test payment'
            ? tab
            : ['Financial health', 'Subscriptions', 'Rewards'].includes(tab)
              ? 'Financial health'
              : 'Safety'
        }
        initial={tab === 'Financial health' ? 'Summary' : tab}
      />
    )
  const count = p.alerts?.filter((a) => !a.read).length || 0
  return (
    <div className={'bankShell ' + (small ? 'narrow' : '')}>
      <aside className="bankRail">
        {menu}
        <button
          className="collapseRail"
          title={small ? 'Expand sidebar' : 'Collapse sidebar'}
          aria-label={small ? 'Expand sidebar' : 'Collapse sidebar'}
          onClick={() => collapse(!small)}
        >
          {small ? <PanelLeftOpen /> : <PanelLeftClose />}
          <span>Collapse sidebar</span>
        </button>
      </aside>
      <dialog className="drawer" ref={drawer} aria-label="Navigation">
        <button
          className="closeNav"
          aria-label="Close navigation"
          onClick={() => drawer.current.close()}
        >
          <X />
        </button>
        {menu}
      </dialog>
      <div className="bankBody">
        <div className="bar">
          <button
            className="menuTrigger"
            aria-label="Open navigation"
            onClick={() => drawer.current.showModal()}
          >
            <Menu />
          </button>
          <h1 ref={title} tabIndex={-1}>
            {group === 'Overview' ? 'Welcome, ' + p.firstName : group}
          </h1>
          <div className="accountNav">
            <button
              title="Notifications"
              aria-label="Notifications"
              className="bell"
              onClick={() => open('Notifications')}
            >
              <Bell />
              {count > 0 && <i />}
            </button>
            <Theme />
            <button
              className="avatar"
              aria-label="Profile"
              title="Profile"
              onClick={() => open('Profile')}
            >
              {(p.profile?.name || p.firstName)
                .split(' ')
                .map((w) => w[0])
                .slice(0, 2)
                .join('')
                .toUpperCase()}
            </button>
            <button disabled={busy} title="Log out" aria-label="Log out" onClick={logout}>
              <LogOut />
            </button>
          </div>
        </div>
        <main className="desk">
          {children.length > 0 && (
            <div className="sections">
              {children.map((v) => (
                <button key={v} aria-pressed={tab === v} onClick={() => open(v)}>
                  {v}
                </button>
              ))}
            </div>
          )}
          {err && <p role="alert">{err}</p>}
          <fieldset disabled={busy}>
            <Entrance key={tab}>
              {body}
              {tab === 'Security' && !window.API_BASE && (
                <button
                  className="light"
                  onClick={() => {
                    expireSession()
                    window.dispatchEvent(new Event('expired'))
                  }}
                >
                  Simulate session expiry
                </button>
              )}
            </Entrance>
          </fieldset>
          <Feedback busy={busy} notice={notice} />
        </main>
      </div>
    </div>
  )
}
