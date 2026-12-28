const { chromium } = require('playwright-core');
(async () => {
  const b = await chromium.launch({ channel: 'chrome', args: ['--use-gl=swiftshader', '--enable-unsafe-swiftshader'] });
  const p = await b.newPage({ viewport: { width: 882, height: 500 }, locale: 'tr-TR' });
  await p.route('https://maps.google.com/', r => r.fulfill({ contentType: 'text/html', body: "<style>html,body,iframe{margin:0;border:0;width:100%;height:100%}</style><iframe src='https://www.google.com/maps/embed?origin=mfe&hl=tr&pb=!6m7!1m6!2m2!1d41.036944!2d28.985!3f120!4f0!5f1'></iframe>" }));
  await p.goto('https://maps.google.com/'); await p.waitForTimeout(9000);
  const f = p.frames().find(x => x.url().includes('/embed'));
  const see = () => f.evaluate(() => ({ links: [...document.querySelectorAll('a')].map(a => [a.className, a.href, a.innerText.slice(0, 60)]), addr: (document.querySelector('.gm-iv-address') || {}).outerHTML?.slice(0, 1500), cls: [...new Set([...document.querySelectorAll('[class*=gm-]')].map(e => e.className))].slice(0, 60) }));
  console.log('@@SV1', JSON.stringify(await see()));
  await p.mouse.move(440, 250); await p.mouse.down(); await p.mouse.move(200, 250, { steps: 10 }); await p.mouse.up(); await p.waitForTimeout(2500);
  console.log('@@SV2', JSON.stringify((await see()).links));
  await p.keyboard.press('ArrowUp'); await p.waitForTimeout(3500);
  console.log('@@SV3', JSON.stringify((await see()).links)); await b.close();
})().catch(e => console.log('@@SVERR', String(e).slice(0, 600)));
