/* Lüfer: everything on dry land: the quay, the morning, the workshop, the garden, the room, the book and the bills. */
let ui={page:'',pick:null,tab:'fish'};
function quayScene(){
  G.atlasReset();
  const m=new Mesh(),wood=col(0x8a623c),dk=col(0x4a3222),wall=col(skinOf('wall',S?S.wall:'lime')[3]),roof=col(0xa84a32),stone=col(0x8a8474),white=col(0xe8e2d2);
  for(let x=-9;x<10;x++)m.bx(x+.5,-.3,1.2,.94,.3,4.6,wood.map(v=>v*(.9+PHI(x+20,1)*.2)),5,.8);
  for(let x=-9;x<10;x+=3){m.cy(x,-3,3.4,.18,3.3,dk,5,8);m.cy(x,.3,3.4,.2,.16,dk,5,8)}
  m.bx(5.4,0,-1.6,5.6,3,2.2,wall,0);m.bx(5.4,3,-1.6,6,.3,2.6,dk,5);m.quad([2.4,3.3,.1],[8.4,3.3,.1],[8,4.6,-1.6],[2.8,4.6,-1.6],roof,7);m.quad([8.4,3.3,-3.3],[2.4,3.3,-3.3],[2.8,4.6,-1.6],[8,4.6,-1.6],roof,7);
  m.bx(4,0,-.47,.9,1.9,.06,col(0x2f5a66),5);for(const x of[5.8,7.3]){m.bx(x,.9,-.47,1.1,1,.06,dk,5);m.bx(x,.98,-.45,.94,.84,.04,col(0xffcf7a),2)}
  for(let i=0;i<12;i++)m.quad([2.6+i*.47,2.2,.45],[2.6+(i+1)*.47,2.2,.45],[2.6+(i+1)*.47,2.65,-.5],[2.6+i*.47,2.65,-.5],i%2?white:col(0xb5442f),0);
  m.bx(5.4,2.66,-.42,2.6,.55,.08,col(0x17334a),1);m.bx(5.4,2.72,-.39,2.3,.06,.02,col(0xffd56a),2);
  /* the boat */
  m.at(-5.6,-.75,4.6,0,1);m.bx(0,0,0,3.8,.7,1.5,col(0x2f5a8a),5);m.bx(0,.7,0,4,.14,1.7,white,1);m.bx(-.7,.84,0,1.3,1,1.1,white,0);m.bx(-.7,1.84,0,1.5,.12,1.3,col(0xb5442f),1);m.cy(.9,.84,0,.05,2,dk,5,6);m.off();
  for(const x of[-2.6,2]){m.cy(x,0,-.7,.06,2.2,col(0x34343c),1,6);m.ball(x,2.35,-.7,.2,.22,.2,col(0xffd88a),2,7)}
  for(const[x,z]of[[1.6,-.4],[8.8,.6]]){m.cy(x,0,z,.3,.5,col(0xb8603a),1,9,.38);m.ball(x,.9,z,.4,.4,.4,col(0x5a8a4a),0,6,.35,7)}
  /* the far shore */
  for(let i=0;i<34;i++){const x=-60+i*3.6,h=2+PHI(i,81)*5;m.ball(x,-1.4,-46,4,h*.5,3,col(0x3a5a6a),0,6,.2,i);if(PHI(i,82)<.6)m.bx(x+1,-.4,-42,1,1.2+PHI(i,83)*1.6,1,col(PHI(i,84)<.5?0xd8c0a0:0xb87860),0)}
  const sea=new Mesh();for(let x=-60;x<60;x+=8)for(let z=-60;z<72;z+=6)sea.quad([x,-.9,z+6],[x+8,-.9,z+6],[x+8,-.9,z],[x,-.9,z],col(0x2f7a96),4);
  const mesh=G.mesh(m),water=G.mesh(sea),cam={fov:.6,eye:[0,4,14],at:[0,1,0],near:1,far:200};
  const o={T:0,quay:true,update(dt){o.T+=dt},tap(){},hide(){G.drop(mesh);G.drop(water)},
    draw(){const T=o.T,eve=S&&S.phase==='evening',as=G.W/G.H,port=as<1;const d=port?Math.max(19,12/(Math.tan(.3)*2*as)*.9):15.5;const open=!veil.hidden&&veil.classList.contains('hub');
      const tx=port?2.5:(open?7.4:1.6),ty=port?(open?-d*.13:1):1.4;cam.at=[tx,ty,-.5];cam.eye=[tx-.5,ty+d*.2,d];
      G.begin(cam,{T,sea:0,W0:col(eve?0xc8707a:0x9ac8d8),W1:col(eve?0x8a5a7a:0x9ac8d8),W2:col(0x1a2a4a),ambU:eve?[.5,.42,.52]:[.54,.6,.68],ambD:eve?[.28,.22,.3]:[.32,.33,.36],sunC:eve?[.56,.32,.2]:[.46,.42,.32],sunD:V3.norm(eve?[-.6,.45,.6]:[.45,.8,.55]),fogD:.006,planeD:d,S0:col(eve?0xf09a6a:0xcfe6ee),S1:col(eve?0x2a2a5a:0x5a9ac8),night:eve?.35:0,sunX:eve?-.55:.5,sunY:eve?.5:.72,bgD:14,lights:eve?[[-2.6,2.3,-.4,6,1,.7,.35],[2,2.3,-.4,6,1,.7,.35],[6.5,1.5,.6,5,1,.72,.4]]:[]});
      G.draw(mesh);G.draw(water);const k=Math.floor(T*6)%8;
      const who=(L,id,pose,x,z,f,n=k)=>{G.sprite({c:G.cell(id+pose+n,()=>person(L,pose,n)),x,y:0,z,f,s:.8});G.shade(x,.02,z+.05,.45,.22,.35)};
      who(LOOK.halil,'qh',Math.floor(T/5)%3===1?'talk':'stand',-.6,1.2,false);who(LOOK.nur,'qn',Math.floor(T/5)%3===2?'talk':eve?'carry':'stand',1.1,1.1,true);if(!eve)who(LOOK.cevat,'qc','stand',-2.2,.4,false,Math.floor(T*2)%8);else who(guestLook(S.day),'qg'+S.day,'stand',3.2,1.3,false);
      G.sprite({c:G.cell('cat'+(k%4),()=>catPix(k%4)),x:2.6,y:0,z:2.2,f:true,s:.8});
      G.sprites();G.decals();if(eve)for(const x of[-2.6,2])G.glow(x,2.35,-.5,1.3,[1,.75,.4],.4);for(let i=0;i<22;i++){const x=(PHI(i,85)*2-1)*24,z=4+PHI(i,86)*-30;const tw=Math.max(0,Math.sin(T*2+i*1.9));G.glow(x,-.85,z,.14*tw,eve?[1,.7,.5]:[1,1,.9],.8*tw)}G.glows();G.end({bloom:eve?1:.35,focus:.5,dof:.3,vig:.35});
      ox.setTransform(1,0,0,1,0,0);ox.clearRect(0,0,ov.width,ov.height);const dpr=ov.width/innerWidth;const p=G.project(5.4,2.93,-.38);ox.setTransform(dpr,0,0,dpr,0,0);ox.fillStyle='#ffd56a';ox.textAlign='center';ox.textBaseline='middle';const a=G.project(4.2,2.9,-.38),b=G.project(6.6,2.9,-.38);ox.font='bold '+Math.max(9,(b[0]-a[0])*innerWidth*.28)+'px Georgia,serif';ox.fillText('LÜFER',p[0]*innerWidth,p[1]*innerHeight)}};
  return o}
function setScene(make){if(SC&&SC.hide)SC.hide();toastBox.innerHTML='';SC=null;SC=make();INPUT.clear()}
const toQuay=()=>{if(!SC||!SC.quay)setScene(quayScene);hud.hidden=true};
/* ---------- panels ---------- */
function panel(html,kind='hub'){veil.className=kind;veil.hidden=false;const old=veil.querySelector('.card'),top=old&&veil.dataset.page===ui.page?old.scrollTop:0;veil.innerHTML='<div class="card p">'+html+'</div>';veil.dataset.page=ui.page;veil.firstChild.scrollTop=top}
const shut=()=>{veil.hidden=true;veil.innerHTML=''};
const hdr=(title,back='hub')=>'<h2><span>'+title+'</span><span><span class="chip" style="font:600 13px system-ui"><b>'+S.coin+'</b> {coin}</span> <button class="btn x" data-a="'+back+'">{close}</button></span></h2>';
const btn=(a,label,cls='',v,dis)=>'<button class="btn '+cls+'" data-a="'+a+'"'+(v!=null?' data-v="'+v+'"':'')+(dis?' disabled':'')+'>'+label+'</button>';
const li=(ic,name,sub,right='')=>'<div class="li"><div class="ic">'+ic+'</div><div class="g"><b>'+name+'</b><small>'+sub+'</small></div>'+right+'</div>';

function title(){ui.page='title';toQuay();A.music('quay');A.ambient('quay');const has=load();
  panel('<h1>Lüfer</h1><p>'+t('Dive by day. Feed the town by night.','Gündüz dal. Akşam şehri doyur.')+'</p><div class="row">'+(has?btn('cont',t('Continue','Devam')+'<small>'+t('Day ','Gün ')+has.day+'</small>','go'):'')+btn('new',t('New game','Yeni oyun'),has?'':'go')+btn('sound',OPT.sound?'{sound}':'{mute}')+'</div>','hub')}
function hub(){ui.page='hub';if(!S)return title();toQuay();const eve=S.phase==='evening';A.music(eve?'night':'quay');A.ambient('quay');shut();
  checkStory(()=>{if(SC&&SC.quay)hubDraw()})}
function hubDraw(){ui.page='hub';if(S.ordersDay!==S.day){newOrders();save()}const eve=S.phase==='evening',news=NEWS.find(n=>n.id===S.news)||NEWS[0];
  if(!ui.quote||ui.quote[0]!==S.day+S.phase){const who=pick(['nur','nur',S.ch>0?'cevat':'nur',S.ch>3?'defne':'nur',S.ch>0?'feride':'nur','cat']);ui.quote=[S.day+S.phase,who,pick(IDLE[who])]}
  const ripe=S.plots.some(p=>p&&p.left<=0);
  let h='<h2><span>'+t('Day ','Gün ')+S.day+' · '+(eve?t('Evening','Akşam'):t('Morning','Sabah'))+'</span><span><span class="chip" style="font:600 13px system-ui"><b>'+S.coin+'</b> {coin} · {star}'+stars()+'</span> <button class="btn x" data-a="pause">{pause}</button></span></h2>';
  h+='<div class="pills">'+goalsHTML()+'</div>';
  h+='<p class="quote">'+(eve?'':news.x+'<br>')+'<b>'+NAMES[ui.quote[1]]+':</b> '+ui.quote[2]+(S.wish&&S.ch>0?'<br><b>Feride:</b> '+t('A photo of this would be lovely: ','Bunun bir fotoğrafı ne güzel olur: ')+FI[S.wish].n+whenIcon(S.wish)+' ('+SPOTS[FI[S.wish].z-1].n+')':'')+'</p>';
  h+='<div class="row">'+(eve?btn('menu','{plate} '+t('Open the restaurant','Lokantayı aç'),'go')+btn('sleep',t('Rest tonight','Bu akşam kapalı')):btn('spots','{mask} '+t('Dive','Dalış'),'go')+btn('skip',t('No dive today','Bugün dalma')))+'</div>';
  h+='<div class="grid" style="margin-top:10px">'+[['town','{scroll}',t('Town','Kasaba'),townBadge()],['gear','{wrench}',t('Workshop','Atölye'),'Cevat'],['shed','{boat}',t('Boat','Kayık'),'{fuel} '+S.fuel],['inv','{basket}',t('Inventory','Envanter'),stockCount()+' '+t('portions','porsiyon')],['jobs','{gear}',t('Long jobs','Uzun işler'),jobsReady()?jobsReady()+' '+t('ready!','hazır!'):''],['garden','{leaf}',t('Garden','Bahçe'),ripe?t('ripe!','olmuş!'):''],['crew','{chef}',t('Staff','Ekip'),S.crew.length||''],['room','{chair}',t('Room','Salon'),'{charm}'+charm()],['market','{coin}',t('Market','Pazar'),''],['farm','{fish}',t('Fish pens','Balık kafesi'),S.ch<2?'{lock}':''],['book','{book}',t('Book','Defter'),species_()+'/'+FISH.length]].map(([a,i,n,s])=>'<button class="tile" data-a="'+a+'"'+(a==='farm'&&S.ch<2?' disabled':'')+'><span style="font-size:22px">'+i+'</span><b>'+n+'</b><small>'+s+'</small></button>').join('')+'</div>';
  panel(h)}
const unlocked=()=>S.done?7:S.ch+1;
function spotsPage(){ui.page='spots';const reach=gear('suit');let h=hdr(t('Where to dive','Nereye dalalım'))+'<div class="row">'+btn('hour','{sun} '+t('Morning','Sabah'),S.hour!=='a'?'on':'','g')+btn('hour','{moon} '+t('Dusk','Alacakaranlık'),S.hour==='a'?'on':'','a')+'</div><div class="pills"><span>{fuel} '+t('Fuel','Yakıt')+' <b>'+S.fuel+'</b></span><span>{engine} '+t('Engine','Motor')+' <b>'+S.engine+'</b></span></div><div class="list">';
  SPOTS.slice(0,unlocked()).forEach((s,i)=>{const here=stepGoals().some((g,j)=>!goalMet(g,j)&&((g[0]==='tab'&&g[1]===i)||(g[0]==='giant'&&g[1]===s.giant)||(g[0]==='fish'&&g[1]!=='*'&&FI[g[1]].z===i+1)||(g[0]==='dish'&&g[1]!=='*'&&FISH.some(f=>f.z===i+1&&fits(DI[g[1]],f)))));
    const fish=FISH.filter(f=>f.z===i+1),got=fish.filter(f=>S.book[f.id]||S.photo[f.id]).length,miss=spotMiss(i),deep=Math.round(s.base+s.D*.96);
    h+=li(fishImg(fish.find(f=>f.pr>0&&f.hp>=2)||fish[0],30),(here?'{star} ':'')+s.n,s.base+'–'+deep+' m · '+got+'/'+fish.length+(deep>reach?' · <span style="color:#ff9a7a">'+t('suit reaches ','elbise ')+reach+' m</span>':'')+(miss.length?'<br><span style="color:#a8321e">'+t('Needs: ','Gerekli: ')+miss.join(', ')+'</span>':''),btn('dive',t('Dive','Dal'),here?'go':'',i,s.base+4>reach||miss.length>0))});
  panel(h+'</div>')}
const MATPRICE={brass:60,rope:35,cloth:45,plank:50,pearl:220,weed:15,copper:90,scale:70,crystal:180,bronze:200};
function gearPage(){ui.page='gear';let h=hdr(t('Cevat’s workshop','Cevat’ın atölyesi'))+'<div class="pills">'+Object.keys(MATS).map(k=>'<span>'+MATS[k]+' <b>'+(S.mats[k]||0)+'</b></span>').join('')+'</div><div class="list">';
  const what={tank:v=>v+' '+t('s of air','sn hava'),suit:v=>v+' m',gun:v=>t('power ','güç ')+v,net:v=>v+' m',bag:v=>v+' kg',fins:v=>v+' m/s',lamp:v=>v+' m'};
  for(const k in GEAR){const g=GEAR[k],l=S.gear[k],max=l>=g.v.length,price=max?0:gearPrice(l),[mk,mn]=g.m,need=mn*l,have=S.mats[mk]||0,short=Math.max(0,need-have),cost=price+short*MATPRICE[mk];
    h+=li('<b>'+l+'</b>',g.n,what[k](g.v[l-1])+(max?'':' {arrow} '+what[k](g.v[l])+'<br>'+need+' '+MATS[mk]+' ('+have+')'),max?'<span>{star}</span>':btn('up',cost+' {coin}'+(short?'<small>+'+short+' '+MATS[mk]+'</small>':''),S.coin>=cost?'go':'',k,S.coin<cost))}
  h+='</div><h3>'+t('The bench: spears','Tezgâh: silahlar')+'</h3><div class="list">';
  for(const[id,w]of Object.entries(WEAPONS)){if(!w.m||(w.ch>S.ch&&!S.done))continue;const own=S.weapons.includes(id);h+=li('{'+w.i+'}',w.n,w.d+(own?'':'<br>'+matLine(w.m)),own?'<span>{ok}</span>':btn('weapon',w.p+' {coin}','go',id,S.coin<w.p||!hasMats(w.m)))}
  h+='</div><h3>'+t('The bench: heads and kit','Tezgâh: uçlar ve eşyalar')+'</h3><div class="list">';
  for(const[id,c]of[...Object.entries(TIPS).filter(([k])=>k!=='std'),...Object.entries(ITEMS)]){const own=ITEMS[id]?S.items[id]||0:S.ammo[id]||0,ok=S.coin>=c.p&&Object.entries(c.m).every(([m,n])=>(S.mats[m]||0)>=n),out=c.y*(perk('cevat',2)?2:1);
    h+=li('<span style="font-size:22px">'+c.i+'</span>',c.n+' · '+t('have ','elde ')+own,c.d+'<br>'+Object.entries(c.m).map(([m,n])=>n+' '+MATS[m]+' ('+(S.mats[m]||0)+')').join(', '),btn('craft','+'+out+'<small>'+c.p+' {coin}</small>',ok?'go':'',id,!ok))}
  h+='</div><div class="row">'+Object.entries(MATPRICE).filter(([k])=>k!=='pearl').map(([k,v])=>btn('mat',MATS[k]+' +1<small>'+v+' {coin}</small>','',k,S.coin<v)).join('')+'</div>'+((S.mats.pearl||0)>0?'<div class="row">'+btn('pearl',t('Sell a pearl +150 {coin}','İnci sat +150 {coin}'))+'</div>':'');panel(h)}
const plotCount=()=>(S.crew.includes('saniye')||S.crew.includes('ziya')?6:4)+(perk('defne',2)?2:0);
const gearPrice=l=>Math.round(GEARCOST[l-1]*(perk('cevat',1)?.85:1));
function gardenPage(){ui.page='garden';while(S.plots.length<plotCount())S.plots.push(null);
  let h=hdr(t('The roof garden','Dam bahçesi'))+'<div class="pills">'+Object.entries(VEG).map(([k,v])=>'<span>'+v.n+' <b>'+(S.veg[k]||0)+'</b></span>').join('')+'</div><div class="grid">';
  S.plots.slice(0,plotCount()).forEach((p,i)=>{const dot=p?'<span style="display:inline-block;width:18px;height:18px;border-radius:50%;background:#'+VEG[p.veg].k.toString(16).padStart(6,'0')+'"></span>':'<span style="font-size:18px">{plotempty}</span>';
    h+='<button class="tile'+(ui.pick===i?' on':'')+'" data-a="plot" data-v="'+i+'">'+dot+'<b>'+(p?VEG[p.veg].n:t('Empty','Boş'))+'</b><small>'+(p?(p.left<=0?t('pick it!','topla!'):p.left+t(' days',' gün')):t('sow','ek'))+'</small></button>'});
  h+='</div><div class="row">'+btn('water','{water} '+t('Water all','Hepsini sula'),'',null,S.watered===S.day||!S.plots.some(p=>p&&p.left>0))+btn('compost','{compost} '+t('Make compost','Gübre yap')+'<small>6 {bone} ('+S.bones+')</small>','',null,S.bones<6)+'</div>';if(ui.pick!=null&&S.plots[ui.pick]&&S.plots[ui.pick].left>0){const p=S.plots[ui.pick];h+='<div class="row">'+btn('feed_plot','{compost} '+t('Spread compost','Gübre ver')+' ('+S.compost+')<small>'+t('one day sooner, half again as much','bir gün erken, yarısı kadar fazla')+'</small>','go',ui.pick,p.rich||S.compost<1)+'</div>'}if(ui.pick!=null&&!S.plots[ui.pick]){h+='<h3>'+t('Seeds','Tohum')+'</h3><div class="grid">'+Object.entries(VEG).filter(([k,v])=>v.d<=unlocked()).map(([k,v])=>'<button class="tile" data-a="sow" data-v="'+k+'"'+(S.coin<v.c?' disabled':'')+'><b>'+v.n+'</b><small>'+v.c+' {coin} · '+v.d+t(' days',' gün')+' · ×'+v.y+'</small></button>').join('')+'</div>'}
  panel(h)}
function crewPage(){ui.page='crew';let h=hdr(t('Staff','Ekip'))+'<div class="list">';
  for(const c of CREW.filter(c=>c.ch<=unlocked())){const on=S.crew.includes(c.id),role={wait:t('waiter','garson'),cook:t('cook','aşçı'),garden:t('gardener','bahçıvan')}[c.role];
    h+=li('<img src="'+url('cr'+c.id,()=>person(c.look,'stand',0).trim())+'" style="height:46px">',c.n+' · '+role+(crewLevel(c.id)?' '+'{star}'.repeat(crewLevel(c.id)):''),c.q+'<br>'+t('wage ','yevmiye ')+c.w+' {coin}'+(c.role==='garden'?'':' · '+t('speed ','hız ')+c.sp+' · '+t('craft ','ustalık ')+c.sk),on?btn('fire',t('Let go','Yolla'),'on',c.id):btn('hire',c.hire+' {coin}','',c.id,S.coin<c.hire))}
  panel(h+'</div><p><small>'+t('Waiters serve on their own. Cooks give you another stove. Gardeners pick and sow.','Garsonlar kendi servis eder. Aşçı bir ocak daha demek. Bahçıvan toplar ve eker.')+'</small></p>')}
/* the room: a plan seen from above */
const GLYPH={plant:'{f_plant}',barrel:'{f_barrel}',crates:'{f_crates}',lampf:'{f_lamp}',rug:'',stove:'{f_stove}',aqua:'{f_aqua}',anchor:'{anchor}',rugb:'',shelf:'{f_shelf}',clock:'{f_clock}',wheel:'{f_wheel}',piano:'{f_piano}',lampc:'{f_lamp}',fount:'{f_fount}',telesc:'{f_tele}',column:'{f_column}',statue:'{f_statue}',bells:'{bell}',lampb:'{f_lamp}',cat:'{f_cat}'};
const FIXED=(x,z)=>z===0&&((x>=3&&x<=8)||x===10)||(x===0&&z===8)||(x===10&&z===1)||(x===5&&z===1);
const footprint=(id,x,z)=>{const F=FU[id],o=[];for(let i=0;i<F.w;i++)for(let j=0;j<F.d;j++)o.push([x+i,z+j]);return o};
function canPlace(id,x,z,list=S.furn){const F=FU[id],cells=footprint(id,x,z),rug=F.cat==='rug',seats=F.cat==='table'?seatsOf([id,x,z]):[];
  for(const[a,b]of cells)if(a<0||a>11||b<0||b>8||FIXED(a,b))return false;
  for(const[a,b]of seats)if(a<0||a>11||b<1||b>8||FIXED(a,b))return false;
  const taken=new Set(),hard=new Set();
  for(const f of list){const G2=FU[f[0]];if((G2.cat==='rug')!==rug)continue;for(const c of footprint(...f)){taken.add(c+'');hard.add(c+'')}if(G2.cat==='table')for(const s of seatsOf(f))taken.add(s[0]+','+s[1])}
  if(cells.some(c=>taken.has(c+''))||seats.some(s=>taken.has(s[0]+','+s[1])))return false;
  if(rug)return true;
  /* every chair and the pass must stay reachable from the door */
  const all=[...list,[id,x,z]].filter(f=>FU[f[0]].cat!=='rug'&&f[0]!=='cat'),block=new Set();for(const f of all)for(const c of footprint(...f))block.add(c+'');for(let i=3;i<=8;i++)block.add(i+',0');block.add('10,0');
  const seen=new Set(['0,8']),q=[[0,8]];while(q.length){const c=q.pop();for(const[dx,dz]of[[1,0],[-1,0],[0,1],[0,-1]]){const a=c[0]+dx,b=c[1]+dz,k=a+','+b;if(a<0||a>11||b<0||b>8||seen.has(k)||block.has(k))continue;seen.add(k);q.push([a,b])}}
  if(!seen.has('5,1')||!seen.has('10,1'))return false;return all.filter(f=>FU[f[0]].cat==='table').every(f=>seatsOf(f).every(s=>seen.has(s[0]+','+s[1])))}
function roomPage(){ui.page='room';let h=hdr(t('The room','Salon'))+'<p><small>'+t('Charm ','Gözalıcılık ')+charm()+' · '+(ui.pick?FU[ui.pick].n+t(': tap a square',': bir kareye dokun'):t('pick a thing below, or tap one to sell it','aşağıdan seç, ya da satmak için üstüne dokun'))+'</small></p><div class="room">';
  const at=new Map();for(const f of S.furn)if(FU[f[0]].cat==='rug')for(const c of footprint(...f))at.set(c+'',[f,'rg']);for(const f of S.furn){const F=FU[f[0]];if(F.cat==='table')for(const s of seatsOf(f))at.set(s[0]+','+s[1],[null,'st']);if(F.cat!=='rug')for(const c of footprint(...f))at.set(c+'',[f,F.cat==='table'?'tb':'dc'])}
  for(let z=0;z<9;z++)for(let x=0;x<12;x++){const e=at.get(x+','+z);let cls='',txt='';if(z===0&&x>=3&&x<=8){cls='fx';txt='{counter}'}else if(x===10&&z===0){cls='fx';txt='{f_stove}'}else if(x===0&&z===8){cls='fx';txt='{door}'}else if(e){cls=e[1];txt=e[1]==='st'?'∘':e[0]?(FU[e[0][0]].cat==='table'?FU[e[0][0]].seats:GLYPH[e[0][0]]||''):''}h+='<button class="'+cls+'" data-a="cell" data-v="'+x+','+z+'">'+txt+'</button>'}
  h+='</div><h3>'+t('Furniture','Eşya')+'</h3><div class="grid">'+FURN.filter(f=>f.ch<=unlocked()).map(f=>'<button class="tile'+(ui.pick===f.id?' on':'')+'" data-a="furn" data-v="'+f.id+'"'+(S.coin<f.p?' disabled':'')+'><b>'+f.n+'</b><small>'+f.p+' {coin} · {charm}'+f.c+(f.seats?' · '+f.seats+t(' seats',' kişi'):'')+'</small></button>').join('')+'</div>';
  for(const kind of['floor','wall']){h+='<h3>'+(kind==='floor'?t('Floor','Zemin'):t('Walls','Duvar'))+'</h3><div class="grid">'+SKIN[kind].map(([id,p,c,clr,m,en,tr])=>{const own=S.skins.includes(id)||p===0,on=S[kind]===id;return'<button class="tile'+(on?' on':'')+'" data-a="skin" data-v="'+kind+':'+id+'"'+(!own&&S.coin<p?' disabled':'')+'><span style="display:block;height:14px;border-radius:4px;background:#'+clr.toString(16).padStart(6,'0')+'"></span><b>'+t(en,tr)+'</b><small>'+(own?on?'{ok}':t('use','kullan'):p+' {coin}')+' · {charm}'+c+'</small></button>'}).join('')+'</div>'}
  panel(h)}
const sellPrice=f=>Math.round(f.pr/portions(f)*.7)+1;
function marketPage(){ui.page='market';let h=hdr(t('The market','Pazar'))+'<h3>'+t('Buy','Al')+'</h3><div class="grid"><button class="tile" data-a="buyfish"'+(S.coin<30?' disabled':'')+'>'+fishImg(FI.istavrit,18)+'<b>'+FI.istavrit.n+' ×4</b><small>30 {coin}</small></button>'+Object.entries(VEG).filter(([k,v])=>v.d<=unlocked()).map(([k,v])=>'<button class="tile" data-a="buyveg" data-v="'+k+'"'+(S.coin<v.c?' disabled':'')+'><b>'+v.n+'</b><small>'+v.c+' {coin} · '+(S.veg[k]||0)+'</small></button>').join('')+'</div><h3>'+t('Sell from the larder (one portion)','Kilerden sat (bir porsiyon)')+'</h3><div class="list">';
  const ids=Object.keys(S.stock);h+=ids.length?ids.map(id=>{const f=FI[id];return li(fishImg(f,28),f.n,CLS[f.cls]+' · '+S.stock[id]+t(' portions',' porsiyon'),btn('sell','+'+sellPrice(f)+' {coin}','',id))}).join(''):'<p>'+t('The larder is empty.','Kiler boş.')+'</p>';panel(h+'</div>')}
function bookPage(){ui.page='book';let h=hdr(t('The book','Defter'))+'<div class="row">'+btn('tab',t('Fish ','Balık ')+species_()+'/'+FISH.length,ui.tab==='fish'?'on':'','fish')+btn('tab',t('Tablets ','Tablet ')+S.tabs.reduce((a,b)=>a+b,0)+'/21',ui.tab==='tab'?'on':'','tab')+btn('tab',t('Letters ','Mektup ')+S.letters+'/'+LETTERS.length,ui.tab==='let'?'on':'','let')+'</div>';
  if(ui.tab==='let'){h+='<div class="list" style="margin-top:8px">';for(let n=0;n<S.letters;n++)h+=li('{envelope}',t('Bottle ','Şişe ')+(n+1),LETTERS[n]);panel(h+(S.letters?'':'<p>'+t('No bottles yet. Look for glints in the sea.','Henüz şişe yok. Denizde parıltı ara.')+'</p>')+'</div>');return}
  if(ui.tab==='tab'){h+='<div class="list" style="margin-top:8px">';SPOTS.forEach((s,i)=>{for(let n=0;n<S.tabs[i];n++)h+=li(thingImg('tablet',34),s.n,TABLETS[i][n])});h+=S.tabs.some(Boolean)?'':'<p>'+t('Nothing yet.','Henüz yok.')+'</p>';panel(h+'</div>');return}
  if(ui.pick&&FI[ui.pick]&&(S.book[ui.pick]||S.photo[ui.pick])){const f=FI[ui.pick];h+='<div style="margin:8px 0">'+pimg('F'+f.id,()=>fishPix(f,0).trim(),Math.min(110,f.l*2.6))+'<h3 style="text-align:center">'+f.n+'</h3><p>'+f.d+'</p><p><small>'+CLS[f.cls]+' · '+f.kg+' kg · '+(f.pr?f.pr+' {coin}':t('protected','korumada'))+' · '+SPOTS[f.z-1].n+' · '+(f.when==='g'?'{sun} '+t('morning','sabah'):f.when==='a'?'{moon} '+t('dusk','akşam'):t('any hour','her saat'))+' · ×'+(S.book[f.id]||0)+(S.photo[f.id]?' · {cam}':'')+(S.rec[f.id]?' · '+t('record ','rekor ')+weight(S.rec[f.id]):'')+(S.gold[f.id]?' · <b style="color:#ffd56a">{star} '+t('golden ','altın ')+S.gold[f.id]+'</b>':'')+'</small></p></div>'}
  SPOTS.slice(0,unlocked()).forEach((s,i)=>{h+='<h3>'+s.n+'</h3><div class="grid" style="grid-template-columns:repeat(auto-fill,minmax(64px,1fr))">'+FISH.filter(f=>f.z===i+1).map(f=>S.book[f.id]||S.photo[f.id]?'<button class="tile" data-a="fishinfo" data-v="'+f.id+'">'+fishImg(f,30)+(S.photo[f.id]?'<small>{cam}</small>':'')+'</button>':'<button class="tile" disabled><b style="font-size:20px">?</b><small>'+(f.pr?'':'{cam}')+'</small></button>').join('')+'</div>'});panel(h)}
/* ---------- the evening menu ---------- */
const menuMax=()=>Math.min(8,3+S.ch)+(perk('muzaffer',2)?1:0);
const openDishes=()=>DISH.filter(d=>d.ch<=unlocked());
function autoMenu(){const wanted=stepGoals().filter(g=>g[0]==='dish'&&g[1]!=='*').map(g=>g[1]);S.menu=openDishes().filter(d=>servings(d)>0).sort((a,b)=>(wanted.includes(b.id)-wanted.includes(a.id))||b.p*Math.min(4,servings(b))-a.p*Math.min(4,servings(a))).slice(0,menuMax()).map(d=>d.id)}
function menuPage(){ui.page='menu';S.menu=S.menu.filter(id=>DI[id]&&DI[id].ch<=unlocked());const max=menuMax();
  let h=hdr(t('Tonight’s menu ','Bu akşamın menüsü ')+S.menu.length+'/'+max)+'<div class="row">'+btn('auto',t('Let Nur pick','Nur seçsin'))+btn('open',t('Open the doors','Kapıları aç'),'go')+'</div>';
  const nk=nightKind(S.day);if(nk)h+='<p style="color:#ffd56a"><b>'+NIGHTS[nk].n+'.</b> '+NIGHTS[nk].d+'</p>';h+='<div class="list" style="margin-top:8px">';
  const list=openDishes().sort((a,b)=>(servings(b)>0)-(servings(a)>0));
  for(const d of list){const n=servings(d),on=S.menu.includes(d.id),need=d.need[0]==='='?d.need.slice(1).split(',').map(id=>FI[id].n).join(' / '):d.need.split('').map(c=>CLS[c]).join(' / '),veg=Object.entries(d.v).map(([k,v])=>VEG[k].n+' '+(S.veg[k]||0)).join(', ');
    const sample=FISH.find(f=>fits(d,f)&&S.stock[f.id])||FISH.find(f=>fits(d,f));
    h+=li(dishImg(d),d.n+(stepGoals().some(g=>g[0]==='dish'&&g[1]===d.id)?' {star}':''),need+(veg?' · '+veg:'')+'<br>'+n+t(' plates',' tabak')+' · ~'+(sample?dishPrice(d,sample):d.p)+' {coin}',btn('dish',on?'{ok}':'+',on?'on':'',d.id,!on&&(S.menu.length>=max||n<1)))}
  panel(h+'</div>')}
/* ---------- the end of things ---------- */
function diveEnd(o,list,lost,port){setScene(quayScene);ui.page='diveEnd';const n={},pn={};list.forEach((id,i)=>{n[id]=(n[id]||0)+1;pn[id]=(pn[id]||0)+port[i]});
  panel('<h2><span>'+(lost?t('Nur pulled you up','Nur seni yukarı çekti'):t('Back in the boat','Tekneye dönüş'))+'</span></h2>'+(lost&&o.catch.length?'<p>'+t('Half of the catch floated away.','Avın yarısı suya gitti.')+'</p>':'')+'<div class="grid">'+Object.entries(n).map(([id,c])=>'<div class="tile">'+fishImg(FI[id],30)+'<b>'+FI[id].n+' ×'+c+'</b><small>+'+pn[id]+t(' portions',' porsiyon')+'</small></div>').join('')+'</div>'+(list.length?'':'<p>'+t('An empty bag.','Torba boş.')+'</p>')+'<p>'+[o.coin?'+'+o.coin+' {coin}':'',...Object.entries(o.mats).map(([k,v])=>'+'+v+' '+MATS[k]),o.photos?'{cam} '+o.photos:''].filter(Boolean).join(' · ')+'</p><div class="row">'+btn('hub',t('To the evening','Akşama'),'go')+'</div>','hub')}
function nightEnd(o){const wages=S.crew.reduce((a,id)=>a+(CI[id]?CI[id].w:0),0);for(const id of S.crew){const was=crewLevel(id);S.xp[id]=(S.xp[id]||0)+Math.round(o.served/2)+2;if(crewLevel(id)>was)toast(CI[id].n+' '+'{star}'.repeat(crewLevel(id)),3400)}S.coin=Math.max(0,S.coin-wages);nextDay();setScene(quayScene);ui.page='nightEnd';
  panel('<h2><span>'+t('The shutters come down','Kepenk iniyor')+'</span></h2><div class="list">'+li('{coin}',t('Bills','Hesaplar'),'+'+o.earned)+li('{jar}',t('Tips','Bahşiş'),'+'+o.tips)+(wages?li('{chef}',t('Wages','Yevmiye'),'−'+wages):'')+li('{plate}',t('Plates served','Sunulan tabak'),String(o.served))+(o.lost?li('{walk}',t('Left hungry','Aç giden'),String(o.lost)):'')+(o.combo>1?li('{flare}',t('Best run','En uzun seri'),'×'+o.combo):'')+(o.note?li('{moon}',o.note[0],o.note[1]):'')+li('{star}',t('Reputation','Ün'),(o.fame>=0?'+':'')+o.fame+' · '+stars()+'{star}')+'</div><div class="row">'+btn('hub',t('Good night','İyi geceler'),'go')+'</div>','hub')}
function nextDay(){S.day++;S.phase='morning';
  let r=Math.random()*NEWS.reduce((a,n)=>a+n.w,0);S.news=(NEWS.find(n=>(r-=n.w)<=0)||NEWS[0]).id;
  const gardener=S.crew.includes('saniye')||S.crew.includes('ziya');S.plots.forEach((p,i)=>{if(!p)return;p.left-=S.news==='rain'?2:1;if(gardener&&p.left<=0){const v=VEG[p.veg];const got=Math.round(v.y*(p.rich?1.5:1));S.stats.veg=(S.stats.veg||0)+got;p.rich=0;S.veg[p.veg]=(S.veg[p.veg]||0)+got+(S.crew.includes('ziya')?1:0)+(perk('defne',1)?1:0);if(S.coin>=v.c){S.coin-=v.c;p.left=v.d}else S.plots[i]=null}});
  penMorning();
  const open=FISH.filter(f=>f.z<=unlocked()&&!S.photo[f.id]&&f.beh!=='still');S.wish=open.length?pick(open).id:null;save()}
function endCard(then){ui.page='end';toQuay();A.music('end');panel('<h1>Lüfer</h1><p>'+t('The Muhtar is full. So is the house.','Muhtar doydu. Lokanta da doldu.')+'</p><p>'+t('Days ','Gün ')+S.day+' · '+t('fish ','balık ')+S.stats.caught+' · '+t('plates ','tabak ')+S.stats.served+' · '+Object.keys(S.book).length+'/100</p><div class="row">'+btn('hub',t('Keep playing','Oynamaya devam'),'go')+'</div>','mid')}
function pauseMenu(){if(SC.paused)return;SC.paused=true;ui.back=veil.hidden?null:{html:veil.innerHTML,cls:veil.className};const inDive=!SC.quay&&SC.surface,inNight=!SC.quay&&SC.close;
  veil.className='mid';veil.hidden=false;veil.innerHTML='<div class="card p" style="width:min(340px,100%)"><h2><span>'+t('Paused','Durdu')+'</span></h2><div class="pills">'+goalsHTML()+'</div><div class="row">'+btn('resume',t('Resume','Devam'),'go')+btn('sound',OPT.sound?'{sound}':'{mute}')+(inDive?btn('surf',t('Surface','Yüzeye çık')):'')+(inNight?btn('closeup',t('Close early','Erken kapat')):'')+btn('quit',t('Main menu','Ana menü'))+'</div></div>'}
function resume(){if(!SC.paused)return;SC.paused=false;if(ui.back){veil.innerHTML=ui.back.html;veil.className=ui.back.cls;SC.showTea&&SC.showTea();SC.showPuzzle&&SC.puzzle&&SC.showPuzzle()}else shut()}
/* ---------- the town: errands of friends and the order board ---------- */
const ready=id=>{const e=errand(id);return e&&!e.locked&&errandHave(id,e.q)>=errandNeed(e.q)};
const townBadge=()=>{const n=friendOpen().filter(ready).length+S.orders.filter(o=>!o.done&&orderHave(o)>=needOf(o.k,o.n)).length;return n?n+' '+t('ready!','hazır!'):S.orders.filter(o=>!o.done).length+' '+t('jobs','iş')};
function townPage(){ui.page='town';let h=hdr(t('The town','Kasaba'))+'<h3>'+t('Friends','Dostlar')+'</h3><div class="list">';
  for(const id of friendOpen()){const d=FRIENDS[id],s=fr(id),e=errand(id),face='<img src="'+url('face'+id,()=>bust(LOOK[id],'glad',0,0))+'" style="height:52px">',hearts='{heart}'.repeat(s.step)+'{heart0}'.repeat(d.q.length-s.step);
    const gifts='<br><span style="color:#9fe89f">'+(s.step>=3?'{ok} ':'{heart}3 ')+d.perk[0]+' · '+(s.step>=5?'{ok} ':'{heart}5 ')+d.perk[1]+'</span>';
    if(s.step>=d.q.length)h+=li(face,NAMES[id]+' '+hearts,t('A friend for good.','Artık can dostu.')+gifts);
    else if(!e)h+=li(face,NAMES[id]+' '+hearts,t('Come back tomorrow.','Yarın uğra.')+gifts);
    else if(e.locked)h+=li(face,NAMES[id]+' '+hearts,t('Later, once you can reach ','Sonra, şuraya inebilince: ')+SPOTS[e.locked-1].n+gifts);
    else{const q=e.q,n=errandNeed(q),got=Math.min(n,errandHave(id,q));h+=li(face,NAMES[id]+' '+hearts,'“'+t(q[3],q[4])+'”<br><b style="display:inline">'+errandText(q)+'</b> · '+got+'/'+n+gifts,btn('give',t('Give','Ver'),got>=n?'go':'',id,got<n))}}
  h+='</div><h3>'+t('Today’s orders','Günün siparişleri')+'</h3><div class="list">';
  S.orders.forEach((o,i)=>{if(o.done){h+=li('{ok}',o.who,t('Delivered.','Teslim edildi.'));return}const n=needOf(o.k,o.n),got=Math.min(n,orderHave(o));
    h+=li(o.k==='fish'?fishImg(FI[o.w],26):o.k==='photo'?'{cam}':o.k==='serve'?'{plate}':'{fish}',o.who,errandText([o.k,o.w,o.n])+' · '+got+'/'+n+'<br>+'+o.pay+' {coin}'+(o.item?' · '+kitName(o.item)+' ×2':''),btn('order',t('Deliver','Teslim'),got>=n?'go':'',i,got<n))});
  panel(h+'</div><p><small>'+t('New orders every morning.','Her sabah yeni sipariş.')+'</small></p>')}
const ACT={
  cont(){S=load();if(!S)return title();hub()},
  new(){if(load()&&!ui.sure){ui.sure=1;toast(t('Tap again to erase the old game','Eski kayıt silinsin diye bir daha dokun'));return}ui.sure=0;S=fresh();save();hub()},
  sound(v,el){OPT.sound=OPT.sound?0:1;A.muted=!OPT.sound;saveOpt();el.textContent=OPT.sound?'{sound}':'{mute}'},
  hub(){ui.pick=null;hub()},
  spots:spotsPage,gear:gearPage,town:townPage,
  craft(id){const c=TIPS[id]||ITEMS[id];if(S.coin<c.p||!Object.entries(c.m).every(([m,n])=>(S.mats[m]||0)>=n))return;S.coin-=c.p;for(const[m,n]of Object.entries(c.m))S.mats[m]-=n;giveKit(id,c.y*(perk('cevat',2)?2:1));A.play('up');save();gearPage()},
  mat(k){const v=MATPRICE[k];if(S.coin<v)return;S.coin-=v;S.mats[k]=(S.mats[k]||0)+1;A.play('coin');save();gearPage()},
  give(id){if(!ready(id))return;const e=errand(id),q=e.q,s=fr(id);if(q[0]!=='find'&&q[0]!=='photo'&&q[0]!=='serve')spend(q[0],q[1],q[2]);s.step++;s.day=S.day+1;const pay=120+s.step*90+FRIENDS[id].ch*60;S.coin+=pay;const k=pick([...Object.keys(ITEMS),'shock','heavy','sleep','triple']);giveKit(k,2);
    s.base=null;A.play('up');save();
    const lines=[[id,'glad','Thank you. That is exactly it.','Sağ ol. Tam buydu.']];if(s.step===3||s.step===5)lines.push([id,'wow','I will not forget this. From now on: '+FRIENDS[id].perk[s.step===3?0:1]+'.','Bunu unutmam. Bundan sonra: '+FRIENDS[id].perk[s.step===3?0:1]+'.']);
    talk(lines,()=>{toast('+'+pay+' {coin} · '+kitName(k)+' ×2',3400);townPage()})},
  order(i){const o=S.orders[+i];if(!o||o.done||orderHave(o)<needOf(o.k,o.n))return;if(o.k==='fish'||o.k==='cls')spend(o.k,o.w,o.n);o.done=1;S.coin+=o.pay;if(o.item)giveKit(o.item,2);S.stats.orders=(S.stats.orders||0)+1;S.fame+=4;A.play('coin');toast('+'+o.pay+' {coin}');save();townPage()},garden(){ui.pick=null;gardenPage()},crew:crewPage,room(){ui.pick=null;roomPage()},market:marketPage,farm(){farmPage()},book(){ui.pick=null;bookPage()},
  dive(v){const i=+v;if(spotMiss(i).length)return;if(SPOTNEED[i].engine)S.fuel--;shut();setScene(()=>Dive(i))},
  hour(v){S.hour=v;save();spotsPage()},
  skip(){S.phase='evening';save();hub()},
  sleep(){nextDay();hub()},
  menu(){if(!S.menu.some(id=>DI[id]&&servings(DI[id])>0))autoMenu();menuPage()},
  auto(){autoMenu();menuPage()},
  dish(v){const i=S.menu.indexOf(v);if(i>=0)S.menu.splice(i,1);else S.menu.push(v);menuPage()},
  open(){save();shut();setScene(Night)},
  up(k){const l=S.gear[k],[mk,mn]=GEAR[k].m,need=mn*l,short=Math.max(0,need-(S.mats[mk]||0)),cost=gearPrice(l)+short*MATPRICE[mk];if(S.coin<cost||l>=GEAR[k].v.length)return;S.coin-=cost;S.mats[mk]=Math.max(0,(S.mats[mk]||0)-need);S.gear[k]++;A.play('up');save();gearPage()},
  pearl(){if(S.mats.pearl>0){S.mats.pearl--;S.coin+=150;A.play('coin');save();gearPage()}},
  plot(v){const i=+v,p=S.plots[i];if(p){if(p.left<=0){const y=Math.round(VEG[p.veg].y*(p.rich?1.5:1))+(perk('defne',1)?1:0);S.veg[p.veg]=(S.veg[p.veg]||0)+y;S.stats.veg=(S.stats.veg||0)+y;S.plots[i]=null;bump('veg',p.veg,y);A.play('grow');save();ui.pick=null}else ui.pick=i}else ui.pick=i;gardenPage()},
  sow(k){const v=VEG[k];if(ui.pick==null||S.coin<v.c)return;S.coin-=v.c;S.plots[ui.pick]={veg:k,left:v.d};A.play('grow');const free=S.plots.slice(0,plotCount()).findIndex(p=>!p);ui.pick=free<0?null:free;save();gardenPage()},
  hire(id){const c=CI[id];if(S.coin<c.hire)return;S.coin-=c.hire;S.crew.push(id);A.play('coin');save();crewPage()},
  fire(id){S.crew=S.crew.filter(x=>x!==id);save();crewPage()},
  furn(id){ui.pick=ui.pick===id?null:id;roomPage();veil.firstChild.scrollTop=0},
  cell(v){const[x,z]=v.split(',').map(Number);
    if(ui.pick){const F=FU[ui.pick];if(S.coin<F.p){toast(t('Not enough money','Para yetmiyor'));return}if(!canPlace(ui.pick,x,z)){toast(t('It does not fit there','Oraya sığmıyor'));A.play('no');return}S.furn.push([ui.pick,x,z]);S.coin-=F.p;A.play('coin');ui.pick=null}
    else{let i=-1;S.furn.forEach((f,j)=>{if(footprint(...f).some(c=>c[0]===x&&c[1]===z)&&(i<0||FU[S.furn[i][0]].cat==='rug'))i=j});if(i<0)return;const F=FU[S.furn[i][0]];if(F.cat==='table'&&S.furn.filter(f=>FU[f[0]].cat==='table').length<2){toast(t('Keep at least one table','En az bir masa kalsın'));return}
      if(ui.sell!==x+','+z){ui.sell=x+','+z;toast(F.n+': '+t('tap again to sell for ','satmak için bir daha dokun ')+Math.floor(F.p/2)+' {coin}');return}ui.sell=null;S.furn.splice(i,1);S.coin+=Math.floor(F.p/2);A.play('coin')}
    save();roomPage()},
  skin(v){const[kind,id]=v.split(':'),s=skinOf(kind,id);if(!S.skins.includes(id)&&s[1]){if(S.coin<s[1])return;S.coin-=s[1];S.skins.push(id);A.play('coin')}S[kind]=id;save();roomPage()},
  buyfish(){if(S.coin<30)return;S.coin-=30;S.stock.istavrit=(S.stock.istavrit||0)+4;A.play('coin');save();marketPage()},
  buyveg(k){const v=VEG[k];if(S.coin<v.c)return;S.coin-=v.c;S.veg[k]=(S.veg[k]||0)+1;A.play('coin');save();marketPage()},
  sell(id){if(!S.stock[id])return;S.coin+=sellPrice(FI[id]);if(!--S.stock[id])delete S.stock[id];A.play('coin');save();marketPage()},
  tab(v){ui.tab=v;ui.pick=null;bookPage()},
  fishinfo(v){ui.pick=v;bookPage();veil.firstChild.scrollTop=0},
  pause:pauseMenu,resume,
  surf(){resume();SC.surface&&SC.surface()},
  closeup(){resume();SC.close&&SC.close()},
  quit(){SC.paused=false;shut();if(S&&!SC.quay)S=null;title()}};
veil.addEventListener('click',e=>{const b=e.target.closest('[data-a]');if(!b||b.disabled)return;const f=ACT[b.dataset.a];if(f){if(b.dataset.a!=='resume')A.play('tap');f(b.dataset.v,b)}});
