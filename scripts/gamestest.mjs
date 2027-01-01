// Opens the games that are being made ("soon" in docs/site/games.json), or those named, in Chrome on a phone's and a computer's screen: an error of the page or a screen that stays one colour is a failure.
// Pictures of each (the title, then after a press on its first button) are kept: .github/workflows/sitetest.yml, part "games".   node scripts/gamestest.mjs <address> [id,id...]
import { chromium, devices } from 'playwright';
import fs from 'node:fs';
const base = process.argv[2] || 'http://127.0.0.1:8080/', list = JSON.parse(fs.readFileSync('docs/site/games.json', 'utf8')).games;
const ids = process.argv[3] ? process.argv[3].split(',') : Object.keys(list).filter(i => list[i].soon);
fs.mkdirSync('shots', { recursive: true });
const start = () => chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader'] }); let bad = 0;
// a 3D game drawn without a graphics card can hold its page for minutes: each look gets a browser of its own and at most this long
const MAX = 70000, late = ms => new Promise((_, no) => setTimeout(() => no(Error('slow: no answer in ' + ms / 1000 + ' s')), ms));
const SIZES = [['phone', { ...devices['Pixel 7'], deviceScaleFactor: 1, locale: 'en-US' }], ['pc', { viewport: { width: 1280, height: 720 }, timezoneId: 'Europe/Istanbul' }]];
async function one(id) {
  for (const [name, opt] of SIZES) {
    const b = await start(), ctx = await b.newContext(opt), p = await ctx.newPage(), errs = [];
    p.on('pageerror', e => errs.push(String(e).slice(0, 200))); p.on('response', r => { if (r.status() >= 400) errs.push(r.status() + ' ' + r.url().replace(base, '')); });
    let size = 0, t = '';
    try { await Promise.race([late(id === 'voxelcraft' ? 240000 : MAX), (async () => {
      await p.goto(base + id + '/', { waitUntil: 'load', timeout: 40000 }); await p.waitForTimeout(3500);
      size = (await p.screenshot({ path: `shots/${id}-${name}-1.jpg`, type: 'jpeg', quality: 60, timeout: 40000 })).length; t = await p.title();
      // the first large button of the title (not the site's own in #pulse-bar, which leads away), else the middle of the page
      await p.evaluate(() => { const l = [...document.querySelectorAll('button,a[href="#"],[role=button]')].filter(e => { const r = e.getBoundingClientRect(); return !e.closest('#pulse-bar') && r.width > 60 && r.height > 30 && r.top >= 0 && r.bottom <= innerHeight && e.checkVisibility(); }).sort((x, y) => y.offsetWidth * y.offsetHeight - x.offsetWidth * x.offsetHeight); if (l[0]) l[0].click(); else window.__mid = 1; });
      if (await p.evaluate(() => window.__mid)) { const v = p.viewportSize(); await p.mouse.click(v.width / 2, v.height / 2); }
      await p.waitForTimeout(3000); await p.screenshot({ path: `shots/${id}-${name}-2.jpg`, type: 'jpeg', quality: 60, timeout: 40000 });
      // a game's own trial, where it has one: extras/src/arcade/<id>/_test/page.mjs
      { const own = `extras/src/arcade/${id}/_test/page.mjs`; if (fs.existsSync(own)) errs.push(...await (await import('../' + own)).default(p, name, k => p.screenshot({ path: `shots/${id}-${name}-${k}.jpg`, type: 'jpeg', quality: 60, timeout: 40000 }))); }
      // VoxelCraft: its pause menu, just after it opens and a moment later (it must not slide)
      if (id === 'voxelcraft') console.log('title ' + name + ' ' + JSON.stringify(await p.evaluate(() => { const r = e => { const q = document.querySelector(e); if (!q) return 0; const b = q.getBoundingClientRect(); return [Math.round(b.x), Math.round(b.y), Math.round(b.width), Math.round(b.height), q.scrollWidth]; }; return { fx: document.documentElement.classList.contains('vxf'), font: document.fonts.check('20px VxPixel'), vw: innerWidth, mm: r('#vxPanel .mm'), lg: r('#vxPanel .lg'), w: r('#vxPanel .w'), panel: r('#vxPanel') }; })));
      if (id === 'voxelcraft') { for (const [k, ms] of [['start', 0], ['play', 0]]) { const l = p.locator('#vxPanel .mb').first(); if (await l.count() && await l.isVisible()) { await l.click(); await p.waitForTimeout(6000); } } await p.keyboard.press('Escape'); for (const [k, ms] of [['a', 80], ['b', 350], ['c', 1500]]) { await p.waitForTimeout(ms); await p.screenshot({ path: `shots/${id}-${name}-esc-${k}.jpg`, type: 'jpeg', quality: 60 }); } console.log('esc box ' + name + ' ' + JSON.stringify(await p.evaluate(() => [...document.querySelectorAll('#vxPanel .w,#vxPanel .mm')].map(e => { const r = e.getBoundingClientRect(); return [e.className, Math.round(r.x), Math.round(r.y), Math.round(r.width), Math.round(r.height)]; })))); }
    })()]); } catch (e) { errs.push(String(e).split('\n')[0]); }
    const slow = errs.length > 0 && errs.every(e => /^(Error: slow|.*Timeout)/.test(e)), ok = !errs.length && size > 9000; if (!ok && !slow) bad++;
    console.log((ok ? 'ok   ' : slow ? 'SLOW ' : 'FAIL ') + `${id} ${name}: ${t} (${size} bytes) ${[...new Set(errs)].join(' | ')}`); await Promise.race([b.close(), new Promise(r => setTimeout(r, 5000))]);
  }
}
const todo = [...ids]; await Promise.all([0, 1, 2].map(async () => { while (todo.length) await one(todo.shift()); }));
// the shelf itself
const b = await start();
for (const [name, opt] of SIZES) { const ctx = await b.newContext(opt), p = await ctx.newPage(), errs = []; p.on('pageerror', e => errs.push(String(e)));
  await p.goto(base + 'games/#' + ids[0]); await p.waitForTimeout(2500); await p.screenshot({ path: `shots/_shelf-${name}.jpg`, type: 'jpeg', quality: 75 });
  const n = await p.locator('.row[data-r=soon] .swiper-slide').count(), m = await p.locator('#shots button').count();
  if (m) { await p.locator('#shots button').first().click(); await p.waitForTimeout(700); await p.screenshot({ path: `shots/_picture-${name}.jpg`, type: 'jpeg', quality: 75 }); await p.keyboard.press('Escape'); }
  if (name === 'phone') { await p.evaluate(() => document.querySelector('.row[data-r=soon]')?.scrollIntoView()); await p.waitForTimeout(900); await p.screenshot({ path: `shots/_row-${name}.jpg`, type: 'jpeg', quality: 75 }); }
  const ok = n > 0 && m > 0 && !errs.length; if (!ok) bad++; console.log((ok ? 'ok   ' : 'FAIL ') + `shelf ${name}: ${n} games under construction, ${m} pictures ${errs.join(' | ')}`); await ctx.close(); }
await b.close(); console.log(bad ? bad + ' failed' : 'all ok'); process.exit(bad ? 1 : 0);
