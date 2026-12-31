export function alertUser(u, title, text) {
  ;(u.alerts ??= []).unshift({ id: crypto.randomUUID(), title, text, at: Date.now(), read: false })
}
function requireValid(ok, msg) {
  if (!ok) throw Error(msg)
}
export function account(u, path, d, users) {
  const c = u.card,
    base = '/cards/' + c?.id
  if (!c) return
  const total = Math.round(u.transactions.reduce((a, t) => a + t[1], 0) * 100)
  u.paid ??= 0
  u.payments ??= []
  u.due ??= new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10)
  const balance = total - u.paid
  if (!u.alerts) {
    alertUser(u, 'Application approved', c.tier + ' card issued.')
    for (const [name, value] of u.transactions) alertUser(u, 'Transaction', name + ' · $' + value)
    if (balance) alertUser(u, 'Payment reminder', 'Your bill is due ' + u.due + '.')
  }
  if (path === '/me/portal')
    return {
      profile: {
        name: [u.firstName, u.middleName, u.lastName].filter(Boolean).join(' '),
        email: u.email,
        mobile: u.mobile || '',
        address: u.address || '',
      },
      alerts: structuredClone(u.alerts),
      controls: { daily: c.daily ?? c.limit, single: c.single ?? c.limit },
      bill: {
        balance: balance / 100,
        minimum: Math.max(0, Math.ceil(total * 0.05) - u.paid) / 100,
        due: u.due,
        payments: [...u.payments],
      },
    }
  if (path === '/me/notifications') {
    for (const a of u.alerts) if (!d.id || a.id === d.id) a.read = true
  } else if (path === '/me/profile') {
    requireValid(
      /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(d.email) && /^\d{10}$/.test(d.mobile),
      'Enter a valid email and ten-digit mobile number.',
    )
    requireValid(
      !users.some((x) => x !== u && x.email.toLowerCase() === d.email.toLowerCase()),
      'Email already registered.',
    )
    u.email = d.email.toLowerCase()
    u.mobile = d.mobile
    alertUser(u, 'Security', 'Contact details updated. Use your current email to sign in.')
  } else if (path === base + '/payments') {
    requireValid(c.active || c.disabled, 'Activate the card first.')
    if (u.payments.some((p) => p.id === d.id)) return {}
    requireValid(
      d.id && Number.isSafeInteger(d.cents) && d.cents > 0 && d.cents <= balance,
      'Payment must be positive and cannot exceed the balance.',
    )
    u.paid += d.cents
    u.payments.unshift({ id: d.id, amount: d.cents / 100, at: Date.now() })
    alertUser(u, 'Payment received', '$' + (d.cents / 100).toFixed(2) + ' applied to your bill.')
  } else if (path === base + '/controls') {
    requireValid(
      c.active &&
        [d.daily, d.single].every(Number.isSafeInteger) &&
        d.single >= 1 &&
        d.single <= d.daily &&
        d.daily <= c.limit,
      'Use whole dollars. Single purchase ≤ daily limit ≤ credit limit.',
    )
    c.single = d.single
    c.daily = d.daily
    alertUser(u, 'Security', 'Spending limits updated.')
  } else return
  return {}
}
