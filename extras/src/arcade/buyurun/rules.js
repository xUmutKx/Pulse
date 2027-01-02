'use strict';
/* A rule of its own for each of the other houses: the campus has terms and marks, the museum digs up new pieces,
   the ship sails from port to port and the hotel hands out keys and has its rooms cleaned. */
Object.assign(MECH,{
  term:[t('Terms and marks','Dönem ve not'),t('Every pupil gets a mark. After two weeks the term ends, and a good average brings a grant.','Her öğrenci not alır. İki haftada dönem biter; ortalama iyiyse ödenek gelir.'),'press'],
  find:[t('Discoveries','Keşif'),t('Happy visitors and digs uncover new pieces. Each one raises the ticket money.','Memnun ziyaretçi ve kazı yeni eser çıkarır. Her biri bilet gelirini artırır.'),'aim'],
  route:[t('The route','Rota'),t('Choose the next port. Each one sends its own passengers aboard.','Sıradaki limanı seç. Her liman kendi yolcusunu bindirir.'),'heli'],
  keys:[t('Keys and rooms','Anahtar ve oda'),t('A guest room must be cleaned before the next key goes out. Idle porters are quickest.','Oda temizlenmeden yeni anahtar verilmez. Boştaki komi en hızlısı.'),'door']});
for(const[k,m]of[['camp','term'],['muse','find'],['ship','route'],['ship','keys'],['ship','find'],['hotel','keys']])REGS[k].mech.push(m);
/* The cruise ship carries a hotel, a restaurant and a museum aboard: their rooms, their things and their wishes come with it. */
for(const q of Object.values(ROOMS))if(q.h&&!q.h.includes('ship')&&q.h.some(h=>h==='hotel'||h==='rest'||h==='muse')&&!['h_conc','r_host','m_guide'].includes(q.k))q.h.push('ship');
[['o_sleep','r_meal','v_paint'],['o_bath','o_spa','r_grill','r_sweet','r_drink','v_dino','v_king'],['o_party','r_party','v_sky']].forEach((l,i)=>REGS.ship.ills[i].push(...l.filter(k=>ILLS[k])));
REGS.ship.d=t('A floating hotel with a restaurant and a museum aboard. Storms come; so do hungry passengers.','İçinde oteli, lokantası ve müzesi olan yüzen bir gemi. Fırtına da gelir, aç yolcu da.');

const TERM_DAYS=14,CLEAN=26,CABINS=['h_room','s_cabin'];
const FINDS=[t('A clay whistle','Topraktan bir düdük'),t('A green glass bead','Yeşil cam boncuk'),t('Half a mosaic fish','Yarım mozaik balık'),t('A bronze mirror','Tunç ayna'),t('A seal with a goat on it','Keçili mühür'),t('A silver thimble','Gümüş yüksük'),t('A painted jar','Boyalı küp'),t('A toy cart, 3000 years old','3000 yıllık oyuncak araba'),t('A star chart on leather','Deriye çizilmiş yıldız haritası'),t('A tooth as long as a hand','El boyu bir diş'),t('A letter nobody can read','Kimsenin okuyamadığı mektup'),t('The golden ladle','Altın kepçe')];
/* ports of our own: the name, what boards there, how many, what the harbour pays */
const PORTS=[[t('Lemon Cove','Limonlu Koy'),'g_sun',5,400],[t('Bell Harbour','Çanlı Liman'),'g_sleep',5,500],[t('Fig Island','İncir Adası'),'g_food',6,300],[t('Salt Point','Tuz Burnu'),'g_swim',4,600],[t('Lantern Bay','Fenerli Körfez'),'g_show',5,450],[t('Pine Quay','Çam İskelesi'),'g_film',4,550],[t('Drum Rock','Davul Kayalığı'),'g_dance',5,700],[t('Marble Landing','Mermer İskele'),'g_snack',6,350]];
const VOYAGE=80,term=()=>S.term=S.term||{no:1,from:S.day,sum:0,n:0,last:null},finds=()=>S.find=S.find||{pts:0,n:0,dig:0},
  route=()=>S.route=S.route||{at:0,to:1,pick:0,t:VOYAGE},need=()=>8+finds().n*3;
const news=s=>{if(mode==='play')say(s)};

function found(p){const f=finds();f.pts+=p;while(f.n<FINDS.length&&f.pts>=need()){f.pts-=need();f.n++;rep(2);news(t('Found: ','Bulundu: ')+FINDS[f.n-1]);chime()}}
{const u=served;served=(r,sl=-1)=>{const w=r.w,sk=w?w.skill:1,q=qual(r),b=S.cured,pay=ROOMS[r.k].pay||0;u(r,sl);if(S.cured<=b)return;
  if(has_('term')){const m=term();m.sum+=clamp(38+sk*16+(q-1)*12+any(-9,9),0,100);m.n++}
  if(has_('find')){const f=finds();if(f.n)earn(Math.round(pay*f.n*.03));if(kindNow()!=='ship'||r.k[0]==='m')found(1)}
  if(has_('keys')&&CABINS.includes(r.k))r.dirt=CLEAN}}
{const u=dayEnd;dayEnd=()=>{u();if(!has_('term'))return;const m=term();if(S.day-m.from<TERM_DAYS)return;const avg=m.n?Math.round(m.sum/m.n):0,pay=Math.round(m.n*avg*.6/10)*10;m.last={no:m.no,avg,n:m.n,pay};
  S.money+=pay;S.got+=pay;rep(!m.n?0:avg>=75?5:avg>=60?2:-3);news(t('Term ','Dönem ')+m.no+t(' is over. Average ',' bitti. Ortalama ')+avg+(pay?' · +'+num(pay):''));m.no++;m.from=S.day;m.sum=m.n=0}}

function arrive(){const o=route(),p=PORTS[o.to],l=RG().ills.flat(),ill=p[1],can=i=>l.includes(i)&&roomsOf(cureOf(i)).length;
  S.money+=p[3];S.got+=p[3];if(S.open)bring(p[2],can(ill)?ill:0);news(p[0]+' · '+p[2]+t(' aboard · +',' yolcu · +')+num(p[3]));chime();o.at=o.to;o.to=(o.at+1)%PORTS.length;o.pick=0;o.t=VOYAGE}
{const u=worksStep;worksStep=dt=>{u(dt);
  if(has_('route')&&S.open){const o=route();o.t-=dt*(S.sto>0?.4:1);if(o.t<=0)arrive()}
  if(has_('find')){const f=finds();if(f.dig>0&&(f.dig-=dt)<=0){f.dig=0;found(7)}}
  if(has_('keys')){const idle=S.staff.filter(p=>p.role==='care'&&p.st==='idle').length;for(const r of S.rooms)if(r.dirt>0&&(r.dirt-=dt*(1+Math.min(2,idle)*2))<=0){r.dirt=0;earn(40);beep(830,.1,.05)}}}}

Object.assign(ACT,{port(i){const o=route();o.to=+i;o.pick=1;openSheet('works')},
  dig(){const f=finds();if(f.dig>0||S.money<800||f.n>=FINDS.length)return;S.money-=800;S.spent+=800;f.dig=35;knock();openSheet('works')},
  tidy(i){const r=S.rooms.find(o=>o.id===+i);if(r&&r.dirt>0){r.dirt=Math.max(.01,r.dirt-7);knock()}openSheet('works')}});

function ruleSheet(){const sec=(n,h)=>'<h4 class="h"><span class="tape">'+n+'</span></h4><div class="pap pad">'+h+'</div>',line=(a,c)=>'<div class="ln"><div>'+a+'</div>'+(c||'')+'</div>';let H='';
  if(has_('term')){const m=term(),avg=m.n?Math.round(m.sum/m.n):0,l=m.last;H+=sec(MECH.term[0],line('<b>'+t('Term ','Dönem ')+m.no+' · '+t('day ','gün ')+Math.min(TERM_DAYS,S.day-m.from+1)+'/'+TERM_DAYS+'</b>'+ht([(S.day-m.from+hr())/TERM_DAYS*100,'m']))+line(m.n+t(' marks · average ',' not · ortalama ')+(m.n?avg:'—')+ht([avg,avg<60?'r':'m']))+(l?line('<small>'+t('Last term ','Geçen dönem ')+l.avg+' · +'+num(l.pay)+'</small>'):''))}
  if(has_('find')){const f=finds(),all=f.n>=FINDS.length;H+=sec(MECH.find[0],line('<b>'+f.n+' / '+FINDS.length+' · +'+f.n*3+'%</b>'+ht([all?100:f.pts/need()*100,'m']),all?'':btn('dig','works',f.dig>0?Math.ceil(f.dig)+' s':t('Dig ','Kazı ')+num(800),'',f.dig>0||S.money<800))+FINDS.slice(0,f.n).map(n=>line('<small>'+n+'</small>')).reverse().join(''))}
  if(has_('route')){const o=route(),l=RG().ills.flat(),pr=[0,1,2].map(i=>(o.at+1+i)%PORTS.length),wish=p=>ILLS[p[1]]&&l.includes(p[1])?p[2]+' × '+ILLS[p[1]].n:'';
    H+=sec(MECH.route[0],line('<b>'+PORTS[o.at][0]+' → '+PORTS[o.to][0]+'</b>'+ht([(1-o.t/VOYAGE)*100,'m']),'<em>'+Math.ceil(o.t)+' s</em>')+pr.map(i=>{const p=PORTS[i];return line('<b>'+p[0]+'</b><br><small>'+wish(p)+' · +'+num(p[3])+(ILLS[p[1]]&&!roomsOf(cureOf(p[1])).length?' · '+t('no room yet','odası yok'):'')+'</small>',btn('port:'+i,o.to===i?'ok':'heli','',o.to===i?'go':'tl'))}).join(''))}
  if(has_('keys')){const l=S.rooms.filter(r=>CABINS.includes(r.k));H+=sec(MECH.keys[0],l.length?l.map((r,i)=>{const busy=r.cur||r.sl&&r.sl.some(Boolean),d=r.dirt>0;return line('<b>'+(101+i)+'</b><small>'+(d?t('being cleaned','temizleniyor')+' · '+Math.ceil(r.dirt)+' s':busy?t('key with the guest','anahtar misafirde'):t('key at the desk','anahtar bankoda'))+'</small>',d?btn('tidy:'+r.id,'wrench',t('Help','Yardım et'),'tl'):'')}).join(''):'<small>'+t('No guest room yet.','Henüz misafir odası yok.')+'</small>')}
  return H}
{const u=SHEETS.works;SHEETS.works=()=>{const[n,h]=u();return[n,ruleSheet()+h]}}
{const u=utils;utils=()=>{const b=(i,x,low)=>'<button data-a="works" class="'+(low?'low':'')+'">'+ICO[i]+x+'</button>';let h='';
  if(has_('term')){const m=term();h+=b('press',Math.min(TERM_DAYS,S.day-m.from+1)+'/'+TERM_DAYS)}
  if(has_('find'))h+=b('aim',finds().n+'/'+FINDS.length);
  if(has_('route'))h+=b('heli',Math.ceil(route().t)+' s');
  if(has_('keys')){const d=S.rooms.filter(r=>r.dirt>0).length;h+=b('door',d,d>0)}
  return h+u()}}
