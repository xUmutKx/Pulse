/* Crumbs: the land itself. Each crumb is a field of height rounded off and roughened at the rim; what one sees and where one can stand both come from it. */
'use strict';
const PAD=18,LW=PW*TILE+PAD*2,LH=PH*TILE+PAD*2,CLIFF=11;
const hash=(x,y,s)=>{let h=Math.imul(x,374761393)+Math.imul(y,668265263)+Math.imul(s,1274126177)|0;h=Math.imul(h^h>>>13,1274126177);return((h^h>>>16)>>>0)/4294967296};
const noise=(x,y,s)=>{const i=Math.floor(x),j=Math.floor(y),f=x-i,g=y-j,u=f*f*(3-2*f),v=g*g*(3-2*g);return(hash(i,j,s)*(1-u)+hash(i+1,j,s)*u)*(1-v)+(hash(i,j+1,s)*(1-u)+hash(i+1,j+1,s)*u)*v};
/** Builds a crumb: [lit] is 1 where there is ground and 2 on the crust below it. */
function raise(L,n){if(L.lit)return L;const r=seed(91+n*17),m=[];for(let y=0;y<PH;y++){m[y]=[];for(let x=0;x<PW;x++){const e=x<1||y<1||x>PW-2||y>PH-2,mid=x===6||y===5,cor=(x<3||x>PW-4?1:0)+(y<3||y>PH-4?1:0)===2&&Math.min(x-1,PW-2-x)+Math.min(y-1,PH-2-y)<1+(r()*2|0),rim=x===1||y===1||x===PW-2||y===PH-2;m[y][x]=e?0:mid?1:cor||rim&&r()<.17?0:1}}
  const at=(x,y)=>x>=0&&y>=0&&x<PW&&y<PH?m[y][x]:0,lit=L.lit=new Uint8Array(LW*LH);
  for(let j=0;j<LH;j++)for(let i=0;i<LW;i++){const x=(i-PAD)/TILE-.5,y=(j-PAD)/TILE-.5,a=Math.floor(x),b=Math.floor(y),f=x-a,g=y-b;const v=(at(a,b)*(1-f)+at(a+1,b)*f)*(1-g)+(at(a,b+1)*(1-f)+at(a+1,b+1)*f)*g;if(v+(noise(i/5,j/5,n+3)-.5)*.3>.5)lit[j*LW+i]=1}
  const at2=(i,j)=>i>=0&&j>=0&&i<LW&&j<LH?lit[j*LW+i]:0;
  for(let j=LH-1;j>=0;j--)for(let i=0;i<LW;i++)if(!lit[j*LW+i])for(let k=1;k<=CLIFF+(hash(i>>1,0,n)*2|0);k++)if(at2(i,j-k)===1){lit[j*LW+i]=2;break}
  const g=new Array(LW*LH).fill(0),G=L.ground,D=L.dirt,put=(i,j,c)=>{if(at2(i,j)===1)g[j*LW+i]=c};
  for(let j=0;j<LH;j++)for(let i=0;i<LW;i++){const v=at2(i,j);if(v===1){const q=noise(i/22,j/17,n+40)+.35*noise(i/6,j/5,n+41);let c=q>.93?G[2]:q<.42?G[1]:G[1];if(q>.93&&noise(i/3,j/3,n+44)>.86)c=G[3];if(!at2(i,j-1)||at2(i,j-1)===2)c=G[3];else if(at2(i,j+1)!==1||at2(i,j+2)!==1)c=G[0];else if(at2(i-1,j)!==1)c=G[3];else if(at2(i+1,j)!==1)c=G[0];g[j*LW+i]=c}
    else if(v===2){let k=1;while(k<16&&at2(i,j-k)!==1)k++;const z=(i*5+((j*3)|0))%23;let c=k<=1+(hash(i,1,n)*3|0)?G[0]:k<4?D[0]:k<7+(noise(i/4,0,n)*2|0)?D[1]:k<10?D[2]:D[3];if(k>3&&k<9&&hash(i>>1,j>>1,n+9)>.86)c=k<6?D[0]:D[1];if(z===0&&k>3)c=D[3];if(at2(i,j+1)===0)c=INK;g[j*LW+i]=c}}
  // tufts, pebbles, small flowers
  for(let q=0;q<70;q++){const i=PAD+12+r()*(LW-PAD*2-24)|0,j=PAD+12+r()*(LH-PAD*2-24)|0;if(!at2(i-3,j-3)||at2(i+4,j+5)!==1)continue;const k=q%7;if(L.k==='dunes'){for(let w=0;w<7;w++)put(i+w,j+(w>1&&w<5?0:1),G[0]);if(k===3){put(i,j-3,'#fff6df');put(i+1,j-3,'#e59a86')}}else if(L.k==='rust'){for(const[a,b]of k<4?[[0,0],[1,1],[2,1],[3,2],[3,3]]:[[0,0],[1,0]])put(i+a,j+b,G[0]);if(k===5){put(i,j,D[2]);put(i+1,j,D[3]);put(i,j-1,G[3])}}else{for(const[a,b]of[[0,0],[0,-1],[1,0],[2,0],[2,-1],[3,-2],[-1,-2]])put(i+a,j+b,G[L.k==='frost'?0:b<-1?3:0]);if(k===3&&L.k!=='frost'){const c=L.k==='pines'?'#bfe9d8':r()<.5?'#fff6df':'#ffb0a6';put(i+6,j,c);put(i+5,j+1,c);put(i+7,j+1,c);put(i+6,j+2,c);put(i+6,j+1,'#ffd24a')}}}
  L.top=lay(canvas(LW,LH),g,LW,LH);
  // foam: two rings that take turns, and the shape as it lies under the water
  L.foam=[0,1].map(f=>{const h=new Array(LW*LH).fill(0),ring=(a,b,c)=>{for(let j=0;j<LH;j++)for(let i=0;i<LW;i++){if(lit[j*LW+i])continue;let d=99;for(let y=-b;y<=b;y++)for(let x=-b;x<=b;x++)if(at2(i+x,j+y)){const e=Math.hypot(x,y*1.100);if(e<d)d=e}if(d>a&&d<=b&&(a<2||noise(i/5+f*9,j/5,n+60)>.44))h[j*LW+i]=c}};ring(0,1.500+f,'#e6fbf0');ring(4+f,5+f,'#7fd6cf');return lay(canvas(LW,LH),h,LW,LH)});
  const u=new Array(LW*LH).fill(0);for(let j=0;j<LH;j++)for(let i=0;i<LW;i++)if(lit[j*LW+i]===1)u[j*LW+i]=noise(i/9,j/7,n+70)>.55?'#35a0a5':'#2b929b';L.deep=lay(canvas(LW,LH),u,LW,LH);return L}
const SEA=(()=>{const f=q=>draw(96,96,P=>{const r=seed(5);P.box(0,0,96,96,'#1f8491');for(let i=0;i<26;i++){const x=r()*88|0,y=r()*94|0,w=3+r()*6|0,o=q?1:0;P.box(x+o,y,w-o,1,i%3?'#2a949d':'#58bdb9');if(i%4===0)P.box(x+2,y+1,w-3>0?w-3:1,1,'#1a7685')}},0);return{get f(){return this._||(this._=[f(0),f(1)])}}})();
const SHADE=(()=>{const m={};return(w,h)=>m[w+'_'+h]||(m[w+'_'+h]=draw(w,h,P=>P.ball(w/2,h/2,w/2,h/2,[INK]),0))})();
const CLOUD=[0,1].map(n=>({get s(){return this._||(this._=draw(120,60,P=>{for(const[x,y,a,b]of n?[[34,34,30,16],[66,26,30,20],[90,38,26,14]]:[[40,30,34,20],[78,34,34,18]])P.ball(x,y,a,b,[INK])},0))}}));

const landAt=(x,y)=>{const a=Math.floor(x/(PW*TILE)),b=Math.floor(y/(PH*TILE));return LANDS.findIndex(l=>l.gx===a&&l.gy===b)};
const litAt=(x,y)=>{const n=landAt(x,y);if(n<0||!S.land.includes(n))return 0;const L=LANDS[n],i=(x-L.gx*PW*TILE+PAD)|0,j=(y-L.gy*PH*TILE+PAD)|0;return L.lit?L.lit[j*LW+i]:0};
/** What joins two crumbs: a bridge when both are up, a sign when one still lies below. */
let JOIN=[];
function joints(){JOIN=[];for(let a=0;a<LANDS.length;a++)for(let b=0;b<LANDS.length;b++){const A=LANDS[a],B=LANDS[b],dx=B.gx-A.gx,dy=B.gy-A.gy;if(Math.abs(dx)+Math.abs(dy)!==1)continue;const up=S.land.includes(a)&&S.land.includes(b);if(up&&a>b||!S.land.includes(a))continue;
  const o=dx?{x:(Math.max(A.gx,B.gx))*PW*TILE,y:(A.gy*PH+5.500)*TILE}:{x:(A.gx*PW+6.500)*TILE,y:Math.max(A.gy,B.gy)*PH*TILE};JOIN.push({...o,v:!!dy,up,a,b})}}
const onBridge=(x,y)=>{for(const j of JOIN)if(j.up&&(j.v?Math.abs(x-j.x)<6&&Math.abs(y-j.y)<24:Math.abs(y-j.y)<6&&Math.abs(x-j.x)<24))return true;return false};
const ground=(x,y)=>litAt(x,y)===1||onBridge(x,y);
/** What stands on which tile: a thing that grows, or something built (two tiles each way). */
let OCC=new Array(GW*GH).fill(null);
function settle(){OCC.fill(null);for(const o of S.obj)OCC[o.y*GW+o.x]=o;for(const w of S.works)for(let j=0;j<2;j++)for(let i=0;i<2;i++)OCC[(w.y+j)*GW+w.x+i]=w}
const tileFree=(x,y)=>x>=0&&y>=0&&x<GW&&y<GH&&[[8,8],[2,3],[14,3],[2,14],[14,14]].every(([a,b])=>litAt(x*TILE+a,y*TILE+b)===1);
const solidR=o=>THINGS[o.k]?THINGS[o.k].r:0;
function canStand(x,y,fx,fy){if(!ground(x-3,y)||!ground(x+3,y)||!ground(x,y+2)||!ground(x,y-2))return false;const a=Math.floor(x/TILE),b=Math.floor(y/TILE);for(let j=b-1;j<=b+1;j++)for(let i=a-1;i<=a+1;i++){const o=j>=0&&i>=0&&OCC[j*GW+i];if(!o)continue;if(WORKS[o.k]){const X=o.x*TILE,Y=o.y*TILE;if(x>X-1&&x<X+33&&y>Y+10&&y<Y+33&&!(fx>X-1&&fx<X+33&&fy>Y+10&&fy<Y+33))return false}else{const r=solidR(o);if(r){const d=Math.hypot(x-o.x*TILE-8,y-o.y*TILE-10);if(d<r+2&&d<Math.hypot(fx-o.x*TILE-8,fy-o.y*TILE-10))return false}}}return true}
/** The way over the tiles to one beside (or on) the goal. */
function way(sx,sy,gx,gy,near,thru){const a=Math.floor(sx/TILE),b=Math.floor(sy/TILE),from=new Int32Array(GW*GH).fill(-1),s=b*GW+a,Q=[s];from[s]=s;const pass=(x,y)=>{if(x<0||y<0||x>=GW||y>=GH||!ground(x*TILE+8,y*TILE+8))return false;const o=OCC[y*GW+x];return!o||!WORKS[o.k]&&(thru||!solidR(o))};let best=s,bd=1e9;
  for(let h=0;h<Q.length;h++){const q=Q[h],x=q%GW,y=q/GW|0,d=Math.hypot(x+.5-gx/TILE,y+.5-gy/TILE);if(d<bd){bd=d;best=q}if(d<=near)break;for(const[i,j]of[[1,0],[-1,0],[0,1],[0,-1],[1,1],[1,-1],[-1,1],[-1,-1]]){const n=(y+j)*GW+x+i;if(!pass(x+i,y+j)||from[n]>=0||i&&j&&(thru||!pass(x+i,y)||!pass(x,y+j)))continue;from[n]=q;Q.push(n)}}
  const p=[];for(let q=best;q!==s;q=from[q])p.push([(q%GW)*TILE+8,(q/GW|0)*TILE+8]);return{p:p.reverse(),d:bd}}
