/* A module: Convert, as Pulse's unit converter (extras/convert). Any file here that calls OS.mod and is listed in index.json is an app of the desktop. */
OS.mod({id:'convert',n:['Convert','Dönüştür'],cat:'prod',glyph:'calc',intro:['Length, weight, heat, speed and more','Uzunluk, ağırlık, sıcaklık, hız ve dahası'],size:[460,420],
 draw:function(b){var L=OS.L,T=OS.T,esc=OS.esc;
  var U={len:[['Length','Uzunluk'],{m:1,km:1000,cm:.01,mm:.001,mi:1609.344,yd:.9144,ft:.3048,'in':.0254}],mass:[['Weight','Ağırlık'],{kg:1,g:.001,t:1000,lb:.45359237,oz:.028349523}],
   speed:[['Speed','Hız'],{'km/h':1/3.6,'m/s':1,mph:.44704,kn:.514444}],area:[['Area','Alan'],{'m²':1,'km²':1e6,ha:1e4,'ft²':.09290304,acre:4046.8564}],
   vol:[['Volume','Hacim'],{l:1,ml:.001,'m³':1000,gal:3.78541,cup:.24}],data:[['Data','Veri'],{B:1,KB:1e3,MB:1e6,GB:1e9,TB:1e12,KiB:1024,MiB:1048576,GiB:1073741824}],temp:[['Heat','Sıcaklık'],null]};
  b.innerHTML='<div class="cmd">'+Object.keys(U).map(function(k){return'<button data-k="'+k+'">'+T(U[k][0])+'</button>'}).join('')+'</div><div class="pd" style="display:grid;gap:10px;padding:16px"><input class="cv-a" inputmode="decimal" value="1" style="height:40px;font-size:20px;padding:0 10px;border:1px solid var(--line);border-radius:4px;background:var(--fld);color:inherit"><select class="cv-f" style="height:34px"></select><div style="text-align:center;opacity:.6">⇅</div><select class="cv-t" style="height:34px"></select><output class="cv-o" style="font-size:26px;font-weight:600;word-break:break-all"></output></div>';
  var k='len',a=b.querySelector('.cv-a'),f=b.querySelector('.cv-f'),t=b.querySelector('.cv-t'),out=b.querySelector('.cv-o');
  function units(){return k==='temp'?['°C','°F','K']:Object.keys(U[k][1])}
  function fill(){var u=units();f.innerHTML=t.innerHTML=u.map(function(x){return'<option>'+esc(x)+'</option>'}).join('');t.selectedIndex=1;[].forEach.call(b.querySelectorAll('[data-k]'),function(x){x.classList.toggle('on',x.dataset.k===k)});go()}
  function go(){var v=parseFloat(String(a.value).replace(',','.'));if(isNaN(v)){out.textContent='';return}var r;
   if(k==='temp'){var c=f.value==='°C'?v:f.value==='°F'?(v-32)*5/9:v-273.15;r=t.value==='°C'?c:t.value==='°F'?c*9/5+32:c+273.15}else r=v*U[k][1][f.value]/U[k][1][t.value];
   out.textContent=(Math.abs(r)>=1e-6&&Math.abs(r)<1e15?+r.toPrecision(10):r.toExponential(6))+' '+t.value}
  a.oninput=f.onchange=t.onchange=go;a.onkeydown=function(e){e.stopPropagation()};
  b.querySelector('.cmd').onclick=function(e){var x=e.target.closest('[data-k]');if(x){k=x.dataset.k;fill()}};fill()}});
