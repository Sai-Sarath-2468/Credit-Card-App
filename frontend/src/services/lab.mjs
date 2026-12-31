import { alertUser } from './account.mjs'
export const channels = ['Online', 'POS', 'International', 'Contactless']
export const categories = [
  'Shopping',
  'Dining',
  'Travel',
  'Groceries',
  'Entertainment',
  'Utilities',
]
const day = (t) => new Date(t).toISOString().slice(0, 10)
export function log(u, title, journey = false, at = Date.now(), result = 'success') {
  ;(u.events ??= []).push({
    id: crypto.randomUUID(),
    reference: u.id,
    action: title,
    title,
    journey,
    at,
    timestamp: new Date(at).toISOString(),
    result: title.startsWith('Declined') ? 'declined' : result,
  })
}
export function start(u, seed = false) {
  const t = Date.now() - (seed ? 600000 : 0)
  const events = [
    'Submitted',
    'Under verification',
    'Credit history checked',
    'Bank score ' + u.credit.source,
    'Credit assessment completed',
    u.decision?.status || 'Eligible',
  ]
  if (seed) events.push('Demo email verified', 'Card selected', 'Card generated', 'Card activated')
  events.forEach((title, i) => log(u, title, true, t + (seed ? i * 60000 : 0)))
}
export function init(u) {
  if (!u.events) start(u, true)
  if (!u.history) {
    const now = new Date(),
      stamp = (offset, d) => Date.UTC(now.getUTCFullYear(), now.getUTCMonth() - offset, d)
    u.history =
      u.id === 'A100'
        ? [1, 2].flatMap((offset) =>
            [340, 520, 160, 680, 300, 720].map((amt, i) => [
              'Shopping',
              amt + (offset === 2 ? 55 : 0),
              { at: stamp(offset, 2 + i * 5) },
            ]),
          )
        : []
  }
  u.prefs ??= { budget: 4000, consent: false }
  u.cases ??= []
  u.transactions.forEach((t, i) => {
    t[2] ??= {
      id: 'seed-' + i,
      channel: ['POS', 'International', 'Online'][i],
      merchant: ['Elm & Co.', 'Atlas Air', 'Juniper Kitchen'][i],
      status: 'Posted',
      at: Date.now() - 86400000 * Math.min(new Date().getUTCDate() - 1, [2, 10, 19][i]),
    }
  })
}
export function lab(u, path, d) {
  init(u)
  const c = u.card
  const now = Date.now(),
    today = day(now),
    p = u.prefs
  const spent = u.transactions.reduce((s, [, v]) => s + Math.round(v * 100), 0)
  const daily = u.transactions.reduce(
    (s, [, v, m]) => s + (day(m.at) === today ? Math.round(v * 100) : 0),
    0,
  )
  const travel = !!(p.start && p.start <= today && today <= p.end)
  if (path === '/me/portal')
    return structuredClone({
      history: u.history,
      events: u.events,
      prefs: p,
      cases: u.cases,
      daily: daily / 100,
      travel,
    })
  if (!c) return
  const base = '/cards/' + c.id
  if (path === base + '/simulate') {
    const { channel, category, cents, recurring } = d
    const available = Math.round(c.limit * 100) - spent + (u.paid || 0)
    const reason = c.disabled
      ? 'Card deactivated'
      : !c.active
        ? 'Card not activated'
        : c.frozen
          ? 'Card frozen'
          : !channels.includes(channel) || !categories.includes(category)
            ? 'Unsupported payment channel or category'
            : !Number.isSafeInteger(cents) || cents < 1
              ? 'Enter a positive amount in cents'
              : channel === 'Online' && !c.online
                ? 'Online payments disabled'
                : channel === 'International' && !c.international && !travel
                  ? 'International payments disabled outside travel mode'
                  : channel === 'Contactless' && c.contactless === false
                    ? 'Contactless payments disabled'
                    : channel === 'POS' && c.pos === false
                      ? 'POS payments disabled'
                      : cents > available
                        ? 'Insufficient available credit · $' +
                          (available / 100).toFixed(2) +
                          ' available'
                        : cents > (c.single ?? c.limit) * 100
                          ? 'Per-transaction limit exceeded · $' + c.single
                          : daily + cents > (c.daily ?? c.limit) * 100
                            ? 'Daily limit exceeded · $' + (c.daily ?? c.limit) + ' maximum'
                            : null
    if (reason) {
      log(u, 'Declined · ' + reason)
      alertUser(u, 'Security', 'Declined · ' + reason)
      return { approved: false, reason }
    }
    const id = crypto.randomUUID()
    u.transactions.unshift([
      category,
      cents / 100,
      {
        id,
        channel,
        at: now,
        merchant: [
          'Elm & Co.',
          'Juniper Kitchen',
          'Atlas Air',
          'Garden Market',
          'Studio Cinema',
          'City Energy',
        ][categories.indexOf(category)],
        status: 'Posted',
        recurring: !!recurring,
      },
    ])
    const title = channel + ' · ' + category + ' · $' + (cents / 100).toFixed(2)
    log(u, title)
    alertUser(u, 'Transaction', title)
    if (spent + cents >= p.budget * 80)
      alertUser(
        u,
        'Budget',
        spent + cents >= p.budget * 100
          ? 'Monthly budget reached.'
          : 'At least 80% of your monthly budget used.',
      )
    return { approved: true, id }
  }
  if (path === base + '/preferences') {
    if ('budget' in d) {
      if (!Number.isSafeInteger(d.budget) || d.budget < 1)
        throw Error('Enter a positive whole-dollar budget.')
      p.budget = d.budget
      log(u, 'Monthly budget updated')
    } else if ('consent' in d) {
      p.consent = !!d.consent
      log(u, 'Rewards personalization ' + (p.consent ? 'enabled' : 'disabled'))
    } else if ('start' in d) {
      if (d.start && (!d.end || d.start > d.end || d.end < today))
        throw Error('Choose a valid travel period ending today or later.')
      p.start = d.start
      p.end = d.end
      log(u, d.start ? 'Travel mode scheduled' : 'Travel mode cleared')
    } else {
      c.pos = !!d.pos
      c.contactless = !!d.contactless
      log(u, 'Payment channel controls updated')
    }
    return {}
  }
  if (path === base + '/disputes') {
    if (!u.transactions.some((t) => t[2].id === d.id) || u.cases.some((x) => x.id === d.id))
      throw Error('Choose an undisputed payment.')
    u.cases.unshift({ id: d.id, at: now })
    log(u, 'Dispute opened · ' + d.id.slice(0, 8))
    return {}
  }
}
