// Run only against the isolated database and local services created by demo.ps1.
import { chromium } from 'playwright-core';
import assert from 'node:assert/strict';
import { randomUUID } from 'node:crypto';
import { mkdir } from 'node:fs/promises';

const staffPassword = process.env.HOSTELO_TEST_PASSWORD;
assert(staffPassword, 'Use demo.ps1 -BrowserTest');
const base = process.env.HOSTELO_E2E_BASE_URL || 'http://localhost:4200';
assert(['localhost', '127.0.0.1'].includes(new URL(base).hostname),
  'The write-enabled browser suite requires a disposable local demo');
const output = 'output/playwright';
await mkdir(output, { recursive: true });
const browser = await chromium.launch({channel: 'chrome'});
const errors = [];
async function openPage() {
  const page = await browser.newPage({ viewport: { width: 1366, height: 800 } });
  page.setDefaultTimeout(8000);
  page.on('pageerror', error => errors.push(error.name));
  page.on('response', r => {
    if (r.status() >= 400) errors.push(r.status() + ' ' + new URL(r.url()).pathname);
  });
  return page;
}
async function capture(page, name) {
  await page.evaluate(() => document.fonts.ready);
  await page.locator('img').evaluateAll(images => Promise.all(images
    .filter(image => image.getBoundingClientRect().top < innerHeight && image.offsetWidth)
    .map(image => image.decode())));
  await page.screenshot({path: output + '/' + name + '.png', animations: 'disabled'});
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth > innerWidth + 1);
  assert(!overflow, name + ' overflows horizontally');
  if (page.viewportSize().width > 1000 && !name.endsWith('-phone')) {
    const original = page.viewportSize();
    await page.setViewportSize({width: 360, height: 800});
    await capture(page, name + '-phone');
    await page.setViewportSize(original);
  }
}
const guest = await openPage();
const admin = await openPage();
try {
  await guest.goto(base);
  await guest.getByRole('heading', {name: /Make time/}).waitFor();
  await capture(guest, 'home');
  await guest.getByRole('button', {name: 'Next photograph'}).click();
  await guest.getByText('The rooftop', {exact:false}).last().waitFor();
  await guest.getByRole('button', {name: 'Previous photograph'}).click();
  await guest.getByRole('link', {name: 'Rooms', exact: true}).click();
  await guest.getByText('3 rooms', {exact:true}).waitFor();
  await capture(guest, 'rooms');
  await guest.setViewportSize({width:390,height:844});
  await capture(guest, 'mobile');
  await guest.getByRole('button', {name: 'Menu'}).click();
  await guest.getByRole('link', {name: 'Create account'}).click();
  await guest.locator('#nom').waitFor();
  await capture(guest, 'register');
  const account = {nom:'Example', prenom:'Guest', email:'guest@example.invalid', telephone:'0600000000',
    adresse:'Demo street', dateNaissance:'1995-01-10', password:randomUUID()};
  for (const [id, value] of Object.entries(account)) await guest.locator('#'+id).fill(value);
  await guest.locator('form button[type=submit]').click();
  await guest.waitForURL(base + '/');
  console.log('Guest registration and login passed');
  await guest.setViewportSize({width:1366,height:800});
  await guest.goto(base + '/book');
  await guest.getByText('3 rooms', {exact:true}).waitFor();
  await guest.getByRole('button',{name:'Review stay'}).first().click();
  await guest.getByText('Please select your check-in and check-out dates to continue.').waitFor();
  assert.equal(await guest.locator('.segment.invalid').count(),2);
  await guest.getByRole('button', {name:'Filters',exact:true}).click();
  await guest.getByLabel('Terrace',{exact:true}).check();
  await guest.getByRole('button',{name:'Apply filters'}).click();
  await guest.getByText('1 room',{exact:true}).waitFor();
  await guest.getByRole('button',{name:'View room details'}).click();
  await guest.getByText('68 m²',{exact:true}).waitFor();
  await capture(guest,'room-detail');
  await guest.keyboard.press('Escape');
  await guest.getByRole('button',{name:'Filters',exact:true}).click();
  await guest.getByRole('button',{name:'Reset'}).click();
  await guest.getByText('3 rooms',{exact:true}).waitFor();
  await guest.setViewportSize({width:360,height:740});
  await guest.locator('#arrival').click();
  await guest.locator('.p-datepicker-next-button').click();
  await guest.locator('.p-datepicker-next-button').click();
  await guest.locator('.p-datepicker-day:not(.p-disabled)').filter({hasText:/^10$/}).first().click();
  await guest.locator('.p-datepicker-panel').waitFor({state:'hidden'});
  await guest.locator('#departure').click();
  await guest.locator('.p-datepicker-day:not(.p-disabled)').filter({hasText:/^12$/}).first().click();
  const search = guest.waitForResponse(r => r.url().includes('/available?'));
  const [result] = await Promise.all([search, guest.getByRole('button', {name:'Search rooms'}).click()]);
  assert.equal(result.status(),200);
  await guest.getByRole('button', {name:'Review stay'}).first().click();
  await guest.getByRole('checkbox', {name:/Parking/}).check();
  await capture(guest, 'review');
  await guest.getByText('880 MAD', {exact:true}).waitFor();
  const confirmBooking = guest.getByRole('button', {name:'Confirm booking'});
  const confirmBounds = await confirmBooking.boundingBox();
  assert(confirmBounds.y >= 0 && confirmBounds.y + confirmBounds.height <= 740,
    'Confirm booking should remain visible while reviewing extras');
  await confirmBooking.click();
  await guest.getByText('2 rooms', {exact:true}).waitFor();
  await guest.goto(base + '/myBookings');
  await guest.getByText('Pending', {exact:true}).waitFor();
  console.log('Availability, extras and booking passed');
  await admin.goto(base + '/login');
  await admin.locator('#email').fill('staff@example.invalid');
  await admin.locator('#password').fill(staffPassword);
  await admin.locator('form button[type=submit]').click();
  const testReservation = admin.getByRole('row').filter({
    has: admin.getByRole('cell', { name: 'Example', exact: true })
  });
  await testReservation.getByRole('button', {name:'Confirm reservation'}).click();
  await admin.getByRole('alertdialog').getByRole('button', {name:'Confirm reservation',exact:true}).click();
  await testReservation.getByRole('button', {name:'Download invoice'}).waitFor();
  await testReservation.getByRole('button', {name:'Mark paid',exact:true}).click();
  await admin.getByRole('alertdialog').getByRole('button', {name:'Keep unpaid',exact:true}).click();
  await testReservation.getByRole('button', {name:'Cancel reservation',exact:true}).click();
  await admin.getByRole('alertdialog').getByRole('button', {name:'Keep reservation',exact:true}).click();
  await testReservation.getByRole('button', {name:'Mark paid',exact:true}).click();
  await admin.getByRole('alertdialog').getByRole('button', {name:'Mark paid',exact:true}).click();
  await testReservation.getByText('Paid',{exact:true}).waitFor();
  await admin.waitForFunction(() => !document.querySelector('.p-toast-message'));
  await capture(admin, 'reservations');
  const download = admin.waitForEvent('download');
  await testReservation.getByRole('button', {name:'Download invoice'}).click();
  assert.match((await download).suggestedFilename(), /pdf$/);
  for (const [route, text] of [['rooms','New Room'],['customers','Create Customer'],['services','Add Service']]) {
    await admin.goto(base + '/' + route);
    await admin.getByText(text, {exact:true}).first().waitFor();
    await capture(admin, route + '-admin');
  }
  await admin.locator('.block-options button').click();
  await admin.locator('#nomService').fill('Laundry');
  await admin.locator('#description').fill('Demo laundry');
  await admin.locator('#prix').fill('25');
  await admin.getByRole('button',{name:'Save',exact:true}).click();
  const laundry = admin.getByRole('row').filter({hasText:'Laundry'});
  await laundry.waitFor();
  await laundry.getByTitle('Edit').click();
  await admin.locator('#nomService').fill('Guest laundry');
  await admin.getByRole('button',{name:'Save', exact:true}).click();
  await admin.getByRole('button',{name:'Yes',exact:true}).click();
  const edited = admin.getByRole('row').filter({hasText:'Guest laundry'});
  await edited.waitFor();
  await edited.getByTitle('Delete').click();
  await admin.getByRole('button',{name:'Yes',exact:true}).click();
  await edited.waitFor({state:'hidden'});
  console.log('Staff confirmation, PDF download, management screens and service CRUD passed');
  await admin.goto(base + '/rooms');
  const editRoom = admin.getByRole('button', {name:'Edit room'}).first();
  await editRoom.click();
  await admin.locator('#description').fill('Demo room with a desk');
  await admin.getByRole('button', {name:'Save', exact:true}).click();
  await admin.getByText('Demo room with a desk', {exact:true}).waitFor();
  await admin.goto(base + '/customers');
  await admin.getByRole('button',{name:'Create Customer'}).click();
  for (const [id,value] of Object.entries({...account, email:'second@example.invalid', nom:'Second'}))
    await admin.locator('#'+id).fill(value);
  await admin.locator('#authorities').click();
  await admin.getByRole('option',{name:'USER',exact:true}).click();
  await admin.keyboard.press('Escape');
  await admin.getByRole('button',{name:'Submit',exact:true}).click();
  const card = admin.locator('app-customer-card').filter({hasText:'second@example.invalid'});
  await card.getByRole('button',{name:'Update'}).click();
  await admin.locator('#nom').fill('Updated');
  await admin.getByRole('button',{name:'Submit',exact:true}).click();
  await card.getByText('Guest Updated').waitFor();
  await card.getByRole('button',{name:'Delete'}).click();
  await admin.locator('.p-confirmdialog-accept-button:visible').click();
  await card.waitFor({state:'hidden'});
  console.log('Room update without replacing photos and customer CRUD passed');
  await admin.goto(base + '/profile');
  await admin.locator('#address').fill('42 Example Road');
  const put = admin.waitForRequest(r => r.method() === 'PUT' && r.url().endsWith('/api/user/update'));
  await admin.getByRole('button',{name:'Update',exact:true}).click();
  assert.deepEqual((await put).postDataJSON(), {adresse:'42 Example Road'});
  await admin.getByText('Profile saved.',{exact:true}).waitFor();
  await admin.reload();
  await admin.locator('#address').waitFor();
  assert.equal(await admin.locator('#address').inputValue(), '42 Example Road');
  console.log('Staff address-only edit passed');
  await guest.reload();
  await guest.getByRole('button', {name:'View invoice'}).click();
  await guest.getByText(/880.00/).waitFor();
  await guest.getByText('Payment Status: Paid',{exact:true}).waitFor();
  await capture(guest, 'invoice');
  await guest.keyboard.press('Escape');
  await guest.getByRole('button', {name:'Cancel',exact:true}).click();
  await guest.getByRole('button', {name:'Yes',exact:true}).click();
  await guest.getByText('No bookings available.').waitFor();
  await guest.goto(base + '/profile');
  assert.equal(await guest.locator('#last-name').inputValue(), 'Example');
  await guest.locator('#phone').fill('0610000000');
  await guest.getByRole('button', {name:'Update',exact:true}).click();
  await guest.getByText('Profile saved.', {exact:true}).waitFor();
  // An autofilled password must never be submitted with personal details.
  await guest.locator('#email').fill('updated@example.invalid');
  const password = randomUUID();
  await guest.locator('#new-password').fill(password);
  await guest.locator('#confirm-password').fill(password);
  await guest.getByRole('button', {name:'Update',exact:true}).click();
  await guest.getByText('Profile saved.', {exact:true}).waitFor();
  await guest.reload();
  await guest.getByRole('button', {name:'Update',exact:true}).waitFor();
  assert.equal(await guest.locator('#phone').inputValue(), '0610000000');
  assert.equal(await guest.locator('#email').inputValue(), 'updated@example.invalid');
  await capture(guest, 'profile');
  await guest.locator('#new-password').fill(password);
  await guest.locator('#confirm-password').fill(password);
  await guest.getByRole('button', {name:'Change password',exact:true}).click();
  await guest.waitForURL(base + '/login');
  await guest.getByText(/Password changed/).waitFor();
  await guest.locator('#email').fill('updated@example.invalid');
  await guest.locator('#password').fill(password);
  await guest.getByRole('button', {name:'Sign in',exact:true}).click();
  await guest.waitForURL(base + '/myBookings');
  await guest.getByRole('link', {name:'Hostelo',exact:true}).click();
  await guest.waitForURL(base + '/');
  if (await guest.getByRole('button', {name:'Menu',exact:true}).isVisible()) {
    await guest.getByRole('button', {name:'Menu',exact:true}).click();
  }
  await guest.getByRole('button', {name:'Sign out'}).click();
  console.log('Profile, email, password, re-login and logo passed');
  for (const path of ['about','tour','contact','rooms']) {
    await guest.goto(base + '/' + path);
    await guest.getByRole('heading').first().waitFor();
  }
  assert.equal(new URL(guest.url()).pathname, '/');
  assert.deepEqual(errors, []);
  console.log('Invoice and cancellation passed');
} catch (error) {
  console.error('Browser failure', error.name, errors);
  for (const page of [guest, admin]) {
    console.error(new URL(page.url()).pathname);
  }
  throw error;
} finally {
  await browser.close();
}
