'use strict';
/* The first nine rooms of the first chapter, set by hand: each teaches one thing, first where nothing hurts, then over thorns.
   They took the place of nine built rooms that asked for everything at once; the numbers of the rooms that hold a note are the same as before, so old records fit. */
const P=require('../phys.js'),G=require('../gen.js');
function R(w,h,start,end,f){const c=new Uint8Array(w*h),e=[],top=new Int16Array(w).fill(-1);
  const o={/** rock from the row y down to the foot */g(a,b,y){for(let x=a;x<=b;x++)for(let j=y;j<h;j++)c[j*w+x]=1},/** a pit from a to b whose floor is at y, with thorns or without */pit(a,b,y,th){o.g(a,b,y);if(th)for(let x=a;x<=b;x++)c[(y-1)*w+x]=4},/** hanging rock */s(a,b,y,n){for(let x=a;x<=b;x++)for(let j=y;j<y+n;j++)c[j*w+x]=1},plank(a,b,y){for(let x=a;x<=b;x++)c[y*w+x]=3},note(x,y){e.push({k:'n',x:Math.round(x*8-2),y:Math.round(y*8),w:12,h:12})},
   /** stone is never cut with a ruler: the sides of pillars swell and shrink below their tops */rough(s){const r=G.rng(s),q=c.slice();for(let y=2;y<h;y++)for(let x=1;x<w-1;x++){const i=y*w+x;if(q[i])continue;const L=q[i-1]===1,Z=q[i+1]===1;if((L||Z)&&!(L&&Z)){const k=L?i-1:i+1;if(q[k-w]===1&&q[k-2*w]===1&&q[k-3*w]===1&&q[i+w]!==4&&q[i]!==4&&q[i-w]===0&&Math.sin((y*.9+x*2.1+s))>.35&&r()<.8&&!o.free.some(f=>x>=f[0]&&x<=f[1]&&y>=f[2]&&y<=f[3]))c[i]=1}}},free:[]};
  f(o);const room={w,h,g:null,cells:c,e,x:[{s:'R',a:end-4,b:end+1}],sx:40,sy:start*8-11,sf:1,en:'L',seq:[]};return P.link(room)}
module.exports=[
// 1: walk and jump, nothing hurts
R(58,24,17,15,o=>{o.g(0,11,17);o.pit(12,14,19);o.g(15,22,17);o.g(23,29,15);o.g(30,35,12);o.pit(36,39,15);o.g(40,46,12);o.g(47,57,15);o.note(33,8.2)}),
// 2: the longer you hold it, the further you come
R(58,24,16,14,o=>{o.g(0,10,16);o.pit(11,13,21,1);o.g(14,20,16);o.pit(21,24,21,1);o.g(25,31,16);o.pit(32,36,21,1);o.g(37,43,15);o.pit(44,48,21,1);o.g(49,57,14);o.note(34.5,11.4)}),
// 3: hold on and climb
R(58,24,18,9,o=>{o.g(0,14,18);o.g(15,23,12);o.g(24,33,17);o.g(34,40,10);o.pit(41,44,20,1);o.g(45,57,9);o.free.push([24,33,0,23])}),
// 4: the dash: over a pit that forgives, then over two that do not
R(66,24,15,14,o=>{o.g(0,13,15);o.pit(14,22,17);o.g(23,30,15);o.pit(31,38,20,1);o.g(39,46,15);o.pit(47,54,20,1);o.g(55,65,14)}),
// 5: the dash goes up as well
R(62,26,19,10,o=>{o.g(0,26,19);o.s(16,23,12,2);o.pit(27,61,23,1);o.s(28,34,12,2);o.s(39,45,7,2);o.g(50,61,10)}),
// 6: across and up, hold on, climb over
R(64,25,17,12,o=>{o.g(0,10,17);o.pit(11,16,22,1);o.g(17,22,12);o.pit(23,28,22,1);o.g(29,35,9);o.pit(36,40,22,1);o.g(41,47,14);o.pit(48,53,22,1);o.g(54,63,12);o.note(32.5,2.6)}),
// 7: from wall to wall
R(54,27,22,7,o=>{o.g(0,20,22);o.s(9,11,3,14);o.g(17,26,7);o.pit(27,31,20,1);o.g(32,38,7);o.pit(39,42,20,1);o.g(43,53,7);o.free.push([11,17,0,26])}),
// 8: down, hold on, far across
R(66,25,8,10,o=>{o.g(0,9,8);o.pit(10,14,22,1);o.g(15,21,13);o.pit(22,26,22,1);o.g(27,33,14);o.pit(34,38,22,1);o.g(39,45,9);o.pit(46,53,22,1);o.g(54,65,10);o.note(30.5,7)}),
// 9: a little of everything
R(74,25,18,12,o=>{o.g(0,9,18);o.pit(10,13,22,1);o.g(14,19,17);o.pit(20,24,22,1);o.g(25,30,11);o.pit(31,38,22,1);o.g(39,45,12);o.pit(46,50,22,1);o.g(51,56,8);o.pit(57,61,22,1);o.g(62,73,12);o.note(53.5,2.4)})];
module.exports.forEach((r,i)=>r.seed=i);
if(require.main===module){const{solve}=require('./solve.js'),H=require('./hand.js');module.exports.forEach((r,i)=>{const q=solve(r,{max:200000});const n=r.notes.length?solve(r,{goal:'note',max:200000}):null,n2=n&&solve(r,{from:n.end,max:200000});const z=H.room(r,{err:3.5});console.log(i+1,q?q.keys.length:'NO WAY',r.notes.length?(n2?'note ok':'NOTE!'):'',z.lost?'lost':'',z.hops.map(h=>Math.round(h.p*100)).join(' '))})}
