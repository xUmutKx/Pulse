/* ---------- BAŞLANGIÇ, AYARLAR, KAPI VE SON ---------- */
{const TX={go0:['Begin','Başla'],go1:['Continue','Devam et'],ng:['New game','Yeni oyun'],set:['Settings','Ayarlar'],vol:['Volume','Ses'],amb:['Ambience','Ortam sesleri'],mus:['Music','Müzik'],sens:['Look speed','Bakış hızı'],inv:['Invert look','Bakışı ters çevir'],grass:['Grass distance','Çimen mesafesi'],q:['Quality','Kalite'],hor:['Fear','Korku'],cmp:['Compass','Pusula'],lang:['Language','Dil'],reset:['Erase progress','İlerlemeyi sil'],sure:['Erase everything?','Her şey silinsin mi?'],
 off:['Off','Kapalı'],on:['On','Açık'],near:['Near','Yakın'],far:['Far','Uzak'],vfar:['Very far','Çok uzak'],auto:['Auto','Otomatik'],lo:['Low','Düşük'],mid:['Medium','Orta'],hi:['High','Yüksek'],calm:['Calm','Sakin'],norm:['Normal','Normal'],dread:['Dread','Dehşet'],close:['Close','Kapat'],
 end1:['You walked back to where you woke.','Uyandığın yere geri yürüdün.'],end2:['The path remembers you now. The houses are quiet. Someone left a light on for you.','Patika artık seni hatırlıyor. Evler sessiz. Biri senin için bir ışık bırakmış.'],tm:['Time','Süre'],pl:['Places','Yerler'],eg:['Secrets','Sırlar'],me:['Memories','Anılar'],again:['New game','Yeni oyun'],walk:['Keep walking','Yürümeye devam'],
 i1:['You woke on the path. You do not remember how.','Patikada uyandın. Nasıl geldiğini hatırlamıyorsun.'],i2:['Five memories were carried into the houses.','Beş anı evlerin içine taşınmış.'],i3:['Find them upstairs, and bring them back here.','Onları üst katlarda bul ve buraya geri getir.']};
 const t=k=>TX[k][lang]||TX[k][0];
 const css=document.createElement('style');css.textContent=`#mm{position:absolute;top:calc(env(safe-area-inset-top) + 60px);left:50%;transform:translateX(-50%);font:15px Metamorphous,Georgia,serif;color:#cfe6ff;text-shadow:0 0 8px #000,0 1px 3px #000;opacity:.85}#mm.done{color:#ffe9a8}
#bg{top:calc(env(safe-area-inset-top) + 64px);left:calc(env(safe-area-inset-left) + 10px)}
#sg,#en{position:fixed;inset:0;display:none;z-index:9;background:#070b36f2;padding:calc(env(safe-area-inset-top) + 12px) calc(env(safe-area-inset-right) + 16px) calc(env(safe-area-inset-bottom) + 12px) calc(env(safe-area-inset-left) + 16px);overflow:auto;touch-action:pan-y}
#sg.s,#en.s{display:block}#sg header{display:flex;justify-content:space-between;align-items:center;max-width:560px;margin:0 auto 8px}#sg h2{font-size:24px}#sg header button{min-height:44px;min-width:48px;font-size:17px}
.sr{display:flex;align-items:center;justify-content:space-between;gap:12px;max-width:560px;margin:0 auto;min-height:52px;border-bottom:1px solid #b9a36a33}.sr span{flex:1}.sr input[type=range]{flex:1;max-width:220px;accent-color:#d9c58a}
.sg{display:flex;gap:4px}.sg button{min-height:38px;padding:4px 10px;border:1px solid #b9a36a77;border-radius:5px;font-size:15px}.sg button.on{background:#3a4ec0;border-color:#d9c58a}
#srst{display:block;margin:18px auto 0;min-height:44px;padding:6px 18px;border:1px solid #c0606088;border-radius:5px;color:#ffb0b0}
#en{background:radial-gradient(#fffaf0,#e8e0cc);color:#2a2418;text-align:center;opacity:0;transition:opacity 3s}#en.v{opacity:1}#en h2{font-size:clamp(26px,6vmin,42px);margin-top:14vh}#en p{max-width:520px;margin:14px auto;font-size:18px}
#en dl{display:grid;grid-template-columns:auto auto;gap:6px 18px;justify-content:center;margin:22px auto;font-size:17px}#en dt{text-align:right;opacity:.7}#en dd{margin:0;text-align:left}
#en .b{display:flex;gap:12px;justify-content:center;flex-wrap:wrap;margin-top:18px}#en .b button{min-height:50px;min-width:160px;padding:6px 18px;border:2px solid #8c6c34;border-radius:6px;font:18px Metamorphous,Georgia,serif;color:#2a2418}
#t3{display:none}#ng,#gs0{display:inline-block;margin:10px 6px 0;min-height:44px;padding:4px 16px;border:1px solid #d9c58a88;border-radius:6px;font-size:16px}`;document.head.appendChild(css);
 const gear='<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.9 4.9l2.1 2.1M17 17l2.1 2.1M4.9 19.1L7 17M17 7l2.1-2.1"/></svg>';
 $('#hud').insertAdjacentHTML('beforeend','<div id="mm"></div><button class="bt" id="bg" aria-label="Settings">'+gear+'</button>');
 document.body.insertAdjacentHTML('beforeend','<div id="sg"><header><h2></h2><button id="sx"></button></header><div id="sl"></div><button id="srst"></button></div><div id="en"><h2></h2><p id="e2"></p><dl></dl><div class="b"><button id="ea"></button><button id="ew"></button></div></div>');
 const has=()=>{try{return !!localStorage.getItem('yitik_p')||MEM.size>0}catch(e){return false}};
 $('#go').insertAdjacentHTML('afterend','<br><button id="ng"></button><button id="gs0"></button>');
 const title=()=>{if(!$('#go').disabled)$('#go').textContent=t(has()?'go1':'go0');$('#ng').textContent=t('ng');$('#ng').style.display=has()?'':'none';$('#gs0').textContent=t('set')};
 const oldSet=setLang;setLang=function(){oldSet();title();memHud();if($('#sg').classList.contains('s'))build()};
 const saveS=()=>{try{localStorage.setItem('yitik_set',JSON.stringify(SET))}catch(e){}};
 const apply=()=>{if(mas&&ac)mas.gain.setTargetAtTime(snd?.9*SET.vol:0,ac.currentTime,.1);$('#cmp').style.visibility=SET.cmp?'':'hidden';if(SET.q){Qm=SET.q}size();saveS()};
 function build(){$('#sg h2').textContent=t('set');$('#sx').textContent=t('close');$('#srst').textContent=t('reset');const l=$('#sl');l.innerHTML='';
  const rng=(k,a,b,s)=>{const r=document.createElement('div');r.className='sr';r.innerHTML='<span>'+t(k)+'</span><input type="range" min="'+a+'" max="'+b+'" step="'+s+'">';const i=r.querySelector('input');i.value=SET[k];i.oninput=()=>{SET[k]=+i.value;apply()};l.appendChild(r)};
  const seg=(k,opts,fn)=>{const r=document.createElement('div');r.className='sr';r.innerHTML='<span>'+t(k)+'</span><div class="sg"></div>';const g=r.querySelector('.sg');for(const[v,lb]of opts){const b=document.createElement('button');b.textContent=t(lb);if((fn?fn():SET[k])==v)b.className='on';b.onclick=()=>{if(k=='lang'){lang=v;try{localStorage.setItem('yitik_tr',lang)}catch(e){}setLang();return}SET[k]=v;apply();build()};g.appendChild(b)}l.appendChild(r)};
  rng('vol',0,1,.05);rng('amb',0,1.5,.05);rng('mus',0,1.5,.05);rng('sens',.3,2.5,.05);seg('inv',[[0,'off'],[1,'on']]);seg('grass',[[0,'near'],[1,'far'],[2,'vfar']]);seg('q',[[0,'auto'],[.6,'lo'],[.8,'mid'],[1,'hi']]);seg('hor',[[0,'calm'],[1,'norm'],[2,'dread']]);seg('cmp',[[0,'off'],[1,'on']]);seg('lang',[[0,'English'],[1,'Türkçe']],()=>lang)}
 TX.English=['English','English'];TX['Türkçe']=['Türkçe','Türkçe'];
 const openS=()=>{build();$('#sg').classList.add('s');if(started)frozen=true},closeS=()=>{$('#sg').classList.remove('s');if(started&&!$('#mp').classList.contains('s'))frozen=false};
 $('#bg').onclick=openS;$('#gs0').onclick=openS;$('#sx').onclick=closeS;
 let sure=0;$('#srst').onclick=()=>{if(!sure){sure=1;$('#srst').textContent=t('sure');setTimeout(()=>{sure=0;$('#srst').textContent=t('reset')},4000);return}wipe();location.reload()};
 const wipe=()=>{try{for(const k of['yitik_p','yitik','yitik_e','yitik_m','yitik_tm'])localStorage.removeItem(k)}catch(e){}};
 let fresh=!has();$('#ng').onclick=()=>{wipe();MEM.clear();P.forEach(p=>p.seen=false);fresh=true;$('#go').click()};
 const go0=$('#go').onclick;$('#go').onclick=()=>{go0();memHud();apply();if(fresh){fresh=false;x=0;z=70;yaw=0;snap=true;[['i1',1500],['i2',6500],['i3',11500]].forEach(([k,d])=>setTimeout(()=>cap(TX[k][0],TX[k][1],4600),d))}};
 /* play time */
 let tm0=0;try{tm0=+localStorage.getItem('yitik_tm')||0}catch(e){}setInterval(()=>{if(started&&!frozen&&!document.hidden){tm0+=1;if(tm0%5==0)try{localStorage.setItem('yitik_tm',tm0)}catch(e){}}},1000);
 /* the gate where you woke: it opens once enough is remembered */
 const GX=0,GZ=58,gm=new T.MeshBasicMaterial({color:0xfff2c8,transparent:true,opacity:0,depthWrite:false}),gate=new T.Group();for(const s of[-1,1]){const p=new T.Mesh(new T.BoxGeometry(.3,3.4,.3),gm);p.position.set(s*1.3,1.7,0);gate.add(p)}const ar=new T.Mesh(new T.TorusGeometry(1.3,.12,8,24,PI),gm);ar.position.y=3.4;gate.add(ar);const vl=new T.Mesh(new T.PlaneGeometry(2.6,3.4),new T.MeshBasicMaterial({color:0xfff8e0,transparent:true,opacity:0,side:T.DoubleSide,depthWrite:false}));vl.position.y=1.7;gate.add(vl);gate.position.set(GX,0,GZ);gate.visible=false;scene.add(gate);
 let ended=false;anim.push(tt=>{const on=MEM.size>=GOAL&&x<2000&&x>-2000;gate.visible=on;if(!on)return;gate.position.y=base(GX,GZ);gm.opacity=mix(gm.opacity,.9,.02);vl.material.opacity=.25+M.sin(tt*2)*.1;gate.rotation.y=M.atan2(x-GX,z-GZ);if(!ended&&started&&!frozen&&hy(x-GX,z-GZ)<1.6)ending()});
 function ending(){ended=true;frozen=true;if(ac&&snd)[0,4,7,11,14].forEach((c,i)=>tone(196*M.pow(2,c/12),4,.06,'sine',i*.4,1));const e=$('#en');e.classList.add('s');requestAnimationFrame(()=>e.classList.add('v'));e.querySelector('h2').textContent=t('end1');$('#e2').textContent=t('end2');
  const eg=(()=>{try{return JSON.parse(localStorage.getItem('yitik_e')||'[]').length}catch(e){return 0}})();
  e.querySelector('dl').innerHTML=[[t('tm'),M.floor(tm0/60)+' min'],[t('pl'),P.filter(p=>p.seen).length+' / '+P.length],[t('eg'),eg],[t('me'),MEM.size+' / '+NS]].map(([a,b])=>'<dt>'+a+'</dt><dd>'+b+'</dd>').join('');
  $('#ea').textContent=t('again');$('#ew').textContent=t('walk')}
 $('#ea').onclick=()=>{wipe();location.reload()};$('#ew').onclick=()=>{const e=$('#en');e.classList.remove('v');setTimeout(()=>e.classList.remove('s'),1200);frozen=false;x=0;z=70;snap=true;setTimeout(()=>{ended=false},20000)};
 window.__back=()=>{if($('#sg').classList.contains('s')){closeS();return true}if($('#mp').classList.contains('s')){map();return true}return false};
 window.__tp=(a,b,r)=>{x=a;z=b;if(r!=null)yaw=r;snap=true};window.__in=k=>enter(k,{x,z,yaw});window.__lay=LAY;window.__st=()=>({x,z,inK,inF,carry,chase:!!chase,mem:[...MEM],doors:doors.length});
 title();memHud();apply()}
