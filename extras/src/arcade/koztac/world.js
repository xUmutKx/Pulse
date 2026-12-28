'use strict';
/* The Ember Crown: walking about. The eye over the shoulder, the places one goes through on foot, the camp, the talks with a die in them. */
const veil=$('veil'),top0=$('top'),bot=$('bot'),logEl=$('log');

// ---------------------------------------------------------------- what comes of a talk
const flag=k=>G.flags[k];
/** "a&!b&gold>40&has:tekin": every part of it must hold. */
function cond(s){if(!s)return true;return s.split('&').every(q=>{const no=q[0]==='!';if(no)q=q.slice(1);let v;if(q.startsWith('gold>'))v=G.gold>=+q.slice(5);else if(q.startsWith('has:'))v=G.party.includes(q.slice(4));else v=!!G.flags[q];return no?!v:v})}
const bondOf=id=>hero(id).bond??25;
function bond(id,n){if(id==='sen'||!Kit.CAST[id]||!roster().includes(id))return;const h=hero(id),o=h.bond??25;h.bond=clamp(o+n,0,100);if(Math.abs(n)<1)return;toast(svg('heart',n>0?'blood':'phys')+L(NAMES[id])+(n>0?t(' approves',' beğendi'):t(' disapproves',' beğenmedi')),n>0?'g':'b');for(const m of[50,85])if(o<m&&h.bond>=m)toast(svg('heart','blood')+L(NAMES[id])+(m===50?t(' wants to talk at camp',' kampta konuşmak istiyor'):t(': the bond is whole',': gönül bağı tamam')),'y')}
function judge(tag){if(!tag)return;for(const id of G.party){const c=Kit.CAST[id];if(!c||id==='sen')continue;if((c.like||[]).includes(tag))bond(id,3);else if((c.hate||[]).includes(tag))bond(id,-4)}}
function gainXp(n){const o=level();G.xp+=Math.round(n);if(level()>o){SND.win();toast(t('Level ','Seviye ')+level()+'!','y')}}
const goldUp=()=>1+Math.min(.6,G.party.reduce((a,id)=>a+(R0.hero(build(id)).f.gold||0),0)/100);
/** Does what a talk says; gives back what must happen next: a fight, the smith, the pedlar. */
function reward(f){if(!f)return null;if(f.once){if(G.flags['o_'+f.once])return null;G.flags['o_'+f.once]=1}
  if(f.xp){gainXp(f.xp);toast('+'+f.xp+t(' experience',' tecrübe'))}if(f.gold){G.gold=Math.max(0,G.gold+f.gold);toast((f.gold>0?'+':'')+f.gold+t(' gold',' altın'));SND.chest()}
  if(f.dust){G.dust+=f.dust;toast('+'+f.dust+t(' ember dust',' köz tozu'))}if(f.insp){G.insp=Math.min(5,G.insp+f.insp);toast(svg('spark','light')+t('A spark: one failed throw may be rolled again','Bir kıvılcım: tutmayan bir zar yeniden atılabilir'),'y')}
  if(f.item){give(f.item);toast('+ '+gname(f.item),'y');SND.chest()}if(f.bag){if(typeof f.bag==='string')f.bag={[f.bag]:1};for(const k in f.bag){G.bag[k]=(G.bag[k]||0)+f.bag[k];toast('+ '+gname(k)+(f.bag[k]>1?' ×'+f.bag[k]:''))}}
  if(f.flag)Object.assign(G.flags,f.flag);if(f.join)join(f.join);if(f.bond)for(const k in f.bond)bond(k,f.bond[k]);if(f.tag)judge(f.tag);save();
  return f.fight||f.smith||f.shop?f:null}
function join(id){if(G.flags['j_'+id]||G.join.includes(id)){G.flags['j_'+id]=1;return}G.flags['j_'+id]=1;G.join.push(id);hero(id);if(G.party.length<4)G.party.push(id);SND.win();toast(L(NAMES[id])+t(' joins you',' aranıza katıldı'),'y');save()}

// ---------------------------------------------------------------- a throw of the die in a talk
const ABN={str:['Strength','Güç'],dex:['Deftness','El çabukluğu'],con:['Hardiness','Dayanıklılık'],int:['Lore','Bilgi'],wis:['Insight','Sezgi'],cha:['Persuasion','Dil']};
function skillOf(id,k){const b=build(id),u=R0.hero(b),q=(b.eq||[]).map(R0.item).filter(Boolean).concat((b.ps||[]).map(p=>R0.PS[p]).filter(Boolean));return u.s[k]+(u.m===k?2:0)+(level()/3|0)+q.reduce((a,i)=>a+(i.ck&&i.ck[k]||0),0)}
const bestAt=k=>G.party.map(id=>[id,skillOf(id,k)]).sort((a,b)=>b[1]-a[1])[0];
const odds=(m,dc)=>clamp((21+m-dc)/20,.05,.95);
let die=null;// the one that rolls just now
const throwDie=(n,o={})=>{die={n,t:0,d:1.15,ax:V3.norm([any(-1,1),any(-1,1),any(-1,1)]),...o};SND.dice()};
function rollCheck(k,dc,then){const[id,m]=bestAt(k);let n=0;
  const go=()=>{n=1+(Math.random()*20|0);const ok=n===20||n>1&&n+m>=dc;panel('<div class="pap roll"><small>'+L(NAMES[id]||[G.me?.name,G.me?.name])+' · '+L(ABN[k])+'</small><h2>'+t('Difficulty ','Zorluk ')+dc+'</h2><div class="gap"></div></div>',{},true);throwDie(n,{big:1,txt:'',ok});
    setTimeout(()=>{ok?SND.buff():SND.lose();if(ok)gainXp(8+dc);const s=n+' + '+m+' = '+(n+m);panel('<div class="pap roll"><small>'+L(NAMES[id]||[G.me?.name,G.me?.name])+' · '+L(ABN[k])+'</small><h2 class="'+(ok?'ok':'no')+'">'+(n===20?t('Natural twenty!','Zar yirmi!'):n===1?t('A one...','Bir geldi...'):ok?t('Done','Oldu'):t('Failed','Olmadı'))+'</h2><p>'+s+' / '+dc+'</p><div class="gap"></div><div class="row">'+(!ok&&G.insp>0?'<button class="btn" data-k="re">'+svg('spark','light')+t('Spend a spark','Kıvılcım harca')+' ('+G.insp+')</button>':'')+'<button class="btn go" data-k="on">'+t('Go on','Devam')+'</button></div></div>',{re:()=>{G.insp--;save();go()},on:()=>{die=null;shut();then(ok)}},true)},TEST?30:1250)};go()}

// ---------------------------------------------------------------- a talk
/** Runs a scene of tale2.js or folk.js; [done] gets what must happen next, or null. */
function scene(D,done,start='a'){let last=null;
  const end=f=>{speaker=null;shut();done(f)};
  scene.at=null;const go=n=>{const q=D[n];if(!q)return end(null);scene.at=n;const l=lines4(q.l||[]).map(a=>[a[0],a[1],a[2]]);let i=0;
    const after=()=>{const f=reward(q.fx);if(f)return end(f);if(q.o)opts(q);else if(q.to)go(q.to);else end(null)};
    const show=()=>{if(i>=l.length)return after();const[w,en,tr]=l[i];speaker=w||null;last=l[i];if(i===l.length-1&&q.o&&!q.fx)return after();panel(sayBox(w,TR?tr:en,'<div class="row"><button class="btn go" data-k="next">'+svg('next')+'</button></div>'),{next:()=>{i++;show()}},true);veil.onclick=()=>{wake();i++;show()}};show()};
  const opts=q=>{const l=q.o.map((o,i)=>[o,i]).filter(([o])=>cond(o[2].if));const w=last?last[0]:'';
    panel(sayBox(w,last?(TR?last[2]:last[1]):'','<div class="opts">'+l.map(([o,i])=>{let s='';if(o[2].ck){const[k,dc]=o[2].ck,b=bestAt(k);s='<i style="background-image:url('+face(b[0])+')"></i><em>'+L(ABN[k])+' '+dc+' · '+Math.round(odds(b[1],dc)*100)+'%</em>'}return'<button class="opt" data-k="o" data-v="'+i+'">'+s+'<span>'+(TR?o[1]:o[0])+'</span></button>'}).join('')+'</div>'),{o:v=>{const o=q.o[+v],a=o[2];judge(a.tag);const nx=k=>{const f=reward(a.fx);if(f)return end(f);k?go(k):end(null)};if(a.ck)rollCheck(...a.ck,ok=>nx(ok?a.to:a.no));else nx(a.to)}},true)};
  go(start)}
const sayBox=(w,s,x)=>'<div id="talk" class="pap'+(w?'':' tale')+'">'+(w?'<div class="hd"><i style="background-image:url('+face(w)+')"></i><b>'+L(nameOf(w))+'</b></div>':'')+(s?'<p>'+s+'</p>':'')+x+'</div>';
const nameOf=w=>w==='sen'&&G&&G.me?[G.me.name,G.me.name]:NAMES[w]||WHO[w]||[w,w];

// ---------------------------------------------------------------- small words at the edge
let toastEl=null;
function toast(s,c=''){if(!toastEl){toastEl=$('toast')}const d=document.createElement('div');d.className='p '+c;d.innerHTML='<span>'+s+'</span>';toastEl.append(d);while(toastEl.children.length>5)toastEl.firstChild.remove();setTimeout(()=>d.remove(),3600)}

// ---------------------------------------------------------------- faces, painted once from the figures
const FACES={},faceQ=[];
/** The face of [k], or a stand-in until it is painted: one is painted in a frame, so that nothing waits. */
function face(k){if(k==='sen'&&!(G&&G.me))k='defne';if(FACES[k])return FACES[k];if(!(k in Mini.M))return'';if(!faceQ.includes(k))faceQ.push(k);return'data:image/gif;base64,R0lGODlhAQABAAAAACH5BAEKAAEALAAAAAABAAEAAAICTAEAOw==#f_'+k+'_'}
function faceOne(){const k=faceQ.shift();if(!FACES[k]){if(k==='sen'&&!(G&&G.me))return;paintFace(k)}for(const e of document.querySelectorAll('[style*="#f_'+k+'_"]'))e.style.backgroundImage='url('+FACES[k]+')'}
function paintFace(k){const g=Mini.mesh(k),S=112,d=Mini.M[k];const man=Mini.body(k)===2,big=!man,hy=man?g.h*(/helm:'hat'|W.staff|w:'staff'|fork|spear|halberd|great|horns/.test(String(d))?.80:.90):g.h*.62;
  let head=null;if(man&&Mini.heads[k])head=Mini.heads[k];const y=head?head[1]:hy,x=head?head[0]:0,r=head?head[2]:man?g.h*.17:Math.max(g.h*.5,g.r*.62),z=6*r+1,save0=[G3.w,G3.h];
  const c={x:x+z*.36,y:y+r*.35,z:(head?head[3]:0)+z*.93,yaw:.37,pitch:-.05,fov:.36,near:.1};void save0;G3.begin(c,{sun:[.6,.7,.8],sunC:0xffe4c0,power:2.5,sky:[0x1c4a9a,0x3a80b8,0x0c1c50],amb:[0xa0a8c8,0x6a4c36],ambK:1.15,fog:[0x201008,.0001],far:60,shade:3,at:[0,.5,0],time:0,lights:[[-1.5,y+.6,-1,5,0xff8a40,1.6]]});G3.put(g,0,0,0);G3.end({tilt:[.5,1,1,0],dark:.35,bloom:.4});
  const q=document.createElement('canvas');q.width=q.height=S;const as=innerWidth/innerHeight,fv=c.fov*(as<1?1.18:1),px=r*1.25/(Math.tan(fv/2)*z)*G3.h/2,X2=q.getContext('2d');X2.drawImage(cv,G3.w/2-px,G3.h/2-px,px*2,px*2,0,0,S,S);void big;return FACES[k]=q.toDataURL('image/jpeg',.86)}

// ---------------------------------------------------------------- the eye over the shoulder
const sh={yaw:0,pitch:-.2,dist:3.6,x:0,y:0,z:0,cut:null,k:1};
const fwd=(y,p=0)=>[-Math.sin(y)*Math.cos(p),Math.sin(p),-Math.cos(y)*Math.cos(p)];
/** Stands the camera behind [T]; [blocked](x,z,y) says where a wall is, and the eye comes nearer. */
function shoulder(T,dt,blocked,o={}){const k=1-Math.exp(-dt*(o.k||9));sh.x+=(T[0]-sh.x)*k;sh.y+=(T[1]-sh.y)*k;sh.z+=(T[2]-sh.z)*k;const tall=innerHeight>innerWidth,p=sh.pitch,y=sh.yaw,f=fwd(y,p),rx=[Math.cos(y),0,-Math.sin(y)],off=(o.off??.42)*(tall?.6:1),D=(o.dist||sh.dist)*(tall?1.12:1),ex=sh.x+rx[0]*off,ez=sh.z+rx[2]*off,ey=sh.y+(o.up??1.18);let d=D;if(blocked)for(let q=.4;q<D;q+=.15)if(blocked(ex-f[0]*q,ez-f[2]*q,ey-f[1]*q)){d=Math.max(.7,q-.2);break}
  sh.k+=(d/D-sh.k)*(d/D<sh.k?1-Math.exp(-dt*16):1-Math.exp(-dt*3));d=D*sh.k;const s=view.shake*view.shake*.12;cam.yaw=y;cam.pitch=p;cam.fov=o.fov||.95;cam.near=.12;cam.x=ex-f[0]*d+any(-s,s);cam.y=Math.max(.18,ey-f[1]*d)+any(-s,s);cam.z=ez-f[2]*d}
const SKY={inn:[0x1a120c,0x3a2818,0x140c06],mill:[0x3a6aa8,0xc8d8dc,0x7a8a50],marsh:[0x5a6a70,0xa8b4a0,0x4a5a40],road:[0x3f78b8,0xd8dcc8,0x8a8a50],ruin:[0x4a78a8,0xd0d4c8,0x7a7a60],fort:[0x5a4a68,0xe0a080,0x5a4a3a],night:[0x060a1c,0x1c2848,0x101810],web:[0x1c1830,0x4a4468,0x1c1c18],fungus:[0x142034,0x3a5a78,0x18241c],forest:[0x4a8ab8,0xc0dcc0,0x4a6a30],crypt:[0x080a14,0x1c2438,0x080a10],sunk:[0x14343c,0x4a8088,0x103038],library:[0x140c08,0x3a2416,0x100a06],arena:[0x5a8ac8,0xe8d8b0,0xa08050],snow:[0x5a7aa8,0xdce6f0,0xc8d4e0],icelake:[0x4a6a98,0xd0e0ec,0xa8c4d8],kitchen:[0x140c08,0x3a2014,0x100806],icehall:[0x101a34,0x4a6a98,0x18284a],street:[0x141830,0x4a4468,0x1c1a28],prison:[0x0a0a12,0x20202c,0x08080c],forge:[0x140806,0x4a1c0e,0x1c0a04],palace:[0x1c1018,0x4a2c30,0x140a0c],ash:[0x241418,0x8a3c24,0x2c1410],nest:[0x241418,0x8a4024,0x2c1410],wall:[0x3a2438,0xe08850,0x4a3a30],crater:[0x180a0e,0x8a2c14,0x2c0c08]};
const OUT={mill:1,marsh:1,road:1,ruin:1,fort:1,night:1,web:1,fungus:1,forest:1,arena:1,snow:1,icelake:1,street:1,ash:1,nest:1,wall:1,crater:1,sunk:1};
/** Light and air of a place, seen from the ground. */
function airOf(look){const K=LOOK[look]||LOOK.ruin,s=SKY[look]||SKY.ruin;return{sun:look==='night'?[-.4,.6,.5]:[.55,.62,.42],sunC:K.sun,power:K.pow*(/snow|icelake/.test(look)?.66:look==='icehall'?.85:1.02),sky:s,amb:K.amb,ambK:1.1,fog:[s[1],OUT[look]?.021:.035],far:70,cloud:OUT[look]&&!/night|street|crater|nest|sunk/.test(look)?.55:0,star:/night|street|web/.test(look)?.9:0,shade:11}}
const AROUND={};
/** The land beyond the edge of a board or a village: hills, trees, and nothing one can walk to. Indoors there is only dark. */
function around(look,w,h){const key=look+w+'x'+h;if(AROUND[key])return AROUND[key];for(const k in AROUND){drop(AROUND[k]);delete AROUND[k]}const K=LOOK[look]||LOOK.ruin,m=new Mesh(),n1=noise2(31),n2=noise2(57);seed(w*31+h*7);
  if(!OUT[look]){m.ink(0x0c0806,PLAIN).push().move(0,-.3,0).box(w+30,.2,h+30).pop();return AROUND[key]=m.done({shade:false})}
  const edge=(x,z)=>Math.max(Math.abs(x)-w/2,Math.abs(z)-h/2),wet=/marsh|sunk|icelake/.test(look),H=(x,z)=>{const e=edge(x,z);if(e<=0)return-.35;const k=clamp((e-1)/16,0,1);return(wet&&e<9?-.16:-.03)+k*k*(5+n1(x*.09+50,z*.09+50)*(look==='street'?0:9))+n2(x*.4+9,z*.4+9)*.25*k};
  const W=84,n=56,cs=/snow|icelake/.test(look)?[0xe4ecf4,0xd4e0ec,0xb8c8d8]:look==='street'?[0x4a4654,0x423e4c,0x545060]:look==='sunk'?[0x3a6a70,0x34626a,0x4a7a7c]:K.f;
  m.land(W,n,H,(x,z,y,ny)=>{const e=edge(x,z);if(e<-1.7)return null;const c=cs[(n2(x*.7+3,z*.7+3)*3)|0]||cs[0];if(wet&&e<8&&y<.1)return[look==='icelake'?0xa8d0e4:look==='sunk'?0x2a7a8a:0x4a7a6a,look==='icelake'?ICE:LAKE];if(/ash|nest|crater/.test(look)&&n1(x*.2+9,z*.2+9)>.7&&e>2)return[0x3a2420,LAVA];return[ny<.75?shadeC(K.w,.8):c,GROUND]});
  const T=K.tree,put=(x,z,s)=>{const y=H(x,z);m.push().move(x,y-.05,z).ry(rnd()*6).size(s);Land.tree(m,T,/snow|icelake/.test(look));m.pop()};
  if(look==='street'){for(let i=0;i<34;i++){const a=i/34*TAU+rnd()*.1,r=Math.max(w,h)*.62+4+rnd()*7,x=Math.cos(a)*r,z=Math.sin(a)*r;if(edge(x,z)<2.5)continue;const q=2.4+rnd()*3.4,b=2+rnd()*1.6;m.ink([0x6a5a60,0x5a5264,0x7a6658][i%3],STONE).push().move(x,q/2,z).ry(-a).box(b,q,b).pop();m.ink(0xb08a3a,METAL).push().move(x,q+.45,z).ry(-a+PI/4).post(b*.75,.05,.9,4).pop();m.ink(0xffc868,GLOW);for(let j=0;j<4;j++)if(rnd()<.7)m.push().move(x,.9+j*.8,z).ry(-a+PI/2+PI).move((rnd()-.5)*b*.6,0,b/2+.01).box(.26,.36,.03).pop()}}
  else for(let i=0;i<(look==='arena'?40:130);i++){const x=(rnd()-.5)*W*.92,z=(rnd()-.5)*W*.92,e=edge(x,z);if(e<(look==='arena'?1.6:4.6)||e>30)continue;if(wet&&e<8)continue;if(rnd()<.2||look==='nest'||look==='crater'){m.ink(shadeC(K.w,.9+rnd()*.2),STONE).push().move(x,H(x,z)+.2,z).ry(rnd()*6).ball(.7+rnd(),.5+rnd()*.7,.7+rnd()*.8,7,5,0,.18).pop()}else put(x,z,2.1+rnd()*1.3)}
  if(look==='arena')for(let i=0;i<40;i++){const a=i/40*TAU,r=Math.max(w,h)*.5+3.4;for(let q=0;q<4;q++)m.ink([0xb09a70,0xa48e64][(i+q)&1],STONE).push().move(Math.cos(a)*(r+q*1.1),.3+q*.55,Math.sin(a)*(r+q*1.1)).ry(-a).box(1.1,.6+q*1.1,(r+q)*.165).pop()}
  return AROUND[key]=m.done({shade:false})}

// ---------------------------------------------------------------- a place on foot
let Z=null;const BLOCK='#TPRt~LOBG';
const ZS=1.26;// how large folk are beside a square
function enterZone(i,at){const d=ZONES[i];Z={i,d,...mapOf(d),kind:'zone'};openZone(at||[d.at[0]+.5,d.at[1]+.5]);G.flags['z'+i]=1;for(const e of Z.ents)if(e.chest&&G.flags['c'+i+e.l]===1&&!G.flags['c'+i+e.l+'g']){G.flags['c'+i+e.l+'g']=1;e.loot.forEach(give)}save();say(L(d.n),2.4)}
/** Reads a drawn place: the ground, what stands in the way, and who is in it. */
function mapOf(d){const m=d.m,h=m.length,w=m[0].length,c=[],ents=[];for(let y=0;y<h;y++)for(let x=0;x<w;x++){let k=m[y][x];const e=d.e[k];if(e){ents.push({...e,l:k,x:x-w/2+.5,z:y-h/2+.5,f:e.f||0,f0:e.f||0});k='.'}c.push(k)}
  for(const e of ents)if(e.near)ents.push({k:e.near,x:e.x-(e.near==='forge1'?.2:0),z:e.z-(e.near==='stall'?-1.0:1.5),f:0,b:e.near==='hearth'?[.9,.9]:e.near==='sledge'?[.8,.9]:[.8,.55],deco:1});return{w,h,c,ents}}
const solidZ=(x,z)=>{const i=Math.floor(x+Z.w/2),j=Math.floor(z+Z.h/2);if(i<0||j<0||i>=Z.w||j>=Z.h)return true;return BLOCK.includes(Z.c[j*Z.w+i])};
const highZ=(x,z)=>{const i=Math.floor(x+Z.w/2),j=Math.floor(z+Z.h/2);return i>=0&&j>=0&&i<Z.w&&j<Z.h?HI(Z.c[j*Z.w+i]):0};
function freeZ(x,z,r=.27){for(const[a,b]of[[r,0],[-r,0],[0,r],[0,-r]])if(solidZ(x+a,z+b))return false;for(const e of Z.ents){if(!here(e))continue;const b=e.b?[e.b[0],e.b[1]]:[.3,.3],s=Math.abs(Math.sin(e.f))>.7&&e.b?[b[1],b[0]]:b;if(Math.abs(x-e.x)<s[0]+r&&Math.abs(z-e.z)<s[1]+r)return false}return true}
const here=e=>e.deco||e.guest||cond(e.on)||!!(e.s2&&cond(e.s2[0])&&/!j_|done/.test(e.s2[0]));
function openZone(at){stage=null;drop(board);boardKey='';board=Land.build(Z.c,Z.w,Z.h,Z.d.look,0,{trees:0,big:Z.d.big||2.2,wallh:Z.d.wallh||0,rim:0});Z.woods=Land.woods(Z.c,Z.w,Z.h,Z.d.look,Z.d.big||2.2);Z.around=around(Z.d.look,Z.w,Z.h);const x=at[0]-Z.w/2,z=at[1]-Z.h/2,ld=G.me&&G.party.includes('sen')?'sen':G.party[0];Z.me={id:ld,x,z,f:PI,ph:0,v:0};if(!freeZ(x,z)){let b=null;for(let r=.5;r<5&&!b;r+=.5)for(let a=0;a<12&&!b;a++)if(freeZ(x+Math.cos(a)*r,z+Math.sin(a)*r))b=[x+Math.cos(a)*r,z+Math.sin(a)*r];if(b){Z.me.x=b[0];Z.me.z=b[1]}}
  Z.mates=Z.kind==='camp'?[]:G.party.filter(q=>q!==ld).map((id,i)=>({id,x:Z.me.x+[-.95,.95,-1.6][i],z:Z.me.z+.35,f:PI,ph:i,v:0}));Z.trail=[];sh.x=Z.me.x;sh.y=0;sh.z=Z.me.z;sh.yaw=0;sh.pitch=-.2;sh.k=1;sh.dist=3.5;Z.say=9+Math.random()*9;joy.on=0;zoneHud()}
function leaveZone(){Z=null;joy.on=0;$('stick').hidden=true;$('use').hidden=true;drop(board);board=null;boardKey='';Mini.forget(k=>G&&G.party.includes(k))}
function zoneHud(){shut();top0.hidden=false;bot.hidden=true;hk='';top0.innerHTML='<div id="goal" class="p"><b>'+L(Z.d.n)+'</b>'+G.gold+t(' gold',' altın')+' · '+t('level ','seviye ')+level()+' · '+svg('spark','light')+G.insp+'</div><div style="flex:1;pointer-events:none"></div><button class="sq" data-z="party">'+svg('hood')+(needsPick()?'<u></u>':'')+'</button><button class="sq" data-z="map">'+svg('map')+'</button><button class="sq" data-a="menu">'+svg('pause')+'</button>';$('stick').hidden=false}
const needsPick=()=>G.party.some(id=>Kit.points(hero(id),level())>0&&Kit.open(hero(id),clsOf(id),level()).length||Kit.feats(hero(id),level())>0);
top0.addEventListener('click',e=>{const b=e.target.closest('[data-z]');if(!b||!Z||Z.talk)return;wake();SND.tap();if(b.dataset.z==='party')partyUI(()=>zoneHud());else{leaveZone();toMap()}});
/** The one within reach that one is looking at. */
function nearest(){let b=null;const f=[Math.sin(Z.me.f),Math.cos(Z.me.f)];for(const e of Z.ents){if(e.deco||!here(e)||!(e.s||e.chest||e.guest)||e.done)continue;if(e.chest&&G.flags['c'+Z.i+e.l])continue;if(e.on2&&!cond(e.on2)&&!(e.s2&&cond(e.s2[0])))continue;if(e.one&&G.flags['s_'+e.s])continue;const dx=e.x-Z.me.x,dz=e.z-Z.me.z,d=Math.hypot(dx,dz)-(e.b?Math.min(...e.b):0),k=d-(dx*f[0]+dz*f[1])/(Math.hypot(dx,dz)||1)*.5;if(d<1.75&&(!b||k<b[1]))b=[e,k]}return b&&b[0]}
function useIt(){if(A){useHand();return}const e=Z&&nearest();if(!e||Z.talk)return;wake();SND.tap();Z.talk=e;Z.v=0;joy.on=0;$('use').hidden=true;$('stick').hidden=true;top0.hidden=true;Z.me.f=Math.atan2(e.x-Z.me.x,e.z-Z.me.z);if(!e.b&&!e.chest)e.f=Math.atan2(Z.me.x-e.x,Z.me.z-e.z);
  const back=()=>{if(!Z)return;Z.talk=null;sh.cut=null;zoneHud()};
  if(e.guest)return guest(e.guest,back);
  if(e.chest)return openChest(e,back);
  const id=e.s2&&cond(e.s2[0])?e.s2[1]:e.s;scene(SC[id],f=>{if(e.one)G.flags['s_'+e.s]=1;save();if(!f)return back();if(f.smith)return smithUI(back);if(f.shop)return shop(back);if(f.fight){const at=[Z.me.x+Z.w/2,Z.me.z+Z.h/2],i=Z.i;Z.talk=null;sh.cut=null;sideFight(f.fight,()=>enterZone(i,at))}})}
function openChest(e,back){const id='c'+Z.i+e.l;scene({a:{l:[['',e.chest>13?'A strong lock, and scratches from someone who gave up.':'A small lock that has seen better hands.',e.chest>13?'Sağlam bir kilit, üstünde pes etmiş birinin çizikleri.':'Daha iyi eller görmüş küçük bir kilit.']],o:[['Pick it.','Maymuncukla aç.',{ck:['dex',e.chest],to:'ok',no:'no'}],['Break it.','Kır.',{ck:['str',e.chest+1],to:'ok',no:'no'}],['Leave it.','Bırak.',{}]]},ok:{fx:{xp:20,gold:e.g||20,flag:{[id]:1}},to:'l'},l:{l:[['','It opens with a sound like a sigh.','İç çeker gibi bir sesle açılıyor.']]},no:{l:[['','Something in it snaps. Half of what was inside is still good.','İçinde bir şey kırılıyor. İçindekilerin yarısı hâlâ sağlam.']],fx:{flag:{[id]:2},gold:(e.g||20)>>1}}},()=>{if(G.flags[id]===1&&!G.flags[id+'g']){G.flags[id+'g']=1;e.loot.forEach(g=>{give(g);toast('+ '+gname(g),'y')});SND.chest();save()}back()})}

// ---------------------------------------------------------------- the camp
const LOOKC=()=>CAMPS[chapter(Math.min(G.n,ROAD.length-1))];
function enterCamp(){freshHeroes();const look=LOOKC(),w=16,h=11,e={},m=CAMPMAP.map(r=>/snow|ash/.test(look)?r.replace(/T/g,'R'):r);Z={i:'camp',kind:'camp',d:{n:['Camp','Kamp'],look,at:[8,8],e,big:2.3},w,h,c:m.join('').split(''),ents:[]};
  Z.ents.push({k:'campfire',x:0,z:0,f:0,b:[.5,.5],fire:1,deco:1});for(const[x,z,f]of[[-5,-2.6,1.1],[5,-2.6,-1.1],[-5.2,2.4,1.9]])Z.ents.push({k:'tent',x,z,f,b:[1.1,1.1],deco:1});
  const ld=G.me&&G.party.includes('sen')?'sen':G.party[0],l=roster().filter(id=>id!==ld);l.forEach((id,i)=>{const n=l.length,ring=n>9&&i%2?1:0,a=PI/2+.55+(i+.5)/n*(TAU-1.1),r=2.15+ring*1.25;Z.ents.push({guest:id,k:id,x:Math.cos(a)*r,z:Math.sin(a)*r,f:Math.atan2(-Math.cos(a),-Math.sin(a)),sit:id!=='ors'&&id!=='duman'&&(i*7)%3!==0})});for(const e of Z.ents)e.f0=e.f;
  openZone([8,9]);save();sh.yaw=0;Z.me.f=PI;say(t('Camp','Kamp'),1.6)}
/** A friend by the fire. */
function guest(id,back){const T=TALKS[id],b=bondOf(id),fl=k=>'t_'+id+k,q='q_'+id,o=[];const menu=()=>{speaker=id;const l=[];
    if(T){if(!flag(fl('hi')))l.push(['hi',t('Sit down next to them.','Yanına otur.')]);else if(b>=50&&!flag(q+'won'))l.push(['b',t('"Something is on your mind."','"Aklında bir şey var."')]);else if(flag(q+'won')&&!flag(fl('w')))l.push(['w',t('"How are you, after that?"','"Ondan sonra nasılsın?"')]);else if(b>=85&&!flag(fl('c')))l.push(['c',t('Watch the fire together.','Ateşi birlikte seyret.')])}
    const g=G.inv.length||G.gold>=30;l.push(['page',t('Skills and gear','Yetenek ve eşya')]);if(g&&!G.flags['g_'+id+G.n])l.push(['gift',t('Give a small gift (30 gold)','Küçük bir hediye ver (30 altın)')]);l.push(['party',G.party.includes(id)?t('"Rest today."','"Bugün dinlen."'):t('"Come with us."','"Bizimle gel."')]);l.push(['x',t('Later.','Sonra.')]);
    panel('<div id="talk" class="pap"><div class="hd"><i style="background-image:url('+face(id)+')"></i><b>'+L(NAMES[id])+'<small>'+L(Kit.CLS[clsOf(id)].n)+'</small></b>'+hearts(b)+'</div><div class="opts">'+l.map(([k,s])=>'<button class="opt" data-k="o" data-v="'+k+'"><span>'+s+'</span></button>').join('')+'</div></div>',{o:k=>{
      if(k==='x')return done();if(k==='page')return partyUI(()=>{Z.talk=Z.ents.find(e=>e.guest===id)||Z.talk;top0.hidden=true;menu()},id);if(k==='gift'){if(G.gold<30)return toast(t('Not enough gold','Altın yetmiyor'),'b');G.gold-=30;G.flags['g_'+id+G.n]=1;SND.heal();bond(id,8);save();return menu()}
      if(k==='party'){const i=G.party.indexOf(id);if(i>=0){if(G.party.length>1)G.party.splice(i,1)}else if(G.party.length<4)G.party.push(id);else{toast(t('Four walk together at most','En çok dört kişi yürür'),'b');return menu()}save();return done()}
      if(k==='w'&&!G.flags[fl(k)])bond(id,10);if(k==='c'&&!hero(id).ps.includes('bond')){hero(id).ps.push('bond');toast(svg('heart','blood')+L(R0.PS.bond.n)+': '+L(R0.PS.bond.d),'y')}save();const S0=k==='hi'?{...T,a:T.hi}:k==='b'?{...T,a:T.b,bb:T.bb}:{a:T[k]};scene(S0,f=>{if(k!=='b')G.flags[fl(k)]=1;save();if(f&&f.fight){Z.talk=null;sh.cut=null;if(!G.party.includes(id)){if(G.party.length>3)G.party.pop();G.party.push(id)}return sideFight(f.fight,()=>enterCamp())}if(k==='hi'&&!hero(id).bond)hero(id).bond=28;menu()})}},true)};const done=()=>{speaker=null;shut();back()};void o;menu()}
const hearts=b=>'<span class="hearts" title="'+b+'">'+[20,40,60,80,100].map(v=>svg('heart','blood').replace('ic"','ic'+(b>=v-10?' on':'')+'"')).join('')+'</span>';

// ---------------------------------------------------------------- hands: a stick on the left, the eye on the right
const joy={on:0,x:0,y:0,dx:0,dy:0,id:null,look:null,keys:{}};
const walking=()=>Z&&!Z.talk&&veil.hidden||A&&A.live;
function joyDown(e){if(!walking())return false;const left=e.clientX<innerWidth*.45&&e.clientY>innerHeight*.3;if(e.pointerType==='mouse'&&!left||!left){if(joy.look==null)joy.look={id:e.pointerId,x:e.clientX,y:e.clientY,far:0,t:performance.now()};return true}if(joy.id==null){joy.id=e.pointerId;joy.on=1;joy.x=e.clientX;joy.y=e.clientY;joy.dx=joy.dy=0;stickAt()}return true}
function joyMove(e){if(e.pointerId===joy.id){const R=54;let dx=e.clientX-joy.x,dy=e.clientY-joy.y;const l=Math.hypot(dx,dy);if(l>R){joy.x+=dx-dx/l*R;joy.y+=dy-dy/l*R;dx*=R/l;dy*=R/l}joy.dx=dx/R;joy.dy=dy/R;stickAt()}else if(joy.look&&e.pointerId===joy.look.id){const dx=e.clientX-joy.look.x,dy=e.clientY-joy.look.y;joy.look.x=e.clientX;joy.look.y=e.clientY;joy.look.far+=Math.abs(dx)+Math.abs(dy);sh.yaw-=dx*.0065;sh.pitch=clamp(sh.pitch-dy*.004,-1.0,.22);sh.free=1.6}}
function joyUp(e){if(e.pointerId===joy.id){joy.id=null;joy.on=0;joy.dx=joy.dy=0;stickAt()}else if(joy.look&&e.pointerId===joy.look.id){const g=joy.look;joy.look=null;if(g.far<9&&performance.now()-g.t<400){if(Z)useIt();else if(A&&A.live&&e.pointerType==='mouse')tryDeed(A.me.sk[0])}}}
function stickAt(){const s=$('stick');s.style.left=joy.on?joy.x+'px':'';s.style.top=joy.on?joy.y+'px':'';s.firstElementChild.style.transform='translate('+joy.dx*34+'px,'+joy.dy*34+'px)'}
addEventListener('keydown',e=>{joy.keys[e.code]=1;if((e.code==='KeyE'||e.code==='Enter')&&Z&&!Z.talk&&veil.hidden)useIt()});addEventListener('keyup',e=>{delete joy.keys[e.code]});addEventListener('blur',()=>joy.keys={});
/** Where the stick or the keys point, turned to the eye. */
function wish(){let x=joy.dx,y=joy.dy;const k=joy.keys;if(k.KeyW||k.ArrowUp)y-=1;if(k.KeyS||k.ArrowDown)y+=1;if(k.KeyA||k.ArrowLeft)x-=1;if(k.KeyD||k.ArrowRight)x+=1;const l=Math.hypot(x,y);if(l<.12)return[0,0,0];const m=Math.min(1,l);x/=l;y/=l;const c=Math.cos(sh.yaw),s=Math.sin(sh.yaw);return[x*c+y*s,-x*s+y*c,m]}

$('use').addEventListener('pointerdown',e=>{e.preventDefault();e.stopPropagation();wake();useIt()});

// ---------------------------------------------------------------- figures that move
const moving=(o,v,dt)=>{o.v=v;o.ph=(o.ph||0)+dt*v*3.9};
/** The picture of [k] for how it moves now: o.v its pace, o.an {a,t,d} a deed in hand. */
function figure(k,o){if(o.an){const{a,t:T,d}=o.an,n=a==='hit'||a==='bow'?3:a==='cast'?2:1;return Mini.pose(k,a,Math.min(n-1,T/d*n|0))}if(o.sit)return Mini.pose(k,'sit',0);if(o.v>.25){const n=((o.ph%1)+1)%1*6|0;return Mini.pose(k,'walk',n)}return Mini.mesh(k)}
const hop=(k,o)=>Mini.body(k)?0:Math.abs(Math.sin((o.ph||0)*TAU))*.1*(o.v>.25?1:0);
const warmQ=[];
/** Pictures that will soon be wanted, made one a frame while nobody looks. */
const warm=ks=>{for(const k of ks)for(const[a,n]of[['walk',6]])for(let i=0;i<n;i++)warmQ.push([k,a,i])};
function warmOne(){while(warmQ.length){const q=warmQ.shift();if(!Mini.ready(...q)){Mini.pose(...q);return}}}

function stepZone(dt){const me=Z.me;if(!Z.talk&&(Z.keep=(Z.keep||0)+dt)>12){Z.keep=0;save()}for(const e of Z.ents)if(!e.b&&!e.sit&&e.k&&!e.deco){const dx=me.x-e.x,dz=me.z-e.z,n=Math.hypot(dx,dz)<2.6||Z.talk===e,w=n?Math.atan2(dx,dz):e.f0;e.f+=turn(w-e.f)*Math.min(1,dt*5)}
  if(Z.talk||!veil.hidden){moving(me,0,dt);for(const q of Z.mates)moving(q,0,dt);return}
  const[wx0,wz0,m]=wish(),sp=3.5*m;let vx=wx0*sp*dt,vz=wz0*sp*dt;if(m>0){const w=Math.atan2(wx0,wz0);me.f+=turn(w-me.f)*Math.min(1,dt*12);const ox=me.x,oz=me.z;if(freeZ(me.x+vx,me.z+vz)){me.x+=vx;me.z+=vz}else if(freeZ(me.x+vx,me.z))me.x+=vx;else if(freeZ(me.x,me.z+vz))me.z+=vz;moving(me,Math.hypot(me.x-ox,me.z-oz)/dt/3.5*1.0,dt);
      if(!(sh.free>0))sh.yaw+=turn(Math.atan2(-wx0,-wz0)-sh.yaw)*Math.min(1,dt*(Math.abs(turn(Math.atan2(-wx0,-wz0)-sh.yaw))>2.2?0:.9))}else moving(me,0,dt);sh.free=Math.max(0,(sh.free||0)-dt);
  const l=Z.trail,q=l[l.length-1];if(!q||Math.hypot(q[0]-me.x,q[1]-me.z)>.18){l.push([me.x,me.z]);if(l.length>40)l.shift()}
  Z.mates.forEach((p,i)=>{const T0=l[Math.max(0,l.length-1-(i>1?9:4))]||[me.x,me.z],o=[-1,1,-1.7][i]*.95,c=Math.cos(sh.yaw),n=Math.sin(sh.yaw),T=freeZ(T0[0]+c*o,T0[1]-n*o,.2)?[T0[0]+c*o,T0[1]-n*o]:T0,dx=T[0]-p.x,dz=T[1]-p.z,d=Math.hypot(dx,dz);if(d>.22){const v=Math.min(d,dt*(d>2?5.4:3.4));p.x+=dx/d*v;p.z+=dz/d*v;p.f+=turn(Math.atan2(dx,dz)-p.f)*Math.min(1,dt*9);moving(p,Math.min(1,v/dt/3.5),dt)}else moving(p,0,dt)});
  for(const p of Z.mates)for(const q of[me,...Z.mates]){if(q===p)continue;const dx=p.x-q.x,dz=p.z-q.z,d=Math.hypot(dx,dz)||.01;if(d<.85){const k=(.85-d)*Math.min(1,dt*8);if(freeZ(p.x+dx/d*k,p.z+dz/d*k,.2)){p.x+=dx/d*k;p.z+=dz/d*k}}}
  // words on the way
  Z.say-=dt;if(Z.say<0&&Z.kind==='zone'){Z.say=26+Math.random()*24;const on=G.party,b=BANTER.filter((b,i)=>on.includes(b[0])&&on.includes(b[1])&&!G.flags['bn'+i]);if(b.length){const c=pick(b),i=BANTER.indexOf(c);G.flags['bn'+i]=1;Z.words=c.slice(2).map((l,j)=>({w:c[j%2],s:L(l),t:j*2.6,d:2.6}))}}
  if(Z.words){Z.words.forEach(w=>w.t-=dt);Z.words=Z.words.filter(w=>w.t>-w.d);if(!Z.words.length)Z.words=null}
  const e=nearest(),u=$('use');if(e){const k=e.chest?'chest':e.i||(e.guest||e.k&&Mini.body(e.k)?'talk':'eye');if(u.hidden||u.dataset.k!==k+e.l+e.guest){u.dataset.k=k+e.l+e.guest;u.hidden=false;u.innerHTML=svg(k)+'<span>'+(e.guest?L(NAMES[e.guest]):e.chest?t('Chest','Sandık'):NAMES[e.k]?L(NAMES[e.k]):t('Look','Bak'))+'</span>'}}else u.hidden=true}
function drawZone(dt){stepZone(dt);const me=Z.me,tl=/T|#|R|P/;view.shake=Math.max(0,view.shake-dt*2.4);
  const wall=(x,z,y)=>{const i=Math.floor(x+Z.w/2),j=Math.floor(z+Z.h/2),c=i<0||j<0||i>=Z.w||j>=Z.h?'':Z.c[j*Z.w+i];if(c==='#')return y<(Z.d.wallh||.9)+.1;for(const e of Z.ents)if(e.b&&/house|tent/.test(e.k)&&y<2.4&&Math.abs(x-e.x)<e.b[0]*.95&&Math.abs(z-e.z)<e.b[1]*.95)return true;return false};void tl;
  if(Z.talk){const e=Z.talk,on=who=>who&&(who===me.id||who==='sen'&&me.id==='sen')?me:Z.mates.find(q=>q.id===who)||Z.ents.find(q=>(q.guest||q.k)===who&&here(q)),q=on(speaker)||e,g=q.k||q.id?Mini.mesh(q.k||q.id):null,H=(q.sit?.72:1)*Math.min(1.3,(g?Math.min(g.h,1.1):1)*ZS*.86),fy=q.b?q.f0||0:q.f,a=fy+.42,D=innerHeight>innerWidth?2.5:2.05,tx=q.x+Math.sin(a)*D,tz=q.z+Math.cos(a)*D,k=1-Math.exp(-dt*7);
      if(!sh.cut||sh.cut!==q){sh.cut=q;cam.x=tx;cam.z=tz;cam.y=H+.15}cam.x+=(tx-cam.x)*k;cam.z+=(tz-cam.z)*k;cam.y+=(highZ(q.x,q.z)+H+.12-cam.y)*k;cam.fov=.72;cam.near=.1;const dx=q.x-cam.x,dz=q.z-cam.z,low=innerHeight>innerWidth?.30:.02;cam.yaw=Math.atan2(-dx,-dz)-(innerHeight>innerWidth?0:.33);cam.pitch=Math.atan2(highZ(q.x,q.z)+H-low-cam.y,Math.hypot(dx,dz))}
  else shoulder([me.x,highZ(me.x,me.z),me.z],dt,wall,{k:12});
  const air=airOf(Z.d.look),lights=[];for(const e of Z.ents)if(e.fire)lights.push([e.x,.9,e.z,6.5,0xff8a30,1.7+Math.sin(clockT*9)*.25]);else if(/house|stall|forge1/.test(e.k)&&/street|night|ash|sunk/.test(Z.d.look)&&lights.length<9)lights.push([e.x,1.5,e.z+1.4*(Math.cos(e.f)||1),4.5,0xffb050,1.1]);
  if(Z.kind==='camp'){air.sunC=0x8aa0e0;air.power=.75;air.sky=[0x070a1c,0x1a2444,0x0c0c10];air.amb=[0x4a5a94,0x2c2834];air.fog=[0x141a30,.03];air.star=1;air.cloud=0}
  G3.begin(cam,{...air,at:[(me.x*2+cam.x)/3,0,(me.z*2+cam.z)/3],time:clockT,lights});G3.put(board,0,0,0);G3.put(Z.around,0,0,0);{const q=Z.talk||me;Land.drawWoods(Z.woods,cam.x,cam.z,q.x,q.z,dt)}
  const F=G3.f;for(const e of Z.ents){if(e.chest){G3.put(Land.T[G.flags['c'+Z.i+e.l]?'c':'C'](),e.x,highZ(e.x,e.z),e.z,e.f0,1.15);continue}if(!e.k||!here(e))continue;const dx=e.x-cam.x,dz=e.z-cam.z;if(dx*F[0]+dz*F[2]<-3)continue;const prop=!!e.b,s=prop?(e.sc||(/house/.test(e.k)?1.35:e.k==='stall'?1.15:1)):ZS*(e.sc||1),y=highZ(e.x,e.z);G3.put(prop?Mini.mesh(e.k):figure(e.k,e),e.x,y+(prop?0:Math.sin(clockT*1.7+e.x*3)*.006),e.z,e.f,s);
    if(e.fire)for(let j=0;j<4;j++){const q=.95+.35*Math.sin(clockT*(8+j*2)+j*2.1);G3.put(Land.T.flame(),e.x+Math.cos(j*1.7)*.12,.12,e.z+Math.sin(j*1.7)*.12,clockT*.6+j,q*1.5,j%2?0xff7a20:0xffc040,1)}}
  for(const e of Z.ents)if(e.fire&&Math.random()<dt*7)Bits.add(e.x,.7,e.z,{c:0xffa040,v:.35,vy:1.1,g:-1.1,s:.022,l:1.6,f:1});
  const draw=(q)=>G3.put(figure(q.id,q),q.x,highZ(q.x,q.z)+hop(q.id,q),q.z,q.f,ZS);if(!(sh.k<.32&&!Z.talk))draw(me);for(const q of Z.mates)draw(q);
  const n=veil.hidden&&!Z.talk&&nearest();if(n)G3.put(Land.T.ring(),n.x,highZ(n.x,n.z)+.05,n.z,0,(n.b?Math.max(...n.b)*2.1:1)+Math.sin(clockT*4)*.05,0xffd060,.9);
  Bits.step(dt,()=>0);Bits.draw();drawDie(dt);G3.end({tilt:Z.talk?[.55,.32,.4,.5]:[.5,1,1,0],dark:.7,bloom:.9});
  X.clearRect(0,0,fx.width,fx.height);dieText();if(veil.hidden){for(const e of Z.ents){if(e.deco||!here(e)||e.chest&&G.flags['c'+Z.i+e.l])continue;const mark=marks(e);if(!mark)continue;const y=highZ(e.x,e.z)+(e.chest?.8:e.b?1.6:Mini.mesh(e.k).h*ZS*(e.sit?.75:1)+.28),q=G3.spot(e.x,y+Math.sin(clockT*3)*.04,e.z);if(q&&q[2]<16)sign(mark,q[0],q[1],Math.max(17,Math.min(38,130/q[2])))}
    if(Z.words)for(const w of Z.words)if(w.t<=0){const p=w.w===me.id?me:Z.mates.find(q=>q.id===w.w);if(p){const q=G3.spot(p.x,1.62,p.z);if(q)bubble(L(nameOf(w.w))+': '+w.s,q[0],q[1])}}}}
/** What hangs over a head: something to do, something to say. */
function marks(e){if(e.guest){const id=e.guest,b=bondOf(id);return!TALKS[id]?'':!flag('t_'+id+'hi')||b>=50&&!flag('q_'+id+'won')||flag('q_'+id+'won')&&!flag('t_'+id+'w')||b>=85&&!flag('t_'+id+'c')?'heart':''}if(e.chest)return'';if(e.one&&G.flags['s_'+e.s])return'';if(e.on2&&!cond(e.on2))return'';if(e.s2&&cond(e.s2[0]))return'mark';return/tekin|duman|nefise|mahir|seher|civata|ors|gorm$|yelda|ziver|hatce|kazim|fisher|frost|perran|hatchq|goat|well|eleven|cellar/.test(e.s||'')&&!G.flags['m_'+e.s]?'mark':''}
const sign=(n,x,y,z)=>X.drawImage(Paint.icon(n,n==='heart'?'blood':'light'),(x-z/2)*DPR,(y-z/2)*DPR,z*DPR,z*DPR);
function bubble(s,x,y){const max=Math.min(innerWidth-24,300);X.font='600 '+13*DPR+'px system-ui,sans-serif';const ws=s.split(' '),ls=[];let l='';for(const w of ws){if(X.measureText(l+' '+w).width>max*DPR){ls.push(l);l=w}else l=l?l+' '+w:w}ls.push(l);const W=Math.max(...ls.map(q=>X.measureText(q).width))/DPR+18,H=ls.length*17+10;x=clamp(x,W/2+8,innerWidth-W/2-8);y=clamp(y-H/2,70+H/2,innerHeight-90);X.fillStyle='#1c120aE0';X.strokeStyle='#8a6a38';X.lineWidth=DPR;X.beginPath();X.roundRect((x-W/2)*DPR,(y-H/2)*DPR,W*DPR,H*DPR,9*DPR);X.fill();X.stroke();X.fillStyle='#f4e8d0';X.textAlign='center';X.textBaseline='middle';ls.forEach((q,i)=>X.fillText(q,x*DPR,(y-H/2+13.5+i*17)*DPR))}

// ---------------------------------------------------------------- one figure on a stand, for the sheets
let stage=null;// {k, f, at:[cx,cy], h}
function drawStage(dt){const s=stage,tall=innerHeight>innerWidth;s.f=(s.f||.3)+(s.spin||0);s.spin=(s.spin||0)*.92;const k=s.k,g=s.an?figure(k,s):Mini.mesh(k);if(s.an){s.an.t+=dt;if(s.an.t>s.an.d)s.an=null}const c={x:0,y:1,z:5,yaw:0,pitch:-.08,fov:.6,near:.2};Object.assign(cam,c);
  const as=innerWidth/innerHeight,fv=c.fov*(as<1?1.18:1),ty=Math.tan(fv/2),tx=ty*as,D=5,cx=tall?0:-.64,cy=tall?.47:-.16,hf=tall?.185:.56,H=Math.max(1,Math.min(g.h,1.9)),sc=hf*2*ty*D/H/1.12,x=cx*tx*D,y=1+cy*ty*D-sc*H*.5;
  G3.begin(cam,{sun:[.5,.8,.7],sunC:0xffe0b8,power:2.3,sky:[0x0a1440,0x1c4a96,0x081030],amb:[0x98a0c4,0x5a3c28],ambK:1.1,fog:[0x140c08,.0005],far:60,shade:4,at:[x,y,0],time:clockT,lights:[[x-2,y+1.5,-1.4,6,0xff7a30,2.2],[x+2.2,y+.8,1.6,5,0xffc880,.8]]});
  const st=Mini.stand();G3.put(st[0],x,y,0,0,sc*1.15,0x2aa4ae,.1);G3.put(st[1],x,y,0,0,sc*1.15);G3.put(g,x,y+.07*sc,0,s.f+Math.sin(clockT*.5)*.12,sc);if(Math.random()<dt*5)Bits.add(x+any(-1,1)*sc*.6,y,any(-.4,.4),{c:0xffa040,v:.15,vy:.6,g:-.5,s:.014,l:2,f:1});Bits.step(dt);Bits.draw();G3.end({tilt:[.5,1,1,0],dark:.9,bloom:1});X.clearRect(0,0,fx.width,fx.height)}
