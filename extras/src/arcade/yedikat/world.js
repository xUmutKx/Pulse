/* The rules of the ground: blocks that break and fall, water that runs, plants that grow, wires, rooms. Nothing here draws; what is to be seen or heard goes out through FX. */
'use strict';
const S=16,DAY=36000,NIGHT=21600,FULL=DAY+NIGHT;
const FX={snd(){},dust(){},text(){},shake(){},dirty(){},toast(){},note(){},gain(){},flash(){},boom(){},goal(){},looks(){},open(){},dead(){},map(){},light(){}};
let G=null,H=null,TK=0;
const DR=[],FO=[],PR=[],NP=[],HIT=new Map(),FALLQ=[];
const ti=(x,y)=>x*G.h+y,inW=(x,y)=>x>=0&&y>=0&&x<G.w&&y<G.h,tileAt=(x,y)=>inW(x,y)?G.tile[ti(x,y)]:y<0?0:T.stone,metaAt=(x,y)=>inW(x,y)?G.meta[ti(x,y)]:0;
const solidAt=(x,y)=>{if(!inW(x,y))return y>=0;const i=ti(x,y),k=G.tile[i];return SOLID[k]?!((k===T.door||k===T.gate)&&G.meta[i]&128):0};
const platAt=(x,y)=>{if(!inW(x,y))return 0;const i=ti(x,y),k=G.tile[i];if(!PLAT[k])return 0;const q=TL[k];return q.h<2||((G.meta[i]&15)/q.w|0)===0};
const liqAt=(x,y)=>inW(x,y)?G.liq[ti(x,y)]:0;
const isNight=()=>G.time>=DAY;
/** 0 deep night .. 1 day */
const daylight=()=>{const q=G.time;return q<2600?.12+.88*q/2600:q<DAY-3000?1:q<DAY?1-.88*(q-DAY+3000)/3000:.12};
const zoneY=y=>layerOf(G,y);
const touch=(x,y)=>{G.strip&&(G.strip[x>>6]=1);FX.dirty(x,y)};
function setTile(x,y,k,m){if(!inW(x,y))return;const i=ti(x,y);G.tile[i]=k;G.meta[i]=m|0;if(SOLID[k]&&k!==T.door)G.liq[i]=0;HIT.delete(i);touch(x,y);wakeLiq(x,y)}
function setWall(x,y,k){if(!inW(x,y))return;G.wall[ti(x,y)]=k;touch(x,y)}
function drop(x,y,k,n,p,quiet){if(!IT[k]||n<=0)return;for(const d of DR)if(d.k===k&&!d.p&&!p&&Math.abs(d.x-x)<24&&Math.abs(d.y-y)<24&&d.n+n<=IT[k].max){d.n+=n;return}DR.push({k,n,p:p||0,x,y,vx:quiet?0:rnd()*2-1,vy:quiet?0:-1.6-rnd(),t:0});if(DR.length>260)DR.shift()}
/* ---- objects of several cells ---- */
function originOf(x,y){const k=tileAt(x,y),q=TL[k],p=metaAt(x,y)&15;return q.w*q.h>1?[x-p%q.w,y-(p/q.w|0)]:[x,y]}
const styleOf=(x,y)=>metaAt(x,y)>>4&7;
function setState(x,y,on){const[a,b]=originOf(x,y),q=TL[tileAt(x,y)];for(let i=0;i<q.w;i++)for(let j=0;j<q.h;j++){const z=ti(a+i,b+j);G.meta[z]=on?G.meta[z]|128:G.meta[z]&127}touch(a,b);touch(a+q.w-1,b+q.h-1);if(q.door||q.gate)for(let j=0;j<q.h;j++)wakeLiq(a,b+j)}
const solidUnder=(x,y)=>solidAt(x,y)||PLAT[tileAt(x,y)]&&platAt(x,y);
function fits(q,x,y,style){for(let i=0;i<q.w;i++)for(let j=0;j<q.h;j++){if(!inW(x+i,y+j))return false;const k=tileAt(x+i,y+j);if(k&&!TL[k].cut)return false;if(liqAt(x+i,y+j)>>6===2)return false}
  if(q.floor&&!q.ceil)for(let i=0;i<q.w;i++)if(!solidUnder(x+i,y+q.h))return false;if(q.ceil)for(let i=0;i<q.w;i++)if(!solidAt(x+i,y-1)&&tileAt(x+i,y-1)!==T.platform)return false;return true}
/** Can this block be put here? */
function canPlace(it,x,y){if(!inW(x,y)||x<3||x>G.w-4||y<4||y>G.h-5)return false;if(it.kind==='wall'){const w=G.wall[ti(x,y)];if(w===it.wall)return false;if(w)return true;if(G.tile[ti(x,y)])return true;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]])if(G.wall[ti(x+a,y+b)]||SOLID[tileAt(x+a,y+b)])return true;return false}
  const q=TL[it.tile];if(q.w>1||q.h>1)return fits(q,x,y);const k=tileAt(x,y);if(k&&!TL[k].cut)return false;const near=()=>{for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const z=tileAt(x+a,y+b);if(SOLID[z]||z===T.platform||z===T.planter)return true}return!!G.wall[ti(x,y)]};
  if(q.k==='torch')return liqAt(x,y)>>6===0&&(SOLID[tileAt(x-1,y)]||SOLID[tileAt(x+1,y)]||solidUnder(x,y+1)||!!G.wall[ti(x,y)])?true:false;if(q.k==='rope')return near()||tileAt(x,y-1)===T.rope||tileAt(x,y+1)===T.rope;if(q.floor)return solidUnder(x,y+1)?true:false;return near()}
function bodyIn(b,x,y){return b.x<(x+1)*S&&b.x+b.w>x*S&&b.y<(y+1)*S&&b.y+b.h>y*S}
function place(it,x,y){if(!canPlace(it,x,y))return false;if(it.kind==='wall'){const old=G.wall[ti(x,y)];if(old&&!WL[old].nat)drop(x*S+8,y*S+8,WL[old].k,1);setWall(x,y,it.wall);FX.snd('place',x*S,y*S);return true}
  const q=TL[it.tile];if(q.s&&!q.door){if(H&&bodyIn(H,x,y))return false;for(const n of NP)if(bodyIn(n,x,y))return false;for(const f of FO)if(!f.q.boss&&bodyIn(f,x,y))return false}
  for(let i=0;i<q.w;i++)for(let j=0;j<q.h;j++)if(tileAt(x+i,y+j))breakTile(x+i,y+j,true);const st=(it.style||0)<<4;for(let i=0;i<q.w;i++)for(let j=0;j<q.h;j++)setTile(x+i,y+j,it.tile,i+j*q.w|st);if(q.chest&&!q.shared)G.chests.set(ti(x,y),[]);if(q.fall)FALLQ.push([x,y]);FX.snd(q.st==='obj'?'placeobj':'place',x*S,y*S);checkHomesSoon();return true}
/* ---- breaking ---- */
const TOOLOF={p:'pick',a:'axe',h:'ham'};
const NOBREAK=(x,y)=>{const k=tileAt(x,y);if(!k||!inW(x,y)||y>G.h-6||x<3||x>G.w-4)return'edge';const q=TL[k];if(q.by==='x')return'holy';if(q.chest&&!q.shared){const[a,b]=originOf(x,y),c=G.chests.get(ti(a,b));if(c&&c.some(Boolean))return'full'}
  if(q.s&&!q.tree){const u=TL[tileAt(x,y-1)];if(u.tree)return'root';if(u.by==='x')return'holy';if(u.chest&&!u.shared&&u.floor){const[a,b]=originOf(x,y-1),c=G.chests.get(ti(a,b));if(c&&c.some(Boolean))return'full'}}return''};
/** One blow. Answers 0 nothing, 1 hit, 2 broken, -1 too hard. */
function hitTile(x,y,pow,by){const k=tileAt(x,y),q=TL[k];if(!k)return 0;if(NOBREAK(x,y))return 0;if(q.by!==by&&!(by==='p'&&q.by==='h'&&0))return 0;if(q.need>pow){FX.snd('clink',x*S,y*S);return-1}
  const[a,b]=originOf(x,y),i=ti(a,b),d=(HIT.get(i)||0)+Math.max(8,pow*(q.s?1:1.3));FX.snd(q.by==='a'?'chop':q.st==='dirt'||q.st==='sand'||q.grass?'dig':'tink',x*S,y*S);FX.dust(x*S+8,y*S+8,TL[q.host&&!q.v?q.host:k].v||q.c,3);if(d>=q.hp){breakTile(x,y);return 2}if(HIT.size>400)HIT.clear();HIT.set(i,d);FX.dirty(x,y);return 1}
function hitWall(x,y,pow){const w=G.wall[ti(x,y)];if(!w)return 0;const q=WL[w];if(q.k==='wblackb'&&pow<145||q.k==='wbone'&&pow<62)return-1;let open=false;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]])if(!G.wall[ti(x+a,y+b)])open=true;if(!open&&q.nat)return 0;const i=-ti(x,y)-1,d=(HIT.get(i)||0)+pow;FX.snd('tink',x*S,y*S);FX.dust(x*S+8,y*S+8,q.c,3);if(d<50){HIT.set(i,d);return 1}HIT.delete(i);setWall(x,y,0);if(!q.nat)drop(x*S+8,y*S+8,q.k,1);checkHomesSoon();return 2}
function breakTile(x,y,quiet){const k=tileAt(x,y),q=TL[k];if(!k)return;const m=metaAt(x,y),X=x*S+8,Y=y*S+8;
  if(q.tree){let j=y,n=0;while(tileAt(x,j)===k){const kd=TREES[metaAt(x,j)>>4]||TREES[0];setTile(x,j,0);FX.dust(X,j*S+8,kd.bark,3);if(!quiet){if(kd.wood==='glowcap'){if(n%2===0)drop(X,j*S,'glowcap',1)}else drop(X,j*S,kd.wood,kd.wood==='cactus'?1:ri(1,2));if(chance(.14)&&kd.wood!=='cactus'&&!kd.cap)drop(X,j*S,'resin',1)}j--;n++}if(!quiet&&n>2){const kd=TREES[m>>4];FX.dust(X,j*S,kd.leaf,24);FX.snd('fall',X,j*S);if(!kd.cap&&kd.wood!=='cactus')drop(X,j*S,'acorn',ri(1,3));if(kd.leaf==='#f0a0b8'&&chance(.6))drop(X,j*S,'apricot',ri(1,2));else if(chance(.12)&&!kd.cap)drop(X,j*S,'berry',ri(1,2));drop(X,j*S,'resin',kd.cone?ri(1,3):ri(0,1))}else if(n<=2&&!quiet)drop(X,y*S,'acorn',1);G.flags['cut']=1;return}
  if(q.w*q.h>1){const[a,b]=originOf(x,y),st=styleOf(x,y);for(let i=0;i<q.w;i++)for(let j=0;j<q.h;j++)setTile(a+i,b+j,0);const cx=(a+q.w/2)*S,cy=(b+q.h/2)*S;FX.dust(cx,cy,q.c,12);if(q.chest){const c=G.chests.get(ti(a,b));if(c)c.forEach(s=>s&&drop(cx,cy,s[0],s[1],s[2]));G.chests.delete(ti(a,b))}
    if(q.k==='urn'){FX.snd('urn',cx,cy);if(!quiet)urnLoot(cx,cy,m>>4)}else if(q.k==='egg'){FX.snd('boom',cx,cy);eggLoot(cx,cy)}else{FX.snd('break',cx,cy);const ik=q.sty?q.k+'_'+STY[st][0]:q.d;if(ik&&!quiet)drop(cx,cy,ik,1)}for(let i=0;i<q.w;i++)settle(a+i,b-1);checkHomesSoon();return}
  setTile(x,y,0);FX.dust(X,Y,q.v||q.c,quiet?2:7);if(!q.cut||q.s)FX.snd(q.st==='dirt'||q.st==='sand'||q.grass?'digout':'break',X,Y);else FX.snd('cut',X,Y);
  if(!quiet){if(q.k==='herb'){const h=HERB[m>>4];if(h&&(m&15)>=1)drop(X,Y,h[0],(m&15)===2?ri(1,2):1);if(h&&(m&15)===2)drop(X,Y,h[0]+'s',ri(1,2));if((m&15)===2)G.flags.herb=1}else if(q.k==='crop'){const c=CROP[m>>4];if((m&15)===2){drop(X,Y,c[0],c[0]==='melon'?1:ri(2,4))}drop(X,Y,c[0]+'s',(m&15)===2?ri(1,2):1)}else if(q.k==='weed'){if(chance(.16))drop(X,Y,'fibre',1);if(m>>4===BI.glow&&chance(.5))drop(X,Y,'glowcap',1);if(chance(.03))drop(X,Y,'worm',1);if(chance(.025))drop(X,Y,pick(CROP)[0]+'s',1)}else if(q.k==='flower'){if(chance(.1))drop(X,Y,HERB[clamp((m>>4)-1,0,4)][0]+'s',1)}else if(q.k==='torch')drop(X,Y,TORCH[m>>4&7]?TORCH[m>>4&7][0]:'torch',1);else if(q.sty)drop(X,Y,q.k+'_'+STY[m>>4&7][0],1);else if(q.d){drop(X,Y,q.d,q.k==='bonerock'?ri(1,2):1);if(q.k==='gglow'&&chance(.2))drop(X,Y,'moss',1);if(q.k==='dirt'&&chance(.012))drop(X,Y,'worm',1);if(q.k==='mud'&&chance(.05))drop(X,Y,'worm',1);if(q.k==='basalt'&&chance(.03)||q.k==='ash'&&chance(.05))drop(X,Y,'sulfur',1);if(q.k==='silt'&&chance(.12))drop(X,Y,pick(['copperore','ironore','silverore','turquoise','amber']),1);if(q.k==='ice'&&chance(.06))drop(X,Y,'icecore',1);if(q.k==='soul'&&chance(.4))drop(X,Y,'soulbit',1);if(q.k==='coal'&&chance(.25))drop(X,Y,'sulfur',1)}}
  if(q.fall||1){settle(x,y-1);settle(x,y+1);settle(x-1,y);settle(x+1,y)}checkHomesSoon()}
/** After a neighbour is gone: what has lost its hold falls or breaks. */
function settle(x,y){const k=tileAt(x,y);if(!k)return;const q=TL[k];if(q.fall){if(!solidAt(x,y+1))FALLQ.push([x,y]);return}if(SOLID[k]&&!q.door)return;if(q.w*q.h>1){const[a,b]=originOf(x,y);let ok=true;if(q.ceil){for(let i=0;i<q.w;i++)if(!solidAt(a+i,b-1)&&tileAt(a+i,b-1)!==T.platform)ok=false}else if(q.floor)for(let i=0;i<q.w;i++)if(!solidUnder(a+i,b+q.h))ok=false;if(!ok&&q.by!=='x')breakTile(x,y);return}
  if(q.tree){if(!SOLID[tileAt(x,y+1)]&&tileAt(x,y+1)!==k&&tileAt(x,y+1)!==T.planter)breakTile(x,y);return}if(k===T.torch){if(!(SOLID[tileAt(x-1,y)]||SOLID[tileAt(x+1,y)]||solidUnder(x,y+1)||G.wall[ti(x,y)]))breakTile(x,y);return}if(k===T.shard){if(!(solidAt(x,y+1)||solidAt(x,y-1)))breakTile(x,y);return}if(q.ceil){if(!solidAt(x,y-1))breakTile(x,y);return}if(q.floor&&!solidUnder(x,y+1))breakTile(x,y)}
function urnLoot(x,y,l){const c=G.bless||1;if(chance(.6))coins(x,y,ri(8,30)*(1+l*.7)*c|0);const r=rnd();if(r<.2)drop(x,y,l===1||l===2?'torch':['torch','torch','torch','icetorch','jadetorch','bonetorch','torch','soultorch'][l]||'torch',ri(3,9));else if(r<.36)drop(x,y,l>4?'heal2':'heal1',1);else if(r<.5)drop(x,y,'arrow',ri(8,20));else if(r<.6)drop(x,y,'rope',ri(10,25));else if(r<.68)drop(x,y,'bomb',ri(1,3));else if(r<.76)drop(x,y,pick(['pswift','pdig','plight','pore','piron','recall','pnight']),1);else if(r<.82)drop(x,y,'stardust',1);if(H&&H.hp<H.st.maxhp&&chance(.4))drop(x,y,'heartdrop',1)}
function eggLoot(x,y){G.flags.eggs=(G.flags.eggs||0)+1;const L=['duskspear','ongcrow','hook','warband','sagebead','quiver'];drop(x,y,L[(G.flags.eggs-1)%L.length],1);drop(x,y,'duskore',ri(8,14));FX.shake(6);if(G.flags.eggs%3===0){if(H)summonBoss('karakurt')}else FX.note(t('Something below has heard that.','Aşağıda bir şey bunu duydu.'))}
item('heartdrop','Heart','Can',{ic:['heartic','#ff5070'],inst:'hp'});item('stardrop','Star','Yıldız',{ic:['star','#70a0ff'],inst:'mp'});
function coins(x,y,n){n=Math.round(n);if(n>0)DR.push({k:'$',n,x,y,vx:rnd()*3-1.5,vy:-2-rnd()*1.4,t:0})}
/* ---- falling blocks ---- */
function fallStep(){for(let n=Math.min(FALLQ.length,60);n--;){const[x,y]=FALLQ.shift(),k=tileAt(x,y);if(!TL[k].fall||solidAt(x,y+1))continue;const u=tileAt(x,y+1);if(u&&!TL[u].cut&&u!==T.torch)continue;if(u)breakTile(x,y+1);setTile(x,y,0);setTile(x,y+1,k);if(tileAt(x,y-1)&&TL[tileAt(x,y-1)].fall)FALLQ.push([x,y-1]);else settle(x,y-1);FALLQ.push([x,y+1])}}
/* ---- liquids ---- */
let LQ=[];const LQF=new Set();
const wake1=i=>{if(!LQF.has(i)){LQF.add(i);LQ.push(i)}};
function wakeLiq(x,y){for(const[a,b]of[[0,0],[0,-1],[-1,0],[1,0],[0,1]])if(inW(x+a,y+b)){const i=ti(x+a,y+b);if(G.liq[i])wake1(i)}}
const openL=i=>{const k=G.tile[i];return!(SOLID[k]&&!((k===T.door||k===T.gate)&&G.meta[i]&128))};
function liqStep(){if(!LQ.length)return;const n=Math.min(LQ.length,900),q=LQ.splice(0,n),Hh=G.h,A=G.liq;for(const i of q)LQF.delete(i);
  for(const i of q){let v=A[i],n=v&63,k=v>>6;if(!n){A[i]=0;continue}const y=i%Hh;if(!openL(i)){A[i]=0;continue}const was=n;const mark=j=>{const x=j/Hh|0;wake1(j);wakeLiq(x,j%Hh);G.strip&&(G.strip[x>>6]=1)};
    const meet=j=>{const o=A[j]>>6;if(A[j]&63&&o!==k){if(o+k===3&&(o===1||o===2)){const x=j/Hh|0,yy=j%Hh;A[j]=0;A[i]=0;setTile(x,yy,T.obsidian);FX.snd('hiss',x*S,yy*S);n=0;return true}return true}return false};
    if(y<Hh-2){const d=i+1;if(openL(d)&&!meet(d)&&n){const m=A[d]&63,f=Math.min(n,63-m);if(f>0){A[d]=LIQ(k,m+f);n-=f;mark(d)}}}
    if(!n){A[i]=0;if(was){mark(i)}continue}
    const l=i-Hh,r=i+Hh;let L=l>=0&&openL(l)&&!meet(l)?A[l]&63:-1,R=n&&r<A.length&&openL(r)&&!meet(r)?A[r]&63:-1;if(!n)continue;if(k===2&&(TK&3)&&n===was){wake1(i);continue}
    if(L>=n-1)L=-1;if(R>=n-1)R=-1;if(L>=0&&R>=0){const s=L+R+n,a=s/3|0,x=s%3;A[l]=a?LIQ(k,a+(x>1?1:0)):0;A[r]=a?LIQ(k,a):0;n=a+(x>0?1:0);if(a!==L)mark(l);if(a!==R)mark(r)}else if(L>=0||R>=0){const j=L>=0?l:r,m=L>=0?L:R,s=m+n,a=s>>1;A[j]=a?LIQ(k,a):0;n=s-a;if(a!==m)mark(j)}
    if(n<=2&&chance(.1))n=0;A[i]=n?LIQ(k,n):0;if(n!==was)mark(i)}}
/* ---- growing ---- */
function growStep(){const n=Math.max(8,G.tile.length/26000|0);for(let q=0;q<n;q++){const x=ri(3,G.w-4),y=ri(4,G.h-6),i=ti(x,y),k=G.tile[i];if(!k)continue;const d=TL[k];
    if(k===T.sapling){if(chance(.3)){const kd=G.meta[i]>>4;setTile(x,y,0);if(!growTree(G,x,y,kd))setTile(x,y,T.sapling,kd<<4);else{for(let j=0;j<20;j++)touch(x,y-j)}}}
    else if(k===T.herb||k===T.crop){const st=G.meta[i]&15;if(st<2&&chance(k===T.crop?.8:.5)){G.meta[i]++;touch(x,y)}}
    else if(d.grass){for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1],[1,1],[-1,1],[1,-1],[-1,-1]])if(TL[tileAt(x+a,y+b)].k===d.base&&chance(.5)&&openTo(x+a,y+b))setTile(x+a,y+b,k);if(d.k==='gblight'&&G.flags['dead:kemikhan']&&!G.flags.mild)for(const a of[-2,-1,1,2]){const z=tileAt(x+a,y);if(TL[z].grass&&TL[z].base==='dirt'&&z!==k&&chance(.25))setTile(x+a,y,k)}
      if(!tileAt(x,y-1)&&!liqAt(x,y-1)){const b=G.bio[x],l=zoneY(y);if(chance(.06)&&herbOn(d.k)>=0)setTile(x,y-1,T.herb,herbOn(d.k)<<4);else if(chance(.5))setTile(x,y-1,chance(.14)?T.flower:T.weed,(l>2?BI.glow:b)<<4|ri(0,3));else if(d.k==='gglow'&&l>=3&&chance(.12))growTree(G,x,y-1,10)&&[...Array(10)].forEach((_,j)=>touch(x,y-1-j))}}
    else if((k===T.sand||k===T.snow||k===T.ash)&&!tileAt(x,y-1)&&!liqAt(x,y-1)&&herbOn(d.k)>=0&&chance(k===T.ash?.05:.02)&&(k===T.ash||y<=G.surf[x]+3))setTile(x,y-1,T.herb,herbOn(d.k)<<4)}
  }
const openTo=(x,y)=>!solidAt(x,y-1)||!solidAt(x+1,y)||!solidAt(x-1,y)||!solidAt(x,y+1);
function plant(it,x,y){const b=tileAt(x,y+1),k=tileAt(x,y);if(k&&!TL[k].cut||k===T.herb||k===T.crop||liqAt(x,y)>>6===2)return false;const g=TL[b],box=b===T.planter;
  if(it.plant==='sapling'){if(!(g.grass||b===T.dirt||b===T.mud||b===T.snow||b===T.sand||box))return false;const kd=b===T.sand?7:b===T.snow?3:BIO[G.bio[x]].tree;const z=zoneY(y)>3?10:kd<0||kd===9?0:kd;setTile(x,y,T.sapling,z<<4)}
  else if(it.plant==='cap'){if(b!==T.gglow&&!box&&b!==T.mud)return false;setTile(x,y,T.sapling,10<<4)}
  else if(it.plant==='herb'){if(!box&&g.k!==HERB[it.n][4]&&!(g.grass&&it.n<2))return false;setTile(x,y,T.herb,it.n<<4)}else{if(!box&&!g.grass&&b!==T.dirt&&b!==T.mud)return false;setTile(x,y,T.crop,it.n<<4)}
  if(k)FX.snd('cut',x*S,y*S);FX.snd('dig',x*S,y*S);return true}
/* ---- wires ---- */
function trigger(x,y){const st=[ti(x,y)],seen=new Set(st),devs=new Map();let n=0;while(st.length&&n++<4000){const i=st.pop(),a=i/G.h|0,b=i%G.h,k=G.tile[i];if(k&&(TL[k].act||TL[k].sw||TL[k].door||TL[k].gate||TL[k].trig===3)){const o=originOf(a,b);devs.set(ti(o[0],o[1]),k)}for(const[p,q]of[[1,0],[-1,0],[0,1],[0,-1]]){const j=ti(a+p,b+q);if(inW(a+p,b+q)&&G.wire[j]&&!seen.has(j)){seen.add(j);st.push(j)}}}
  const gates=[];for(const[i,k]of devs){const a=i/G.h|0,b=i%G.h,q=TL[k];if(a===x&&b===y)continue;if(q.door||q.gate||q.sw){const on=!(G.meta[i]&128);if((q.door||q.gate)&&!on&&blocked(a,b,q))continue;setState(a,b,on)}else if(q.k==='dart'){const d=solidAt(a+1,b)?-1:1;PR.push(shot('venomshot',a*S+8+d*14,b*S+8,d*8,0,26,0))}else if(q.k==='teleport')gates.push([a,b]);else if(q.k==='fountain'){const j=ti(a+1,b);const m=G.liq[j];if((m>>6)<2){G.liq[j]=LIQ(1,63);wake1(j)}}else if(q.trig===3){setState(a,b,!(G.meta[i]&128));timers()}}
  if(gates.length>1&&H){const cx=(H.x+10)/S,cy=(H.y+42)/S;let g=gates.findIndex(([a,b])=>cx>=a-.5&&cx<=a+3.5&&Math.abs(cy-b)<3);if(g>=0){const[a,b]=gates[(g+1)%gates.length];FX.flash('#a8e8ff');H.x=a*S+14;H.y=b*S-H.h;H.vx=H.vy=0;FX.snd('warp',H.x,H.y)}}FX.snd('click',x*S,y*S)}
const blocked=(a,b,q)=>{for(let j=0;j<q.h;j++)for(const z of[H,...NP,...FO])if(z&&bodyIn(z,a,b+j))return true;return false};
function timers(){G.timers=[];for(let x=0;x<G.w;x++)for(let y=0;y<G.h;y++)if(G.tile[ti(x,y)]===T.timer&&G.meta[ti(x,y)]&128)G.timers.push([x,y])}
/* ---- rooms ---- */
let homeSoon=0;const checkHomesSoon=()=>{homeSoon=Math.max(homeSoon,40)};
/** Looks at the room round (x,y). ok, cells, miss: what it still wants. */
function roomAt(x,y){const st=[ti(x,y)],seen=new Set(st),f={light:0,table:0,chair:0,door:0};let hole=0,open=false;if(solidAt(x,y))return{ok:false,miss:['room'],cells:0};while(st.length){const i=st.pop(),a=i/G.h|0,b=i%G.h,k=G.tile[i],q=TL[k];if(seen.size>800){open=true;break}const w=WL[G.wall[i]];if(!G.wall[i]||w.nat)hole++;if(k){if(q.lt&&!(q.sw&&G.meta[i]&128))f.light=1;if(q.flat)f.table=1;if(q.k==='chair'||q.k==='sofa'||q.k==='bed')f.chair=1}
    for(const[p,r]of[[1,0],[-1,0],[0,1],[0,-1]]){const X=a+p,Y=b+r,j=ti(X,Y),z=tileAt(X,Y);if(z===T.door){f.door=1;continue}if(z===T.platform){f.door=1;if(r)continue}if(SOLID[z]||!inW(X,Y)||seen.has(j))continue;seen.add(j);st.push(j)}}
  const miss=[];if(open)miss.push('closed');else{if(seen.size<30)miss.push('small');if(hole>2)miss.push('walls');if(!f.door)miss.push('door');if(!f.light)miss.push('light');if(!f.table)miss.push('table');if(!f.chair)miss.push('chair')}let fl=null;if(!miss.length)for(const i of seen){const a=i/G.h|0,b=i%G.h;if(solidAt(a,b+1)&&!solidAt(a,b-1)&&!solidAt(a,b-2)&&(!fl||Math.abs(a-x)<Math.abs(fl[0]-x)))fl=[a,b]}if(!miss.length&&!fl)miss.push('floor');return{ok:!miss.length,miss,cells:seen.size,floor:fl,id:Math.min(...(open?[0]:seen)),set:seen}}
const MISS={room:['a room','bir oda'],closed:['closed on all sides','her yanı kapalı'],small:['more room','daha geniş'],walls:['a wall behind','arka duvar'],door:['a door','kapı'],light:['a light','ışık'],table:['a table','masa'],chair:['a chair','iskemle'],floor:['a floor to stand on','basacak zemin']};
/** All rooms that could be lived in: looked for from chairs, tables and lights. */
function findRooms(){const out=new Map();for(const i of G.seats||[]){const x=i/G.h|0,y=i%G.h;const k=tileAt(x,y);if(!k||!(TL[k].k==='chair'||TL[k].k==='sofa'||TL[k].k==='bed'))continue;let has=false;for(const r of out.values())if(r.set.has(i))has=true;if(has)continue;const r=roomAt(x,y);if(r.ok)out.set(r.id,r)}return[...out.values()]}
function scanSeats(){G.seats=[];for(let i=0;i<G.tile.length;i++){const k=G.tile[i];if((k===T.chair||k===T.sofa||k===T.bed)&&(G.meta[i]&15)===0)G.seats.push(i)}}
/* ---- the day ---- */
function dayStep(){const w=isNight();G.time+=G.rate||1;if(G.time>=FULL){G.time-=FULL;G.day++;G.flags.redmoon=0;G.flags.frost=0;FX.note(t('Dawn. Day ','Şafak. Gün ')+(G.day+1));dawn()}if(!w&&isNight())dusk();
  const W_=G.wx||(G.wx={rain:0,want:0,t:0,wind:.3,wt:0});if(--W_.t<=0){W_.t=ri(5000,15000);const r=rnd();W_.want=r<.62?0:r<.85?.45:1;W_.wt=(rnd()*2-1)*(W_.want?1:.6)}W_.rain+=(W_.want-W_.rain)*.0012;if(W_.rain<.01&&!W_.want)W_.rain=0;W_.wind+=(W_.wt-W_.wind)*.001}
const moonPhase=()=>G.day%8;
