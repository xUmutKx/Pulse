/* Son Perde: the scenery is set again every night. Rooms are built by a few carpenters with their own habits, then hung on one another door to door. */
const SOLID=1,PLAT=2,SPIKE_=3,ROPE=4,BOARD=5;
const Build=(()=>{
/* a room: f floor row by column (first solid), c ceiling row by column (last solid), extra pieces */
function room(w,h,R){return{w,h,f:Array(w).fill(h-2),c:Array(w).fill(0),pl:[],bl:[],sp:[],R}}
const plat=(r,x,y,w)=>{if(y>1&&w>1)r.pl.push([clamp(x,1,r.w-2),y,Math.min(w,r.w-1-x)])};
const KINDS={
 hall(R){const r=room(R.i(22,32),R.i(11,13),R);for(let i=0;i<R.i(1,3);i++){const x=R.i(5,r.w-10),w=R.i(3,6),u=R.i(1,2);for(let k=x;k<x+w;k++)r.f[k]=r.h-2-u}for(let x=4;x<r.w-7;x+=R.i(7,10))plat(r,x,r.h-2-R.i(4,5),R.i(3,6));return r},
 steps(R){const up=R()<.5,n=R.i(3,4),w=n*7+4,r=room(w,13+n,R);for(let x=0;x<w;x++){const k=Math.min(n-1,Math.max(0,Math.floor((x-2)/7)))+0;r.f[x]=r.h-2-(up?k:n-1-k)*2-1+1;r.c[x]=Math.max(0,r.f[x]-10)}for(let i=0;i<2;i++){const x=R.i(4,w-9);plat(r,x,r.f[x]-4,R.i(3,5))}return r},
 tower(R){const h=R.i(19,25),r=room(R.i(14,18),h,R);let s=R()<.5;for(let y=h-6;y>5;y-=R.i(3,4)){const w=R.i(5,8);plat(r,s?1:r.w-1-w,y,w);if(R()<.3)plat(r,(r.w>>1)-2,y-1,4);s=!s}return r},
 pit(R){const r=room(R.i(24,32),14,R),a=R.i(6,8),b=r.w-R.i(6,8);for(let x=0;x<r.w;x++)r.f[x]=x<a||x>=b?r.h-6:r.h-2;for(let x=a;x<b;x++)r.sp.push(x);for(let x=a+2;x<b-2;){const w=R.i(2,4);plat(r,x,r.h-6-R.i(0,2),w);x+=w+R.i(2,3)}return r},
 pillars(R){const r=room(R.i(26,32),14,R);let x=5;while(x<r.w-7){const w=R.i(3,4),u=R.i(2,4);for(let k=x;k<x+w;k++)r.f[k]=r.h-2-u;x+=w+R.i(3,4)}for(let i=0;i<2;i++)plat(r,R.i(5,r.w-10),4+R.i(0,1),R.i(3,6));return r},
 double(R){const r=room(R.i(24,32),16,R),y=8;let x=0;const holes=[R.i(4,7),R.i(r.w-9,r.w-6)];while(x<r.w){const hol=holes.some(q=>x>=q&&x<q+4);if(!hol)r.bl.push([x,y,1,2]);x++}for(const q of holes){r.pl.push([q,y,4]);plat(r,q,y+4,3)}r.mid=y;plat(r,R.i(9,r.w-14),4,R.i(4,6));return r},
 bridge(R){const r=room(R.i(26,34),13,R),a=5,b=r.w-5;for(let x=0;x<r.w;x++)r.f[x]=x<a||x>=b?r.h-6:r.h-3;for(let x=a;x<b;x++)if(R()<.6||(x>a+2&&x<b-3))r.pl.push([x,r.h-6,1]);for(let i=0;i<2;i++)plat(r,R.i(8,r.w-14),r.h-10,R.i(3,5));return r},
 cave(R){const r=room(R.i(24,32),R.i(13,16),R);let y=r.h-4;for(let x=3;x<r.w-3;x++){if(x%3===0)y=clamp(y+R.i(-2,2),r.h-7,r.h-2);r.f[x]=y}for(let x=0;x<3;x++){r.f[x]=r.f[3];r.f[r.w-1-x]=r.f[r.w-4]}let c=1;for(let x=1;x<r.w-1;x++){if(x%4===0)c=clamp(c+R.i(-1,2),0,3);r.c[x]=c}for(let i=0;i<2;i++){const x=R.i(5,r.w-10);plat(r,x,Math.min(r.f[x],r.f[x+2])-4,R.i(3,4))}return r},
 zig(R){const r=room(R.i(20,24),18,R);for(const[y,s]of[[13,0],[9,1],[5,0]]){const w=r.w-7;for(let x=0;x<w;x++)r.bl.push([s?r.w-1-x:x,y,1,1]);}for(const[y,s]of[[13,1],[9,0],[5,1]])plat(r,s?r.w-6:2,y,4);r.zig=1;return r},
 arena(R){const r=room(R.i(26,30),13,R);plat(r,4,r.h-6,6);plat(r,r.w-10,r.h-6,6);plat(r,(r.w>>1)-3,r.h-9,6);return r},
 hang(R){const r=room(R.i(24,30),15,R);for(let i=0;i<3;i++){const x=4+i*8+R.i(0,2),d=R.i(3,6);if(x+3<r.w-2)r.bl.push([x,1,3,d])}for(let x=5;x<r.w-6;x+=R.i(7,9))plat(r,x,r.h-6,R.i(3,4));return r}};
const small=(R,w=13,h=9)=>room(w,h,R);
/* carve a room into its own little grid */
function cut(r){const g=new Uint8Array(r.w*r.h).fill(SOLID);for(let x=1;x<r.w-1;x++)for(let y=r.c[x]+1;y<r.f[x];y++)if(y<r.h-1)g[y*r.w+x]=0;for(const[x,y,w,h]of r.bl)for(let i=x;i<x+w;i++)for(let j=y;j<y+h;j++)if(i>0&&i<r.w-1&&j>0&&j<r.h-1)g[j*r.w+i]=SOLID;
  for(const[x,y,w]of r.pl)for(let i=x;i<x+w;i++)if(i>0&&i<r.w-1&&g[y*r.w+i]===0)g[y*r.w+i]=PLAT;for(const x of r.sp)if(g[(r.f[x]-1)*r.w+x]===0)g[(r.f[x]-1)*r.w+x]=SPIKE_;r.g=g;doors(r);return r}
const G_=(r,x,y)=>x<0||y<0||x>=r.w||y>=r.h?SOLID:r.g[y*r.w+x];
/* where a neighbour may be hung */
function doors(r){r.d=[];const side=(x,s)=>{for(let y=r.h-2;y>4;y--){if(G_(r,x,y)===SOLID&&G_(r,x,y-1)===0&&G_(r,x,y-2)===0&&G_(r,x,y-3)===0){r.d.push({s,y});y-=5}}};side(1,'L');side(r.w-2,'R');
  for(let x=3;x<r.w-4;x++){const y=r.f[x];if([-1,0,1].every(k=>r.f[x+k]===y)&&y<r.h&&[-1,0,1].every(k=>G_(r,x+k,y-1)===0&&G_(r,x+k,y-2)===0)&&r.h-y<=5){r.d.push({s:'D',x,y});x+=4}}
  for(let x=3;x<r.w-4;x++){let y=r.c[x]+1;if(G_(r,x,y)!==0||G_(r,x-1,y)!==0||G_(r,x+1,y)!==0)continue;let k=y;while(k<r.h&&G_(r,x,k)===0)k++;if(G_(r,x,k)===SPIKE_)continue;r.d.push({s:'U',x,y:r.c[x],land:k});x+=4}}
const OPP={L:'R',R:'L',U:'D',D:'U'};
/* tries to hang room b on door d of placed room a */
function place(a,d,b,all,R){const cand=R.mix(b.d.filter(q=>q.s===OPP[d.s]));for(const q of cand){let X,Y;if(d.s==='R'){X=a.X+a.w;Y=a.Y+d.y-q.y}else if(d.s==='L'){X=a.X-b.w;Y=a.Y+d.y-q.y}else if(d.s==='D'){X=a.X+d.x-q.x;Y=a.Y+a.h}else{X=a.X+d.x-q.x;Y=a.Y-b.h}
  if(all.some(o=>X<o.X+o.w&&X+b.w>o.X&&Y<o.Y+o.h&&Y+b.h>o.Y))continue;b.X=X;b.Y=Y;d.used=q.used=true;return{a,b,d,q}}return null}
/* kind words: what else is hung on the road */
function make(id,seed,o={}){for(let tr=0;tr<400;tr++){const L=attempt(id,seed+tr*7919,o);if(L){L.tries=tr;return L}}return null}
function attempt(id,seed,o){const R=Dice(seed),S=SETS_LITE[id],n=PLACE[id].rooms+(o.long||0),all=[],links=[];const start=cut(small(R,14,10));start.kind='start';start.X=0;start.Y=0;all.push(start);let cur=start,left=n,last='';
  const fav=S.out?{hall:3,steps:3,pit:2,pillars:3,bridge:2,cave:2,arena:1,tower:.7}:{hall:2,steps:2,tower:2,pit:1.6,pillars:2,double:2,bridge:1,cave:1.6,zig:1.4,arena:1,hang:1.6};
  const grow=(a,b,want)=>{const ds=R.mix(a.d.filter(d=>!d.used)).sort((p,q)=>want(q.s)-want(p.s));for(const d of ds){if(want(d.s)<0)continue;const l=place(a,d,b,all,R);if(l){all.push(b);links.push(l);return l}}return null};
  const flow=s=>s==='R'?1+R():s==='L'?-1:R()*1.15;
  while(left>0){let ok=false;for(let k=0;k<10&&!ok;k++){let kd=R.w(fav);if(kd===last)kd=R.w(fav);const b=cut(KINDS[kd](R));b.kind='fight';b.type=kd;if(grow(cur,b,flow)){cur=b;last=kd;ok=true}}if(!ok)return null;left--}
  const main=all.slice();const end=cut(small(R,16,10));end.kind='exit';if(!grow(cur,end,s=>s==='R'?2:s==='L'?0:1))return null;
  /* side doors */
  const side=(kind,o2={})=>{for(const a of R.mix(main.filter(r=>r.kind==='fight'))){for(const d of R.mix(a.d.filter(d=>!d.used&&(!o2.s||o2.s.includes(d.s))))){const b=cut(o2.big?KINDS[o2.big](R):small(R,R.i(12,15),R.i(8,9)));b.kind=kind;b.lock=o2.lock;const l=place(a,d,b,all,R);if(l){all.push(b);links.push(l);b.link=l;return b}}}return null};
  const want=[['kup'],['kup'],['shop',{s:'LR'}],['sandik']];if(o.jar)want.push(['kup']);if(R()<.6)want.push(['sandik']);if(R()<.55)want.push(['can',{big:'arena',s:'LR'}]);if(R()<.45)want.push(['nazarli']);
  /* the two that must be there choose their doors first */
  want.sort((a,b)=>(b[0]==='shop')-(a[0]==='shop'));want.unshift(['word',{lock:S.gate,s:S.gate==='topuk'?'D':S.gate==='fitil'?'LR':S.gate==='incelme'?'LR':null}]);for(const k of['topuk','incelme','fitil'])if(k!==S.gate&&R()<.5)want.push(['gizli',{lock:k,s:k==='topuk'?'D':'LR'}]);
  let miss=0;for(const w of want){const b=side(...w);if(!b&&(w[0]==='kup'||w[0]==='word'||w[0]==='shop'))miss++}if(miss)return null;
  return lay(id,all,links,main,R,S,o)}
function lay(id,all,links,main,R,S,o){let x0=1e9,y0=1e9,x1=-1e9,y1=-1e9;for(const r of all){x0=Math.min(x0,r.X);y0=Math.min(y0,r.Y);x1=Math.max(x1,r.X+r.w);y1=Math.max(y1,r.Y+r.h)}const M=8,up=S.out?14:M,w=x1-x0+M*2,h=y1-y0+M+up;const L={id,w,h,g:new Uint8Array(w*h).fill(SOLID),back:new Uint8Array(w*h),rooms:all,props:[],objs:[],foes:[],out:!!S.out};
  for(const r of all){r.X+=M-x0;r.Y+=up-y0;for(let y=0;y<r.h;y++)for(let x=0;x<r.w;x++){const v=r.g[y*r.w+x];if(v!==SOLID){L.g[(y+r.Y)*w+x+r.X]=v;L.back[(y+r.Y)*w+x+r.X]=1}}}
  const set=(x,y,v)=>{if(x>0&&y>0&&x<w-1&&y<h-1){L.g[y*w+x]=v;if(v!==SOLID&&v!==BOARD)L.back[y*w+x]=1}};L.at=(x,y)=>x<0||y<0||x>=w||y>=h?SOLID:L.g[y*w+x];L.set=set;
  for(const l of links){const{a,d}=l,lk=l.b.lock;if(d.s==='R'||d.s==='L'){const x=d.s==='R'?a.X+a.w-1:a.X-1,fy=a.Y+d.y;for(const q of[x,x+1])for(let k=1;k<4;k++)set(q,fy-k,0);l.x=x+1;l.y=fy;if(lk==='incelme')L.objs.push({k:'kafes',x:(x+1)*T,y:fy*T});if(lk==='fitil'){L.objs.push({k:'kapakk',x:(x+1)*T,y:fy*T,id:L.objs.length});let fx=0;const dir=d.s==='R'?-1:1;for(let q=2;q<8;q++){const xx=x+(dir>0?1:0)+dir*q;if(L.at(xx,fy-1)===0&&L.at(xx,fy)===SOLID){fx=xx;break}}if(!fx)return null;L.objs.push({k:'fitil',x:(fx+.5)*T,y:fy*T,for:L.objs.length-1})}}
   else{const upR=d.s==='D'?a:l.b,lo=d.s==='D'?l.b:a,ud=d.s==='D'?d:l.q,ld=d.s==='D'?l.q:d,cx=upR.X+ud.x,fy=upR.Y+ud.y,ly=lo.Y+ld.land;const bd=lk==='topuk';for(let y=fy;y<=lo.Y+ld.y;y++)for(const k of[-1,0,1])set(cx+k,y,y===fy?(bd?BOARD:PLAT):0);for(let y=fy+1;y<ly;y++)if(L.at(cx,y)===0)set(cx,y,ROPE);l.x=cx;l.y=fy;l.v=1}}
  if(S.out)for(let x=1;x<w-1;x++){let y=0;while(y<h&&L.g[y*w+x]===SOLID)y++;if(y<h)for(let k=0;k<y;k++){L.g[k*w+x]=0}}
  if(S.out)for(let y=0;y<h;y++)for(const x of[0,1,2,3,w-1,w-2,w-3,w-4])L.g[y*w+x]=SOLID;
  const flat=(r,x)=>{const X=r.X+x;for(let y=r.Y+r.h-1;y>r.Y;y--)if(L.at(X,y)===SOLID&&L.at(X,y-1)===0)return y;return-1};
  const spots=r=>{const o=[];for(let x=2;x<r.w-2;x++)for(let y=1;y<r.h;y++){const X=r.X+x,Y=r.Y+y,u=L.at(X,Y);if((u===SOLID||u===PLAT)&&[-1,0,1].every(k=>L.at(X+k,Y-1)===0&&L.at(X+k,Y-2)===0&&(L.at(X+k,Y)===SOLID||L.at(X+k,Y)===PLAT)))o.push([X,Y,u])}return o};
  const taken=[];const free=(r,m=3)=>{const s=R.mix(spots(r));for(const q of s)if(!taken.some(p=>Math.abs(p[0]-q[0])<m&&Math.abs(p[1]-q[1])<3)){taken.push(q);return q}return null};
  const putO=(r,k,e={})=>{const q=e.mid?midSpot(r):free(r);if(!q)return null;const ob={k,x:(q[0]+.5)*T,y:q[1]*T,...e};L.objs.push(ob);return ob};
  const midSpot=r=>{const s=spots(r);if(!s.length)return null;const cx=r.X+r.w/2;s.sort((a,b)=>Math.abs(a[0]-cx)-Math.abs(b[0]-cx)-(a[1]-b[1])*.01);taken.push(s[0]);return s[0]};
  const st=all[0],sp=midSpot(st);if(!sp)return null;L.start=[(sp[0]+.5)*T,sp[1]*T];
  for(const r of all){if(r.kind==='exit'){if(!putO(r,'exit',{mid:1}))return null}if(r.kind==='kup')if(!putO(r,'kup',{mid:1}))return null;if(r.kind==='sandik')putO(r,'chest',{mid:1,rank:1});if(r.kind==='gizli')putO(r,'chest',{mid:1,rank:2});if(r.kind==='nazarli')putO(r,'chest',{mid:1,rank:3,curse:1});if(r.kind==='can')putO(r,'can',{mid:1});if(r.kind==='word')if(!putO(r,'word',{mid:1}))return null;
    if(r.kind==='shop'){const q=midSpot(r);if(!q)return null;for(const k of[-3,0,3])L.objs.push({k:'shop',x:(q[0]+.5+k)*T,y:q[1]*T,i:(k+3)/3})}}
  /* stick-holes to travel by: at the start, now and then, at the end */
  putO(st,'delik');main.forEach((r,i)=>{if(r.kind==='fight'&&i%4===3)putO(r,'delik')});putO(all.find(r=>r.kind==='exit'),'delik');
  /* who is home */
  main.forEach((r,i)=>{if(r.kind!=='fight')return;const s=R.mix(spots(r));const n=Math.min(s.length,Math.round((r.w*r.h/95+1.4)*(o.crowd||1)*(i===1?.6:1)));const used=[];const el=o.elite!==0&&i>2&&R()<.16;for(let k=0,j=0;k<n&&j<s.length;j++){const q=s[j];if(used.some(p=>Math.abs(p[0]-q[0])<3&&Math.abs(p[1]-q[1])<2))continue;if(taken.some(p=>p[0]===q[0]&&p[1]===q[1]))continue;used.push(q);const f=R.pick(PLACE[id].f);L.foes.push({f,x:(q[0]+.5)*T,y:q[1]*T,elite:el&&k===0?1:0,flat:q[2]});k++}});
  dress(L,R,S,spots,taken);const ok=reach(L);if(!ok)return null;return L}
/* things to stand about: never in the way, always behind */
function dress(L,R,S,spots,taken){const P=S.props,f=[],wl=[],hg=[];for(const n in P)({f,w:wl,h:hg})[P[n][0]].push(n);const near=[];const ok=(x,y,d)=>!near.some(q=>Math.abs(q[0]-x)<d&&Math.abs(q[1]-y)<2.5);
  for(const r of L.rooms){let bag=R.mix(f),wb=R.mix(wl),hb=R.mix(hg);const nx=a=>{const q=a.shift();a.push(q);return q};
    for(const q of R.mix(spots(r)).slice(0,60)){if(q[2]!==SOLID)continue;const n=bag[0],[k,w,h]=P[n],W=Math.ceil(w/T/2);let fit=true;for(let i=-W;i<=W&&fit;i++)if(L.at(q[0]+i,q[1])!==SOLID||L.at(q[0]+i,q[1]-1)===SOLID)fit=false;for(let j=1;j<=Math.ceil(h/T)&&fit;j++)if(L.at(q[0],q[1]-j)===SOLID)fit=false;if(!fit||!ok(q[0],q[1],w/T/2+2.4)||L.objs.some(o=>Math.abs(o.x/T-q[0])<w/T/2+1.6&&Math.abs(o.y/T-q[1])<2))continue;nx(bag);near.push(q);L.props.push({n,x:(q[0]+.5)*T,y:q[1]*T,fl:R()<.5?1:-1})}
    const cnt=Math.round(r.w*r.h/85);for(let i=0,k=0;i<60&&k<cnt;i++){const x=r.X+R.i(3,r.w-4),y=r.Y+R.i(3,r.h-4),n=wb[0],[,w,h]=P[n],W=Math.ceil(w/T/2),Hh=Math.ceil(h/T/2);let fit=ok(x,y,w/T/2+2);for(let a=-W;a<=W&&fit;a++)for(let b=-Hh;b<=Hh&&fit;b++){const v=L.at(x+a,y+b);if(v===SOLID||v===PLAT||!L.back[(y+b)*L.w+x+a])fit=false}if(!fit)continue;nx(wb);near.push([x,y]);L.props.push({n,x:(x+.5)*T,y:(y+.5)*T,fl:1,wall:1});k++}
    for(let i=0,k=0;hb.length&&i<40&&k<r.w/9;i++){const x=r.X+R.i(2,r.w-3);let y=r.Y;while(y<r.Y+r.h&&L.at(x,y)===SOLID)y++;if(y>=r.Y+r.h||y<1||L.at(x,y-1)!==SOLID||L.at(x-1,y-1)!==SOLID||L.at(x+1,y-1)!==SOLID)continue;const n=hb[0],h=P[n][2];let fit=ok(x,y,2.4);for(let j=0;j<Math.ceil(h/T)&&fit;j++)if(L.at(x,y+j)!==0)fit=false;if(!fit)continue;nx(hb);near.push([x,y]);L.props.push({n,x:(x+.5)*T,y:y*T,fl:1,hang:1,s:R()*9});k++}}}
/* can everything be walked to, with two leaps and no tricks? */
function reach(L){const{w,h}=L,air=(x,y)=>{const v=L.at(x,y);return v===0||v===PLAT||v===ROPE||v===SPIKE_},stand=(x,y)=>{const v=L.at(x,y+1);return v===SOLID||v===PLAT||v===BOARD||L.at(x,y)===ROPE};
  const best=new Uint8Array(w*h),sx=Math.floor(L.start[0]/T),sy=Math.floor(L.start[1]/T)-1,q=[[sx,sy,5,6]];const seen=(x,y,j,k)=>{const v=j*8+k+1;if(best[y*w+x]>=v)return true;best[y*w+x]=v;return false};let n=0;
  while(q.length&&n<4e5){n++;let[x,y,j,k]=q.pop();if(!air(x,y)||!air(x,y-1)&&L.at(x,y-1)!==PLAT)continue;if(L.at(x,y)===SPIKE_)continue;if(stand(x,y)){j=5;k=6}if(seen(x,y,j,k))continue;if(j>0||L.at(x,y)===ROPE)q.push([x,y-1,Math.max(0,j-1),k]);if(air(x,y+1))q.push([x,y+1,0,k]);if(k>0){q.push([x-1,y,j,k-1]);q.push([x+1,y,j,k-1])}}
  L.can=best;for(const o of L.objs){const x=Math.floor(o.x/T),y=Math.floor(o.y/T)-1;const lk=L.rooms.find(r=>r.lock&&x>=r.X&&x<r.X+r.w&&y>=r.Y&&y<r.Y+r.h);if(lk)continue;if(o.k==='kafes'||o.k==='kapakk')continue;let ok=false;for(let a=-1;a<2;a++)for(let b=-1;b<2;b++)if(x+a>=0&&best[(y+b)*w+x+a])ok=true;if(!ok)return false}return true}
/* fixed stages */
function flatStage(id,w,h,ex={}){const S=SETS_LITE[id],R=Dice(ex.seed||3),r=room(w,h,R);for(const p of ex.pl||[])r.pl.push(p);cut(r);r.kind=ex.kind||'boss';r.X=8;r.Y=ex.sky?14:8;const W=w+16,Hh=h+r.Y+8;const L={id,w:W,h:Hh,g:new Uint8Array(W*Hh).fill(SOLID),back:new Uint8Array(W*Hh),rooms:[r],props:[],objs:[],foes:[],out:!!ex.sky};for(let y=0;y<h;y++)for(let x=0;x<w;x++)if(r.g[y*w+x]!==SOLID){L.g[(y+r.Y)*W+x+8]=r.g[y*w+x];L.back[(y+r.Y)*W+x+8]=1}
  if(ex.sky)for(let x=9;x<W-9;x++)for(let y=0;y<=r.Y;y++)L.g[y*W+x]=0;L.at=(x,y)=>x<0||y<0||x>=W||y>=Hh?SOLID:L.g[y*W+x];L.set=(x,y,v)=>L.g[y*W+x]=v;L.floor=(r.Y+h-2)*T;L.x0=9*T;L.x1=(W-9)*T;L.start=[(8+3)*T,L.floor];for(const o of ex.objs||[])L.objs.push({...o,x:(8+o.x)*T,y:L.floor});if(!ex.bare)dress(L,R,S,r=>{const o=[];for(let x=2;x<r.w-2;x++)o.push([x+r.X,L.floor/T,SOLID]);return o},[]);return L}
return{make,flatStage,KINDS,reach}})();
/* what the builder must know of a place: prop sizes only (filled from SETS, or by the tests) */
let SETS_LITE={};
function liteSets(){for(const id in SETS){const S=SETS[id],p={};for(const n in S.props)p[n]=[S.props[n].kind,S.props[n].b[2],S.props[n].b[3]];SETS_LITE[id]={out:S.out,props:p,gate:{sandik:'fitil',mahalle:'topuk',hamam:'topuk',carsi:'incelme',bostan:'incelme',deniz:'fitil',saray:'fitil',yanik:null}[id]}}}
