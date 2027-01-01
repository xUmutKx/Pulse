/* Load Bearing: keeps the skins in step with what is there. A piece that comes loose takes its old skin along; what needs a new one is made a few at a time,
   and a thing only starts to move once it can be seen. */
'use strict';
class View{
  constructor(gfx,w){this.g=gfx;this.w=w;this.q=[];this.ghosts=[];this.budget=5;this.st=[];for(let y=0;y<w.ch;y++)for(let z=0;z<w.cd;z++)for(let x=0;x<w.cw;x++)this.st.push({x:x*32,y:y*32,z:z*32,m:null,g:null,i:this.st.length});this.groups=[];this.made=0}
  /** All skins of a new map, in bites: call until it gives 1. */
  *all(){const w=this.w;let n=0;for(const k of this.st){this.still(k);if(++n%24===0)yield n/this.st.length}w.dirty.fill(0);w.dirtyList.length=0;this.g.lightNew(w);this.g.smDirty=true;yield 1}
  bare(k){const w=this.w,a=k.x>>3,b=k.y>>3,c=k.z>>3;for(let y=b;y<Math.min(w.h8,b+4);y++)for(let z=c;z<Math.min(w.d8,c+4);z++){const r=(z+y*w.d8)*w.w8;for(let x=a;x<Math.min(w.w8,a+4);x++)if(w.c8[x+r])return false}return true}
  still(k){const w=this.w,g=this.g;if(this.bare(k)){if(k.m){g.free(k.m);k.m=null}if(k.g){g.free(k.g);k.g=null}return 0}pad(w.v,w.W,w.H,w.D,k.x,k.y,k.z,1);const r=skin();k.m=g.put(r.a,r.na,k.m);k.g=g.put(r.g,r.ng,k.g);this.made++;return 1}
  one(b,k){if(b.gone&&!b.ghostly)return;const r0=pad(b.v,b.sx,b.sy,b.sz,k.x,k.y,k.z,0);if(!r0){if(k.m)this.g.free(k.m);if(k.g)this.g.free(k.g);k.m=k.g=null;return}const r=skin();k.m=this.g.put(r.a,r.na,k.m);k.g=this.g.put(r.g,r.ng,k.g);this.made++}
  grid(b){b.chunks=[];for(let y=0;y<b.sy;y+=32)for(let z=0;z<b.sz;z+=32)for(let x=0;x<b.sx;x+=32)b.chunks.push({x,y,z,m:null,g:null})}
  adopt(b){this.grid(b);const w=this.w,need=[],old=b.was;for(const k of b.chunks){let got=false;if(old){const i=(b.ox+k.x>>5)+(b.oz+k.z>>5)*w.cw+(b.oy+k.y>>5)*w.cw*w.cd,s=this.st[i];if(s&&(s.m||s.g)&&!old.has(i)&&this.bare(s)){k.m=s.m;k.g=s.g;s.m=s.g=null;got=true}}if(!got)need.push(k)}b.was=null;if(need.length<=2){for(const k of need)this.one(b,k);return}this.hold([b],need.map(k=>[b,k]),null)}
  hold(bodies,todo,ghost){const G={left:todo.length,bodies,ghost};for(const b of bodies){b.skinless=true;if(!b.hold)b.hold=1}for(const[b,k]of todo)this.q.push([b,k,G]);if(ghost)this.ghosts.push(ghost)}
  remesh(b){if(!b.dirt)return;for(const h of b.dirt){const X=h&63,Z=h>>6&63,Y=h>>12,k=b.chunks.find(k=>k.x>>5===X&&k.y>>5===Y&&k.z>>5===Z);if(!k||k.due)continue;if(b.chunks.length<=2)this.one(b,k);else{k.due=true;this.q.push([b,k,null])}}b.dirt=null}
  shatter(b,out,stay){const todo=[],P=[];for(const k of out){if(k===b)continue;this.grid(k);P.push(k);for(const c of k.chunks)todo.push([k,c])}if(todo.length<=4){for(const[k,c]of todo)this.one(k,c);if(!stay)b.ghostly=false;return}if(!stay){b.ghostly=true}this.hold(P,todo,stay?null:b)}
  drop(b){if(b.ghostly)return;this.q=this.q.filter(e=>{if(e[0]!==b)return true;if(e[2])this.fin(e[2]);return false});for(const k of b.chunks){this.g.free(k.m);this.g.free(k.g);k.m=k.g=null}b.chunks=[]}
  fin(G){if(--G.left>0)return;for(const b of G.bodies){b.skinless=false;if(b.hold===1){b.hold=0;b.still=0}}if(G.ghost){const b=G.ghost;this.ghosts.splice(this.ghosts.indexOf(b),1);b.ghostly=false;this.drop(b)}}
  /** A few skins every picture. */
  tick(eye){const t=now(),w=this.w;let n=0;while(this.q.length){const[b,k,G]=this.q.shift();k.due=false;this.one(b,k);if(G)this.fin(G);n++;if(now()-t>this.budget)return}
    const L=w.dirtyList;if(!L.length)return;while(L.length){let bi=0,bd=1e18;for(let i=0;i<L.length;i++){const s=this.st[L[i]],d=(s.x+16-eye[0])**2+(s.y+16-eye[1])**2+(s.z+16-eye[2])**2;if(d<bd){bd=d;bi=i}}const i=L[bi];L[bi]=L[L.length-1];L.pop();w.dirty[i]=0;this.still(this.st[i]);if(now()-t>this.budget)break}this.g.smDirty=true}
  movers(list){return this.ghosts.length?list.concat(this.ghosts):list}
  free(){for(const k of this.st){this.g.free(k.m);this.g.free(k.g)}this.st=[];for(const b of this.ghosts)for(const k of b.chunks){this.g.free(k.m);this.g.free(k.g)}}
}
if(typeof module!=='undefined')module.exports=0;
