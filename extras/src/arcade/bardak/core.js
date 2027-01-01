/* One More Glass: the sums. Everything here can run without a page (tools/sim.js does). */
const fresh=()=>({v:1,born:Date.now(),last:Date.now(),n:0,all:0,hand:0,taps:0,h:HELP.map(()=>0),u:{},g:0,met:{},best:0,x:{},laid:0,snd:1,open:0,cps:0,time:0});
let S=fresh();
const has=id=>!!S.u[id];
/* the brew: 0 cold .. 100 bitter. The perfect red lies between; held, it grows */
const Brew={v:0,joy:0,held:0,lo:()=>has('b2')?42:48,hi:()=>has('b2')?84:78,top:()=>has('b3')?4:3,cool:()=>has('b1')?5:7.5,
 get in(){return this.v>=this.lo()&&this.v<=this.hi()},get mul(){return this.in?1.5+(this.top()-1.5)*this.joy:1},
 tap(){this.v=Math.min(100,this.v+(this.v<this.lo()?5:3.2))},
 tick(d){this.v=Math.max(0,this.v-this.cool()*d);if(this.in){this.joy=Math.min(1,this.joy+d/45);this.held+=d;if(this.held>S.best)S.best=this.held}else{this.joy=Math.max(0,this.joy-d/(this.v>this.hi()?25:9));this.held=0}}};
/* what a guest brought, in seconds left */
const Luck={crowd:0,hands:0,friend:0,tick(d){for(const k of['crowd','hands','friend'])if(this[k]>0)this[k]=Math.max(0,this[k]-d)}};
const tiers=i=>STEP.reduce((n,_,k)=>n+(has('h'+i+k)?1:0),0);
const each=i=>{let r=HELP[i].rate*2**tiers(i);if(i===0&&has('l1'))r*=1+.06*S.h[2];if(i===3&&has('l2'))r*=1+.04*S.h[4];if(i===4&&has('l3'))r*=1+.04*S.h[5];if(i===5&&has('l4'))r*=1+.04*S.h[7];return r};
/** Glasses a second with nobody at the glass. */
const base=()=>{let n=0;for(let i=0;i<HELP.length;i++)n+=S.h[i]*each(i);return n};
const now=()=>base()*Brew.mul*(Luck.crowd>0?5:1);
const perTap=()=>{let n=1;for(const k of['t1','t2','t4'])if(has(k))n*=2;n+=S.cps*((has('t3')?.01:0)+(has('t5')?.02:0)+(has('t6')?.03:0));return n*Brew.mul*(Luck.hands>0?12:1)};
const off=()=>Luck.friend>0?.8:1;
/** The price of k more of helper i, and how many the purse allows. */
const cost=(i,k=1)=>Math.ceil(HELP[i].cost*GROW**S.h[i]*(GROW**k-1)/(GROW-1)*off());
const most=i=>{const a=HELP[i].cost*GROW**S.h[i]*off();let k=Math.max(0,Math.floor(Math.log(S.n*(GROW-1)/a+1)/Math.log(GROW)));while(k>0&&cost(i,k)>S.n)k--;return k};
/* every betterment as one list */
const UPS=[];HELP.forEach((h,i)=>h.up.forEach((n,k)=>UPS.push({id:'h'+i+k,i,k,g:'help',cost:h.cost*PRICE[k],n,d:[h.m[0]+' work twice as fast.',h.m[1]+' iki kat hızlı çalışır.'],when:s=>s.h[i]>=STEP[k]})));
MORE.forEach(m=>UPS.push({id:m[0],g:m[1],cost:m[2],n:m[3],d:m[4],when:m[5]}));UPS.sort((a,b)=>a.cost-b.cost);
const offered=()=>UPS.filter(u=>!S.u[u.id]&&u.when(S));
const gain=n=>{S.n+=n;S.all+=n};
const buy=(i,k=1)=>{const c=cost(i,k);if(k<1||c>S.n)return false;S.n-=c;S.h[i]+=k;S.cps=base();return true};
const take=u=>{const c=Math.ceil(u.cost*off());if(S.u[u.id]||c>S.n)return false;S.n-=c;S.u[u.id]=1;S.cps=base();return true};
/** What was made while nobody was here. */
const away=sec=>{const cap=(has('a3')?48:has('a1')?16:8)*3600,k=has('a3')?1:has('a2')?.75:.5;return{sec:Math.min(sec,cap),n:base()*k*Math.min(sec,cap),full:sec>=cap}};
/** What a guest brings now. */
const gift=r=>{const l=S.cps<1?['order','hands']:['order','order','crowd','hands','friend'];return l[Math.floor(r*l.length)%l.length]};
const order=()=>Math.max(15,Math.min(S.cps*420,S.n*.2+S.cps*60+15));
const numbers=o=>{/* an older or a hurt save still opens: what is missing is filled in */const f=fresh(),n=(v,d)=>typeof v==='number'&&isFinite(v)&&v>=0?v:d,s={...f,...o};for(const k of['n','all','hand','taps','g','best','time'])s[k]=n(o[k],0);s.h=f.h.map((_,i)=>Math.floor(n(o.h&&o.h[i],0)));for(const k of['u','met','x'])s[k]=o[k]&&typeof o[k]==='object'?o[k]:{};s.last=n(o.last,Date.now());return s};
