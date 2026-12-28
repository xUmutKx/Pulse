'use strict';
// Explores a room with the real movement code: from every spot the hero can stand on or cling to, it tries a few hundred
// button sequences and notes where they land and which doors they leave by.
const P=require('../phys.js');const{T,DT,newBody,step}=P;
const IDLE={mx:0,down:0,jp:0,jh:0,dp:0,sp:0},I={mx:0,down:0,jp:0,jh:0,dp:0,sp:0};
const I6=(mx,down,jp,jh,dp,sp)=>{I.mx=mx;I.down=down;I.jp=jp;I.jh=jh;I.dp=dp;I.sp=sp;return I};
function mkWorld(g,over){const H=g.length,W=g[0].length,Q=4,w=W+2*Q,F=new Array(w*(H+2*Q));
  // a border of 4 tiles around: the door openings go on, the rest is rock
  for(let y=-Q;y<H+Q;y++)for(let x=-Q;x<W+Q;x++){const o=x<0||y<0||x>=W||y>=H;let c=g[Math.min(H-1,Math.max(0,y))][Math.min(W-1,Math.max(0,x))];if(c==='b'||c==='G')c='.';if(over&&over[c]!==undefined)c=over[c];if(o)c=c==='.'||c==='w'||c==='-'?'.':'#';F[(y+Q)*w+x+Q]=c}
  return{W,H,at(x,y){x+=Q;y+=Q;return F[(y<0?0:y>=H+2*Q?H+2*Q-1:y)*w+(x<0?0:x>=w?w-1:x)]}}}
function out(p,w){const cy=p.y-18;if(p.x<-6)return'L';if(p.x>w.W*T+6)return'R';if(cy<-4)return'U';if(cy>w.H*T+8)return'D';return''}
function macros(A,cling,lite){const L=[];const dirs=[-1,0,1];
  const ds=A.dash?(lite?[-1,.3]:[-1,.12,.3,.45,.62]):[-1],js=A.wing?(lite?[-1,.33]:[-1,.3,.5]):[-1];
  if(cling){for(const d of dirs)for(const t2 of lite?[0,.13]:[0,.13,.3])for(const dj of js)for(const da of ds)L.push({k:'w',d,t2,dj,da,h:1});L.push({k:'fall'});return L}
  for(const d of dirs)for(const h of lite?[1]:[1,.12])for(const t2 of(d?(lite?[0,.25]:[0,.22,.4]):lite?[.25]:[0,.25]))for(const d2 of(t2?(d?(lite?[-d]:[0,-d]):[-1,1]):[d]))for(const dj of js)for(const da of ds)L.push({k:'j',d,h,t2,d2,dj,da});
  L.push({k:'walk',d:-1},{k:'walk',d:1},{k:'drop'});if(A.dash)L.push({k:'dash',d:-1},{k:'dash',d:1});if(A.auger)L.push({k:'slam'});return L}
class Reach{
  constructor(g,A,over,lite){this.w=mkWorld(g,over);this.A=A;this.nodes=new Map();this.exits=[];this.mg=macros(A,0,lite);this.mw=macros(A,1,lite);this.steps=0}
  key(p,c){return c?'c'+c+Math.round(p.y/20)+'_'+Math.round(p.x/16):'g'+Math.round(p.x/16)+'_'+Math.floor((p.y+2)/T)}
  add(p,c,q){const k=this.key(p,c);if(!this.nodes.has(k)){this.nodes.set(k,{x:p.x,y:p.y,c,ow:p.ow,land:p.landC});q.push(k)}}
  exit(p,s){const e={s,x:p.x,y:p.y,tx:Math.floor(p.x/T),ty:Math.floor((p.y-4)/T)};if(!this.exits.some(o=>o.s===s&&Math.abs(o.tx-e.tx)<3&&Math.abs(o.ty-e.ty)<4))this.exits.push(e)}
  // start: a falling or standing body
  from(x,y,stop){const q=[];const p=newBody(x,y);this.fly(p,()=>IDLE,q,3);while(q.length){const n=this.nodes.get(q.pop());this.expand(n,q);if(stop&&stop(this))return this}return this}
  fly(p,ctl,q,max){const w=this.w,A=this.A;let t=0;while(t<max){const i=ctl(t,p);step(p,i,w,A,DT);t+=DT;this.steps++;if(p.ev&128)return;const o=out(p,w);if(o){this.exit(p,o);return}
      if(p.gr&&t>.03){this.add(p,0,q);return}
      if(A.claw&&p.sl&&t>.05){this.add(p,p.wall||p.wc2,q);return}}}
  expand(n,q){const L=n.c?this.mw:this.mg;
    for(const m of L){const p=newBody(n.x,n.y);
      if(n.c){p.wc=.1;p.wc2=n.c;p.wall=n.c;p.face=n.c}else{p.gr=1;p.coy=.08;p.ow=n.ow;p.dj=1;p.landC=n.land}
      if(m.k==='j')this.fly(p,t=>I6(t<m.t2||!m.t2?m.d:m.d2,0,t===0||(m.dj>0&&Math.abs(t-m.dj)<DT/2),t<m.h||(m.dj>0&&t>=m.dj),m.da>0&&Math.abs(t-m.da)<DT/2,0),q,3);
      else if(m.k==='w')this.fly(p,t=>I6(t<m.t2?-n.c:m.d,0,t===0||(m.dj>0&&Math.abs(t-m.dj)<DT/2),1,m.da>0&&Math.abs(t-m.da)<DT/2,0),q,3);
      else if(m.k==='fall')this.fly(p,()=>IDLE,q,3);
      else if(m.k==='dash')this.fly(p,t=>I6(m.d,0,0,0,t===0,0),q,3);
      else if(m.k==='slam')this.fly(p,t=>I6(0,1,0,0,0,t===0),q,3);
      else if(m.k==='drop'){if(n.ow)this.fly(p,t=>I6(0,1,t===0,0,0,0),q,3)}
      else{ // walk until something happens, dropping a node every half tile
        let lx=p.x,t=0;while(t<4){step(p,I6(m.d,0,0,0,0,0),this.w,this.A,DT);t+=DT;this.steps++;if(p.ev&128)break;const o=out(p,this.w);if(o){this.exit(p,o);break}
          if(p.gr){if(Math.abs(p.x-lx)>=16){lx=p.x;const k=this.key(p,0);if(this.nodes.has(k))break;this.add(p,0,q)}if(p.wall)break}
          else if(A_cling(this.A,p)){this.add(p,p.wall,q);break}}}
    }}
}
function A_cling(A,p){return A.claw&&p.sl&&p.wall}
module.exports={Reach,mkWorld};
