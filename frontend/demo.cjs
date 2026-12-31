const { chromium } = require('playwright-core')
;(async () => {
  const b = await chromium.launch({ channel: 'msedge' })
  try {
    const p = await b.newPage()
    p.setDefaultTimeout(15000)
    const issues = []
    p.on('pageerror', (e) => issues.push(e.message))
    p.on('console', (m) => {
      if (m.type() === 'error') issues.push(m.text())
    })
    const click = async (name) => {
      if (
        [
          'Overview',
          'Credit Profile',
          'Transactions',
          'Bills & Payments',
          'Card Management',
          'Settings',
        ].includes(name) &&
        p.viewportSize().width <= 1100
      )
        await p.getByRole('button', { name: 'Open navigation' }).click()
      await p.getByRole('button', { name, exact: true }).click()
    }
    const see = (t) => p.getByText(t, { exact: true }).first().waitFor()
    await p.goto(require('url').pathToFileURL(__dirname + '/index.html').href)
    await click('Customer login')
    await p.getByLabel('Fail next request once').check()
    await click('Try Demo Account')
    await see('Simulated outage. Retry this action.')
    await click('Try Demo Account')
    await click('Card Management')
    await click('Test payment')
    await p.locator('[name=channel]').selectOption('International')
    await click('Simulate payment')
    await see('Declined · International payments disabled outside travel mode')
    await p.locator('[name=channel]').selectOption('POS')
    await p.locator('[name=recurring]').check()
    await click('Simulate payment')
    await see('Approved · $125 · POS')
    await click('Transactions')
    await click('Subscriptions')
    await p.getByText(/Shopping · .125 monthly/).waitFor()
    await click('Settings')
    await click('Privacy')
    await p.getByLabel('Personalized rewards').check()
    await see('Saved successfully.')
    await click('Bills & Payments')
    await click('Rewards')
    await p.getByLabel('Favorite spending category').waitFor()
    await click('Overview')
    await see('$16,615')
    await click('Log out')
    await click('Customer login')
    await p.getByLabel('Demo scenario').selectOption('premium')
    await click('Try Demo Account')
    await see('3 eligible cards')
    console.log('Demo tests passed')
    if (issues.length) throw Error(issues.join(' '))
  } finally {
    await b.close()
  }
})()
