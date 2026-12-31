const { chromium } = require('playwright-core')
;(async () => {
  const b = await chromium.launch({ channel: 'msedge' })
  try {
    const p = await b.newPage({ viewport: { width: 1280, height: 900 } })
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
    await p.goto(require('url').pathToFileURL(__dirname + '/index.html').href)
    await click('Customer login')
    await click('Try Demo Account')
    await click('Collapse sidebar')
    await click('Expand sidebar')
    await click('Credit Profile')
    await p.getByText('20%', { exact: true }).waitFor()
    await p.waitForTimeout(400)
    if (process.env.GROVE_PREVIEW) await p.screenshot({ path: '../../work/profile.png' })
    await click('Card Management')
    await p.locator('input[type=checkbox]').first().click()
    await p.locator('input[type=range]').press('ArrowLeft')
    let confirmed = false
    p.once('dialog', async (d) => {
      confirmed = true
      await d.accept()
    })
    await click('Save settings')
    await p.getByText('Settings saved.').waitFor()
    if (!confirmed) throw Error('no confirmation')
    await click('Overview')
    await click('Dark mode')
    await p.setViewportSize({ width: 375, height: 800 })
    await click('Credit Profile')
    await p.waitForTimeout(450)
    if (process.env.GROVE_PREVIEW) await p.screenshot({ path: '../../work/dark.png' })
    if ((await p.locator('body').evaluate((e) => e.scrollWidth)) > 375) throw Error('Overflow')
    console.log('Layout passed')
    if (issues.length) throw Error(issues.join(' '))
  } finally {
    await b.close()
  }
})()
