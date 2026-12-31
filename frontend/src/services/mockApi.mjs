import { lab, start, init, log } from './lab.mjs'
import { assess } from './bureau.mjs'
import { account, alertUser } from './account.mjs'
import { decision, limits, validate, identityValid } from './policy.mjs'
export { tiers, limits, eligible } from './policy.mjs'
export { rate } from './bureau.mjs'
const digits = (n) => Array.from(crypto.getRandomValues(new Uint32Array(n)), (v) => v % 10).join('')
export function createSession({
  mode = globalThis.GROVE_POLICY || 'extended',
  now = Date.now,
} = {}) {
  const accounts = [
    {
      id: 'A100',
      firstName: 'Alex',
      lastName: 'Morgan',
      mobile: '0000000000',
      email: 'alex@example.com',
      password: 'Grove123!',
      ...assess({ pan: 'ABCDE1234F', income: 95000, count: 2 }),
      pan: 'ABCDE1234F',
      documentType: 'PAN',
      documentNumber: 'ABCDE1234F',
      card: {
        id: 'C100',
        number: '0000111122223333',
        tier: 'Gold',
        limit: 20000,
        online: true,
        international: false,
        active: true,
        pin: '2468',
      },
      transactions: [
        ['Shopping', 1240],
        ['Travel', 1120],
        ['Dining', 900],
      ],
    },
  ]

  const store = new Map()
  accounts[0].decision = decision(accounts[0], mode)
  let user,
    stage,
    expires,
    code,
    tries,
    until,
    mail = []
  const check = (ok, msg = 'Invalid credentials or session.') => {
    if (!ok) throw Error(msg)
  }
  function unauthorized() {
    user = stage = null
    mail = []
    throw Object.assign(Error('Please sign in again.'), { status: 401 })
  }
  function issue() {
    const old = code
    do {
      code = digits(6)
    } while (old === code)
    expires = now() + 120000
    tries = 0
    mail = [{ to: user.email, subject: 'Verification code', value: code }]
    return { step: 'otp', seconds: 120 }
  }
  function mock(method, path, d = {}) {
    const reading =
      path === '/me/portal' || /\/(history|status|eligible|audit|transactions)$/.test(path)
    const patch =
      path.endsWith('/settings') ||
      (path.startsWith('/me/') && !reading) ||
      path.endsWith('/controls')
    check(
      (path.endsWith('/controls') && method === 'POST') ||
        method === (reading ? 'GET' : patch ? 'PATCH' : 'POST'),
      'Unsupported request method.',
    )
    if (path === '/auth/logout') {
      user = stage = null
      mail = []
      return {}
    }
    if (path === '/applications') {
      d = Object.fromEntries(
        Object.entries(d).filter(([k]) =>
          'firstName middleName lastName mobile email occupation designation company income count address postal documentType documentNumber'
            .split(' ')
            .includes(k),
        ),
      )
      validate(d)
      d.email = d.email.trim().toLowerCase()
      check(
        /^[a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,}$/.test(d.email),
        'Enter a valid fictional email.',
      )
      check(
        !accounts.some(
          (a) => a.email.toLowerCase() === d.email || a.documentNumber === d.documentNumber,
        ),
        'Email or identity document already registered.',
      )
      const id = 'GB' + digits(8),
        password = 'Start!' + crypto.randomUUID().slice(0, 16)
      const u = { ...d, id, password, first: true, ...assess(d, store), transactions: [] }
      u.decision = decision(u, mode)
      start(u)
      accounts.push(u)
      user = stage = null
      mail = [{ to: d.email, subject: 'Temporary password', value: password }]
      return {
        id,
        status: u.decision.status,
        email: d.email,
        username: d.email,
        events: structuredClone(u.events),
      }
    }
    if (path === '/auth/demo') {
      mail = []
      user = accounts[0]
      if (d.scenario) {
        const examples = {
          premium: ['MOCKE1005E', 250000],
          basic: ['MOCKE1005E', 95000],
          docs: ['MOCKE1005E', 30000],
          bureau: ['MOCKA1001A', 30000],
          gold: ['MOCKC1003C', 250000],
          rejected: ['MOCKR1006R', 220000],
          aadhaar: ['000000000001', 30000],
        }
        if (Object.hasOwn(examples, d.scenario)) {
          const [documentNumber, income] = examples[d.scenario]
          user = {
            id: 'Sample',
            documentNumber,
            documentType: documentNumber.length === 12 ? 'Aadhaar' : 'PAN',
            firstName: 'Sam',
            email: 'sam@example.com',
            transactions: [],
            ...assess({ documentNumber, income, count: 0 }),
          }
          user.decision = decision(user, mode)
          start(user)
          log(user, 'Preverified demo session', true)
        } else {
          user = structuredClone(accounts[0])
          user.card.disabled = d.scenario === 'disabled'
          user.card.active = !user.card.disabled
          user.card.frozen = d.scenario === 'frozen'
        }
      }
      init(user)
      log(user, 'Login · Demo')
      stage = 'ready'
      until = now() + 1800000
      return { step: 'portal' }
    }
    if (path === '/auth/login') {
      stage = null
      user = accounts.find((a) =>
        d.number
          ? a.card?.active && a.card.number === d.number && a.card.pin === d.pin
          : a.email === d.username?.trim().toLowerCase() && a.password === d.password,
      )
      check(user, 'Incorrect login details.')
      until = now() + 1800000
      if (user.first) {
        log(user, 'First-time login', true)
        stage = 'otp'
        return issue()
      }
      init(user)
      log(user, d.number ? 'Login · Card PIN' : 'Login · Password')
      stage = 'ready'
      return { step: 'portal' }
    }
    if (!user || now() >= until) unauthorized()
    if (stage === 'otp') {
      if (path === '/auth/resend-otp') return issue()
      check(path === '/auth/verify-otp', 'Complete OTP verification first.')
      if (now() >= expires || tries >= 3 || d.code !== code) {
        log(user, 'Email verification', false, Date.now(), 'failed')
        if (now() >= expires) throw Error('OTP expired. Resend to continue.')
        if (++tries >= 3) throw Error('Attempt limit reached. Resend OTP.')
        throw Error('Incorrect OTP. ' + (3 - tries) + ' attempts left.')
      }
      log(user, 'Email verification completed', true)
      code = null
      mail = []
      stage = 'password'
      return {}
    }
    if (stage === 'password') {
      check(
        path === '/auth/change-password' &&
          typeof d.password === 'string' &&
          /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,100}$/.test(d.password) &&
          d.password !== user.password,
        'Choose a different password with uppercase, lowercase and a digit.',
      )
      log(user, 'Password changed', true)
      user.password = d.password
      user.first = false
      stage = 'ready'
      return {}
    }
    if (stage !== 'ready') unauthorized()
    until = now() + 1800000
    const { id, score, firstName, card, transactions, credit } = user
    const offers = user.decision.offers
    const status =
      card?.active || card?.disabled ? 'Activated' : card ? 'Card generated' : user.decision.status
    const app = '/applications/' + id
    const identity = (v) =>
      identityValid(v.documentType, v.documentNumber) &&
      v.documentType === user.documentType &&
      v.documentNumber === user.documentNumber
    if (path === app + '/status') return { id, status, reason: user.decision.reason }
    if (path === app + '/audit') return structuredClone(user.events || [])
    if (path === app + '/eligible') return structuredClone(user.decision)
    if (path === app + '/identity') return { matches: identity(d) }
    if (path === app + '/history' || path === app + '/assessment')
      return { score, credit: structuredClone(credit) }
    if (path.startsWith('/applications/') && path !== app + '/card')
      throw Error('Application access denied.')
    if (path.startsWith('/cards/') && (!card || !path.startsWith('/cards/' + card.id + '/')))
      throw Error('Card access denied.')

    const detailsLab = lab(user, path, d)
    if (detailsLab && path !== '/me/portal') return detailsLab
    const extra = account(user, path, d, accounts)
    if (extra && path !== '/me/portal') {
      if (path.endsWith('/controls'))
        log(user, 'Limits updated · daily USD ' + d.daily + ' / single USD ' + d.single)
      if (path.endsWith('/payments')) log(user, 'Bill payment · USD ' + d.cents / 100)
      if (path === '/me/profile') log(user, 'Contact details updated')
      return extra
    }
    if (path === '/me/portal') {
      const { pin, ...details } = card || {}
      return {
        scenarioIdentity: id === 'Sample' ? user.documentNumber : undefined,
        status,
        decision: structuredClone(user.decision),
        documentType: user.documentType,
        ...detailsLab,
        ...extra,
        id,
        score,
        firstName,
        credit: structuredClone(credit),
        eligible: [...offers],
        card: card ? details : null,
      }
    }
    if (path === '/applications/' + id + '/card') {
      if (card || status !== 'Eligible' || !offers.includes(d.tier) || d.confirmed !== true) {
        log(user, 'Card issuance blocked', false, Date.now(), 'denied')
        throw Error('Confirm an eligible card. Duplicate issuance is not allowed.')
      }
      log(user, 'Card selected', true)
      log(user, 'Card generated', true)
      user.card = {
        id: 'C' + digits(8),
        tier: d.tier,
        number: '0000' + digits(12),
        temporary: digits(4),
        limit: limits[d.tier],
        active: false,
        online: true,
        international: false,
      }
      return {}
    }
    check(card)
    const base = '/cards/' + card.id
    if (path === base + '/pin') {
      if (
        card.disabled ||
        d.number !== card.number ||
        !identity(d) ||
        d.current !== (card.pin || card.temporary)
      ) {
        log(user, 'Card verification', false, Date.now(), 'failed')
        throw Error('Check card number, PIN and original identity document.')
      }
      check(
        typeof d.pin === 'string' &&
          /^[0-9]{4}$/.test(d.pin) &&
          d.pin === d.confirm &&
          d.pin !== d.current,
        'Confirm a different four-digit PIN.',
      )
      log(user, card.active ? 'PIN changed' : 'Card activated', !card.active)
      alertUser(user, 'Security', card.active ? 'PIN changed.' : 'Card activated.')
      card.active = true
      card.pin = d.pin
      delete card.temporary
      return {}
    }
    if (path === base + '/transactions') {
      check(card.active || card.disabled, 'Activation required.')
      return structuredClone(transactions)
    }
    check(card.active, 'Card is inactive.')
    if (path === base + '/settings') {
      if (typeof d.frozen === 'boolean') {
        alertUser(user, 'Security', d.frozen ? 'Card frozen.' : 'Card unfrozen.')
        log(user, d.frozen ? 'Card frozen' : 'Card unfrozen')
        card.frozen = d.frozen
        return {}
      }
      if (d.disabled) {
        log(user, 'Card deactivated')
        card.active = false
        card.disabled = true
      } else {
        check(
          Number.isSafeInteger(d.limit) &&
            d.limit >= account(user, '/me/portal', {}, accounts).bill.balance &&
            d.limit > 0 &&
            d.limit <= limits[card.tier],
          'Limit must cover spending and stay within the approved maximum.',
        )
        card.daily = Math.min(card.daily ?? d.limit, d.limit)
        card.single = Math.min(card.single ?? d.limit, card.daily)
        if (card.limit !== d.limit) log(user, 'Credit limit changed')
        log(user, 'Transaction controls updated')
        Object.assign(card, { limit: d.limit, online: d.online, international: d.international })
      }
    } else {
      check(path === base + '/upgrade' && card.tier !== 'Platinum' && !card.pending)
      log(user, 'Upgrade requested')
      card.pending = true
    }
    return {}
  }

  return {
    mock,
    isExpired: () => Boolean(user && now() >= until),
    mail: () => structuredClone(mail),
    expireCode: () => {
      expires = 0
    },
    expireSession: () => {
      until = 0
    },
  }
}
export const demo = createSession()
export const mock = demo.mock
