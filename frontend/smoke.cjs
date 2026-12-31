const { chromium } = require('playwright-core')
;(async () => {
  const b = await chromium.launch({ channel: 'msedge', headless: true })
  try {
    const p = await b.newPage()
    p.setDefaultTimeout(15000)
    p.on('pageerror', (e) => console.log(e.message))
    await p.goto(require('url').pathToFileURL(__dirname + '/index.html').href)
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
    const fill = async (obj) => {
      for (const [k, v] of Object.entries(obj)) await p.fill('[name=' + k + ']', v)
    }
    const body = () => p.locator('body').innerText()
    await p.setViewportSize({ width: 375, height: 800 })
    console.log('mobile width', await p.locator('body').evaluate((e) => e.scrollWidth))
    await p.setViewportSize({ width: 1300, height: 900 })
    await click('Apply now')
    await fill({
      firstName: 'Test',
      lastName: 'Customer',
      mobile: '0000000000',
      email: 'test@example.com',
    })
    await click('Continue')
    await p.selectOption('[name=occupation]', 'Student')
    await fill({ income: '210000', count: '0' })
    await click('Continue')
    await click('Back')
    if ((await p.inputValue('[name=income]')) !== '210000') throw Error('Income lost')
    await click('Continue')
    await p.selectOption('[name=documentType]', 'PAN')
    await fill({ address: 'Test', postal: '123456', documentNumber: 'ABCDE1234Z' })
    await click('Review details')
    await click('Submit application')
    await click('Continue to login')
    const readMail = async () => {
      await p.locator('.letter summary').click()
      return p.locator('.letter code').innerText()
    }
    await fill({ password: await readMail() })
    await click('Log in')
    await p.locator('[name=code]').waitFor()
    await fill({ code: await readMail() })
    await click('Verify OTP')
    await fill({ password: 'Testing123', confirm: 'Testing123' })
    await click('Save password')
    await click('Select Platinum')
    await click('Confirm card')
    await click('Flip')
    await click('Reveal')
    await click('Flip')
    let s = await body(),
      number = s.match(/\d{16}/)[0],
      current = s.match(/PIN · (\d+)/)[1],
      pin = current === '1234' ? '4321' : '1234'
    await click('Set up PIN')
    await p.selectOption('[name=documentType]', 'PAN')
    await fill({ number, current, pin, confirm: pin, documentNumber: 'ABCDE1234Z' })
    await click('Save PIN')
    await click('Card Management')
    await click('Save settings')
    await p.getByText('Settings saved.').waitFor()
    await click('Log out')
    await click('Customer login')
    await click('Use card number and PIN')
    await fill({ number, pin })
    await click('Log in')
    await click('Card Management')
    await click('Log out')
    await click('Customer login')
    await fill({ username: 'alex@example.com', password: 'Grove123!' })
    await click('Log in')
    await p.getByText('Elm & Co.', { exact: true }).first().waitFor()
    await p.setViewportSize({ width: 375, height: 800 })
    await p.waitForTimeout(500)
    if ((await p.locator('body').evaluate((e) => e.scrollWidth)) > 375)
      throw Error('Dashboard overflow')
    await click('Log out')
    await p.goto(require('url').pathToFileURL(__dirname + '/index.html').href)
    await click('Customer login')
    await click('Try Demo Account')
    await click('Credit Profile')
    await p.getByText('20%', { exact: true }).waitFor()
    await click('Overview')
    p.on('dialog', (d) => d.accept())
    await click('Freeze Card')
    await click('Unfreeze Card')
    await click('Transactions')
    await p.fill('input[type=search]', 'Dining')
    const download = p.waitForEvent('download')
    await click('Download statement (CSV)')
    const file = await download
    const csv = require('fs').readFileSync(await file.path(), 'utf8')
    if (!csv.includes('Dining') || csv.includes('Shopping')) throw Error('CSV filtering')
    await click('Dark mode')
    await click('Credit Profile')
    await click('Simulator')
    await p.locator('input[type=range]').last().press('End')
    await p.getByText('Gold · Visa', { exact: true }).waitFor()
    await click('Light mode')
    await click('Bills & Payments')
    await fill({ amount: '100' })
    await click('Pay bill')
    await click('Confirm payment')
    await p.getByText('$3,160', { exact: true }).waitFor()
    await click('Overview')
    await p.getByText('$16,840', { exact: true }).waitFor()
    await click('Card Management')
    await click('Spending controls')
    await fill({ daily: '500', single: '100' })
    await click('Save limits')
    await p.getByText('Limits saved.').waitFor()
    await click('Profile')
    await fill({ email: 'new@example.com', mobile: '1111111111' })
    await click('Save profile')
    await p.getByText(/Profile saved/).waitFor()
    await click('Notifications')
    await click('Mark all as read')
    await p.getByText('Marked as read.').waitFor()
    await click('Log out')
    await click('Customer login')
    await fill({ username: 'new@example.com', password: 'Grove123!' })
    await click('Log in')
    await click('Bills & Payments')
    console.log('journey passed')
    if (issues.length) throw Error(issues.join(' '))
  } finally {
    await b.close()
  }
})()
