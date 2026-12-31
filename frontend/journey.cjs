const { chromium } = require('playwright-core')
const assert = require('node:assert/strict')
;(async () => {
  const b = await chromium.launch({ channel: 'msedge' })
  try {
    const p = await b.newPage({ reducedMotion: 'reduce', viewport: { width: 390, height: 850 } })
    p.setDefaultTimeout(12000)
    const problems = []
    p.on('pageerror', (e) => problems.push(e.message))
    p.on('console', (m) => {
      if (m.type() === 'error') problems.push(m.text())
    })
    const url = require('url').pathToFileURL(__dirname + '/index.html').href
    const click = (name) => p.getByRole('button', { name, exact: true }).click()
    const fill = async (obj) => {
      for (const [name, value] of Object.entries(obj)) await p.fill('[name=' + name + ']', value)
    }
    const choose = (name, v) => p.selectOption('[name=' + name + ']', v)
    const read = async () => {
      await p.locator('.letter summary').click()
      return p.locator('.letter code').innerText()
    }
    const see = (m) => p.getByText(m).first().waitFor()
    const body = () => p.locator('body').innerText()
    await p.goto(url + '#/dashboard')
    await see('Customer login')
    assert.equal(await p.locator('.bankShell').count(), 0)
    await p.goto(url + '#/')
    await click('Apply now')
    await fill({
      firstName: 'Test',
      lastName: 'Applicant',
      mobile: '0000000000',
      email: 'fiction@example.com',
    })
    await click('Continue')
    await choose('occupation', 'Student')
    await fill({ count: '0', income: '30000' })
    await click('Continue')
    await choose('documentType', 'Aadhaar')
    await fill({ documentNumber: '123', address: 'Sample', postal: '123456' })
    await click('Review details')
    assert.ok(await p.locator('[name=documentNumber]:invalid').count())
    await fill({ documentNumber: '000000000001' })
    await click('Review details')
    assert.ok(!(await body()).includes('000000000001'))
    await click('Submit application')
    await click('Continue to login')
    await fill({ password: await read() })
    await click('Log in')
    const first = await read()
    await fill({ code: first === '000000' ? '111111' : '000000' })
    await click('Verify OTP')
    await see(/Incorrect OTP/)
    await click('Simulate OTP expiry')
    assert.ok(await p.getByRole('button', { name: 'Verify OTP' }).isDisabled())
    await click('Resend OTP')
    const code = await read()
    assert.notEqual(code, first)
    await fill({ code })
    await click('Verify OTP')
    await fill({ password: 'Fictional123', confirm: 'Fictional123' })
    await click('Save password')
    await see('2 eligible cards')
    await see(/Score source · retrieved/)
    assert.equal(await p.getByRole('button', { name: 'Select Platinum' }).count(), 0)
    await click('Select Gold')
    await click('Cancel')
    await click('Select Gold')
    await click('Confirm card')
    await click('Reveal')
    const text = await body(),
      number = text.match(/\d{16}/)[0],
      current = text.match(/PIN · (\d+)/)[1]
    const pin = current === '1122' ? '3344' : '1122'
    await click('Set up PIN')
    await choose('documentType', 'Aadhaar')
    await fill({
      number,
      current: current === '1234' ? '2222' : '1234',
      documentNumber: '000000000001',
      pin,
      confirm: pin,
    })
    await click('Save PIN')
    await see(/Check card number/)
    await fill({ current, documentNumber: '000000000002' })
    await click('Save PIN')
    await see(/Check card number/)
    await fill({ documentNumber: '000000000001' })
    await click('Save PIN')
    await see('My card')
    await p.goto(url + '#/eligible')
    assert.equal(await p.getByRole('button', { name: 'Confirm card' }).count(), 0)
    await click('Open navigation')
    await click('Settings')
    await click('Simulate session expiry')
    await see(/Session expired/)
    await fill({ username: 'fiction@example.com', password: 'Fictional123' })
    await click('Log in')
    await see('My card')
    await click('Log out')
    for (const [scenario, label] of [
      ['docs', 'Additional documents required'],
      ['rejected', 'Rejected'],
      ['gold', '2 eligible cards'],
      ['basic', '1 eligible card'],
      ['premium', '3 eligible cards'],
      ['bureau', '3 eligible cards'],
    ]) {
      await click('Customer login')
      await p.getByLabel('Demo scenario').selectOption(scenario)
      await click('Try Demo Account')
      await see(label)
      if (['docs', 'rejected'].includes(scenario))
        assert.equal(await p.locator('.choices button').count(), 0)
      assert.ok(await p.evaluate(() => document.body.scrollWidth <= innerWidth))
      await click('Log out')
    }
    await p.addInitScript(() =>
      Object.defineProperty(window, 'GROVE_POLICY', { get: () => 'exact', set: () => {} }),
    )
    await p.reload()
    await click('Customer login')
    await p.getByLabel('Demo scenario').selectOption('premium')
    await click('Try Demo Account')
    await see('EXACT HACKATHON POLICY')
    assert.equal(await p.locator('.choices button').count(), 1)
    await click('Select Platinum')
    await click('Confirm card')
    await see('Your card is ready')
    await p.goBack()
    await see('Your card is ready')
    assert.equal(await p.locator('.choices button').count(), 0)
    assert.deepEqual(problems, [])
    console.log('Aadhaar, OTP recovery, protection and scenario journeys passed')
  } finally {
    await b.close()
  }
})()
