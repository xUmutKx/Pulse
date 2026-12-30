// the whole month without a page: every story person on their day, every ending once, and how clerks of different skill get on
const M=require('./load')(['core.js','rules.js','tale.js','engine.js']);
const r=M.run('('+function(){let bad=0;const say=(...a)=>{if(bad++<20)console.log(...a)};
/* how a clerk plays: plan answers a story person with an act and a choice; skill = chance to see what is wrong; pace = seconds for one traveller */
function play(seed,plan,skill,pace,home,stopAt){const S=freshState(seed),R=RNG(seed*7+1),seen=[];BOOK=newBook();
 while(!S.end){beginShift(S);let closed=false;const n0=S.shift.i;while(!S.end){const T=nextTraveller(S,closed);if(!T)break;const s=storyOf(T);let act;
   if(s){seen.push(s.id);if(s.choice&&(!s.choice.if||s.choice.if(S.f))){let k=plan.pick&&plan.pick[s.id];if(k==null)k=s.choice.o.length-1;if(!choose(S,s.choice.o[k]))choose(S,s.choice.o[s.choice.o.length-1])}
     if(!s.talk){const F=Object.keys(judge(T,S.day,wantedFor(S,S.day))).sort().join();if(F!==(T.exp||[]).slice().sort().join())say('story',s.id,'expected',T.exp.join(),'found',F)}}
   const st={searched:hasRule('search',S.day)&&T.land==='kas'&&T.kind!=='envoy',printed:1};if(T.late)T.docs.push(T.late);
   if(T.talk)act='talk';else if(plan.act&&plan.act[T.sid])act=plan.act[T.sid];else{const w=wantedFor(S,S.day);const best=['yes','no','hold'].find(a=>{const s2={...st,kept:hasRule('obrun',S.day)&&fromObrun(T)};return!verdict(T,a,S.day,w,s2)});act=R.ok(skill)?best:best==='yes'?'no':'yes';if(!best)say('nobody can solve',T.sid,S.day)}
   if(act==='yes'&&hasRule('obrun',S.day)&&fromObrun(T))st.kept=!(plan.nokeep);const d=S.day;decide(S,T,act,st);S.shift.t+=T.talk?12:pace*(.7+R()*.6);if(S.shift.t>shiftLen(S)||S.shift.i>=capOf(S))closed=true;if(S.shift.i>80){say('does not end',d);break}}
  if(S.end)break;beginHome(S);for(const h of homeOf(S))if(h.o){let k=plan.home&&plan.home[S.day];if(k==null)k=h.o.length-1;if(!choose(S,h.o[k]))choose(S,h.o[h.o.length-1])}else applyFx(S,h.fx);
  const m={};for(const k of alive(S))if(S.fam[k].sick)m[k]=1;const cost=foodOf(S),h=home||'good';night(S,h==='none'?{}:{food:1,heat:S.money>=cost+heatOf(S)||S.day%2,med:m});if(S.end)break;
  if(S.day===30&&plan.night){const o=LASTNIGHT(S).find(o=>o.id===plan.night);if(!o)say('no such last night',plan.night,JSON.stringify(S.f));else lastNight(S,o.id);if(S.end)break}
  if(S.day===31){lastDay(S);break}nextDay(S);JSON.parse(JSON.stringify(S));if(stopAt&&S.day>stopAt)break}
 return{S,seen}}
const LAN={act:{oster:'yes',pell:'yes',grey:'yes',bram:'yes'},pick:{marn:1,book:0,glove:0,courier3:0,marn4:1}};
const P={lights:{...LAN,night:'gate'},dark:{act:{oster:'yes'},pick:{marn:1,book:1},night:'gate'},
 path:{act:{ambro2:'yes',harun:'yes'},pick:{harun:0,ambro3:0,perize5:0},night:'path'},fewer:{pick:{perize5:0},night:'path'},car:{act:{talia:'yes',talia2:'yes'},night:'car'},ward:{act:{ilse:'yes',ilse2:'yes'},night:'ward'},
 oath:{act:{goss:'yes',sami:'yes',nessa:'no'},pick:{book0:0,marnask:1},night:'oath'},press:{act:{nessa:'yes',nessa3:'yes'},pick:{book0:0,nessa2:0}},capital:{act:{nessa:'no'},pick:{book0:0,marnask:0,marn4:0}},war:{act:{talia:'no',talia0:'no'}},stay:{},
 gold:{pick:{marn:1,courier2:0}},bribe:{pick:{dorn:0,pavle:0}}};
const ends={},people=new Set();for(const k in P){const{S,seen}=play(11,P[k],1,24);seen.forEach(s=>people.add(s));ends[k]=S.end;if(S.end!==k)say('wanted',k,'got',S.end,'day',S.day,JSON.stringify(S.f))}
for(const[k,...a]of[['mines',{},.86,9],['debt',{},.55,40],['alone',{},1,24,'none']]){const{S}=play(5,...a);ends[k]=S.end;if(S.end!==k)say('wanted',k,'got',S.end,'day',S.day)}
const others={goss:'yes',nilo:'yes',ottar:'yes',vesna:'yes',osmer:'yes',tilda2:'yes',edda:'yes'};const all=play(3,{act:{...others,oster:'yes'},pick:{hatun:0,kerem:0,marn:1,book:0,marnask:1}},1,20);all.seen.forEach(s=>people.add(s));
const missed=TALE.map(s=>s.id).filter(i=>!people.has(i));
const tab=[];for(const[n,sk,pace]of[['good',.97,24],['middling',.88,32],['slow',.8,42],['poor',.6,40]]){let d=0,m=0,g=0,e={};const N=24;for(let i=0;i<N;i++){const{S}=play(100+i,{},sk,pace);d+=S.day;m+=S.money;g+=4-alive(S).length;e[S.end]=(e[S.end]||0)+1}tab.push([n,'day',(d/N).toFixed(1),'money',(m/N).toFixed(0),'lost',(g/N).toFixed(1),JSON.stringify(e)].join(' '))}
return{bad,ends,missed,tab,people:people.size}}+')()');
console.log(r);process.exit(r.bad||r.missed.length?1:0);
