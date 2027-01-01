// What only a real page can show: the joystick under a finger, the mouse, a (made up) controller. Called by scripts/gamestest.mjs with an open page of the game: (page, 'phone' or 'pc', shot). Answers what went wrong.
export default async (p, name, shot) => {
  const bad = [], st = () => p.evaluate(() => ({ m: MODE, at: UI.at, s: G ? G.r.steer : 0, v: G ? G.r.u : 0, i: G ? G.r.i : 0, pad: H.pad, joy: H.joy, on: Mouse.on, bike: SV.bike })), need = (ok, what, s) => { console.log('     ' + (ok ? 'ok  ' : 'FAIL') + ' ' + name + ' ' + what + ' ' + JSON.stringify(s)); if (!ok) bad.push(what); };
  const until = async f => { for (let i = 0; i < 60; i++) { const s = await st(); if (f(s)) return s; await p.waitForTimeout(250); } return st(); };
  await p.evaluate(() => { OPT.open = 1; Guide.stop && Guide.stop(); localStorage.setItem('patika.guide', JSON.stringify({ v: 1, seen: { first: 1, bell: 1, jump: 1, ice: 1, lava: 1 } })); startRide(0, false); });
  let s = await until(s => s.m === 'ride'); need(s.m === 'ride', 'the ride starts', s);
  if (name === 'phone') {
    const c = await p.context().newCDPSession(p), v = p.viewportSize(), x = v.width * .22, y = v.height * .78, go = (type, dx = 0, dy = 0) => c.send('Input.dispatchTouchEvent', { type, touchPoints: type === 'touchEnd' ? [] : [{ x: x + dx, y: y + dy, id: 1 }] });
    await go('touchStart'); await go('touchMove', -40, -20); s = await until(s => s.s > .2); need(s.pad > .3 && s.s > .2, 'joystick to the left', s); await shot('stick');
    await go('touchMove', 40, -20); s = await until(s => s.s < -.2); need(s.pad < -.3 && s.s < -.2, 'joystick to the right', s);
    await go('touchMove', 0, -50); s = await until(s => s.v > 3); need(s.joy > .6 && s.v > 3, 'joystick up pedals', s);
    await go('touchMove', 0, 52); const v0 = s.v; s = await until(s => s.v < v0 * .5); need(s.joy < -.6, 'joystick down brakes', s); await go('touchEnd'); s = await st(); need(!s.pad && !s.joy, 'joystick let go', s);
  } else {
    await p.mouse.move(640, 300); await p.mouse.down(); s = await until(s => s.v > 2); need(s.on && s.v > 2, 'left button pedals', s); await p.mouse.move(420, 300); s = await until(s => s.s > .2); need(s.s > .2, 'mouse to the left', s); await p.mouse.move(860, 300); s = await until(s => s.s < -.2); need(s.s < -.2, 'mouse to the right', s); await shot('mouse'); await p.mouse.up();
    await p.evaluate(() => startRide(0, false)); await until(s => s.m === 'ride' && s.i < 4); await p.keyboard.down('KeyW'); await p.keyboard.down('KeyD'); s = await until(s => s.s < -.2); need(!s.on && s.s < -.2, 'keys take over', s); await p.keyboard.up('KeyW'); await p.keyboard.up('KeyD');
    await p.keyboard.press('Digit3'); s = await st(); need(s.bike === 'bull', 'key 3', s);
    const pad = (b = {}, ax = [0, 0]) => p.evaluate(([b, ax]) => { const g = { connected: true, timestamp: performance.now(), axes: [...ax, 0, 0], buttons: Array.from({ length: 17 }, (_, i) => ({ pressed: !!b[i], value: b[i] || 0 })) }; navigator.getGamepads = () => [g]; }, [b, ax]);
    await p.evaluate(() => startRide(0, false)); await until(s => s.m === 'ride' && s.i < 4); await pad({ 7: 1 }, [-.9, 0]); s = await until(s => s.s > .2 && s.v > 2); need(s.s > .2 && s.v > 2, 'controller steers and pedals', s);
    await pad({ 9: 1 }); s = await until(s => s.m === 'pause'); need(s.m === 'pause', 'controller pauses', s); await p.waitForTimeout(900); s = await st(); need(s.m === 'pause', 'and it stays paused', s); await pad(); await p.waitForTimeout(900); await pad({ 1: 1 }); s = await until(s => s.m === 'ride'); need(s.m === 'ride', 'controller goes on', s); await pad(); await p.waitForTimeout(300);
    await p.evaluate(() => { pauseRide(); quitRide(); }); await p.waitForTimeout(300); await pad({ 5: 1 }); let m = 0; for (let i = 0; i < 40 && !m; i++) { await p.waitForTimeout(200); m = await p.evaluate(() => UI.m); } need(m === 1, 'controller turns the mountain', { m });
  }
  return bad;
};
