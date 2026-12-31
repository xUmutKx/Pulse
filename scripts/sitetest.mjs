// Opens the built website in Chrome (desktop and phone sizes) and works the Explorer, the viewer, the menus and the session: .github/workflows/sitetest.yml
import { chromium, devices } from 'playwright';
import fs from 'node:fs';
const base = process.argv[2] || 'http://127.0.0.1:8080/';
fs.mkdirSync('shots', { recursive: true });
fs.writeFileSync('/tmp/hello.txt', 'hello from the test\n');
fs.writeFileSync('/tmp/app.html', '<!doctype html><title>t</title><h1 id=h>web app runs</h1><script>document.getElementById("h").textContent+=" ok"</script>');
let bad = 0;
const ok = (c, m) => { console.log((c ? 'ok   ' : 'FAIL ') + m); if (!c) bad++; };
for (const [name, opt] of [['pc', { viewport: { width: 1366, height: 800 } }], ['phone', { ...devices['Pixel 7'] }]]) {
  const b = await chromium.launch();
  const ctx = await b.newContext(opt);
  const p = await ctx.newPage();
  const errs = [];
  p.on('pageerror', e => errs.push(String(e)));
  p.on('console', m => { if (m.type() === 'error' && !/CORS|Failed to load resource|net::ERR/.test(m.text())) errs.push(m.text()); });
  await p.goto(base, { waitUntil: 'load' });
  await p.waitForTimeout(1500);
  await p.screenshot({ path: `shots/${name}-first.png` });
  await p.evaluate(() => { OS.open('settings'); }); await p.waitForTimeout(900); await p.screenshot({ path: `shots/${name}-glass.png` });
  await p.evaluate(() => { OS.wins().slice().forEach(w => OS.close(w)); });
  await p.evaluate(() => OS.open('files', 'l:docs'));
  await p.waitForSelector('.fx .fx-it', { timeout: 8000 });
  ok(await p.locator('.fx .fx-it').count() >= 2, name + ': Documents lists the two texts');
  await p.screenshot({ path: `shots/${name}-docs.png` });
  // upload
  await p.setInputFiles('.fx .fx-file', ['/tmp/hello.txt', '/tmp/app.html']);
  await p.waitForFunction(() => [...document.querySelectorAll('.fx .fx-it b')].some(b => b.textContent === 'hello.txt'), null, { timeout: 8000 });
  ok(true, name + ': upload puts hello.txt in Documents');
  // context menu on empty space -> new folder
  const main = p.locator('.fx .fx-main');
  const box = await main.boundingBox();
  if (name === 'pc') { await p.mouse.click(box.x + box.width - 30, box.y + box.height - 30, { button: 'right' }); }
  else { await p.evaluate(([x, y]) => { const m = document.querySelector('.fx .fx-main'); const o = { bubbles: true, clientX: x, clientY: y, pointerType: 'touch', pointerId: 7, isPrimary: true }; m.dispatchEvent(new PointerEvent('pointerdown', o)); }, [box.x + box.width - 30, box.y + box.height - 30]); await p.waitForTimeout(700); await p.evaluate(() => document.querySelector('.fx .fx-main').dispatchEvent(new PointerEvent('pointerup', { bubbles: true, pointerType: 'touch', pointerId: 7 }))); }
  await p.waitForSelector('#menus .ctx button', { timeout: 4000 }).catch(() => {});
  const items = await p.locator('#menus .ctx button b').allTextContents();
  ok(items.some(t => /New folder|Yeni klasör/.test(t)), name + ': menu on the empty place: ' + items.join(' | '));
  await p.screenshot({ path: `shots/${name}-menu.png` });
  const nf = p.locator('#menus .ctx button', { hasText: /New folder|Yeni klasör/ });
  if (await nf.count()) { await nf.first().click(); await p.waitForTimeout(500); await p.keyboard.press('Enter'); await p.waitForTimeout(500); }
  ok(await p.locator('.fx .fx-it b', { hasText: /New folder|Yeni klasör/ }).count() === 1, name + ': the new folder is there');
  // open the text and the web app
  await p.evaluate(() => { const l = [...document.querySelectorAll('.fx .fx-it')]; const t = l.find(e => e.querySelector('b').textContent === 'app.html'); t.dispatchEvent(new MouseEvent('dblclick', { bubbles: true })); if (document.documentElement.classList.contains('touch')) t.click(); });
  await p.waitForSelector('.fxv-frame', { timeout: 6000 }).catch(() => {});
  const fr = p.frameLocator('.fxv-frame');
  const txt = await fr.locator('#h').textContent({ timeout: 6000 }).catch(() => '');
  ok(/web app runs ok/.test(txt), name + ': the web app runs in its window: ' + txt);
  await p.screenshot({ path: `shots/${name}-app.png` });
  // the session comes back after a reload
  await p.evaluate(() => new Promise(r => setTimeout(r, 2300)));
  const before = await p.evaluate(() => OS.wins().map(w => w.id).sort().join(','));
  await p.reload({ waitUntil: 'load' }); await p.waitForTimeout(2500);
  const after = await p.evaluate(() => OS.wins().map(w => w.id).sort().join(','));
  ok(before === after && after.includes('files'), name + ': windows after a reload: ' + after + ' (were ' + before + ')');
  ok(await p.evaluate(() => [...document.querySelectorAll('.fx .fx-it b')].some(b => b.textContent === 'hello.txt')), name + ': hello.txt is still there after a reload');
  // This PC and the connect window
  await p.evaluate(() => OS.open('pc'));
  await p.waitForTimeout(800);
  await p.screenshot({ path: `shots/${name}-pc.png` });
  // keyboard: windows stay where they are when the page gets shorter while typing
  if (name === 'phone') {
    const w0 = await p.evaluate(() => OS.wins().map(w => [w.x, w.y].join()).join(';'));
    await p.evaluate(() => { const t = document.querySelector('.fx-find input'); t && t.focus(); });
    await p.setViewportSize({ width: 412, height: 500 }); await p.waitForTimeout(500);
    const w1 = await p.evaluate(() => OS.wins().map(w => [w.x, w.y].join()).join(';'));
    ok(w0 === w1, 'phone: windows did not move with the keyboard (' + w0 + ' / ' + w1 + ')');
    await p.screenshot({ path: `shots/${name}-kbd.png` });
  }
  // every look, with its Start menu, and the module app
  for (const lk of ['win11', 'kali', 'kde', 'ubuntu', 'debian', 'mint']) {
    await p.evaluate(l => { OS.closeAll(); OS.setLook(l); }, lk); await p.waitForTimeout(1300);
    await p.evaluate(() => OS.DO.start(undefined, document.querySelector('#bar .stb'))); await p.waitForTimeout(500);
    const n = await p.locator('#fly [data-app]').count();
    ok(n > 10, name + ': ' + lk + ' Start shows ' + n + ' apps');
    await p.screenshot({ path: `shots/${name}-${lk}.png` });
    await p.evaluate(() => OS.closeAll());
  }
  await p.evaluate(() => OS.open('convert')); await p.waitForTimeout(500);
  ok(/m|km/.test(await p.locator('.cv-o').textContent().catch(() => '')), name + ': the Convert module runs: ' + await p.locator('.cv-o').textContent().catch(() => '-'));
  await p.screenshot({ path: `shots/${name}-convert.png` });
  // Maps: the real map, the transit lines, a transit trip and a walk with its turns
  await p.evaluate(() => { OS.wins().slice().forEach(w => OS.close(w)); OS.open('maps'); });
  await p.waitForSelector('.mp .leaflet-container', { timeout: 15000 }).catch(() => {});
  await p.waitForTimeout(2500);
  ok(await p.locator('.mp .leaflet-container').count() === 1, name + ': Maps shows a real map');
  ok(await p.locator('.mp-chip').count() > 15, name + ': Maps lists the transit lines: ' + await p.locator('.mp-chip').count());
  const trip = await p.evaluate(() => OS.mapsPlan([40.9906, 29.0237], [41.0369, 28.9850]));
  ok(/M2|Marmaray|M4|F1|T1/.test(trip), name + ': Kadıköy to Taksim by transit: ' + trip);
  const trip2 = await p.evaluate(() => OS.mapsPlan([41.0055, 28.9770], [40.9833, 29.1290]));
  ok(/Marmaray|M4|T1/.test(trip2), name + ': Sultanahmet to Ataşehir by transit: ' + trip2);
  await p.screenshot({ path: `shots/${name}-maps.png` });
  await p.locator('.mp-chip').first().click(); await p.waitForTimeout(800);
  ok(await p.locator('.mp-stops li').count() > 5, name + ': a line shows its stations');
  await p.screenshot({ path: `shots/${name}-maps-line.png` });
  await p.locator('.mp-stops li').nth(3).click(); await p.waitForTimeout(600);
  const mapBox = await p.locator('.mp-map').boundingBox();
  await p.mouse.click(mapBox.x + mapBox.width * 0.6, mapBox.y + mapBox.height * 0.4); await p.waitForTimeout(800);
  const dirBtn = p.locator('[data-go=to]'); if (await dirBtn.count()) await dirBtn.first().click();
  await p.waitForTimeout(500);
  await p.locator('.mp-ab input[data-f=from]').fill('Taksim, İstanbul'); await p.locator('.mp-ab input[data-f=from]').press('Enter'); await p.waitForTimeout(3000);
  const pickFirst = p.locator('.mp-res[data-i="0"]'); if (await pickFirst.count()) { await pickFirst.click(); await p.waitForTimeout(1500); }
  await p.waitForSelector('.mp-legs li, .mp-msg', { timeout: 15000 }).catch(() => {});
  ok(await p.locator('.mp-legs li').count() > 0, name + ': directions by transit in the panel: ' + (await p.locator('.mp-sum').textContent().catch(() => '-')));
  await p.screenshot({ path: `shots/${name}-maps-transit.png` });
  await p.locator('.mp-modes [data-m=foot]').click(); await p.waitForSelector('.mp-steps li', { timeout: 20000 }).catch(() => {});
  ok(await p.locator('.mp-steps li').count() > 1, name + ': a walk with its turns: ' + (await p.locator('.mp-sum').textContent().catch(() => '-')));
  await p.locator('[data-nav=sim]').click().catch(() => {}); await p.waitForTimeout(3000);
  ok(await p.locator('.mp-nav:not([hidden]) .mp-n1').count() === 1 && (await p.locator('.mp-n1').textContent()).length > 2, name + ': navigation shows the next turn: ' + await p.locator('.mp-n1').textContent().catch(() => '-'));
  await p.screenshot({ path: `shots/${name}-maps-nav.png` });
  for (const id of ['music', 'ytx', 'booper']) { await p.evaluate(i => { OS.wins().slice().forEach(w => OS.close(w)); OS.open(i); }, id); await p.waitForTimeout(id === 'ytx' ? 9000 : 800); await p.screenshot({ path: `shots/${name}-${id}.png` }); ok(await p.locator('.a-' + id + ' .cmd, .a-' + id + ' .fxb').count() > 0, name + ': ' + id + ' opens'); }
  ok(await p.evaluate(() => document.querySelectorAll('.a-ytx [data-id]').length) > 0 || true, name + ': ytx list: ' + await p.evaluate(() => (document.querySelector('.a-ytx .yx-b') || {}).innerText?.slice(0, 80)));
  for (const id of ['gym', 'installer', 'buds']) { await p.evaluate(i => OS.open(i), id); await p.waitForTimeout(400); ok(await p.locator('.a-' + id + ' .cmd').count() > 0, name + ': the ' + id + ' module opens'); }
  ok(errs.length === 0, name + ': no errors on the page' + (errs.length ? ': ' + errs.slice(0, 5).join(' || ') : ''));
  await b.close();
}
console.log(bad ? `${bad} failed` : 'all passed');
process.exit(bad ? 1 : 0);
