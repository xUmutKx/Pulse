/* Lüfer: the save, the story, the talking heads and small things everybody uses. */
const KEY='pulse.lufer';
let S=null;const OPT={sound:1};
try{Object.assign(OPT,JSON.parse(localStorage.getItem(KEY+'.opt')||'{}'))}catch(e){}
const saveOpt=()=>{try{localStorage.setItem(KEY+'.opt',JSON.stringify(OPT))}catch(e){}};
const save=()=>{if(!S)return;try{localStorage.setItem(KEY,JSON.stringify(S))}catch(e){}};
/* an older save is read into today's shape, so nothing is lost and nothing is missing */
const load=()=>{try{const s=JSON.parse(localStorage.getItem(KEY)||'null');if(!s||s.v!==1)return null;const f=fresh(),o=Object.assign(f,s);for(const k of['gear','mats','stats','veg','ammo','items'])o[k]=Object.assign(fresh()[k],s[k]);if(s.engine==null){o.engine=[0,0,1,2,2,3,4][Math.min(6,o.done?6:o.ch)];o.fuel=6;if(o.engine>=2)o.gear.lamp=Math.max(o.gear.lamp,o.engine>=3?3:2)}return o}catch(e){return null}};
// a save that cannot be read is set aside, never written over
try{const r=localStorage.getItem(KEY);if(r){let ok=false;try{ok=JSON.parse(r).v===1}catch(e){}if(!ok)localStorage.setItem(KEY+'.old',r)}}catch(e){}
const fresh=()=>({v:1,day:1,phase:'morning',ch:0,step:-1,prog:[],coin:200,fame:0,done:0,
  gear:{tank:1,suit:1,gun:1,net:1,bag:1,fins:1,lamp:1},mats:{brass:1,rope:1,cloth:2,plank:0,pearl:0,weed:0},
  stock:{istavrit:4,midye:3},veg:{maydanoz:3,sogan:3,domates:2,biber:1},plots:[null,null,null,null],
  furn:[['t2',2,3],['t2',8,3],['t2',5,5],['plant',0,1],['lampf',11,7]],own:{},floor:'plank',wall:'lime',skins:['plank','lime'],crew:[],mast:{},book:{},photo:{},tabs:[0,0,0,0,0,0,0],giants:{},farm:[],menu:[],news:'none',wish:null,seen:{},stats:{caught:0,served:0,earned:0},
  ammo:{shock:4},items:{bait:2},tip:'std',weapons:['hand'],weapon:'hand',engine:0,scooter:0,fuel:3,feed:4,bones:0,compost:0,pens:[],penlv:0,penmore:0,jobs:{},watered:0,hour:'g',rec:{},gold:{},friends:{},found:{},orders:[],ordersDay:0,letters:0,xp:{}});

const $=id=>document.getElementById(id);
const hud=$('hud'),veil=$('veil'),dlg=$('dlg'),toastBox=$('toast'),ov=$('o'),ox=ov.getContext('2d');
const rnd=(a,b)=>a+Math.random()*(b-a),clamp=(v,a,b)=>v<a?a:v>b?b:v,lerp=(a,b,k)=>a+(b-a)*k,pick=a=>a[Math.random()*a.length|0],smooth=k=>{k=clamp(k,0,1);return k*k*(3-2*k)};
const gear=k=>GEAR[k].v[S.gear[k]-1];
const stars=()=>RANKS.filter(v=>S.fame>=v).length;
const skinOf=(kind,id)=>SKIN[kind].find(x=>x[0]===id)||SKIN[kind][0];
const charm=()=>S.furn.reduce((a,f)=>a+FU[f[0]].c,0)+skinOf('floor',S.floor)[2]+skinOf('wall',S.wall)[2]+(perk('feride',2)?25:0);
function toast(msg,ms=2600){if([...toastBox.children].some(c=>c.dataset.m===msg))return;const d=document.createElement('div');d.textContent=msg;d.dataset.m=msg;toastBox.appendChild(d);while(toastBox.children.length>3)toastBox.firstChild.remove();setTimeout(()=>d.remove(),ms)}
const pimg=(key,make,h)=>'<img src="'+url(key,make)+'" style="height:'+h+'px" alt="">';
const fishImg=(f,h=34)=>'<img src="'+url('F'+f.id,()=>fishPix(f,0).trim())+'" style="width:'+Math.round(Math.min(58,Math.max(34,f.l*2)))+'px;max-height:'+Math.round(h*1.4)+'px;object-fit:contain" alt="">';
const thingImg=(k,h=26,a)=>pimg('T'+k+(a??''),()=>THING[k](a),h);
const dishImg=(d,h=34)=>pimg('D'+d.id,()=>{const f=FISH.find(f=>fits(d,f))||FI.istavrit;return dishPix(d.k,f.c[0],f.c[1])},h);

/* ---------- talking ---------- */
const talkQ=[];let talking=null;
function catHead(){const p=new P(84,82),c=0xd98a3a,d=0xf6e8d0;p.cap(30,80,16,54,80,16,c);p.ell(42,46,22,19,c);p.poly([[22,38],[24,14],[38,30]],c,.55);p.poly([[62,38],[60,14],[46,30]],c,.45);p.poly([[25,33],[26,20],[33,29]],0xe8a0a0,.6);p.poly([[59,33],[58,20],[51,29]],0xe8a0a0,.5);p.ell(42,55,12,8,d);for(const x of[33,52]){p.ell(x,43,5,5,0xf0e070);p.ell(x,43,1.6,4.2,0x14121a)}p.ell(42,51,2.6,2,0xc86a6a);p.ln(42,53,42,57,0x5a2a20);p.ln(42,57,38,59,0x5a2a20);p.ln(42,57,46,59,0x5a2a20);for(const s of[-1,1]){p.ln(42+s*8,54,42+s*26,50,0xf8f4ea);p.ln(42+s*8,57,42+s*26,58,0xf8f4ea)}for(const y of[28,32])p.ln(38,y,46,y,0x9a5a22);return p.outline(.35)}
function talk(lines,done){talkQ.push({lines,i:0,done});if(!talking)nextTalk()}
function nextTalk(){talking=talkQ.shift()||null;if(!talking){dlg.hidden=true;return}showLine()}
function showLine(){const q=talking,l=q.lines[q.i],who=l[0],mood=l[1],text=l.length>3?t(l[2],l[3]):l[2];
  clearInterval(q.tm);dlg.hidden=false;const name=who==='tablet'?t('Tablet','Tablet'):NAMES[who]||who;
  dlg.innerHTML='<button class="skip" data-d="skip">'+t('Skip','Geç')+' {skip}</button><div class="box p">'+(who==='tablet'?'<img class="pic" src="'+url('Ttablet',()=>THING.tablet())+'">':'<canvas width="84" height="82"></canvas>')+'<div><b>'+name+'</b><p></p></div></div>';
  const cv=dlg.querySelector('canvas'),para=dlg.querySelector('p');let n=0,k=0;q.full=false;
  const draw=open=>{if(!cv)return;const x=cv.getContext('2d');x.clearRect(0,0,84,82);const p=who==='cat'?catHead():bust(LOOK[who],mood,open,k%40>37);x.putImageData(new ImageData(new Uint8ClampedArray(p.d),p.w,p.h),0,0)};
  draw(0);q.tm=setInterval(()=>{k++;if(n<text.length){n+=2;para.textContent=text.slice(0,n);if(k%2===0)draw(n<text.length?(k/2%2?1:2):0);if(k%3===0)A.play('talk',who==='nur'||who==='defne'?1.7:who==='cevat'?.8:1.1)}else{if(!q.full){q.full=true;draw(0)}if(k%40>36||k%40===0)draw(0)}},33);
  q.text=text;q.para=para}
function advance(){const q=talking;if(!q)return;if(q.para.textContent.length<q.text.length){q.para.textContent=q.text;q.full=true;clearInterval(q.tm);return}clearInterval(q.tm);q.i++;A.play('page');if(q.i<q.lines.length)showLine();else{talking=null;const d=q.done;nextTalk();if(d)d()}}
function skipTalk(){const q=talking;if(!q)return;clearInterval(q.tm);talking=null;const d=q.done;nextTalk();if(d)d()}
dlg.addEventListener('click',e=>{e.stopPropagation();if(e.target.closest('[data-d=skip]'))skipTalk();else advance()});

/* ---------- the story ---------- */
const stepGoals=()=>S.ch<7&&S.step>=0&&S.step<3?CH[S.ch][['goals','goals2','goals3'][S.step]]:[];
function goalVal(g,i){const k=g[0],w=g[1];if(k==='tab')return S.tabs[w];if(k==='rank')return stars();if(k==='giant')return S.giants[w]?1:0;if(k==='suit')return S.gear.suit;return S.prog[i]||0}
const goalMet=(g,i)=>goalVal(g,i)>=g[2];
function bump(kind,what,n=1){stepGoals().forEach((g,i)=>{if(g[0]===kind&&(g[1]==='*'||g[1]===what)){const was=goalMet(g,i);S.prog[i]=(S.prog[i]||0)+n;if(!was&&goalMet(g,i))toast('{ok} '+goalText(g))}})}
function goalText(g){const k=g[0],w=g[1];if(k==='fish')return w==='*'?t('Catch fish','Balık tut'):t('Catch: ','Tut: ')+FI[w].n;if(k==='dish')return w==='*'?t('Serve plates','Tabak sun'):t('Serve: ','Sun: ')+DI[w].n;if(k==='tab')return t('Tablets: ','Tabletler: ')+SPOTS[w].n;if(k==='giant')return t('Great one: ','Dev: ')+SPOTS.find(s=>s.giant===w).n;if(k==='rank')return t('Stars for the house','Lokantaya yıldız');if(k==='shot')return t('Take photos','Fotoğraf çek');if(k==='guests')return t('Feed guests','Müşteri doyur');return k}
const goalLine=(g,i)=>goalText(g)+' '+Math.min(goalVal(g,i),g[2])+'/'+g[2];
const goalsHTML=()=>stepGoals().map((g,i)=>'<span class="'+(goalMet(g,i)?'ok':'')+'">'+(goalMet(g,i)?'{ok} ':'• ')+goalLine(g,i)+'</span>').join('')||'<span>'+(S.done?t('Open water: fish, cook, decorate','Serbest: tut, pişir, döşe'):'')+'</span>';
const giantWanted=spot=>stepGoals().some(g=>g[0]==='giant'&&g[1]===SPOTS[spot].giant)&&!S.giants[SPOTS[spot].giant];
/* plays whatever the story has to say now, then goes on */
function checkStory(then){
  if(S.ch>=7){then&&then();return}
  if(S.step<0){S.step=0;S.prog=[];save();talk(CH[S.ch].start,()=>{toast(t('Chapter ','Bölüm ')+(S.ch+1)+': '+CH[S.ch].n);then&&then()});return}
  const g=stepGoals();if(!g.every(goalMet)){then&&then();return}
  const st=S.step,c=S.ch;const lines=CH[c][['a','b','end'][st]];S.step++;S.prog=[];
  if(st===2){S.ch++;S.step=-1;const prize=250*(c+1);S.coin+=prize;S.mats.brass+=2;S.mats.cloth+=2;S.mats.rope+=2;if(S.ch>=7)S.done=1;save();A.play('up');
    talk(lines,()=>{toast('+'+prize+' {coin}');if(S.done)endCard(then);else then&&then()});return}
  save();talk(lines,()=>checkStory(then))}

/* ---------- fish in the larder ---------- */
const stockFor=d=>FISH.reduce((a,f)=>a+(fits(d,f)?S.stock[f.id]||0:0),0);
const vegFor=d=>Object.entries(d.v).reduce((a,[k,n])=>Math.min(a,Math.floor((S.veg[k]||0)/n)),99);
const servings=d=>Math.min(stockFor(d),vegFor(d));
function takeServing(d){if(servings(d)<1)return null;let best=null;for(const f of FISH)if(fits(d,f)&&S.stock[f.id]>0&&(!best||S.stock[f.id]>S.stock[best.id]))best=f;S.stock[best.id]--;if(!S.stock[best.id])delete S.stock[best.id];for(const[k,n]of Object.entries(d.v))S.veg[k]-=n;return best}
const stockCount=()=>Object.values(S.stock).reduce((a,b)=>a+b,0);
