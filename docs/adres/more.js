/* The end of the week has doors to choose from, some hours can be worked with one's own hands, and the street breathes. */
'use strict';

/* ---------- eight ways the winter can turn ---------- */
const DOORS=[
 {id:'roof',n:['The room over the tea house','Çay evinin üstündeki oda'],how:['post, 400 ₺ and a bed','adres, 400 ₺ ve yatak'],ok:s=>s.post&&(s.saved||0)>=400&&s.bed,
  say:['Rıza gives the key without counting the money twice. The first thing Deniz paints is the number on the door.','Rıza parayı iki kere saymadan anahtarı verir. Deniz\'in ilk boyadığı şey kapının numarası olur.']},
 {id:'coop',n:['The co-op on wheels','Tekerlekli kooperatif'],how:['the cart, and Yusuf as a friend','araba ve dost Yusuf'],ok:s=>s.cart&&(s.k.yusuf||0)>=3,
  say:['Yusuf has the routes, Deniz has the letters. Four carts by spring, each with its name painted on the side.','Güzergâhlar Yusuf\'ta, harfler Deniz\'de. Bahara dört araba, her birinin yanında adı yazılı.']},
 {id:'kitchen',n:['The night kitchen','Gece mutfağı'],how:['hang three loaves for others','askıya üç ekmek as'],ok:s=>(s.hung||0)>=3,
  say:['Hacer needs somebody at three in the morning. There is a cot by the warm wall and a pot that is never empty.','Hacer\'e gece üçte biri lazım. Sıcak duvarın yanında bir somya ve hiç boşalmayan bir tencere var.']},
 {id:'naz',n:['Naz\'s town','Naz\'ın şehri'],how:['Naz\'s letter and 150 ₺ for the road','Naz\'ın mektubu ve yol için 150 ₺'],ok:s=>s.mail&&s.money+(s.saved||0)>=150,
  say:['The morning bus, window side. Naz waits with two brushes and a board that has no words on it yet.','Sabah otobüsü, cam kenarı. Naz iki fırça ve henüz yazısız bir tabelayla bekliyor.']},
 {id:'shop',n:['Painter of the hill','Yokuşun ressamı'],how:['letter two boards','iki tabela boya'],ok:s=>(s.boards||0)>=2,
  say:['One shop asks, then the next. The depot lends a corner for a bench, and soon people call it the workshop.','Bir dükkân ister, sonra yanındaki. Depo bir tezgâhlık köşe verir; kısa sürede adı atölye olur.']},
 {id:'shift',n:['A line in the book','Defterde bir satır'],how:['work four shifts','dört vardiya çalış'],ok:s=>(s.jobs||0)+(s.shifts||0)>=4,
  say:['Makbule writes Deniz in the book for good: mornings at the scale, wages on Friday, a name spelled right.','Makbule Deniz\'i deftere temelli yazar: sabahları tartının başı, cuma günü yevmiye, doğru yazılmış bir ad.']},
 {id:'somun',n:['Two at the arch','Kemer altında iki kişi'],how:['share with Somun four times','Somun\'la dört kez paylaş'],ok:s=>(s.dog||0)>=4,
  say:['A kennel made of sign board, a fire that Yusuf keeps, and a dog who will not sleep anywhere else. Not a house. A home for now.','Tabela tahtasından bir kulübe, Yusuf\'un harladığı ateş ve başka yerde uyumayan bir köpek. Ev değil. Şimdilik yuva.']},
 {id:'cellar',n:['One more winter week','Bir kış haftası daha'],how:['always open','hep açık'],ok:()=>true,
  say:['Nothing is decided. The cellar, the arch, the scale, the tap. Deniz is still here, and the street knows it.','Hiçbir şey kararlaşmadı. Bodrum, kemer, tartı, çeşme. Deniz hâlâ burada ve sokak bunu biliyor.']}];
function doors(s){const got=M.got||(M.got={}),open=DOORS.filter(d=>d.ok(s)),shut=DOORS.filter(d=>!d.ok(s));
  const end=d=>{got[d.id]=1;saved=null;store();Plus.hit('door');openCard(()=>({who:'deniz',say:t(...d.say)+'\n\n'+t('Endings seen: ','Görülen sonlar: ')+Object.keys(got).length+' / '+DOORS.length,o:[{t:t('Live the ten days again','On günü yeniden yaşa'),go:1,do(){begin();return 0}},{t:t('Title page','Başlık sayfası'),do(){card=null;title();return 0}}]}),t(...d.n),{noX:1})};
  openCard(()=>({who:'deniz',say:t('A week with a card. Which door?','Kartla bir hafta. Hangi kapı?')+(shut.length?'\n'+t('Still shut: ','Kapalı kalanlar: ')+shut.slice(0,3).map(d=>t(...d.n)+' ('+t(...d.how)+')').join(' · '):''),o:open.map(d=>({t:t(...d.n),s:got[d.id]?t('seen','görüldü'):'',do(){end(d);return 0}}))}),t('The first week of winter','Kışın ilk haftası'),{noX:1})}

/* ---------- work with one's hands: stop the mark inside the green ---------- */
const SHIFTS={dish:{n:['Wash the glasses','Bardakları yıka'],who:'riza',col:'#9fd6d0',pay:7,say:['Clean as a window. Rıza pours you one too.','Cam gibi. Rıza bir tane de sana doldurur.'],gain:{w:14,h:6,r:-9}},
 snow:{n:['Clear the doorstep','Kapı önünü küre'],who:'hacer',col:'#f4f4ff',pay:8,say:['The step is black and dry. Hacer comes out with hot bread.','Eşik kupkuru. Hacer sıcak ekmekle çıkar.'],gain:{w:6,h:8,r:-12,f:6},bread:1},
 crate:{n:['Stack the crates','Sandıkları diz'],who:'makbule',col:'#c99a62',pay:9,say:['Nothing leans. Makbule nods, which is a speech from her.','Hiçbiri yamuk değil. Makbule başını sallar; onun için bu bir nutuktur.'],gain:{w:5,h:6,r:-14,c:-6}}};
let shift=null;
const shiftOpt=id=>{const k=SHIFTS[id],done=S.did['sh_'+id];return{t:t(...k.n),s:done?t('done today','bugünlük bitti'):t('by hand, up to ','el işi, en çok ')+k.pay*8+' ₺',off:!!done,go:1,do(){card=null;shift={id,i:0,hit:0,p:0,v:1,w:.28,at:.5,flash:0,good:0,end:0};mode='shift';live.textContent=t('Tap when the mark is in the green part.','İşaret yeşil bölümdeyken dokun.');return 0}}};
function tapShift(){const j=shift;if(!j||j.end||j.flash>0)return;const good=Math.abs(j.p-j.at)<j.w/2;j.good=good;j.flash=.35;if(good){j.hit++;Snd.tap()}else Snd.no();j.i++}
function endShift(){const j=shift,k=SHIFTS[j.id];shift=null;mode='play';S.did['sh_'+j.id]=1;S.shifts=(S.shifts||0)+1;pass(100,'in');const n=j.hit*k.pay;if(n)earn(n);if(j.hit>=5){gain(k.gain);if(k.bread)S.bread++}else gain({r:-10});know(k.who);if(j.hit===8)Plus.hit('steady');talk(k.who,t(...k.n),j.hit>=5?t(...k.say):t('"Slow hands today. Here is what the work was worth."','"Bugün eller yavaş. İşin karşılığı bu."'));store()}
function drawShift(dt){const j=shift,k=SHIFTS[j.id];street(S.min/60,null);g.fillStyle='rgba(16,10,18,.62)';g.fillRect(0,0,W,H);
  if(!j.flash){j.p+=j.v*dt*(.72+j.i*.09);if(j.p>1){j.p=1;j.v=-1}if(j.p<0){j.p=0;j.v=1}}else{j.flash-=dt;if(j.flash<=0){j.flash=0;if(j.i>=8){endShift();return}j.w=Math.max(.13,.28-j.i*.02);j.at=.2+Math.random()*.6}}
  const w=Math.min(W-36,520),x=(W-w)/2,y=H*.6,cy=H*.34,s=Math.min(1.4,Math.min(W,H)/360);
  text(t(...k.n),W/2,Math.max(70,H*.12),24,1,'#fff2dc','center');text(j.i+' / 8  ·  '+j.hit+' ✓',W/2,Math.max(98,H*.12+30),17,0,'#e8d8b8','center');
  if(j.id==='dish'){for(let i=0;i<8;i++){const X=W/2+(i-3.5)*34*s,done=i<j.i;piece2(X-11*s,cy-16*s,22*s,34*s,done?'#e6fbff':'#8a8f7a');g.fillStyle=done?'rgba(255,255,255,.8)':'rgba(70,40,20,.5)';g.fillRect(X-5*s,cy-9*s,4*s,18*s)}}
  else if(j.id==='snow'){piece2(W/2-150*s,cy-20*s,300*s,46*s,'#5a5560');g.fillStyle='#f4f4ff';for(let i=j.hit;i<8;i++){const X=W/2-150*s+i*37.5*s;g.beginPath();g.ellipse(X+19*s,cy+18*s,22*s,(20+(i%3)*5)*s,0,Math.PI,0);g.fill()}}
  else for(let i=0;i<j.hit;i++){const X=W/2+((i%4)-1.5)*52*s,Y=cy+20*s-(i/4|0)*44*s;piece2(X-24*s,Y-20*s,48*s,40*s,'#c99a62');g.strokeStyle='#7a4a28';g.lineWidth=2;line(g,[[X-24*s,Y-20*s],[X+24*s,Y+20*s]])}
  piece2(x,y,w,30,'#3a3040');g.fillStyle='#6fbf5a';g.fillRect(x+(j.at-j.w/2)*w,y+4,j.w*w,22);g.fillStyle=j.flash?(j.good?'#d8ff9a':'#ff8a70'):'#fff2dc';g.fillRect(x+j.p*w-4,y-7,8,44);
  text(t('Tap','Dokun'),W/2,y+62,18,0,'#fff2dc','center')}

/* ---------- the street breathes ---------- */
const BIRDS=[610,1010,1560,2300,3100,3800,4700].map((x,i)=>({x,home:x,y:38+i%3*7,fly:0,h:0}));
function ambient(h,who){if(mode==='load')return;const d=dark(h),wth=S&&mode!=='title'?SKYW[S.day]:'clear',x0=wx(-80),x1=wx(W+80);
  // smoke from the chimneys
  for(const[n,x]of[560,1480,2080,3350,4050,5200].entries()){if(x<x0||x>x1)continue;for(let i=0;i<6;i++){const a=(tm*.22+i/6+n*.13)%1,r=(6+a*22)*z;g.fillStyle='rgba(205,200,214,'+.34*(1-a)+')';g.beginPath();g.arc(px(x+a*46+Math.sin(tm+i)*6),gy-(262+a*92)*z,r,0,TAU);g.fill()}}
  // snow lies where it falls; rain stands in pools that keep the lamps
  if(wth==='snow'){g.fillStyle='rgba(240,242,255,.62)';for(let x=Math.floor(x0/90)*90;x<x1;x+=90){const r=rng(x|0);for(let i=0;i<3;i++){g.beginPath();g.ellipse(px(x+r()*90),gy+(8+r()*70)*z,(22+r()*34)*z,(3+r()*5)*z,0,0,TAU);g.fill()}}}
  if(wth==='rain')for(let x=Math.floor(x0/230)*230;x<x1;x+=230){const r=rng(x|0),X=px(x+r()*160),Y=gy+(30+r()*36)*z,w=(36+r()*30)*z;g.fillStyle='rgba(110,130,160,.45)';g.beginPath();g.ellipse(X,Y,w,6*z,0,0,TAU);g.fill();g.strokeStyle='rgba(230,240,255,'+(.25+.4*d)+')';g.lineWidth=1.5;const a=(tm*1.7+r()*5)%1;g.beginPath();g.ellipse(X+(r()-.5)*w,Y,a*14*z,a*3.4*z,0,0,TAU);g.stroke();if(d>.2){g.fillStyle='rgba(255,214,130,'+.5*d+')';g.fillRect(X-w*.4+Math.sin(tm*3+x)*3,Y-2,w*.5,2)}}
  // pigeons peck by day and go up when Deniz comes near
  if(d<.6)for(const b of BIRDS){if(!b.fly&&who&&Math.abs(who.x-b.x)<80){b.fly=.01;b.dir=b.x<who.x?-1:1}if(b.fly){b.fly+=1/60;b.x+=b.dir*2.4;b.h+=2.6;if(b.fly>4){b.fly=0;b.x=b.home;b.h=0}}if(b.x<x0||b.x>x1)continue;const X=px(b.x),Y=gy+(b.y-b.h)*z,peck=!b.fly&&((tm*1.3+b.home)%1)<.3?3:0,flap=b.fly?Math.sin(tm*26+b.home)*7:0;
    g.fillStyle='#6a6a86';g.beginPath();g.ellipse(X,Y,8*z,5*z,0,0,TAU);g.fill();g.fillStyle='#8a8aa8';g.beginPath();g.arc(X+7*z,Y+(peck-5)*z,3.4*z,0,TAU);g.fill();g.fillStyle='#46465e';g.beginPath();g.moveTo(X-3*z,Y-2*z);g.lineTo(X-12*z,Y-(2+flap)*z);g.lineTo(X+2*z,Y+1*z);g.fill()}
  // breath in the cold
  if(who&&S&&(TEMP[S.day]??9)<5){const a=(tm*.55)%1;if(a<.6){g.fillStyle='rgba(235,240,255,'+.4*(1-a/.6)+')';g.beginPath();g.arc(px(who.x+(who.dir||1)*(16+a*26)),gy+(who.y-100-a*12)*z,(3+a*9)*z,0,TAU);g.fill()}}}
