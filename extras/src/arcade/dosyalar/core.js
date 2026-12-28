/* Cold Files: the rules, with no screen. Every line of every paper and phone page can be pinned;
   the lines a case can be solved from carry an id. Texts are "English|Türkçe". */
(function(root){
'use strict';
const CASES=[],C=o=>CASES.push(o);
// more papers, pages, questions and puzzles laid on top of a case, before it is first opened
function X(id,x){const c=CASES.find(q=>q.id===id);if(!c)throw Error('no case '+id);
  for(const k of['doc','link','puz'])if(x[k])c[k]=(c[k]||[]).concat(x[k]);
  for(const k of['chat','dm'])for(const[w,l]of Object.entries(x[k]||{})){c.phone[k]=c.phone[k]||{};c.phone[k][w]=(c.phone[k][w]||[]).concat(l)}
  for(const k of['calls','pics','notes','gps','cal','bank','feed','voices'])if(x[k])c.phone[k]=(c.phone[k]||[]).concat(x[k]);
  for(const[w,l]of Object.entries(x.ask||{})){c.ask[w]=(c.ask[w]||[]).concat(l)}
  (x.proof||[]).forEach((l,i)=>c.end.proof[i].push(...l));
  for(const k of['al','amb','h'])if(x[k])c[k]=x[k]}
function build(c){
  if(c.cl)return c;const cl={};let n=0;
  const add=(id,t,src,k)=>{id=id||'_'+(++n);if(cl[id])throw Error(c.id+': twice '+id);cl[id]={id,t,src,k};return id};
  c.doc.forEach((d,i)=>{const[k,title,a,b,back]=d,o={k,title,i,who:null,lines:[],back:[]};
    if(k==='photo'){o.scene=a;o.items=b.map(p=>({p:p[0],x:p[1],y:p[2],t:p[3],id:add(p[4],p[3],title,'photo')}))}
    else{o.lines=a.map(l=>({t:l[0],id:add(l[1],l[0],title,k)}));if(k==='say')o.who=b;if(b&&k==='map')o.map=b}
    if(back)o.back=back.map(l=>({t:l[0],id:add(l[1],l[0],title,k)}));d.o=o});
  c.docs=c.doc.map(d=>d.o);
  const P=c.phone,lines=(arr,f)=>(arr||[]).map(f);
  const chat=(key,msgs,src)=>msgs.map(m=>({when:m[0],me:m[1],t:m[2],id:add(m[3],m[2],src,key),need:m[4]===undefined?null:m[4]}));
  P.chats=Object.entries(P.chat||{}).map(([w,m])=>({w,m:chat('msg',m,'@'+w)}));
  P.dms=Object.entries(P.dm||{}).map(([w,m])=>({w,m:chat('dm',m,'@'+w)}));
  P.log=lines(P.calls,q=>({when:q[0],w:q[1],dir:q[2],dur:q[3],id:add(q[4],(q[2]==='miss'?'Missed call|Cevapsız arama':q[2]==='in'?'Incoming call|Gelen arama':'Outgoing call|Giden arama'),'#calls','call')}));
  P.log.forEach(e=>{const x=cl[e.id];x.w=e.w;x.when=e.when;x.dur=e.dur});
  P.shots=lines(P.pics,q=>({when:q[0],place:q[1],scene:q[2],items:q[3],t:q[4],id:add(q[5],q[4],'#pics','pic')}));
  P.shots.forEach(e=>{const x=cl[e.id];x.when=e.when;x.place=e.place});
  P.memo=lines(P.notes,q=>({title:q[0],t:q[1],id:add(q[2],q[1],'#notes','note')}));
  P.trail=lines(P.gps,q=>({when:q[0],t:q[1],id:add(q[2],q[1],'#gps','gps')}));P.trail.forEach(e=>cl[e.id].when=e.when);
  P.diary=lines(P.cal,q=>({when:q[0],t:q[1],id:add(q[2],q[1],'#cal','cal')}));P.diary.forEach(e=>cl[e.id].when=e.when);
  P.money=lines(P.bank,q=>({when:q[0],t:q[1],amt:q[2],id:add(q[3],q[1],'#bank','bank')}));P.money.forEach(e=>{cl[e.id].when=e.when;cl[e.id].amt=e.amt});
  P.wall=lines(P.feed,q=>({w:q[0],when:q[1],t:q[2],id:add(q[3],q[2],'#feed','post'),scene:q[4],items:q[5]}));P.wall.forEach(e=>{cl[e.id].w=e.w;cl[e.id].when=e.when});
  for(const g of[...P.chats,...P.dms])g.m.forEach(m=>{cl[m.id].when=m.when;cl[m.id].w=m.me?c.v:g.w});
  c.asks={};for(const[w,l]of Object.entries(c.ask||{}))c.asks[w]=l.map((q,i)=>{const o={w,i,q:q[0],a:q[1],id:add(q[2],q[1],'='+w,'say'),need:q[3]||null,brk:q[4]||null};
    if(o.brk){o.truth=q[5];o.tid=add(q[6],q[5],'='+w,'say')}return o});
  P.voice=lines(P.voices,q=>({when:q[0],w:q[1],t:q[2],snd:q[3],id:add(q[4],q[2],'#voice','voice')}));P.voice.forEach(e=>{cl[e.id].w=e.w;cl[e.id].when=e.when});
  c.puz=(c.puz||[]).map(p=>({...p,need:p.need||null,id:add(p.out[1],p.out[0],p.t,'puz')}));
  const pl=root.PLAY&&root.PLAY[c.id];c.lived=pl?add(pl.out[1],pl.out[0],pl.t,'play'):null;
  // what is rebuilt can be laid before the suspect whose story it breaks, and can stand as proof
  if(pl){const q=Object.values(c.asks).flat().find(q=>q.tid===pl.breaks);if(q)q.brk=q.brk.concat(c.lived);c.end.proof[pl.proof]=c.end.proof[pl.proof].concat(c.lived)}
  c.alid=c.al?add(c.al.out[1],c.al.out[0],'*','idea'):null;
  c.links=(c.link||[]).map(l=>({a:l[0],b:l[1],t:l[2],id:add(l[3],l[2],'*','idea')}));
  c.tlid=c.tlc?add(c.tlc[1],c.tlc[0],'*','idea'):null;
  c.cl=cl;return c}
const fresh=()=>({pin:[],links:[],asked:{},broke:{},solved:{},al:0,mad:{},wrong:{},open:0,back:{},tl:0,tries:0,hints:0,done:0,pos:{},seen:{}});
const has=(s,id)=>s.pin.includes(id);
function pin(s,id){if(!has(s,id)){s.pin.push(id);return true}return false}
function unpin(s,id){s.pin=s.pin.filter(x=>x!==id);delete s.pos[id]}
function tie(c,s,a,b){const i=c.links.findIndex(l=>(l.a===a&&l.b===b)||(l.a===b&&l.b===a));if(i<0)return null;if(!s.links.includes(i))s.links.push(i);pin(s,c.links[i].id);return c.links[i]}
function ask(c,s,w,i){const q=c.asks[w][i];if(q.need&&!has(s,q.need))return null;s.asked[w+i]=1;pin(s,q.id);return q}
function show(c,s,w,i,ev){const q=c.asks[w][i];if(!q.brk||!q.brk.includes(ev))return false;s.broke[w+i]=1;pin(s,q.tid);return true}
function solve(c,s,i){const p=c.puz[i];if(p.need&&!has(s,p.need))return false;s.solved[i]=1;pin(s,p.id);return true}
function alibi(c,s,pick){const a=c.al;if(Object.keys(a.who).some(w=>pick[w]!==a.who[w]))return false;s.al=1;pin(s,c.alid);return true}
// three things shown in vain and a suspect stops listening, until something new is on the board
const diffs=p=>{const o=[];for(let i=0;i<Math.max(p.a.length,p.b.length);i++)if(JSON.stringify(p.a[i]||null)!==JSON.stringify(p.b[i]||null))o.push(i);return o};
function miss(s,w){s.wrong[w]=(s.wrong[w]||0)+1;if(s.wrong[w]>=3){s.mad[w]=s.pin.length;s.wrong[w]=0}}
const cross=(s,w)=>s.mad[w]!==undefined&&s.pin.length<=s.mad[w];
function order(c,s,list){if(list.length!==c.tl.length||list.some((x,i)=>x!==c.tl[i]))return false;s.tl=1;pin(s,c.tlid);return true}
function proofOk(c,picks){const p=c.end.proof;if(new Set(picks).size!==p.length)return false;const used=[];const go=i=>i===p.length||picks.some(x=>!used.includes(x)&&p[i].includes(x)&&(used.push(x),go(i+1)||(used.pop(),false)));return go(0)}
function judge(c,s,who,why,how,picks){s.tries++;const ok=who===c.end.who&&why===0&&how===0&&proofOk(c,picks);if(ok)s.done=1;return ok}
// what can be reached from where the player stands: the clues lying in the open and those that open in turn
function reach(c){build(c);const P=c.phone,have=new Set(),add=id=>{if(!have.has(id)){have.add(id);return 1}return 0};let phone=false,more=1;
  while(more){more=0;
    for(const d of c.docs)for(const l of[...d.lines,...(d.items||[]),...d.back])more+=add(l.id);
    if(!phone&&have.has(c.lock[2])){phone=true;more++}
    if(phone){for(const g of[...P.chats,...P.dms])for(const m of g.m)if(!m.need||have.has(m.need))more+=add(m.id);
      for(const l of[...P.log,...P.shots,...P.memo,...P.trail,...P.diary,...P.money,...P.wall,...P.voice])more+=add(l.id)}
    for(const p of c.puz)if(!p.need||have.has(p.need))more+=add(p.id);
    if(c.lived)more+=add(c.lived);
    if(c.al&&Object.values(c.end.clear).every(x=>have.has(x)))more+=add(c.alid);
    for(const l of Object.values(c.asks))for(const q of l)if(!q.need||have.has(q.need)){more+=add(q.id);if(q.brk&&q.brk.some(x=>have.has(x)))more+=add(q.tid)}
    for(const l of c.links)if(have.has(l.a)&&have.has(l.b))more+=add(l.id);
    if(c.tl&&c.tl.every(x=>have.has(x)))more+=add(c.tlid)}
  return{have,phone}}
// the clues the answer leans on, with everything needed to get at them: used for hints
function needs(c){build(c);const want=new Set(),from={};
  for(const l of c.links)from[l.id]=[l.a,l.b];if(c.tl)from[c.tlid]=c.tl;
  for(const g of[...c.phone.chats,...c.phone.dms])for(const m of g.m)if(m.need)from[m.id]=[m.need];
  for(const l of Object.values(c.asks))for(const q of l){if(q.need)from[q.id]=[q.need];if(q.brk)from[q.tid]=[q.brk[0],...(q.need?[q.need]:[])]}
  for(const p of c.puz)if(p.need)from[p.id]=[p.need];
  if(c.al)from[c.alid]=Object.values(c.end.clear);
  const walk=id=>{if(want.has(id))return;(from[id]||[]).forEach(walk);want.add(id)};
  walk(c.lock[2]);c.end.proof.forEach(p=>walk(p[0]));Object.values(c.end.clear).forEach(walk);return[...want]}
const api={CASES,C,X,diffs,solve,alibi,miss,cross,build,fresh,has,pin,unpin,tie,ask,show,order,proofOk,judge,reach,needs};
if(typeof module!=='undefined')module.exports=api;root.Cold=api;
})(typeof window!=='undefined'?window:globalThis);
