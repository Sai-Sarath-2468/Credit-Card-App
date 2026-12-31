export const tiers = ['Visa', 'Gold', 'Platinum']
export const limits = { Visa: 10000, Gold: 20000, Platinum: 40000 }
export const benefits = {
  Visa: ['1% cash back on purchases', 'No annual fee', 'Purchase protection'],
  Gold: ['2% cash back on dining', 'Travel insurance', 'Priority support'],
  Platinum: ['3% cash back on travel', 'Airport lounge access', '24/7 concierge service'],
}
export function eligible(score, mode = 'extended') {
  const choices = tiers.slice(0, { 500: 3, 300: 2, 150: 1 }[score] || 0).reverse()
  return mode === 'exact' ? choices.slice(0, 1) : choices
}
export const rejection =
  'This fictional application was flagged for rejection in the mock dataset. No score threshold was applied.'
export function decision(u, mode) {
  const reason = u.credit.rejected
    ? rejection
    : u.score === 50
      ? 'A bank score of 50 requires more documents before issuance.'
      : ''
  const offers = reason ? [] : eligible(u.score, mode)
  const status = u.credit.rejected
    ? 'Rejected'
    : reason
      ? 'Additional documents required'
      : 'Eligible'
  const cards = tiers.map((tier) => {
    const allowed = offers.includes(tier)
    const required = { Visa: 150, Gold: 300, Platinum: 500 }[tier]
    return {
      tier,
      allowed,
      limit: limits[tier],
      benefits: benefits[tier],
      reason:
        reason ||
        (mode === 'exact'
          ? 'Exact policy requires ' + required + ' points. Your score is ' + u.score + '.'
          : 'Requires at least ' + required + ' bank points. Your score is ' + u.score + '.'),
    }
  })
  const recommendations = Object.fromEntries(
    Object.entries({ Shopping: 'Visa', Travel: 'Platinum', Dining: 'Gold' }).map(([k, v]) => [
      k,
      offers.includes(v) ? v : offers[0] || null,
    ]),
  )
  return {
    mode,
    offers,
    status,
    reason,
    cards,
    recommendations,
    preferred: { Shopping: 'Visa', Travel: 'Platinum', Dining: 'Gold' },
  }
}
export const identityValid = (type, n) =>
  typeof n === 'string' &&
  (type === 'PAN' ? /^[A-Z]{5}\d{4}[A-Z]$/.test(n) : type === 'Aadhaar' && /^\d{12}$/.test(n))
export function validate(d) {
  for (const k of [
    'firstName',
    'lastName',
    'address',
    'email',
    'occupation',
    'mobile',
    'postal',
    'documentType',
    'documentNumber',
  ]) {
    if (typeof d[k] !== 'string' || !d[k].trim() || d[k].length > 180)
      throw Error('Check the ' + k + ' field.')
  }
  if (!identityValid(d.documentType, d.documentNumber))
    throw Error('Invalid identity document format.')
  if (!/^\d{10}$/.test(d.mobile) || !/^\d{6}$/.test(d.postal))
    throw Error('Check your mobile number and postal PIN.')
  if (!['Employed', 'Self-employed', 'Student', 'Retired', 'Unemployed'].includes(d.occupation))
    throw Error('Choose an occupation.')
  if (
    ['Employed', 'Self-employed'].includes(d.occupation) &&
    (!d.company?.trim() || !d.designation?.trim())
  )
    throw Error('Provide company and designation.')
  if (!Number.isFinite(d.income) || d.income < 0 || !Number.isSafeInteger(d.count) || d.count < 0)
    throw Error('Invalid income or existing card count.')
}
