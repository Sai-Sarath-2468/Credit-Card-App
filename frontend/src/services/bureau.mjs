const card = (issuer, last4, limit, outstanding, onTime, late, missed) => ({
  status: 'Active',
  issuer,
  last4,
  limit,
  outstanding,
  onTime,
  late,
  missed,
})
const pair = [
  card('Willow Bank', '6142', 8000, 1200, 12, 0, 0),
  card('Cedar Credit', '3075', 12000, 3800, 10, 1, 1),
]
const records = new Map([
  [
    'ABCDE1234F',
    {
      score: null,
      cards: [
        card('Sample Bank', '4821', 10000, 2300, 12, 0, 0),
        card('Sample Finance', '7192', 15000, 2700, 10, 1, 1),
      ],
    },
  ],
  [
    'MOCKA1001A',
    { bank: 500, score: 782, cards: [card('Willow Bank', '4820', 15000, 1200, 12, 0, 0)] },
  ],
  [
    'MOCKB1002B',
    {
      bank: 150,
      score: 612,
      cards: [
        card('Cedar Credit', '1679', 5000, 4200, 8, 2, 2),
        card('Pine Bank', '9310', 3000, 2200, 10, 2, 0),
      ],
    },
  ],
  ['MOCKC1003C', { score: null, cards: pair }],
  ['MOCKD1004D', { score: 500, cards: [card('Pine Bank', '8912', 4000, 3400, 7, 3, 2)] }],
])
records.set('000000000001', { score: 746, bank: 300, cards: pair })
records.set('000000000002', { score: null, cards: pair })
records.set('MOCKR1006R', { score: null, rejected: true, cards: [] })
export function assess({ documentNumber, pan, income, count }, store) {
  const key = documentNumber || pan
  const record = store?.get(key) ?? records.get(key)
  const cards = record?.cards ?? []
  const sum = (k) => cards.reduce((a, c) => a + c[k], 0)
  const limit = sum('limit'),
    outstanding = sum('outstanding')
  const usedCount = record ? cards.length : Number(count)
  const stored = [50, 150, 300, 500].includes(record?.bank)
  const score = stored ? record.bank : rate(income, usedCount)
  const assessedAt = Date.now()
  store?.set(key, { ...record, bank: score, assessedAt, cards })
  const credit = {
    source: stored ? 'retrieved' : 'calculated',
    bureauScore: record?.score ?? null,
    rejected: !!record?.rejected,
    assessedAt,
    matched: !!record,
    cards,
    limit,
    outstanding,
    utilization: limit ? Math.round((1000 * outstanding) / limit) / 10 : null,
    declared: Number(count),
    usedCount,
    income: Number(income),
    pending: false,
  }
  return { score, credit }
}
export function rate(income, count) {
  return +count >= 2 ? 300 : +income > 200000 ? 500 : +income >= 50000 ? 150 : 50
}
