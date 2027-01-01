// The Pulse page on the room's monitor, in Chrome (workflow "Website test", games: salon): the glass and the page on it have to lie on one another. The room is drawn small and seldom, the computer there has no graphics card.
export default async function (p, name, shot) {
  const errs = [], ev = s => p.evaluate(s);
  await p.evaluate(() => { const b = [...document.querySelectorAll('button')].find(b => b.textContent.trim() === 'Back' && b.checkVisibility()); if (b) b.click(); });
  await ev(`Kit.fix=1;document.getElementById('veil').hidden||Kit.title();put();go=null;eye.x=2.9;eye.z=.3;eye.yaw=-Math.PI/2;pcGo()`);
  for (let i = 0; i < 30 && !await ev(`!!Live.desk`); i++) { await ev(`for(let i=0;i<20;i++)step(1/30)`); await p.waitForTimeout(150); }
  await ev(`for(let i=0;i<150;i++)step(1/30)`); await p.waitForTimeout(5000);
  const r = await ev(`(()=>{const q=Shelf.SCR[1],a=G3.spot(CON.x-q.z,CON.y+q.y+q.h/2,CON.z+q.x-q.w/2),b=G3.spot(CON.x-q.z,CON.y+q.y-q.h/2,CON.z+q.x+q.w/2),f=document.querySelector('#pc iframe'),c=f.getBoundingClientRect();return{off:Math.max(Math.abs(a[0]-c.left),Math.abs(a[1]-c.top),Math.abs(b[0]-c.right),Math.abs(b[1]-c.bottom)),in:!!(f.contentDocument&&f.contentDocument.body&&f.contentDocument.body.children.length),box:[c.left,c.top,c.width,c.height].map(Math.round),win:[innerWidth,innerHeight]}})()`);
  console.log('monitor ' + name + ' ' + JSON.stringify(r)); if (r.off > 6) errs.push('the page lies ' + r.off.toFixed(1) + ' px off the glass'); if (!r.in) errs.push('nothing in the monitor');
  await ev(`Kit.stop=1`); await p.waitForTimeout(300); await shot('monitor'); await ev(`Kit.stop=0`);
  // the same lying down
  await p.setViewportSize({ width: 960, height: 540 }); await p.waitForTimeout(1500); await ev(`for(let i=0;i<120;i++)step(1/30)`); await p.waitForTimeout(4000); await ev(`Kit.stop=1`); await p.waitForTimeout(300); await shot('wide'); await ev(`Kit.stop=0`); return errs;
}
