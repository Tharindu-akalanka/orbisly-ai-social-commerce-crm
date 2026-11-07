if (process.env.RUN_LIVE_GEMINI_TESTS !== '1') throw new Error('Set RUN_LIVE_GEMINI_TESTS=1 to opt into small real Gemini calls against a disposable test database.');
process.chdir(require('node:path').resolve(__dirname, '../..'));
const { chromium } = require('playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const origin = process.env.E2E_BASE_URL || 'http://127.0.0.1:8086';
const password = 'local-test-password-12345';
const suffix = `${Date.now()}`;
const email = `qa-owner-${suffix}@example.test`;
let token;
async function api(path, { method = 'GET', body, authorization = token, expected = 200 } = {}) {
  const response = await fetch(`${origin}/api/v1${path}`, {
    method, headers: { 'Content-Type': 'application/json', ...(authorization ? { Authorization: `Bearer ${authorization}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const data = await response.json().catch(() => null);
  if (response.status !== expected) throw new Error(`${method} ${path}: expected ${expected}, received ${response.status}: ${data?.message || ''}`);
  return data;
}
async function register(address) {
  await api('/tenants', { method: 'POST', authorization: null, expected: 201, body: {
    businessName: 'QA Paper Shop', currency: 'LKR', ownerName: 'Test Owner', ownerEmail: address, password,
  } });
  return api('/auth/login', { method: 'POST', authorization: null, body: { email: address, password } });
}
(async () => {
  token = (await register(email)).accessToken;
  const product = await api('/catalog/products', { method: 'POST', expected: 201, body: {
    name: 'QA Notebook', description: 'A5 notebook', priceMinor: 120000, currency: 'LKR', sku: `QA-${suffix}`,
    availabilityStatus: 'IN_STOCK', customAttributes: '{}',
  } });
  await api('/inventory/adjust', { method: 'POST', expected: 201, body: { productId: product.id, delta: 10, reason: 'QA stock', referenceId: suffix } });
  const customer = await api('/customers', { method: 'POST', expected: 201, body: { displayName: 'QA Customer', email: 'qa-customer@example.test', preferredLanguage: 'si' } });
  const order = await api('/orders', { method: 'POST', expected: 201, body: { customerId: customer.id, items: [{ productId: product.id, quantity: 1 }] } });
  await api(`/orders/${order.id}/submit-payment-review`, { method: 'POST' });
  await api(`/orders/${order.id}/payment-action/APPROVE`, { method: 'POST', body: { reason: 'QA owner reviewed transfer' } });
  const browser = await chromium.launch({ executablePath: 'C:/Program Files/Google/Chrome/Application/chrome.exe', headless: true });
  const context = await browser.newContext({ viewport: { width: 1365, height: 1000 }, timezoneId: 'Asia/Colombo' });
  const page = await context.newPage();
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  page.on('dialog', dialog => dialog.accept());
  try {
    await page.goto(origin);
    await page.getByRole('button', { name: 'සිංහලෙන් ඉදිරියට යන්න', exact: true }).click();
    await page.locator('[name=email]').fill(email); await page.locator('[name=password]').fill(password);
    await page.getByRole('button', { name: 'ඇතුළු වන්න', exact: true }).click();
    await page.getByRole('heading', { name: 'ඔබේ ව්‍යාපාරය සකසමු', exact: true }).waitFor();
    await page.locator('[name=businessName]').fill('QA Paper Shop');
    await page.locator('textarea[name=description]').fill('අපි notebooks සහ ලිපි ද්‍රව්‍ය විකුණනවා.');
    await page.getByRole('button', { name: 'ව්‍යාපාර විස්තර සුරකින්න', exact: true }).click();
    await page.locator('.setup-steps .step-complete').nth(1).waitFor();
    await page.getByRole('heading', { name: 'ඔබේ ව්‍යාපාරය සකසමු', exact: true }).waitFor();
    await page.locator('[name=message]').fill('අපි notebooks විකුණනවා. Friendly සිංහල රටාවකින් කතා කරන්න. Customerට යවපු උදාහරණ දෙකක්: "හායි! ඔයා කැමති notebook එක අපි ළඟ තියෙනවා 😊" සහ "බොහොම ස්තුතියි! තව මොනවා හරි දැනගන්න ඕන නම් කියන්න 😊". Delivery ගාස්තුව රුපියල් 350යි.');
    const chatRequest = page.waitForResponse(response => response.url().endsWith('/business-learning/messages') && response.request().method() === 'POST');
    await page.getByRole('button', { name: 'යවන්න', exact: true }).click();
    const chatResponse = await chatRequest;
    assert.equal(chatResponse.status(), 200, 'Gemini learning response must succeed');
    const learning = await chatResponse.json();
    assert.equal(learning.mode, 'GEMINI'); assert.ok(learning.pendingFacts.length > 0);
    assert.ok(learning.pendingFacts.some(fact => fact.category === 'REPLY_STYLE'), 'Learning must extract reusable reply style');
    await page.locator('.memory-choice input').first().waitFor();
    for (const checkbox of await page.locator('.memory-choice input').all()) await checkbox.check();
    await page.getByRole('button', { name: 'තෝරාගත් විස්තර මතක තබාගන්න', exact: true }).click();
    await page.getByRole('heading', { name: 'සුරැකි ව්‍යාපාර මතක', exact: true }).waitFor();
    await page.waitForFunction(() => !document.querySelector('.memory-proposals'));
    const memories = await api('/business-knowledge/facts');
    assert.ok(memories.some(fact => fact.category === 'REPLY_STYLE' && fact.status === 'ACTIVE'));
    await page.screenshot({ path: 'target/qa-business-setup-si.png', fullPage: true });
    const reply = await api('/ai/preview', { method: 'POST', body: { message: 'මේ notebook එක කීයද? Delivery එකත් කියන්න.', language: 'si', productId: product.id } });
    assert.equal(reply.mode, 'gemini'); assert.ok(reply.suggestedReply.length > 0);
    assert.ok(reply.sourceFacts.some(fact => fact.category === 'REPLY_STYLE'));
    await page.locator('[data-view=orders]').click();
    await page.getByRole('button', { name: `#${order.id.slice(0,8)}`, exact: true }).click();
    await page.locator('[name=courierName]').fill('QA Delivery'); await page.locator('[name=trackingNumber]').fill(`QA-TRACK-${suffix}`);
    await page.getByRole('button', { name: 'බෙදාහැරීමේ ආයතනයට භාරදෙන්න', exact: true }).click();
    await page.getByRole('button', { name: `#${order.id.slice(0,8)}`, exact: true }).waitFor();
    assert.equal((await api(`/orders/${order.id}`)).status, 'HANDED_TO_DELIVERY');
    await page.locator('[name=from]').fill(new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Colombo' }).format(new Date())); await page.locator('[name=to]').fill(new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Colombo' }).format(new Date()));
    await page.getByRole('button', { name: 'දින පරාසය යොදන්න', exact: true }).click();
    await page.getByRole('button', { name: `#${order.id.slice(0,8)}`, exact: true }).click();
    await page.getByRole('button', { name: 'පාරිභෝගිකයා කියයි: ලැබුණා', exact: true }).click();
    await page.getByRole('button', { name: `#${order.id.slice(0,8)}`, exact: true }).waitFor();
    assert.equal((await api(`/orders/${order.id}`)).status, 'DELIVERED');
    await page.screenshot({ path: 'target/qa-delivered-orders-si.png', fullPage: true });
    await page.locator('[data-view=settings]').click();
    await page.locator('#view-panel .language-picker select').selectOption('en');
    await page.getByRole('heading', { name: 'Settings', exact: true }).first().waitFor();
    assert.equal(await page.locator('html').getAttribute('lang'), 'en');
    await page.reload(); await page.locator('[name=email]').waitFor();
    assert.equal(await page.locator('html').getAttribute('lang'), 'en');
    await page.setViewportSize({ width: 390, height: 844 });
    await page.locator('[name=email]').fill(email); await page.locator('[name=password]').fill(password);
    await page.getByRole('button', { name: 'Sign in', exact: true }).click();
    await page.getByRole('heading', { name: "Let's set up your business", exact: true }).waitFor();
    await page.screenshot({ path: 'target/qa-business-setup-mobile.png', fullPage: true });
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1), 'Mobile page must fit without horizontal overflow');
    const other = await register(`qa-other-${suffix}@example.test`);
    await api(`/orders/${order.id}`, { authorization: other.accessToken, expected: 404 });
    assert.equal((await api('/business-knowledge/facts', { authorization: other.accessToken })).length, 0);
    assert.equal((await api('/business-learning', { authorization: other.accessToken })).transcript.length, 0);
    await api('/team-members', { method: 'POST', expected: 201, body: { fullName: 'QA Agent', email: `qa-agent-${suffix}@example.test`, password, role: 'SALES_AGENT' } });
    const agent = await api('/auth/login', { method: 'POST', authorization: null, body: { email: `qa-agent-${suffix}@example.test`, password } });
    await api('/business-setup', { authorization: agent.accessToken, expected: 403 });
    await api('/business-learning', { authorization: agent.accessToken, expected: 403 });
    await api(`/orders/${order.id}/dispatch`, { authorization: agent.accessToken, method: 'POST', body: { trackingNumber: 'bad', courierName: 'bad' }, expected: 403 });
    assert.deepEqual(errors, []);
    fs.writeFileSync('target/qa-browser-results.json', JSON.stringify({ passed: true, flows: ['Sinhala first-run language', 'Real registration/login', 'Business profile persistence', 'Gemini learning and reply-style extraction', 'Owner-approved memories', 'Gemini customer reply using saved style and stock', 'Dispatch and tracking', 'Date range', 'Customer receipt', 'English settings and persisted language', 'Mobile layout', 'Cross-tenant isolation', 'Role authorization'], pageErrors: errors }, null, 2));
    console.log('Browser and live API flows passed, including two Gemini calls, order handover, date filtering, receipt, tenant isolation and role authorization.');
  } catch (error) { await page.screenshot({ path: 'target/qa-failure.png', fullPage: true }); console.error('Page errors:', JSON.stringify(errors)); console.error((await page.locator('body').innerText()).slice(0,2500)); throw error; } finally { await browser.close(); }
})().catch(error => { console.error(error.message); process.exitCode = 1; });
