import { chromium, devices } from 'playwright';
import fs from 'node:fs';
const B = 'http://127.0.0.1:8080/hane/'; fs.mkdirSync('shots', { recursive: true });
const jobs = [];
const go = async (name, size, url, steps, o = {}) => { const b = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader'] });
  const c = await b.newContext({ viewport: { width: size[0], height: size[1] }, deviceScaleFactor: o.d || 1, hasTouch: !!o.touch, isMobile: !!o.touch, timezoneId: o.tr ? 'Europe/Istanbul' : 'Etc/UTC' }), p = await c.newPage(), er = [];
  p.on('pageerror', e => er.push(String(e).slice(0, 300))); p.on('console', m => { if (m.type() === 'error' || m.type() === 'warning') er.push(m.text().slice(0, 200)); });
  const t0 = Date.now(); let n = 0; const snap = async k => { await p.screenshot({ path: `shots/${name}${k ? '-' + k : ''}.png`, timeout: 60000 }); };
  try { await p.goto(B + url, { timeout: 60000 }); await p.addStyleTag({ content: '#pxapp,.pulse-app,[data-pulse]{display:none!important}' }); await p.waitForTimeout(o.w || 5000); if (steps) await steps(p, snap); else await snap(''); } catch (e) { er.push('!! ' + String(e).split('\n')[0]); await snap('err').catch(() => 0); }
  console.log(name, ((Date.now() - t0) / 1000).toFixed(0) + 's', [...new Set(er)].slice(0, 8).join(' | ')); await b.close(); };
const S = (process.env.GAMES || '').split(',');
const all = {
  cover: () => go('cover', [900, 630], '?shot=0'), ...Object.fromEntries([1, 2, 3, 4, 5, 6].map(i => ['s' + i, () => go('s' + i, [1280, 720], '?shot=' + i)])),
  play: () => go('play', [1280, 720], '', async (p, s) => { await s('title'); await p.click('#title .big'); await p.waitForTimeout(5000); await s('guide'); await p.click('#gd [data-g=out]').catch(() => 0); await p.waitForTimeout(600); const q = await p.evaluate(() => { const b = Game.boxOf('fridge'); return [b.x + b.w / 2, b.y + b.h / 2]; }); await p.mouse.click(...q); await p.waitForTimeout(900); await s('tag'); await p.click('#tag [data-a=cook]').catch(() => 0); await p.click('[data-p="2"]'); await p.waitForTimeout(9000); await s('do'); await p.click('#bWish'); await p.click('#bLook'); await p.waitForTimeout(2500); await s('px'); console.log('state', await p.evaluate(() => JSON.stringify([Life.now, Life.S.min, Life.S.need]))); }),
  phone: () => go('phone', [412, 870], '', async (p, s) => { await s('title'); await p.tap('#title .big'); await p.waitForTimeout(5000); await p.tap('#gd [data-g=out]').catch(() => 0); await p.waitForTimeout(800); await s('play'); const q = await p.evaluate(() => { const b = Game.boxOf('me'); return [b.x + b.w / 2, b.y + b.h / 2]; }); await p.touchscreen.tap(...q); await p.waitForTimeout(900); await s('tag'); await p.evaluate(() => { UI.untag(); Life.S.min = 21 * 60; Game.look(true); }); await p.waitForTimeout(2500); await s('px'); await p.tap('#bMenu'); await p.waitForTimeout(500); await s('menu'); }, { touch: 1, tr: 1 }),
  land: () => go('land', [870, 400], '', async (p, s) => { await s('title'); await p.tap('#title .big'); await p.waitForTimeout(5000); await p.tap('#gd [data-g=out]').catch(() => 0); await p.evaluate(() => { Life.S.min = 23 * 60; Life.S.need.sleep = 10; Life.ask('sleep'); }); await p.waitForTimeout(14000); await s('sleep'); }, { touch: 1 })
};
const todo = Object.keys(all).filter(k => !S[0] || S[0] === 'x' || S.includes(k)); await Promise.all([0, 1, 2, 3].map(async () => { while (todo.length) await all[todo.shift()](); }));
