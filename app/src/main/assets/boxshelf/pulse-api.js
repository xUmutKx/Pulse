/*
 * Pulse's side of the Boxshelf renderer (GPL-3.0, https://github.com/sassiestrhihno/boxshelf-source). Boxshelf's own screen asks one object,
 * window.boxshelf, for everything; mock.js gives it demo data. This file runs right after mock.js and answers with the games of Pulse's Game Hub
 * instead: one shelf of apps, the icon (or the cover picture) of each, and Play = start the game through Pulse. PulseHost is what the
 * Android side hands in (a JavascriptInterface); without it nothing here changes.
 */
(function () {
  const H = window.PulseHost;
  if (!H || !window.boxshelf) return;
  const api = window.boxshelf;
  // Game Hub's own settings (the keys the Game Hub page uses), read and written where the Compose page keeps them
  api.ghGet = k => { try { return H.ghGet(k); } catch (e) { return ''; } };
  api.ghSet = (k, v) => { try { H.ghSet(k, String(v)); } catch (e) {} };
  const list = () => { try { return JSON.parse(H.games()); } catch (e) { return []; } };
  // Pulse's built-in games have one picture (the cover): their disc print and the booklet inside the lid are drawn from it here,
  // so the disc is not the cover again: a round cut of the art with the title running round the edge, and an inner card of its own
  const made = {}, wait = {}, live = {};
  const loadImg = u => new Promise((ok, no) => { const im = new Image(); im.onload = () => ok(im); im.onerror = no; im.src = u; });
  const drawCover = (x, im, cx, cy, w, h) => { const k = Math.max(w / im.width, h / im.height); x.drawImage(im, cx - im.width * k / 2, cy - im.height * k / 2, im.width * k, im.height * k); };
  // text round a circle; on the bottom half ([under]) it runs the other way, so it is read upright from left to right
  const ring = (x, text, cx, cy, r, size, start, color, under) => {
    x.save(); x.font = '800 ' + size + 'px system-ui, sans-serif'; x.fillStyle = color; x.textAlign = 'center'; x.textBaseline = 'middle';
    const gap = size * .12, ws = [...text].map(ch => x.measureText(ch).width + gap), tot = ws.reduce((a, b) => a + b, 0);
    const dir = under ? -1 : 1; let ang = start - dir * tot / r / 2;
    [...text].forEach((ch, i) => { const a2 = ang + dir * ws[i] / r / 2; x.save(); x.translate(cx + Math.cos(a2) * r, cy + Math.sin(a2) * r); x.rotate(a2 + (under ? -Math.PI / 2 : Math.PI / 2)); x.fillText(ch, 0, 0); x.restore(); ang += dir * ws[i] / r; });
    x.restore();
  };
  const makeDisc = (im, title) => {
    const N = 1024, c = document.createElement('canvas'); c.width = c.height = N; const x = c.getContext('2d'), m = N / 2;
    x.save(); x.beginPath(); x.arc(m, m, m - 2, 0, Math.PI * 2); x.clip();
    // the art fills the disc from its upper middle (where a cover's picture is), a little bigger than the case shows it
    drawCover(x, im, m, m * 1.1, N * 1.25, N * 1.25);
    const g = x.createRadialGradient(m, m, m * .55, m, m, m); g.addColorStop(0, 'rgba(0,0,0,0)'); g.addColorStop(.72, 'rgba(0,0,0,.35)'); g.addColorStop(1, 'rgba(0,0,0,.82)');
    x.fillStyle = g; x.fillRect(0, 0, N, N);
    // the title and the label run round the rim, top and bottom
    ring(x, String(title || '').toUpperCase(), m, m, m * .84, 46, -Math.PI / 2, '#fff');
    ring(x, 'PULSE LIBRARY  \u00B7  ' + new Date().getFullYear(), m, m, m * .85, 26, Math.PI / 2, 'rgba(255,255,255,.8)', true);
    // the clear hub and the hole
    x.fillStyle = 'rgba(210,214,222,.92)'; x.beginPath(); x.arc(m, m, m * .27, 0, Math.PI * 2); x.fill();
    x.strokeStyle = 'rgba(120,124,132,.9)'; x.lineWidth = 3; [.27, .2].forEach(r => { x.beginPath(); x.arc(m, m, m * r, 0, Math.PI * 2); x.stroke(); });
    x.globalCompositeOperation = 'destination-out'; x.beginPath(); x.arc(m, m, m * .085, 0, Math.PI * 2); x.fill();
    x.restore(); return c.toDataURL('image/png');
  };
  const makeInner = (im, title) => {
    const W = 760, Hh = 1080, c = document.createElement('canvas'); c.width = W; c.height = Hh; const x = c.getContext('2d');
    x.fillStyle = '#0b0d12'; x.fillRect(0, 0, W, Hh);
    // the art again, from its other end and soft, with the title set over it: the inside of the case is not the front
    x.save(); x.filter = 'blur(10px) saturate(1.3)'; drawCover(x, im, W / 2, Hh * .25, W * 1.9, Hh * 1.9); x.restore();
    const g = x.createLinearGradient(0, 0, 0, Hh); g.addColorStop(0, 'rgba(8,10,16,.15)'); g.addColorStop(.55, 'rgba(8,10,16,.78)'); g.addColorStop(1, 'rgba(8,10,16,.96)');
    x.fillStyle = g; x.fillRect(0, 0, W, Hh);
    x.save(); x.beginPath(); x.roundRect ? x.roundRect(W * .3, Hh * .14, W * .4, W * .6, 18) : x.rect(W * .3, Hh * .14, W * .4, W * .6); x.clip(); drawCover(x, im, W / 2, Hh * .14 + W * .3, W * .4, W * .6); x.restore();
    x.fillStyle = '#fff'; x.textAlign = 'center'; x.font = '800 56px system-ui, sans-serif';
    const words = String(title || '').split(' '); let line = '', y = Hh * .66; const lines = [];
    words.forEach(w => { const t = line ? line + ' ' + w : w; if (x.measureText(t).width > W * .84 && line) { lines.push(line); line = w; } else line = t; }); if (line) lines.push(line);
    lines.slice(0, 3).forEach(l => { x.fillText(l, W / 2, y); y += 64; });
    x.fillStyle = 'rgba(255,255,255,.55)'; x.font = '600 24px system-ui, sans-serif'; x.fillText('PULSE LIBRARY', W / 2, y + 10);
    x.strokeStyle = 'rgba(255,255,255,.18)'; x.lineWidth = 2; for (let i = 0; i < 4; i++) { const yy = Hh * .86 + i * 26; x.beginPath(); x.moveTo(W * .14, yy); x.lineTo(W * (.86 - (i % 2) * .18), yy); x.stroke(); }
    return c.toDataURL('image/jpeg', .86);
  };
  const artFor = (pkg, cover, title, art) => {
    if (!/^mega:/.test(String(pkg)) || !cover) return art;
    live[pkg] = art;
    if (made[pkg]) { art.disc = made[pkg].disc; art.manual = [made[pkg].inner]; return art; }
    if (!wait[pkg]) wait[pkg] = loadImg(cover).then(im => {
      try { made[pkg] = { disc: makeDisc(im, title), inner: makeInner(im, title) }; const a = live[pkg]; if (a) { a.disc = made[pkg].disc; a.manual = [made[pkg].inner]; } } catch (e) {}
    }, () => {});
    return art;
  };
  const entry = g => ({
    kind: 'app', id: 'app-' + g.pkg, appId: g.pkg, title: g.name, path: g.pkg, pulse: true,
    // the Steam screenshots for the back of the box (up to four URLs; none until the covers were looked for)
    shots: Array.isArray(g.shots) ? g.shots : [],
    // the box style of the game's box: its spine says that console
    box: g.box || 'steam',
    hidden: !!g.hidden, minutes: Math.round((g.playMs || 0) / 60000), lastPlayed: g.lastUsed ? g.lastUsed / 1000 : 0,
    // the picture of a game is its cover from the internet (Steam, SteamGridDB, Google Play) or its wide art; the app's icon is never used as the cover
    // appIcon is only for the title line (not 'icon': the shelf builds a cover from that one when there is none)
    art: artFor(g.pkg, g.cover, g.name, Object.assign({}, g.cover || g.hero ? { front: g.cover || g.hero } : {}, g.hero ? { hero: g.hero } : {}, g.icon ? { appIcon: g.icon } : {}, g.logo ? { logo: g.logo } : {})),
    rating: g.rating || '',
  });
  // the look of the cases: the id of one of Boxshelf's own case styles (pc = a Steam-like case, custom, ps5, ps4, x360, sw ...), chosen in Game Hub
  const sid = () => { try { return (H.caseStyle && H.caseStyle()) || 'pc'; } catch (e) { return 'pc'; } };
  // two shelves: the phone's own games, and the library of Pulse's built-in and HTML games (they have a shelf of their own, reached from the all-games button)
  window.PULSE_LIB_ID = 'plib';
  const isLib = g => /^(mega|html):/.test(String(g.pkg));
  const shelf = () => {
    const all = list(), lib = all.filter(isLib).map(entry);
    const out = [{ id: sid(), kind: 'apps', name: 'Games', games: all.filter(g => !isLib(g)).map(entry) }];
    if (lib.length) out.push({ id: 'plib', kind: 'apps', name: 'Library', games: lib });
    return out;
  };
  // the heading of the shelf, whatever case style it wears
  window.PULSE_WORDMARKS = Object.fromEntries(['pc', 'custom', 'ps5', 'ps4', 'ps3', 'ps2', 'x360', 'sw', 'sw2', 'gc', 'wii', 'wiiu', 'psp', 'n3ds'].map(k => [k, ['Games', 'On this phone']]));
  api.platform = { os: 'android', caps: {} };
  // one shelf only (all the games): its tab bar has nothing to choose and lay over the boxes; the key hints (Enter, V, Q E...) mean nothing on a touch phone
  const st = document.createElement('style');
  st.textContent = '#tabs,#hints{display:none!important}';
  document.head.appendChild(st);
  // AMOLED dark (Game Hub settings, or Pulse's AMOLED look): a very dark, nearly black screen, no coloured backdrop, glow or floor; only the boxes light it
  try {
    if (H.amoled && H.amoled()) {
      const am = document.createElement('style');
      am.textContent = 'html,body,#app,.bss-root{background:#000!important;background-image:none!important}#app::before,#app::after,body::before,body::after,.theme-canvas,.bg-layer,.theme-fx,.vignette,.sel-halo,.floor,.pv-back,.bss-bg,.bss-mus{display:none!important;background:none!important}';
      document.head.appendChild(am);
    }
  } catch (e) {}
  // the page's sounds start with the first touch (a sound context may only begin on one)
  addEventListener('pointerdown', () => { try { window.Sound && Sound.warm && Sound.warm(); } catch (e) {} }, { once: true, capture: true });
  api.scan = async () => shelf();
  api.cachedLibrary = async () => shelf();
  api.launchApp = async appId => { H.launch(String(appId)); return {}; };
  api.pulseDetails = pkg => H.details(String(pkg));
  // the game's guide for Details (what the game is: Steam's page, or its Google Play page): kept after the first read; it appears a moment after Details opens
  window.__pulseGuide = g => {
    const id = String(g.appId), t = H.guideCached ? H.guideCached(id) : '';
    if (t) { g.guideOn = true; return t; }
    if (H.guideFetch && !g.__gTry) {
      g.__gTry = 1; H.guideFetch(id); let n = 0;
      const iv = setInterval(() => {
        const x = H.guideCached(id);
        if (x || ++n > 25) {
          clearInterval(iv);
          if (x) { g.guideOn = true; const d = document.getElementById('dDesc'); if (d && window.__pulseCur && window.__pulseCur.appId === g.appId) { d.textContent = x; d.hidden = false; const sa = document.getElementById('dSecAbout'); if (sa) sa.hidden = false; } }
        }
      }, 1000);
    }
    return '';
  };
  // the back cover of a box shows a delete button: an app is uninstalled (Android asks first), a built-in game leaves the shelf, a game of your own is deleted
  (function () {
    const css = document.createElement('style');
    css.textContent = '#pulseDel{position:fixed;left:50%;bottom:max(22px,env(safe-area-inset-bottom));transform:translateX(-50%);z-index:8000;display:none;align-items:center;gap:10px;height:48px;padding:0 20px 0 14px;border-radius:24px;border:0;background:rgba(40,12,16,.92);color:#ffb4b4;font:600 15px system-ui,sans-serif;box-shadow:0 6px 22px rgba(0,0,0,.5)}#pulseDel.on{display:flex}#pulseDel svg{width:22px;height:22px;fill:none;stroke:currentColor;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round}#pulseAsk{position:fixed;inset:0;z-index:9500;background:rgba(0,0,0,.6);display:flex;align-items:center;justify-content:center;padding:24px}#pulseAsk div{background:#15181f;color:#eef;border-radius:20px;padding:20px;max-width:340px;font:15px system-ui,sans-serif}#pulseAsk p{margin:0 0 6px}#pulseAsk small{color:#9aa}#pulseAsk .row{display:flex;gap:10px;justify-content:flex-end;margin-top:16px}#pulseAsk button{border:0;border-radius:14px;padding:10px 18px;font:600 15px system-ui,sans-serif;background:#2a2f3a;color:#dde}#pulseAsk button.go{background:#c0392b;color:#fff}';
    document.head.appendChild(css);
    const b = document.createElement('button'); b.id = 'pulseDel'; b.type = 'button';
    b.innerHTML = '<svg viewBox="0 0 24 24"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"/></svg><span></span>';
    document.addEventListener('DOMContentLoaded', () => document.body.appendChild(b));
    if (document.body) document.body.appendChild(b);
    const kind = g => { const id = String(g && g.appId || ''); return id.indexOf('mega:') === 0 ? 'mega' : id.indexOf('html:') === 0 ? 'html' : 'app'; };
    const label = k => k === 'app' ? 'Uninstall' : k === 'html' ? 'Delete game' : 'Remove from shelf';
    let last = '';
    setInterval(() => {
      let g = null, on = false;
      try { on = !!(window.__pulseFlipped && window.__pulseFlipped()); g = on && window.__pulseCurGame ? window.__pulseCurGame() : null; } catch (e) {}
      on = !!(on && g && g.pulse);
      const k = on ? kind(g) : '';
      // (the bottom button of the back cover is not shown any more: the delete button sits on the cover itself, below)
      if (k !== last) { last = k; if (k) b.querySelector('span').textContent = label(k); }
    }, 350);
    // the delete button is part of the back cover: a small flat tab on the back face itself, so it turns with the box and reads as a
    // piece of the printed case (icon only). It shows while the back is in front, on a game of your own, an app or a built-in game.
    const bk = document.createElement('style');
    bk.textContent = '#pulseBackDel{position:absolute;right:9%;bottom:7%;z-index:3;width:clamp(26px,12%,40px);height:clamp(26px,12%,40px);border-radius:6px;border:0;padding:0;display:flex;align-items:center;justify-content:center;background:rgba(0,0,0,.42);box-shadow:inset 0 0 0 1px rgba(255,255,255,.14);cursor:pointer}#pulseBackDel svg{width:58%;height:58%;fill:none;stroke:#ffd6d6;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}';
    document.head.appendChild(bk);
    const makeTab = () => {
      const t = document.createElement('button'); t.id = 'pulseBackDel'; t.type = 'button';
      t.innerHTML = '<svg viewBox="0 0 24 24"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"/></svg>';
      t.addEventListener('pointerdown', e => e.stopPropagation());
      t.addEventListener('click', e => { e.stopPropagation(); b.click(); });
      return t;
    };
    setInterval(() => {
      let g = null, on = false;
      try { on = !!(window.__pulseFlipped && window.__pulseFlipped()); g = on && window.__pulseCurGame ? window.__pulseCurGame() : null; } catch (e) {}
      const face = document.querySelector('.slot.sel .f-back');
      let tab = document.getElementById('pulseBackDel');
      const want = !!(on && g && g.pulse && face);
      if (!want) { if (tab) tab.remove(); return; }
      if (!tab) tab = makeTab();
      if (tab.parentNode !== face) face.appendChild(tab);
      tab.title = label(kind(g));
    }, 250);
    b.addEventListener('pointerdown', e => e.stopPropagation()); b.addEventListener('click', e => {
      e.stopPropagation();
      const g = window.__pulseCurGame && window.__pulseCurGame(); if (!g || !g.pulse) return;
      const k = kind(g), box = document.createElement('div'); box.id = 'pulseAsk';
      const msg = k === 'app' ? 'Uninstall this app? Android asks once more before it is removed.' : k === 'html' ? 'Delete this game and its files from the phone?' : 'Take this built-in game off the shelf? It can be brought back in the settings.';
      box.innerHTML = '<div><p><b></b></p><p></p><div class="row"><button type="button" class="no">Cancel</button><button type="button" class="go"></button></div></div>';
      box.querySelector('b').textContent = g.title || ''; box.querySelectorAll('p')[1].textContent = msg; box.querySelector('.go').textContent = label(k);
      box.addEventListener('pointerdown', ev => ev.stopPropagation()); box.addEventListener('click', ev => ev.stopPropagation());
      box.querySelector('.no').onclick = () => box.remove();
      box.querySelector('.go').onclick = () => { box.remove(); try { H.removeGame(String(g.appId)); } catch (x) {} };
      document.body.appendChild(box);
    });
  })();
  // a text box of the page that gets the focus asks Android for its keyboard
  document.addEventListener('focusin', e => { const t = e.target; if (t && /^(INPUT|TEXTAREA)$/.test(t.tagName) && t.type !== 'checkbox' && t.type !== 'range') { try { H.showKeyboard && H.showKeyboard(); } catch (x) {} } }, true);
  // the clipboard, for the settings' on-screen keyboard (an API key copied from a browser)
  api.clipRead = async () => { try { return H.clipRead ? String(H.clipRead() || '') : ''; } catch (e) { return ''; } };
  // Settings on the phone: Game Hub's own settings first; the pages that belong to a PC (consoles and emulators, Steam, magazines, the phone companion,
  // RetroAchievements, Windows' start-up) have nothing to do here, so they are left out instead of opening broken
  window.BS_SETTINGS_PATCH = sections => {
    const gone = new Set(['consoles', 'pc', 'custom', 'apps', 'reading', 'acct', 'phone', 'museum', 'previews', 'art']);
    const out = (sections || []).filter(s => s && !gone.has(s.id));
    const gh = out.find(s => s.id === 'gamehub');
    const sys = out.find(s => s.id === 'sys');
    // System keeps only what runs on a phone: About, the report and the update rows
    if (sys && Array.isArray(sys.rows)) sys.rows = sys.rows.filter(r => r && (r.t === 'head' ? false : /^(About|What.?s new|Report a problem)/i.test(String(r.label || ''))));
    const rest = out.filter(s => s !== gh && !(s === sys && (!sys.rows || !sys.rows.length)));
    if (gh) { gh.g = 'Game Hub'; gh.name = 'Game Hub'; }
    return gh ? [gh, ...rest] : rest;
  };
  api.quit = async () => { H.back(); return true; };
  // the platform's own "exited": Pulse tells the page when the game has closed and Boxshelf is on the screen again
  // the desktop's "run quitting" step (the shelf is covered in black, then comes back): Android has no such event, so it runs
  // here, the moment Pulse is in front again, right before the "exited" step that brings the shelf back
  const onQuit = api.onRunQuitting;
  api.onRunQuitting = fn => { window.__bsQuit = fn; return onQuit ? onQuit(fn) : () => {}; };
  window.__pulseExited = () => {
    try { window.Shelf && Shelf.gpuReset && Shelf.gpuReset(); } catch (e) {}
    try { window.__bsQuit && window.__bsQuit(); } catch (e) {}
    try { window.__bsExit && window.__bsExit({ code: 0 }); } catch (e) {}
  };
  // Details > More > Game settings: Pulse's own page of the game (performance, profile, cover)
  // the search button beside Menu (Game Hub only): finds a game by name and brings the shelf to it
  // the search button beside Menu is Boxshelf's own Find a game (find.js)
  // the closed view: every game as a flat closed cover, side by side, in groups (your games, the built-in games, the HTML games). A tap on a cover takes the shelf to that game.
  (function () {
    const css = document.createElement('style');
    css.textContent = '#pulseGrid{position:fixed;inset:0;z-index:8500;background:#07090d;color:#e9edf5;display:none;flex-direction:column;font:15px system-ui,sans-serif}#pulseGrid.on{display:flex}#pulseGrid .gh{display:flex;align-items:center;gap:10px;padding:max(14px,env(safe-area-inset-top)) 16px 10px}#pulseGrid .gh b{font-size:22px;font-weight:600;flex:1}#pulseGrid .gh small{opacity:.55}#pulseGrid .gx{width:40px;height:40px;border:0;border-radius:20px;background:#1a1e27;color:#fff;font-size:20px}#pulseGrid .gb{flex:1;overflow-y:auto;padding:0 16px max(24px,env(safe-area-inset-bottom))}#pulseGrid h3{margin:18px 0 10px;font-size:13px;letter-spacing:.12em;text-transform:uppercase;opacity:.6;font-weight:600}#pulseGrid .gg{display:grid;grid-template-columns:repeat(3,1fr);gap:12px}#pulseGrid .gt{background:none;border:0;padding:0;color:inherit;text-align:left}#pulseGrid .gc{aspect-ratio:2/3;border-radius:12px;overflow:hidden;background:#1a1e27;position:relative;box-shadow:0 4px 14px rgba(0,0,0,.45)}#pulseGrid .gc img{width:100%;height:100%;object-fit:cover;display:block}#pulseGrid .gc span{position:absolute;inset:0;display:flex;align-items:center;justify-content:center;text-align:center;padding:8px;font-weight:600;font-size:13px}#pulseGrid .gn{margin-top:6px;font-size:12px;line-height:1.25;opacity:.85;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden}';
    document.head.appendChild(css);
    const box = document.createElement('div'); box.id = 'pulseGrid';
    box.innerHTML = '<div class="gh"><b>All games</b><small></small><button class="gv" type="button" aria-label="Spines or covers"></button><button class="gx" type="button" aria-label="Close">&#x2715;</button></div><div class="gb"></div>';
    const add = () => document.body.appendChild(box);
    if (document.body) add(); else document.addEventListener('DOMContentLoaded', add);
    const close = () => box.classList.remove('on');
    box.querySelector('.gx').onclick = close;
    // the shelf of spines: every game stands with its spine out, close together, the console's own colour, a plank under each row (the way games stand on a real shelf)
    const st2 = document.createElement('style');
    st2.textContent = '#pulseGrid .gv{margin-left:auto;margin-right:8px;background:#1b2030;color:#e9edf5;border:1px solid #39404d;border-radius:10px;padding:6px 12px;font:inherit}#pulseGrid .gb.sp{background:linear-gradient(#cdbfa8,#b9a98f 70%);padding:10px 8px 24px}#pulseGrid .gb.sp h3{color:#4a3d2a;font-size:13px;margin:14px 4px 6px;letter-spacing:.06em}#pulseGrid .sr{display:flex;align-items:flex-end;padding:0 6px;min-height:176px}#pulseGrid .pl{height:12px;margin:0 0 6px;background:linear-gradient(#f3f4f6,#c9ccd2);border-radius:0 0 3px 3px;box-shadow:0 3px 5px rgba(0,0,0,.25)}#pulseGrid .sp1{display:block;flex:none;width:30px;height:170px;margin:0 1px;padding:0;border:0;border-radius:2px 2px 0 0;position:relative;overflow:hidden;cursor:pointer;transition:transform .12s}#pulseGrid .sp1:active{transform:translateY(-12px)}#pulseGrid .sp1 i{position:absolute;left:0;right:0;top:0;height:34px;font:700 7px/34px system-ui,sans-serif;font-style:normal;text-align:center;letter-spacing:0;overflow:hidden;white-space:nowrap}#pulseGrid .sp1 b{position:absolute;left:0;right:0;top:38px;bottom:4px;writing-mode:vertical-rl;font:600 12px/30px system-ui,sans-serif;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}#pulseGrid .sp1 i.mk{display:flex;align-items:center;justify-content:center}#pulseGrid .sp1 i.mk svg{width:80%;height:auto;max-height:88%;display:block}#pulseGrid .sp1::after{content:"";position:absolute;inset:0;background:linear-gradient(90deg,rgba(255,255,255,.18),rgba(0,0,0,0) 35%,rgba(0,0,0,.22));pointer-events:none}';
    document.head.appendChild(st2);
    let view = 'spines'; try { view = localStorage.getItem('pulseGridView') || 'spines'; } catch (e) {}
    const gv = box.querySelector('.gv');
    gv.onclick = () => { view = view === 'spines' ? 'covers' : 'spines'; try { localStorage.setItem('pulseGridView', view); } catch (e) {} open(); };
    function renderSpines(body, list, F) {
      body.classList.add('sp');
      const per = Math.max(4, Math.floor((Math.min(window.innerWidth, 900) - 28) / 32));
      const order = [], by = {};
      list.forEach(g => { const k = (g.sp && g.sp.label) || g.sys || 'Games'; if (!by[k]) { by[k] = []; order.push(k); } by[k].push(g); });
      order.forEach(k => {
        const items = by[k];
        const h = document.createElement('h3'); h.textContent = k + ' · ' + items.length; body.appendChild(h);
        for (let i = 0; i < items.length; i += per) {
          const row = document.createElement('div'); row.className = 'sr';
          items.slice(i, i + per).forEach(g => {
            const s = g.sp || {}, b = document.createElement('button'); b.type = 'button'; b.className = 'sp1'; b.title = g.title;
            b.style.background = s.body || '#222';
            const band = document.createElement('i'); if (s.mark) { band.innerHTML = s.mark; band.className = 'mk'; } else band.textContent = String(s.label || '').split(' ')[0].slice(0, 5); band.style.background = s.band || s.body; band.style.color = s.fg || '#fff';
            const t = document.createElement('b'); t.textContent = g.title; t.style.color = s.ink || '#fff';
            b.append(band, t);
            b.onclick = () => { close(); setTimeout(() => { try { if (!F.go(g.id)) F.play(g.id); } catch (e) {} }, 60); };
            row.appendChild(b);
          });
          body.appendChild(row);
          const pl = document.createElement('div'); pl.className = 'pl'; body.appendChild(pl);
        }
      });
    }
    ['pointerdown', 'click', 'keydown'].forEach(t => box.addEventListener(t, e => e.stopPropagation()));
    const hue = s => { let h = 0; for (const ch of String(s)) h = (h * 31 + ch.charCodeAt(0)) | 0; return Math.abs(h) % 360; };
    function open() {
      const F = window.Shelf && Shelf._find; if (!F) return;
      const list = F.games(), groups = [['Your games', []], ['Built-in games', []], ['HTML games', []]];
      list.forEach(g => { const id = String(g.id); groups[id.indexOf('app-mega:') === 0 ? 1 : id.indexOf('app-html:') === 0 ? 2 : 0][1].push(g); });
      const body = box.querySelector('.gb'); body.innerHTML = ''; body.classList.remove('sp'); gv.textContent = view === 'spines' ? 'Covers' : 'Spines';
      box.querySelector('small').textContent = list.length + ' games';
      if (view === 'spines') renderSpines(body, list, F); else groups.forEach(([name, items]) => {
        if (!items.length) return;
        const h = document.createElement('h3'); h.textContent = name + ' · ' + items.length; body.appendChild(h);
        const grid = document.createElement('div'); grid.className = 'gg';
        items.forEach(g => {
          const t = document.createElement('button'); t.type = 'button'; t.className = 'gt';
          const c = document.createElement('div'); c.className = 'gc';
          if (g.art) { const im = new Image(); im.alt = ''; im.loading = 'lazy'; im.decoding = 'async'; im.src = g.art; im.onerror = () => { im.remove(); const sp = document.createElement('span'); sp.textContent = g.title; c.style.background = 'hsl(' + hue(g.title) + ' 40% 28%)'; c.appendChild(sp); }; c.appendChild(im); }
          else { const sp = document.createElement('span'); sp.textContent = g.title; c.style.background = 'hsl(' + hue(g.title) + ' 40% 28%)'; c.appendChild(sp); }
          const n = document.createElement('div'); n.className = 'gn'; n.textContent = g.title;
          t.append(c, n);
          t.onclick = () => { close(); setTimeout(() => { try { if (!F.go(g.id)) F.play(g.id); } catch (e) {} }, 60); };
          grid.appendChild(t);
        });
        body.appendChild(grid);
      });
      box.classList.add('on'); body.scrollTop = 0;
    }
    document.addEventListener('DOMContentLoaded', () => { const b = document.getElementById('gridBtn'); if (b) { b.hidden = false; b.addEventListener('click', e => { e.stopPropagation(); nextView(); }); } });
    // the grid button goes on to Game Hub's next view (the CD rack, then the classic grid, then back to this shelf); without the app it opens the grid of covers
    function nextView() { try { if (window.PulseHost && window.PulseHost.ghRun) { window.PulseHost.ghRun('nextView'); return; } } catch (e) {} open(); }
    window.__pulseOpenGrid = nextView;
    // Back closes it first
    window.__pulseBackGrid = () => { if (box.classList.contains('on')) { close(); return true; } return false; };
  })();
  // Settings → Game Hub → Library → Select games: every game in a list with a switch; off = hidden from every shelf (the same hiding as Details → Hide from shelf)
  (function () {
    const st = document.createElement('style');
    st.textContent = '#pulseSel{position:fixed;inset:0;z-index:2147483100;background:#07090d;color:#e9edf5;display:none;flex-direction:column;font:15px system-ui,sans-serif}#pulseSel.on{display:flex}#pulseSel .sh{display:flex;align-items:center;gap:8px;padding:max(12px,env(safe-area-inset-top)) 14px 10px;border-bottom:1px solid #1c2230}#pulseSel .sh b{font-size:18px;flex:1}#pulseSel .sh button{background:#1b2030;color:#e9edf5;border:1px solid #39404d;border-radius:10px;padding:8px 12px;font:inherit}#pulseSel .sb{flex:1;overflow:auto;padding:6px 14px 24px}#pulseSel h3{font-size:12px;letter-spacing:.08em;text-transform:uppercase;color:#8d97ab;margin:16px 0 6px}#pulseSel label{display:flex;align-items:center;gap:12px;padding:10px 4px;border-bottom:1px solid #141a26}#pulseSel label span{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}#pulseSel input{width:22px;height:22px;accent-color:#4cc2ff}';
    document.head.appendChild(st);
    const box = document.createElement('div'); box.id = 'pulseSel';
    box.innerHTML = '<div class="sh"><b>Select games</b><button class="all" type="button">All</button><button class="none" type="button">None</button><button class="x" type="button" aria-label="Close">&#x2715;</button></div><div class="sb"></div>';
    const add = () => document.body.appendChild(box);
    if (document.body) add(); else document.addEventListener('DOMContentLoaded', add);
    ['pointerdown', 'click', 'keydown'].forEach(t => box.addEventListener(t, e => e.stopPropagation()));
    const close = () => box.classList.remove('on');
    box.querySelector('.x').onclick = close;
    const hiddenIds = () => { try { const c = window.Shelf && Shelf.config && Shelf.config(); const h = c && c.config && c.config.ui && c.config.ui.hidden; return new Set(Array.isArray(h) ? h.map(String) : []); } catch (e) { return new Set(); } };
    let rows = [];
    async function setAll(on) { for (const r of rows) { if (r.cb.checked !== on) { r.cb.checked = on; try { await Shelf.setHidden(r.id, !on); } catch (e) {} } } }
    box.querySelector('.all').onclick = () => setAll(true);
    box.querySelector('.none').onclick = () => setAll(false);
    window.__pulseSelectGames = () => {
      const body = box.querySelector('.sb'); body.innerHTML = ''; rows = [];
      const hid = hiddenIds(), phone = [], hiddenG = [];
      list().forEach(g => { if (/^(mega|html):/.test(g.pkg)) return; (g.hidden ? hiddenG : phone).push(g); });
      const known = new Set(phone.concat(hiddenG).map(g => g.pkg));
      // the games first, then the hidden ones (also the ones hidden outside Pulse), then every other app (a switch on puts it in the library)
      let hApps = [], other = [];
      try { hApps = JSON.parse(H.hiddenApps()); } catch (e) {}
      try { other = JSON.parse(H.otherApps()); } catch (e) {}
      hApps.forEach(a => { if (!known.has(a.pkg)) hiddenG.push({ pkg: a.pkg, name: a.name, hidden: true, outside: true }); });
      const groups = [['Games on this phone', phone, false], ['Hidden games', hiddenG, false], ['Other apps', other.map(a => ({ pkg: a.pkg, name: a.name, on: a.on })), true]];
      groups.forEach(([name, items, isApp]) => {
        if (!items.length) return;
        const h = document.createElement('h3'); h.textContent = name + ' · ' + items.length; body.appendChild(h);
        items.sort((a, b) => String(a.name).localeCompare(String(b.name))).forEach(g => {
          const id = 'app-' + g.pkg, l = document.createElement('label'), cb = document.createElement('input'), s = document.createElement('span');
          cb.type = 'checkbox'; s.textContent = g.name || g.pkg;
          if (isApp) { cb.checked = !!g.on; cb.onchange = () => { try { H.setCustomApp(g.pkg, cb.checked); } catch (e) {} }; l.append(cb, s); body.appendChild(l); return; }
          cb.checked = !hid.has(id);
          cb.onchange = () => { try { Shelf.setHidden(id, !cb.checked); } catch (e) {} };
          l.append(cb, s); body.appendChild(l); rows.push({ id, cb });
        });
      });
      box.classList.add('on'); body.scrollTop = 0;
    };
    window.__pulseSelBack = () => { if (box.classList.contains('on')) { close(); return true; } return false; };
  })();
  // "Find a cover": the covers the internet has for the game (Steam's, and SteamGridDB's with a key), in the shelf's own look; a tap makes one the game's cover.
  // The name can be typed again when the game is listed under another one.
  api.coverPick = g => {
    if (!g || !H.coverSearch) return;
    let box = document.getElementById('pulseCovers'); if (box) box.remove();
    box = document.createElement('div'); box.id = 'pulseCovers';
    box.style.cssText = 'position:fixed;inset:0;z-index:9000;background:rgba(4,6,10,.94);display:flex;flex-direction:column;padding:max(14px,env(safe-area-inset-top)) 14px 14px;font-family:Lexend,system-ui,sans-serif;color:#fff';
    box.innerHTML = '<div style="display:flex;gap:8px;align-items:center;margin-bottom:12px"><input id="pcQ" type="text" style="flex:1;min-width:0;height:44px;border-radius:12px;border:1px solid #39404d;background:#12151b;color:#fff;padding:0 14px;font:inherit;font-size:16px"><button id="pcGo" type="button" class="btn" style="height:44px;padding:0 16px">Search</button><button id="pcX" type="button" class="btn" style="height:44px;padding:0 16px">Close</button></div><div id="pcNote" style="opacity:.7;font-size:14px;margin-bottom:8px"></div><div id="pcGrid" style="flex:1;overflow:auto;display:grid;grid-template-columns:repeat(auto-fill,minmax(108px,1fr));gap:10px;align-content:start"></div>';
    document.body.appendChild(box);
    const q = box.querySelector('#pcQ'), grid = box.querySelector('#pcGrid'), note = box.querySelector('#pcNote');
    const close = () => { box.remove(); window.__pulseCovers = null; };
    const go = () => { grid.innerHTML = ''; grid.style.opacity = ''; note.textContent = 'Searching…'; H.coverSearch(String(g.appId), q.value.trim()); };
    q.value = g.title || '';
    box.querySelector('#pcX').onclick = close; box.querySelector('#pcGo').onclick = go;
    q.addEventListener('keydown', e => { e.stopPropagation(); if (e.key === 'Enter') go(); }); q.addEventListener('keyup', e => e.stopPropagation());
    box.addEventListener('pointerdown', e => e.stopPropagation()); box.addEventListener('click', e => e.stopPropagation());
    window.__pulseCoverFail = () => { note.textContent = 'That picture could not be downloaded'; grid.style.opacity = ''; };
    window.__pulseCovers = (pkg, list) => {
      if (String(pkg) !== String(g.appId) || !document.body.contains(box)) return;
      grid.innerHTML = ''; let shown = 0; note.textContent = list.length ? '' : 'Nothing found';
      list.forEach(it => {
        const b = document.createElement('button'); b.type = 'button';
        b.style.cssText = 'padding:0;border:0;background:#12151b;border-radius:10px;overflow:hidden;aspect-ratio:2/3;position:relative';
        const im = new Image(); im.loading = 'lazy'; im.alt = it.n || ''; im.style.cssText = 'width:100%;height:100%;object-fit:cover;display:block';
        im.onerror = () => { b.remove(); if (!--shown) note.textContent = 'Nothing found'; };
        im.src = it.t || it.u; b.appendChild(im);
        b.onclick = () => { note.textContent = 'Saving…'; grid.style.opacity = '.4'; H.coverSet(String(g.appId), it.u); };
        grid.appendChild(b); shown++;
      });
    };
    go();
  };
  document.addEventListener('click', e => { const b = e.target.closest && e.target.closest('#dCover'); if (b && window.__pulseCur) api.coverPick(window.__pulseCur); }, true);
  document.addEventListener('click', e => { const b = e.target.closest && e.target.closest('#dPulse'); if (b && window.__pulseCur) api.pulseDetails(window.__pulseCur.appId); }, true);
  // Back (Android's back button): on the bare shelf Pulse leaves it; on any other screen (details, a case in hand, a menu, a list) the page goes one step back
  window.__pulseBack = () => {
    if (window.__pulseSelBack && window.__pulseSelBack()) return;
    if (window.__pulseBackGrid && window.__pulseBackGrid()) return;
    const T = window.BS_TOUCH;
    if (!T || !T.screen || T.screen() === 'shelf') { H.back(); return; }
    T.back();
  };
  const onExit = api.onExited;
  api.onExited = fn => { window.__bsExit = fn; return onExit ? onExit(fn) : () => {}; };
})();
