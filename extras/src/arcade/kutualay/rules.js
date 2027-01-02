'use strict';
/* Shoebox Brigade: the rules alone, nothing drawn and nothing of the page. Everything lies at x (the lane, -3.6..3.6) and d (how far along the floor).
   A march is made of rows, read one after the other, 14 apart; '>n' asks for another distance before the next one:
     g A B      two cards on the string: +n -n xn /n, drum, can (cannon), glue
     b S n      n dust puffs at the left, right, middle or all over (L R C W); B S n is heavy lumps
     t S        drawing pins across the floor with one way through (L C R)
     m n        n marbles rolling from side to side
     boss h     Grandfather Dust with h to blow away
   [on](what, ...) tells the page what has just happened. */
const LANE=3.6,RUN=6,CAP=600;
const MARCHES=[
  {id:'boards',n:8,rug:0,medal:[25,60,110],rows:['g +6 +12','g +8 -10','b C 6','g +12 x2','b L 12','t C','g -18 +10','b W 22','g x2 drum','B R 2','t L','g +25 x2','b W 34','>18']},
  {id:'rug',n:16,rug:1,medal:[35,80,130],rows:['g +16 drum','b L 11','m 1','g x2 +18','b R 16','B C 1','g -24 glue','t R','b W 24','g can +20','m 2','b L 22','B R 2','g x2 +30','t C','b W 34','g -50 x2','B W 4','>18']},
  {id:'grandfather',n:22,rug:0,medal:[30,80,150],rows:['g +16 can','b R 13','g x2 glue','t L','b W 22','g drum +26','m 2','B L 3','g -40 x2','b W 36','t C','g +30 x2','>20','boss 1900']},
  /* the desk top: a second floor */
  {id:'desk',n:18,rug:0,floor:1,medal:[25,60,110],rows:['g +14 drum','b L 14','g x2 +20','t L','b W 26','g -30 x2','m 2','B R 3','g can +24','b W 36','t R','g /2 +35','B W 5','>18']},
  {id:'inkwell',n:24,rug:1,floor:1,medal:[35,90,160],rows:['g +20 glue','b R 18','t C','g x2 -20','b W 30','m 3','g drum +30','B L 4','g /2 x2','b W 44','t L','g +40 can','B W 6','>18']},
  {id:'ruler',n:26,rug:0,floor:1,medal:[40,100,170],rows:['g x2 +16','b C 20','t R','t L','g -36 x2','b W 40','m 2','g can drum','B R 5','g +44 /2','b W 52','t C','g x2 +30','B W 7','>18']},
  {id:'eraser',n:30,rug:1,floor:1,medal:[30,70,140],rows:['g +24 drum','b W 30','m 3','g x2 glue','B L 5','t R','g /3 +40','b W 54','g can x2','B W 8','t L','t R','g +50 -40','b W 64','>18']},
  {id:'pencilpot',n:40,rug:0,floor:1,medal:[60,160,300],rows:['g x2 +20','b W 30','t C','g drum x2','B W 5','m 3','g +45 /2','b W 50','g can +30','t L','g x2 +60','>20','boss 2600']}];

class March{constructor(def,lv=1,on=()=>{}){Object.assign(this,{def,lv,on,d:0,x:0,tx:0,n:def.n,units:[],close:0,shut:false,drum:0,can:0,glue:0,down:0,gt:5,ct:1,st:0,shots:[],balls:[],foes:[],rows:[],end:null,top:def.n,fell:0,t:0,half:.5,deep:1,files:1,boss:null,stand:0,s:11,pins:0});
    const many=[.75,1,1.25][lv];let d=10,gap=14;for(const r of def.rows){if(r[0]==='>'){gap=+r.slice(1);continue}d+=gap;gap=14;const[k,a,b]=r.split(' ');
      if(k==='g')this.rows.push({k,d,c:[this.card(a),this.card(b)],done:-1});
      else if(k==='b'||k==='B'){const n=Math.max(1,Math.round(+b*many)),w=a==='W'?6.2:3.1,x=a==='L'?-1.9:a==='R'?1.9:0,c=Math.max(1,Math.round(Math.sqrt(n)*(a==='W'?1.7:1)*(k==='B'?.8:1))),g=k==='B'?1.5:.62;for(let i=0;i<n;i++){const f=Math.min(c,n-Math.floor(i/c)*c);this.foes.push({k:k==='B'?1:0,x:clamp(x+(i%c-(f-1)/2)*Math.min(g,w/c)+this.r(-.1,.1),-3.3,3.3),d:d+Math.floor(i/c)*g+this.r(-.12,.12),hp:k==='B'?20:1.7,p:this.r(0,6),hit:0})}}
      else if(k==='t'){const g=a==='L'?-2.1:a==='R'?2.1:0,l=[];for(let j=0;j<3;j++)for(let x=-3.5;x<=3.5;x+=.47){const q=x+(j&1?.23:0);if(Math.abs(q-g)>1.32&&Math.abs(q)<3.55)l.push({x:q+this.r(-.05,.05),d:d+j*.5,a:this.r(0,6)})}this.rows.push({k,d,g,l,lost:0,done:-1})}
      else if(k==='m')for(let i=0;i<+a;i++)this.rows.push({k,d:d+i*3.4,x:0,p:i*2.2+this.r(0,2),w:1.25+i*.2,c:i,done:-1});
      else if(k==='boss'){this.boss={d:d+14,at:d,hp:+a*[.75,1,1.2][lv],max:+a*[.75,1,1.2][lv],x:0,t:0,on:0,wait:2.4,i:0,act:null,near:14,hurt:0,roll:[]}}}
    this.len=this.boss?this.boss.at:d+gap;this.fit(1)}
  /** Its own dice, so that a march is the same every time. */
  r(a,b){this.s=(this.s+0x6D2B79F5)|0;let x=Math.imul(this.s^this.s>>>15,1|this.s);x=x+Math.imul(x^x>>>7,61|x)^x;return a+((x^x>>>14)>>>0)/4294967296*(b-a)}
  card(s){if(/^[a-z]+$/.test(s))return{k:s,v:0,hit:0};const k=s[0],v=+s.slice(1);return{k:k==='-'||k==='+'?'n':k,v:k==='-'?-v:v,v0:v,bad:k==='-',hit:0}}
  get worth(){return Math.max(0,Math.floor(this.n))}
  /** As many figures as the number says: above forty, ten privates are one sergeant. */
  fit(first){const n=this.worth,s=n>40?Math.floor((n-30)/10):0,m=s+n-s*10;while(this.units.length>m)this.units.pop();while(this.units.length<m)this.units.push({x:this.x+this.r(-.6,.6),d:this.d-this.deep-this.r(.2,1),p:this.r(0,6),new:first?0:1,s:0});for(let i=0;i<m;i++)this.units[i].s=i<s?1:0;this.top=Math.max(this.top,n)}
  add(n){this.n=clamp(this.n+n,0,CAP);this.fit()}
  /** Figure i falls over. */
  fall(i,why){const u=this.units[i];if(!u)return;const w=u.s?4:1;this.units.splice(i,1);this.n=Math.max(0,this.n-w);this.down+=w;this.fell+=w;this.on('fall',u,why);this.fit()}
  step(dt,inp){if(this.end)return;this.t+=dt;const B=this.boss,hold=B&&this.d>=B.at;this.shut=!!inp.close;this.close=ease(this.close,this.shut?1:0,9,dt);
    const m=this.units.length,F=this.shut?clamp(Math.ceil(Math.sqrt(m*.6)),1,5):clamp(Math.ceil(Math.sqrt(m*1.15)),1,8),sp=mix(.5,.4,this.close),rk=mix(.46,.4,this.close);this.files=F;this.half=Math.min(F,m)*sp/2;this.deep=Math.ceil(m/F)*rk;
    this.tx=clamp(this.tx+(inp.dx||0)+(inp.ax||0)*6.4*dt,-LANE,LANE);const lim=LANE-Math.min(this.half,2.05)*.94;this.tx=clamp(this.tx,-lim,lim);this.x=ease(this.x,this.tx,13,dt);
    if(hold)this.d=B.at;else this.d+=RUN*dt*(this.t<1?this.t:1);
    for(let i=0;i<m;i++){const u=this.units[i],r=Math.floor(i/F),c=Math.min(F,m-r*F),k=1-Math.exp(-dt*15/(1+r*.22));u.x+=(this.x+(i%F-(c-1)/2)*sp-u.x)*k;u.d+=(this.d-r*rk-u.d)*Math.min(1,k*1.15)+0;if(u.new>0)u.new-=dt*2.5}
    this.fire(dt,hold);this.meet(dt);if(B)this.old(dt,hold);
    if(this.glue&&(this.gt-=dt)<0){this.gt=5;const b=Math.floor(Math.min(.25*this.glue,.6)*this.down);this.down=0;if(b>0){this.add(b);this.on('glue',b)}}
    this.foes=this.foes.filter(f=>f.hp>0&&f.d>this.d-9);if(this.worth<=0){this.end='lost';this.on('lost')}else if(!B&&this.d>=this.len){this.end='won';this.on('won')}}
  fire(dt,hold){const n=this.worth,B=this.boss;if(!this.shut&&n>0){const rate=Math.min(15,2.4+n*.13)*(1+.12*this.drum),dmg=n**.86*.95*(1+.4*this.drum)/rate;this.st-=dt;while(this.st<0){this.st+=1/rate;const f=Math.min(this.files,this.units.length),u=this.units[this.r(0,f)|0];if(u){this.shots.push({x:u.x,d:this.d+.5,e:this.d+17,dmg});this.on('shot',u)}}}
    if(this.can&&(this.ct-=dt)<0){let b=null;for(const f of this.foes)if(f.d>this.d+2&&f.d<this.d+17&&(!b||f.d<b.d))b=f;if(!b&&B&&hold&&B.hp>0)b={x:B.x,d:B.d-1};if(b){this.ct=1.7/this.can;this.balls.push({x0:this.x+(this.half+.6)*(this.balls.length&1?-1:1),d0:this.d,x:b.x,d:b.d-(b.hp?.8:0),t:0,dmg:9+n*.16});this.on('boom')}else this.ct=.2}
    for(const s of this.shots){const was=s.d;s.d+=24*dt;for(const f of this.foes)if(s.dmg>0&&f.hp>0&&f.d>was-.3&&f.d<s.d+.2&&Math.abs(f.x-s.x)<(f.k?.72:.36)){const q=Math.min(f.hp,s.dmg);f.hp-=q;s.dmg-=q;f.hit=1;if(f.hp<=.01){f.hp=0;this.on('puff',f)}}
      for(const r of this.rows)if(r.k==='g'&&r.done<0&&s.dmg>0&&r.d>was-.2&&r.d<=s.d){this.poke(r,r.c[s.x<0?0:1],s.dmg);s.dmg=0;this.on('tick',s.x,r.d)}
      if(B&&B.hp>0&&s.dmg>0&&s.d>B.d-1.7&&Math.abs(s.x-B.x)<2.15){B.hp-=s.dmg;s.dmg=0;B.hurt=1;this.on('fluff',s.x,B.d-1.7)}if(s.d>s.e)s.dmg=0}
    this.shots=this.shots.filter(s=>s.dmg>0);for(const b of this.balls){b.t+=dt/.55;if(b.t>=1){this.on('crash',b.x,b.d);for(const f of this.foes)if(Math.hypot(f.x-b.x,f.d-b.d)<1.7){f.hp-=b.dmg;f.hit=1;if(f.hp<=0)this.on('puff',f)}if(B&&B.hp>0&&Math.hypot(B.x-b.x,B.d-b.d)<3){B.hp-=b.dmg*1.6;B.hurt=1}}}this.balls=this.balls.filter(b=>b.t<1)}
  /** Corks on a card: a plus grows, a minus is beaten up towards a plus. */
  poke(r,c,dmg){c.hit=1;if(c.k!=='n')return;const was=c.v;c.v=Math.min(c.v+dmg*(c.v<0?.3:.11),c.bad?c.v0*.7:c.v0*2+6);if(was<0&&c.v>=0)this.on('turn',r,c)}
  meet(dt){for(const r of this.rows){if(r.k==='g'){for(const c of r.c)c.hit=Math.max(0,c.hit-dt*6);if(r.move&&r.done<0)r.d-=r.move*dt;if(r.done<0&&this.d>=r.d){const i=this.x<0?0:1,c=r.c[i],a=this.worth;r.done=i;r.t=this.t;if(c.k==='n')this.add(c.v<0?Math.ceil(c.v):Math.floor(c.v));else if(c.k==='x')this.add(a*(c.v-1));else if(c.k==='/')this.add(-(a-Math.floor(a/c.v)));else this[c.k]++;this.on('gate',c,this.worth-a,r)}}
      else if(r.k==='t'){if(r.d<this.d+1&&r.d>this.d-this.deep-2){for(const p of r.l)for(let i=this.units.length-1;i>=0;i--){const u=this.units[i];if(u&&Math.abs(u.x-p.x)<.25&&Math.abs(u.d-p.d)<.16){r.lost++;this.fall(i,'pin')}}}else if(r.done<0&&r.d<this.d-this.deep-2){r.done=1;if(!r.lost&&this.worth>20)this.on('clean')}}
      else if(r.k==='m'){if(r.off){r.off+=dt;r.x+=r.v*dt;continue}r.x=Math.sin(this.t*r.w+r.p)*3.05;r.got=r.got||0;/* so many figures take the run out of a marble */if(r.got>=8){r.off=.01;r.v=Math.cos(this.t*r.w+r.p)<0?-5:5;continue}if(r.d<this.d+1&&r.d>this.d-this.deep-1)for(let i=this.units.length-1;i>=0;i--){const u=this.units[i];if(u&&r.got<8&&Math.hypot(u.x-r.x,u.d-r.d)<.62){r.got++;this.fall(i,'marble')}}}}
    for(const f of this.foes){f.hit=Math.max(0,f.hit-dt*6);const q=f.d-this.d;if(q>24||f.hp<=0)continue;f.up=1;f.d-=(f.k?1.1:1.9)*dt;if(q>0)f.x+=clamp(this.x-f.x,-1,1)*(f.k?.5:.9)*dt;if(q<.4&&q>-this.deep&&Math.abs(f.x-this.x)<this.half+.25){f.hp=0;this.on('puff',f);const k=f.k?7:1;for(let j=0;j<k&&this.worth>0;j++){let b=-1,e=9;for(let i=0;i<this.units.length;i++){const u=this.units[i],h=Math.hypot(u.x-f.x,u.d-f.d);if(h<e){e=h;b=i}}if(b<0)break;const u=this.units[b];if(u.s){this.n-=1;this.down++;this.fell++;this.fit()}else this.fall(b,'dust')}}}}
  /** Grandfather Dust. He sways, and does one thing after another; he also comes closer, so there is no waiting him out. */
  old(dt,hold){const B=this.boss;B.hurt=Math.max(0,B.hurt-dt*5);if(!hold)return;if(!B.on){B.on=1;this.on('boss')}if(B.hp<=0){if(!B.dead){B.dead=.001;this.foes.length=0;B.roll.length=0;B.act=null;this.on('bossdown')}B.dead+=dt;if(B.dead>2.6){this.end='won';this.on('won')}return}
    B.t+=dt;B.near=Math.max(4,14-B.t*.135);B.d=this.d+B.near;B.x=Math.sin(B.t*.62)*1.9;if(B.near<=4){this.n=0;return}
    for(const o of B.roll){o.d-=7.5*dt;o.got=o.got||0;for(let i=this.units.length-1;i>=0;i--){const u=this.units[i];if(u&&o.got<10&&Math.hypot(u.x-o.x,u.d-o.d)<o.r){o.got++;this.fall(i,'button')}}}B.roll=B.roll.filter(o=>o.d>this.d-9);
    const A=B.act;if(!A){if((B.wait-=dt)<0){const k=['puff','spit','cards','button','both','spit','cards','puff','button'][B.i++%9];B.act={k,t:0,i:0};if(k==='puff'){const l=this.x<0;B.act.z=[l?[-3.7,-.1]:[.1,3.7]]}else if(k==='both')B.act.z=[[-3.7,-1.45],[1.45,3.7]];else if(k==='cards'){const o=[['+30','x2'],['glue','+45'],['drum','-20'],['x2','can']][Math.floor(B.i/4)%4];this.rows.push({k:'g',d:B.d-1,c:o.map(s=>this.card(s)),done:-1,move:3.1});this.on('cards');B.act=null;B.wait=3.2}if(B.act)this.on('act',k)}return}
    A.t+=dt;if(A.z){if(A.t>1.5&&!A.hit){A.hit=1;A.left=6+Math.ceil(this.units.length*.5);this.on('gust',A.z)}if(A.t>1.5&&A.t<2.1)for(let i=this.units.length-1;i>=0;i--){const u=this.units[i];if(u&&A.left>0&&A.z.some(q=>u.x>q[0]&&u.x<q[1])&&B.d-u.d<(A.t-1.5)*40){A.left--;this.fall(i,'gust')}}if(A.t>2.3){B.act=null;B.wait=1.3}}
    else if(A.k==='spit'){const n=Math.round([7,10,13][this.lv]*(1+B.t*.012));if(A.t>.5+A.i*.07&&A.i<n){A.i++;this.foes.push({k:0,x:clamp(B.x+this.r(-1.8,1.8),-3.3,3.3),d:B.d-1.5-this.r(0,.6),hp:2.1,p:this.r(0,6),hit:0,up:1})}if(A.i>=n){B.act=null;B.wait=1.6}}
    else if(A.k==='button'){if(A.t>.55+A.i*.8&&A.i<3){A.i++;B.roll.push({x:this.x,d:B.d-1.8,r:.62,c:A.i});this.on('roll')}if(A.i>=3&&A.t>3){B.act=null;B.wait=1}}}
  get medal(){return this.def.medal.filter(v=>this.worth>=v).length}}
