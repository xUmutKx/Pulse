'use strict';
/* Settings, the save taken out and put back in, and a gamepad. */
const Options=(()=>{
const D={music:1,shake:1,nums:1,lite:0};for(const k in D)if(opt[k]===undefined)opt[k]=D[k];
const apply=()=>{SND.set(!!opt.sound);SND.setMusic(!!opt.music);G.lite=opt.lite?1:0};
const NM={sound:['Sound','Ses'],music:['Music','Müzik'],shake:['Screen shake','Ekran sarsıntısı'],nums:['Damage numbers','Hasar sayıları'],lite:['Lighter graphics','Hafif grafik']};
Skin.def('sw1',x=>{ART.pc(x,'M8 20H56Q62 32 56 44H8Q2 32 8 20Z','#c3202f',{ow:3,cast:3,box:[0,0,64,64]});ART.pc(x,ART.el(45,32,13),'#f3e6ca',{ow:3,cast:2,box:[0,0,64,64]})});
Skin.def('sw0',x=>{ART.pc(x,'M8 20H56Q62 32 56 44H8Q2 32 8 20Z','#3a2c40',{ow:3,cast:3,box:[0,0,64,64]});ART.pc(x,ART.el(19,32,13),'#c08fce',{ow:3,cast:2,box:[0,0,64,64]})});
function sheet_(back){sheet(t('Settings','Ayarlar'),Object.keys(NM).map(k=>`<button class="it sett" data-k="s" data-v="${k}"><div><b>${T(NM[k])}</b></div>${img(opt[k]?'@sw1':'@sw0')}</button>`).join(''),{s:k=>{opt[k]=opt[k]?0:1;saveOpt();apply();sheet_(back)},w:()=>saveSheet(()=>sheet_(back)),b:back},`<button class="btn" data-k="w">${t('Save file','Kayıt')}</button><button class="btn go" data-k="b">${t('Back','Geri')}</button>`)}
const HEAD='KARAKOC1:';
const enc=s=>HEAD+btoa(unescape(encodeURIComponent(s))),dec=s=>{s=s.trim();if(!s.startsWith(HEAD))return null;try{const j=decodeURIComponent(escape(atob(s.slice(HEAD.length).replace(/\s+/g,''))));const o=JSON.parse(j);return o&&o.v===1&&Array.isArray(o.fol)&&o.res&&o.flags?o:null}catch(e){return null}};
function saveSheet(back){save();const raw=localStorage.getItem(KEY),old=localStorage.getItem(KEY+'.before')||localStorage.getItem(KEY+'.old');
  sheet(t('Save file','Kayıt'),`<textarea id="sv" spellcheck="false" autocomplete="off">${raw&&S.flags.intro?enc(raw):''}</textarea><p id="sm" class="dim"></p>`,{c:()=>{const e=$('sv');e.select();let ok=false;try{ok=document.execCommand('copy')}catch(_){}if(!ok&&navigator.clipboard)navigator.clipboard.writeText(e.value).catch(()=>{});$('sm').textContent=t('Copied','Kopyalandı')},n:()=>{$('sv').value='';$('sv').focus()},
    l:async()=>{const o=dec($('sv').value);if(!o){$('sm').textContent=t('This is not a camp I know.','Bu tanıdığım bir oba değil.');SND.play('bad');return}shut();const y=await ask(t('Take this camp?','Bu obayı al?'),`<p>${t('Day','Gün')} ${o.day} · ${o.fol.length} ${t('souls','can')}</p><p class="dim">${t('The present one is kept aside.','Şimdiki oba kenarda saklanır.')}</p>`,[{k:1,n:t('Take it','Al'),go:1},{k:0,n:t('Cancel','Vazgeç')}]);if(!y){saveSheet(back);return}if(raw)localStorage.setItem(KEY+'.before',raw);localStorage.setItem(KEY,JSON.stringify(o));S=null;Main.title()},
    o:()=>{$('sv').value=enc(old);$('sm').textContent=''},b:back},`<button class="btn" data-k="c">${t('Copy','Kopyala')}</button><button class="btn" data-k="n">${t('Empty','Boşalt')}</button>${old?`<button class="btn" data-k="o">${t('The one before','Önceki')}</button>`:''}<button class="btn go" data-k="l">${t('Load','Yükle')}</button><button class="btn" data-k="b">${t('Back','Geri')}</button>`)}
// a pad: stick to walk, A act or cut, X or RB curse or build, B dodge or herd, Y the heavy blow, Start stops
const was=[];let gx=0,gy=0,foc=0;
function pad(){const gp=navigator.getGamepads&&[...navigator.getGamepads()].find(p=>p&&p.connected);if(!gp){if(gx||gy){gx=gy=0;In.gx=In.gy=0}return}const b=i=>gp.buttons[i]&&gp.buttons[i].pressed,hit=i=>{const v=b(i),o=was[i];was[i]=v;return v&&!o};let x=gp.axes[0]||0,y=gp.axes[1]||0;if(Math.hypot(x,y)<.22)x=y=0;if(b(14))x=-1;if(b(15))x=1;if(b(12))y=-1;if(b(13))y=1;gx=x;gy=y;In.gx=x;In.gy=y;
  if(hit(9)){SND.init();window.back();return}
  if(busy){const l=[...veil.querySelectorAll('button:not(:disabled)')];const mv=(hit(15)||hit(13)||stickStep(1)?1:0)-(hit(14)||hit(12)||stickStep(-1)?1:0);if(mv&&l.length){foc=(foc+mv+l.length)%l.length}if(foc>=l.length)foc=0;l.forEach((e,i)=>e.classList.toggle('foc',i===foc));if(l[foc]&&mv)l[foc].scrollIntoView({block:'nearest'});if(hit(0)&&l[foc])l[foc].click();if(hit(1))window.back();return}
  [[0,0],[2,1],[5,1],[1,2],[3,3]].forEach(([g,i])=>{if(hit(g)){SND.init();In.hit[i]=1}});In.b[0]=b(0)||0;In.gp=1}
let stT=0;function stickStep(s){const v=Math.abs(gx)>Math.abs(gy)?gx:gy;if(Math.sign(v)!==s||Math.abs(v)<.6)return false;const n=performance.now();if(n-stT<230)return false;stT=n;return true}
return{apply,sheet:sheet_,saveSheet,pad,enc,dec}
})();
