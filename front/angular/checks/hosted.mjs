import assert from 'node:assert/strict';
import { chromium } from 'playwright-core';

const base = new URL(process.env.HOSTELO_HOSTED_URL || 'http://127.0.0.1:10000');
const staffPassword = process.env.HOSTELO_TEST_PASSWORD;
const guestPassword = process.env.HOSTELO_TEST_GUEST_PASSWORD;
assert(staffPassword && guestPassword, 'Set both hosted demo test passwords');
assert(base.protocol === 'https:' || ['localhost', '127.0.0.1'].includes(base.hostname));

const browser = await chromium.launch({ channel: 'chrome' });
try {
  const problems = [];
  const desktop = await browser.newPage({ viewport: { width: 1366, height: 900 } });
  const phone = await browser.newPage({ viewport: { width: 360, height: 740 }, hasTouch: true });
  for (const page of [desktop, phone]) {
    page.setDefaultTimeout(15000);
    page.on('request', request => {
      const url = new URL(request.url());
      if (['http:', 'https:'].includes(url.protocol) && url.origin !== base.origin) {
        problems.push('Cross-origin request to ' + url.origin);
      }
    });
    page.on('pageerror', error => problems.push(error.name));
    page.on('response', response => {
      if (response.status() >= 400) problems.push(response.status() + ' ' + new URL(response.url()).pathname);
    });
  }

  const at = path => new URL(path, base).href;
  const readiness = await desktop.request.get(at('/healthz'));
  assert.equal(readiness.status(), 200);
  const reservations = await desktop.request.get(at('/api/reservations'));
  assert.equal(reservations.status(), 401, 'Staff API needs authentication');

  async function open(page, path) {
    const result = await page.goto(at(path));
    assert.equal(result.status(), 200, path);
    assert.match(result.headers()['content-type'], /text\/html/);
    await page.locator('h1').first().waitFor();
    assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), path);
  }

  async function signIn(page, email, password, destination) {
    await open(page, '/login');
    await page.locator('#email').fill(email);
    await page.locator('#password').fill(password);
    await page.getByRole('button', { name: 'Sign in', exact: true }).click();
    await page.waitForURL(at(destination));
  }

  for (const path of ['/', '/book', '/about', '/tour', '/contact', '/register']) {
    await open(phone, path);
  }
  await open(phone, '/book');
  await phone.locator('.hotel-card').first().waitFor();
  await phone.locator('.hotel-card img').first().evaluate(image => image.decode());

  await signIn(phone, 'guest-demo@example.invalid', guestPassword, '/myBookings');
  await phone.getByText('Pending', { exact: true }).first().waitFor();
  await phone.getByRole('button', { name: 'View invoice' }).first().click();
  await phone.getByText(/Payment Status: (Paid|Unpaid)/).first().waitFor();
  await open(phone, '/profile');

  await signIn(desktop, 'staff@example.invalid', staffPassword, '/ManageBooking');
  const download = desktop.waitForEvent('download');
  await desktop.getByRole('button', { name: 'Download invoice' }).first().click();
  assert.match((await download).suggestedFilename(), /\.pdf$/);
  for (const path of ['/rooms', '/customers', '/services']) {
    await open(desktop, path);
  }
  assert.deepEqual(problems, []);
  console.log('Hosted demo verified on phone and desktop.');
} finally {
  await browser.close();
}
