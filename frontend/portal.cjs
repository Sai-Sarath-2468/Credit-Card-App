const { chromium } = require('playwright-core')
const assert = require('node:assert/strict')
;(async () => {
  const b = await chromium.launch({ channel: 'msedge' })
  try {
    const p = await b.newPage({ reducedMotion: 'reduce', viewport: { width: 1366, height: 900 } })
    const issues = []
    p.on('pageerror', (e) => issues.push(e.message))
    p.on('console', (m) => {
      if (['error', 'warning'].includes(m.type())) issues.push(m.text().slice(0, 160))
    })
    p.setDefaultTimeout(15000)
    const btn = (name) => p.getByRole('button', { name, exact: true })
    const click = (name) => btn(name).click()
    const menu = async (name) => {
      if (p.viewportSize().width <= 1100) await click('Open navigation')
      await click(name)
    }
    const check = async (name) => {
      await p.waitForTimeout(90)
      const x = await p.evaluate(() => [document.body.scrollWidth, innerWidth])
      if (x[0] > x[1] + 1) issues.push(name + ' overflow ' + x.join('/'))
    }
    await p.goto(require('url').pathToFileURL(__dirname + '/index.html').href)
    await click('Customer login')
    await click('Try Demo Account')
    await btn('Reveal').focus()
    await p.keyboard.press('Enter')
    await p.getByText('Card number · 0000111122223333').waitFor()
    await p.keyboard.press('Escape')
    await btn('Reveal').waitFor()
    await click('Flip')
    await click('Flip')
    await p.getByLabel('Spending month').selectOption('1')
    await p.getByText('$2,720', { exact: true }).waitFor()
    await click('View all')
    await p.fill('input[type=search]', 'Juniper')
    assert.equal(await p.locator('.purchases li').count(), 1)
    await menu('Overview')
    await click('Pay Bill')
    await click('Pay bill')
    await click('Cancel')
    await menu('Overview')
    await click('Manage Card')
    await click('Test payment')
    await p.locator('select[name=channel]').selectOption('Contactless')
    await click('Simulate payment')
    await p.getByText(/Approved ·/).waitFor()
    await menu('Transactions')
    await click('Disputes')
    p.on('dialog', (d) => d.accept())
    await btn('Report payment').first().click()
    await p.getByText(/Case .*Submitted/).waitFor()
    await menu('Card Management')
    await click('Travel')
    await p.fill('[name=start]', '2026-01-01')
    await p.fill('[name=end]', '2099-12-31')
    await click('Schedule trip')
    await btn('Clear trip').waitFor()
    await click('Clear trip')
    await menu('Bills & Payments')
    await click('Financial health')
    await p.fill('[name=budget]', '3500')
    await click('Save budget')
    await p.getByText('Saved successfully.').waitFor()
    await menu('Card Management')
    await click('Change PIN')
    await p.selectOption('[name=documentType]', 'PAN')
    for (const [name, value] of Object.entries({
      number: '0000111122223333',
      documentNumber: 'ABCDE1234F',
      current: '2468',
      pin: '7932',
      confirm: '7932',
    }))
      await p.fill('[name=' + name + ']', value)
    await click('Save PIN')
    await btn('Reveal').waitFor()
    for (const width of [1024, 375]) {
      await p.setViewportSize({ width, height: 820 })
      await click('Open navigation')
      await p.keyboard.press('Escape')
      await click('Dark mode')
      for (const [group, subs] of Object.entries({
        Overview: [],
        'Credit Profile': ['Decision timeline', 'Simulator'],
        Transactions: ['Disputes', 'Subscriptions'],
        'Bills & Payments': ['Financial health', 'Rewards'],
        'Card Management': ['Spending controls', 'Test payment', 'Change PIN'],
        Settings: ['Privacy', 'Activity'],
      })) {
        await menu(group)
        await check(group)
        for (const sub of subs) {
          await click(sub)
          await check(sub)
        }
      }
      await click('Light mode')
    }
    await menu('Card Management')
    await click('Request upgrade')
    await btn('Upgrade requested').waitFor()
    await click('Deactivate card')
    await p.getByText('Deactivated', { exact: true }).waitFor()
    await click('Manage Card')
    await click('Test payment')
    await click('Simulate payment')
    await p.getByText('Declined · Card deactivated', { exact: true }).waitFor()
    assert.deepEqual([...new Set(issues)], [])
    console.log('Portal interactions, keyboard, overflow and console checks passed')
  } finally {
    await b.close()
  }
})()
