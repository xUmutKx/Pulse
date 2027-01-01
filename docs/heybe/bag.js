/* The saddlebag: two pouches of three columns, goods that take room, turn, touch and weigh. Knows nothing of pictures. */
const COLS=3,ROW_MAX=6;
const turned=(()=>{const m={};return(id,r)=>m[id+r]||(m[id+r]=(()=>{let c=WARE[id].c.map(q=>[...q]);for(let i=0;i<r%4;i++){const h=Math.max(...c.map(q=>q[1]));c=c.map(([x,y])=>[h-y,x])}return c})())})();
const span=(id,r)=>{const c=turned(id,r);return[Math.max(...c.map(q=>q[0]))+1,Math.max(...c.map(q=>q[1]))+1]};
class Bag{
  constructor(o={}){this.rows=o.rows||3;this.items=(o.items||[]).filter(i=>WARE[i.id]);this.loose=(o.loose||[]).filter(i=>WARE[i.id])}
  get data(){const f=l=>l.map(({id,g,p,x,y,r})=>({id,g,p,x,y,r}));return{rows:this.rows,items:f(this.items),loose:f(this.loose)}}
  at(p,x,y,but){return this.items.find(i=>i!==but&&i.p===p&&turned(i.id,i.r).some(c=>c[0]+i.x===x&&c[1]+i.y===y))}
  fits(it,p,x,y,r=it.r){return turned(it.id,r).every(c=>{const a=c[0]+x,b=c[1]+y;return a>=0&&b>=0&&a<COLS&&b<this.rows&&!this.at(p,a,b,it)})}
  /** The one alike on which it would be laid, to make the next grade. */
  twin(it,p,x,y,r=it.r){if(it.g>=3)return null;const s=new Set;for(const c of turned(it.id,r)){const q=this.at(p,c[0]+x,c[1]+y,it);if(q)s.add(q)}for(const q of s)if(q.id===it.id&&q.g===it.g)return q;return null}
  put(it,p,x,y,r=it.r){this.drop(it);Object.assign(it,{p,x,y,r});this.items.push(it)}
  drop(it){this.items=this.items.filter(q=>q!==it);this.loose=this.loose.filter(q=>q!==it)}
  lay(it){this.drop(it);this.loose.push(it)}
  /** First place where it goes in, turned if need be. */
  room(it){for(const r of[it.r,it.r+1&3])for(const p of[0,1])for(let y=0;y<this.rows;y++)for(let x=0;x<COLS;x++)if(this.fits(it,p,x,y,r))return{p,x,y,r};return null}
  /** Turns it where it lies, shifting a little if it must. */
  turn(it){for(let k=1;k<4;k++){const r=(it.r+k)%4;if(JSON.stringify(turned(it.id,r))===JSON.stringify(turned(it.id,it.r)))continue;for(const[dx,dy]of[[0,0],[-1,0],[1,0],[0,-1],[0,1],[-1,-1],[1,1],[-2,0],[0,-2]])if(this.fits(it,it.p,it.x+dx,it.y+dy,r)){it.r=r;it.x+=dx;it.y+=dy;return true}}return false}
  near(it){const s=new Set;for(const c of turned(it.id,it.r))for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const q=this.at(it.p,it.x+c[0]+a,it.y+c[1]+b,it);if(q)s.add(q)}return[...s]}
  /** Does the one help the other? */
  helps(a,b){const A=WARE[a.id],B=WARE[b.id];if(A.ch){if(a.id==='tea')return false;return a.id==='plume'?b.id!=='plume':!B.ch}return!B.ch&&A.f===B.f}
  links(){const l=[];for(const a of this.items)for(const b of this.near(a))if(this.helps(a,b)&&!(this.helps(b,a)&&this.items.indexOf(a)>this.items.indexOf(b)))l.push([a,b]);return l}
  weigh(){const w=[0,0];for(const i of this.items)if(!this.near(i).some(q=>q.id==='plume'))w[i.p]+=WARE[i.id].w;return w}
  /** 1 even, 0 as usual, -1 lopsided. */
  get poise(){const[a,b]=this.weigh(),d=Math.abs(a-b);return a+b<2?0:d<=1?1:d<=3?0:-1}
  stats(it){const w=WARE[it.id],s={it,w,d:w.d*GR.d[it.g],cd:w.cd*GR.cd[it.g],r:w.r,crit:.04,pierce:w.pierce||0,kin:0};let m=1,h=1;
    for(const q of this.near(it)){const v=WARE[q.id].v/100*GR.m[q.g];if(q.id==='whet')m+=v;else if(q.id==='oil')h+=v;else if(q.id==='thimble'){m+=v;h+=v*.6}else if(q.id==='shoe')s.crit+=v;else if(q.id==='spool'){s.r*=1+v;s.pierce+=1+(q.g>1)}else if(this.helps(q,it)){m+=.1;s.kin++}}
    s.d*=m;s.cd/=h;return s}
  arms(){return this.items.filter(i=>!WARE[i.id].ch).map(i=>this.stats(i))}
  heal(){return this.items.filter(i=>i.id==='tea').reduce((n,i)=>n+Math.round(WARE.tea.v*GR.m[i.g]),0)}
}
const val=i=>Math.round(WARE[i.id].v*GR.m[i.g]),price=(id,g,wave)=>Math.round(WARE[id].$*GR.$[g]*(1+wave*.055)),worth=i=>Math.max(2,Math.round(WARE[i.id].$*GR.$[i.g]*.5));
