/* The rules, one by one, on small boards laid by hand. */
const R=require('../rules.js'),D=require('../data.js'),RUN=require('../run.js');let n=0,bad=0;const T=R.T,C=R.C;
const ok=(name,v)=>{n++;if(!v){bad++;console.log('FAIL',name)}};
const B=(f)=>{const s=R.blank();s.nospawn=1;f&&f(s);return s},us=(s,c,w,o)=>{const u=R.make(s,'cannon',c,Object.assign({ms:1,hp:3,mx:3,mv:3,keep:0,w:[].concat(w).map(id=>({id,n:0}))},o));return u},foe=(s,k,c,o)=>Object.assign(R.foe(s,k,c,0),o);
const W=(s,u,c,k=0)=>R.act(s,{a:'w',i:u.i,s:k,c}),q=(s,c)=>R.at(s,c);
{const s=B(),u=us(s,C(2,3),'ramfist'),f=foe(s,'clod',C(3,3));ok('fist',W(s,u,C(3,3))&&f.hp===1&&f.c===C(4,3));ok('once a turn',!W(s,u,C(3,3)))}
{const s=B(s=>{s.ter[C(4,3)]=T.WATER}),u=us(s,C(2,3),'ramfist');foe(s,'ram',C(3,3));W(s,u,C(3,3));ok('drowns',!s.u.some(v=>v.s===1)&&s.sc.drown===1)}
{const s=B(s=>{s.ter[C(4,3)]=T.WATER}),u=us(s,C(2,3),'ramfist');const f=foe(s,'moth',C(3,3));W(s,u,C(3,3));ok('flier does not drown',f.hp===1&&f.c===C(4,3))}
{const s=B(s=>{s.ter[C(4,3)]=T.HOUSE;s.thp[C(4,3)]=2}),u=us(s,C(2,3),'ramfist'),f=foe(s,'ram',C(3,3));W(s,u,C(3,3));ok('bump house',f.hp===1&&s.grid===6&&s.thp[C(4,3)]===1&&f.c===C(3,3))}
{const s=B(),u=us(s,C(2,3),'knocker');const a=foe(s,'ram',C(5,3)),b=foe(s,'ram',C(6,3));W(s,u,C(5,3));ok('bump two',a.hp===2&&b.hp===3)}
{const s=B(s=>{s.ter[C(4,3)]=T.ROCK;s.thp[C(4,3)]=2}),u=us(s,C(2,3),'knocker');W(s,u,C(4,3));ok('rock chips',s.thp[C(4,3)]===1)}
{const s=B(),u=us(s,C(0,3),'bellmortar');const a=foe(s,'ram',C(3,3)),b=foe(s,'ram',C(4,3)),c=foe(s,'ram',C(3,2));W(s,u,C(3,3));ok('mortar',a.hp===3&&b.c===C(5,3)&&c.c===C(3,1)&&b.hp===4)}
{const s=B(),u=us(s,C(3,3),'ramfist',{ac:1});R.hit(s,C(3,3),{d:1});ok('acid doubles',u.hp===1)}
{const s=B(),u=us(s,C(3,3),'ramfist',{ar:1});R.hit(s,C(3,3),{d:1});ok('armour',u.hp===3);R.push(s,C(3,3),1);foe(s,'clod',C(5,3));R.push(s,C(4,3),1);ok('armour not against falls',u.hp===2)}
{const s=B(),u=us(s,C(3,3),'ramfist',{sh:1});R.hit(s,C(3,3),{d:5});ok('shield',u.hp===3&&!u.sh)}
{const s=B(),f=foe(s,'clod',C(3,3));R.hit(s,C(3,3),{ice:1});ok('frozen',f.ic===1);R.hit(s,C(3,3),{d:3});ok('ice takes the blow',f.hp===3&&!f.ic)}
{const s=B(s=>{s.ter[C(3,3)]=T.WATER}),f=foe(s,'wisp',C(3,3));R.hit(s,C(3,3),{ice:1});ok('water freezes under a frozen flier',s.ter[C(3,3)]===T.ICE&&!f.dead)}
{const s=B(s=>{s.ter[C(3,3)]=T.ICE;s.thp[C(3,3)]=1}),f=foe(s,'ram',C(3,3));R.hit(s,C(3,3),{d:1});ok('ice breaks',f.dead&&s.ter[C(3,3)]===T.WATER)}
{const s=B(s=>{s.ter[C(3,3)]=T.FOREST}),f=foe(s,'ram',C(3,3));R.hit(s,C(3,3),{d:1});ok('wood burns',s.fire[C(3,3)]&&f.fi);R.resolve(s);ok('fire hurts',f.hp===2)}
{const s=B(s=>{s.ter[C(3,3)]=T.SAND;s.ter[C(4,3)]=T.HOUSE;s.thp[C(4,3)]=1}),f=foe(s,'ram',C(3,3),{q:{x:1,y:0}});R.hit(s,C(3,3),{d:1});ok('sand to smoke',s.smoke[C(3,3)]);R.resolve(s);ok('smoke stops the blow',s.grid===7)}
{const s=B(s=>{s.fire[C(3,3)]=1}),u=us(s,C(2,3),'ramfist');R.act(s,{a:'m',i:u.i,c:C(3,3)});ok('walks into fire',u.fi);R.act(s,{a:'r',i:u.i});ok('mending puts it out',!u.fi)}
{const s=B(s=>{s.acid[C(3,3)]=1}),u=us(s,C(2,3),'ramfist');R.act(s,{a:'m',i:u.i,c:C(3,3)});ok('acid pool',u.ac&&!s.acid[C(3,3)])}
{const s=B(),u=us(s,C(3,3),'ramfist'),f=foe(s,'root',C(4,3),{q:{x:-1,y:0}});u.wb=f.i;ok('held',!R.reach(s,u).size);R.push(s,C(4,3),0);ok('freed',R.reach(s,u).size>0)}
{const s=B(s=>{s.ter[C(5,3)]=T.HOUSE;s.thp[C(5,3)]=2}),f=foe(s,'lob',C(2,3),{q:{x:3,y:0}});R.push(s,C(2,3),0);R.resolve(s);ok('aim goes with the foe',s.grid===7&&f.c===C(2,2))}
{const s=B(),u=us(s,C(4,4),'ramfist');s.nospawn=0;s.sp=[{c:C(4,4),k:'clod',el:0}];R.resolve(s);ok('blocked crack',u.hp===2&&s.sc.block===1&&!s.u.some(v=>v.s===1)&&s.sp.length===1)}
{const s=B();s.sp=[{c:C(4,4),k:'clod',el:0}];R.resolve(s);ok('comes out',q(s,C(4,4)).kind==='clod')}
{const s=B(),u=us(s,C(3,3),'whirl');const a=foe(s,'clod',C(4,3)),b=foe(s,'clod',C(3,2));W(s,u,C(3,3));ok('quarter turn',a.c===C(3,4)&&b.c===C(4,3))}
{const s=B(),u=us(s,C(3,3),'overarm');const a=foe(s,'ram',C(4,3));W(s,u,C(4,3));ok('over the shoulder',a.c===C(2,3)&&a.hp===3)}
{const s=B(),u=us(s,C(0,3),'winch');const a=foe(s,'ram',C(5,3));W(s,u,C(5,3));ok('winch',a.c===C(1,3)&&a.hp===4)}
{const s=B(s=>{s.ter[C(5,3)]=T.ROCK;s.thp[C(5,3)]=2}),u=us(s,C(0,3),'winch');W(s,u,C(5,3));ok('winch to a wall',u.c===C(4,3))}
{const s=B(s=>{s.ter[C(4,3)]=T.HOUSE;s.thp[C(4,3)]=2}),u=us(s,C(2,3),'arcwhip');const a=foe(s,'ram',C(3,3)),b=foe(s,'ram',C(3,4)),c=foe(s,'ram',C(3,5));W(s,u,C(3,3));ok('arc',a.hp===2&&b.hp===2&&c.hp===2&&s.grid===7)}
{const s=B(),u=us(s,C(0,3),'signpost');const a=foe(s,'clod',C(4,3),{q:{x:1,y:0}});W(s,u,C(4,3));ok('signpost',a.q.x===-1)}
{const s=B(),u=us(s,C(3,3),'trader');const a=foe(s,'clod',C(5,3));W(s,u,C(5,3));ok('swap',a.c===C(3,3)&&u.c===C(5,3))}
{const s=B(),u=us(s,C(0,0),'lens');const a=foe(s,'ram',C(1,0)),b=foe(s,'ram',C(3,0)),c=foe(s,'ram',C(6,0));W(s,u,C(1,0));ok('ray weakens',a.hp===1&&b.hp===3&&c.hp===3)}
{const s=B(),u=us(s,C(0,0),'galehorn');const a=foe(s,'ram',C(3,0)),b=foe(s,'ram',C(4,0));W(s,u,C(1,0));ok('gale moves a row without blows',a.c===C(4,0)&&b.c===C(5,0)&&a.hp===4)}
{const s=B(),u=us(s,C(3,3),'ramfist',{hp:1});R.hit(s,C(3,3),{d:1});ok('wreck stays',u.wr&&q(s,C(3,3))===u);R.hit(s,C(3,3),{heal:2});ok('wreck mended',!u.wr&&u.hp===2)}
{const s=B(),f=foe(s,'slag',C(3,3));R.hit(s,C(3,3),{d:9});ok('splits',s.u.filter(u=>u.kind==='slaglet').length===2)}
{const s=B(),a=foe(s,'c_shell',C(0,0)),b=foe(s,'ram',C(3,3));R.hit(s,C(3,3),{d:1});ok('shell caller',b.hp===4);R.hit(s,C(0,0),{d:2});R.sweep(s);R.hit(s,C(3,3),{d:1});ok('shell gone',b.hp===3)}
{const s=B();R.foe(s,'c_gas',C(0,0),0);const b=foe(s,'ram',C(3,3),{hp:1}),c=foe(s,'ram',C(4,3));R.hit(s,C(3,3),{d:1});ok('gas caller',c.hp===3)}
{const s=B(),d=R.make(s,'dam',C(2,0));foe(s,'ram',C(2,5));R.hit(s,C(2,0),{d:2});ok('dam floods',s.ter[C(2,5)]===T.WATER&&s.sc.drown===1&&s.sc.dam)}
{const s=B(),w=R.make(s,'wagon',C(2,0));R.resolve(s);ok('wagon rolls',w.c===C(2,2))}
{const s=B(s=>{s.belt[C(2,2)]=2;s.belt[C(3,2)]=2;s.env={k:'belt',c:[]}}),a=foe(s,'ram',C(2,2)),b=foe(s,'ram',C(3,2));R.resolve(s);ok('belts in file',a.c===C(3,2)&&b.c===C(4,2)&&a.hp===4)}
{const s=B(),e=R.make(s,'egg',C(2,2));e.q={x:0,y:0};R.resolve(s);ok('seed hatches',q(s,C(2,2)).kind==='sprout')}
{const s=B(),e=R.make(s,'gaspod',C(2,2)),f=foe(s,'ram',C(3,2));R.hit(s,C(2,2),{d:1});ok('pod bursts',f.hp===3)}
{const s=B(),e=R.make(s,'gaspod',C(2,2)),f=foe(s,'ram',C(3,2));e.q={x:0,y:0};R.resolve(s);ok('pod bursts once by itself',f.hp===3)}
{const s=B(),u=us(s,C(3,3),'ramfist',{after:1});R.act(s,{a:'r',i:u.i});ok('one step after acting',R.reach(s,u).size===4&&R.canMove(s,u));R.act(s,{a:'m',i:u.i,c:C(3,2)});ok('only once',!R.canMove(s,u))}
{const s=B(),u=us(s,C(3,3),'ramfist',{twice:1}),f=foe(s,'ram',C(4,3),{hp:9});W(s,u,C(4,3));foe(s,'ram',C(4,3));ok('acts twice',W(s,u,C(4,3)));ok('not thrice',!W(s,u,C(3,4)))}
/* every weapon at every target of many boards: nothing throws, the same twice gives the same, a trial says what comes */
{let k=0;for(const id in D.W){if(D.W[id].foe||D.W[id].k==='pas')continue;for(const up of[{},{a:1},{a:1,b:1}])for(let b=0;b<8;b++){const s=RUN.board({seed:b*31+7,isl:b%5,lvl:b%4,diff:b%4,k:'none',env:'none',pool:['clod','spit','moth','ram','c_gas'],bonus:null});const c=RUN.deployCells(s)[3];const u=us(s,c,id);Object.assign(u.w[0],up);const run={r:b};R.plan(s);for(const g of R.targets(s,u,0)){const t=R.trial(s,{a:'w',i:u.i,s:0,c:g}),z=R.clone(s);R.act(z,{a:'w',i:u.i,s:0,c:g});k++;if(R.hash(t.s)!==R.hash(z)){ok(id+' trial',false)}try{require('./bot.js').check(z)}catch(e){ok(id+' '+e.message,false)}}}}ok('weapons tried '+k,k>5000);console.log('weapon uses checked',k)}
console.log(n+' checks, '+bad+' failed');process.exit(bad?1:0);
