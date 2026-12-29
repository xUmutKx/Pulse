/* Every Box: a room with its things in it, ready to be looked at. */
const SPR=new Map();
/** the picture of a thing in a shape and turn */
function thingSprite(id,f,r){const k=id+'~'+f+r;let s=SPR.get(k);if(!s){s=R3.draw(solids(T[id],Rules.draws(f)),r);SPR.set(k,s);if(SPR.size>900)SPR.delete(SPR.keys().next().value)}return s}
/** what Room.compose wants, from placed things */
function listOf(R,l){return l.map(i=>{if(!i||i.out)return null;const s=R.byId[i.s],t=T[i.id];return{s:thingSprite(i.id,i.f,i.r),x:i.x,y:i.y,z:i.z,fw:i.w,fd:i.d,fh:i.h,hid:s&&!R.isOpen(s),wall:i.f==='wall'?(s&&s.s||'r'):0,hang:i.f==='hook'||i.f==='rod',mat:t.mat,lamp:t.lamp,on:i.off?0:1}})}
