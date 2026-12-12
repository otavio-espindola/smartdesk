const { chromium } = require('@playwright/test');

(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage();
  const logs = [];
  page.on('console', m => logs.push(`[console.${m.type()}] ${m.text()}`));
  page.on('pageerror', e => logs.push(`[pageerror] ${e.message}`));
  page.on('request', r => {
    if (r.url().includes('/auth/')) logs.push(`[req] ${r.method()} ${r.url()}`);
  });
  page.on('response', async r => {
    if (r.url().includes('/auth/')) {
      let body = ''; try { body = (await r.text()).slice(0, 300); } catch {}
      logs.push(`[res] ${r.status()} ${r.url()} ${body}`);
    }
  });

  await page.goto('http://localhost:15173/login', { waitUntil: 'networkidle' });
  console.log('url:', page.url(), '| #email:', await page.locator('#email').count());

  await page.fill('#email', 'admin@smartdesk.dev');
  await page.fill('input#password', 'SmartDesk@123');
  console.log('email campo:', JSON.stringify(await page.inputValue('#email')));
  console.log('senha campo:', JSON.stringify(await page.inputValue('input#password')));

  await page.click('button[type=submit]');
  await page.waitForTimeout(5000);
  console.log('url apos submit:', page.url());
  console.log('erros tela:', JSON.stringify(await page.locator('.form-error').allTextContents()));
  console.log('--- eventos ---');
  console.log(logs.join('\n'));
  await browser.close();
})();
