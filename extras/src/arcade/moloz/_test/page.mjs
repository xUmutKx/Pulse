// Load Bearing in a real page: the first site, standing still, walking with keys, with the mouse held down, and with a finger. Called by scripts/gamestest.mjs.
export default async (p, name, shot) => {
  const bad = [], st = () => p.evaluate(() => G && G.hero ? { x: +G.hero.x.toFixed(1), z: +G.hero.z.toFixed(1), y: +G.hero.y.toFixed(1), yaw: +G.hero.yaw.toFixed(2), pitch: +G.hero.pitch.toFixed(2), paused: typeof paused !== 'undefined' ? paused : null } : null), log = (w, s) => console.log('     ' + name + ' ' + w + ' ' + JSON.stringify(s));
  await p.evaluate(() => start({ map: 'yard', seed: 1 })); await p.waitForTimeout(6000);
  let a = await st(); log('start', a); await shot('start');
  log('animals', await p.evaluate(() => G.bots.filter(b => b.kind === 'deer' || b.kind === 'hare').map(b => [Math.round(b.b.px), Math.round(b.b.py), Math.round(b.b.pz), b.dead ? 'dead' : 'up'])));
  log('doors', await p.evaluate(() => G.sim.p.list.filter(b => b.door).length));
  await p.waitForTimeout(2000); let b = await st(); log('idle 2s', b); if (a && b && Math.abs(a.yaw - b.yaw) > .05) bad.push('turns by itself');
  if (name === 'pc') {
    await p.keyboard.down('KeyW'); await p.waitForTimeout(1800); await p.keyboard.up('KeyW'); b = await st(); log('W 1.8s', b); await shot('walk');
    await p.mouse.move(700, 300); await p.mouse.down(); await p.mouse.move(900, 300, { steps: 8 }); await p.waitForTimeout(300); await p.mouse.up(); const c = await st(); log('mouse drag right', c); await shot('look');
  } else {
    const c = await p.context().newCDPSession(p), v = p.viewportSize(), x = v.width * .2, y = v.height * .75, go = (type, dx = 0, dy = 0, id = 1, X = x, Y = y) => c.send('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchEnd' ? [] : [{ x: X + dx, y: Y + dy, id }] });
    await go('touchStart'); await go('touchMove', 0, -45); await p.waitForTimeout(1800); b = await st(); log('stick up 1.8s', b); await shot('stick'); await go('touchEnd');
    const X = v.width * .7, Y = v.height * .45; await go('touchStart', 0, 0, 2, X, Y); await go('touchMove', 80, 0, 2, X, Y); await go('touchEnd'); log('look drag', await st()); await shot('look');
  }
  await p.evaluate(() => { const w = G.bots.find(b => b.kind === 'deer' || b.kind === 'hare'); if (w) { const H = G.hero; w.b.px = H.x + 30; w.b.pz = H.z - 30; w.b.py = H.y + 2; w.see = 7; w.last = [H.x, H.y + 8, H.z]; } }); await p.waitForTimeout(3000); log('animal near', await p.evaluate(() => { const w = G.bots.find(b => b.kind === 'deer' || b.kind === 'hare'); return w ? [Math.round(w.b.px - G.hero.x), Math.round(w.b.py - G.hero.y), Math.round(w.b.pz - G.hero.z), Math.round(G.hero.hp)] : null })); await shot('wolf');
  return bad;
};
