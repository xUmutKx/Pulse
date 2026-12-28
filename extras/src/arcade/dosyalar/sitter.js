/* Cold Files: the person across the table. Drawn large, breathing, with hands that give them away.
   mood: 0 at ease, 1 uneasy, 2 shut (arms crossed), 3 broken. */
(function(){
'use strict';
const P=(d,f,e='')=>`<path d="${d}" fill="${f}" ${e}/>`,L=(d,s,w=2,e='')=>`<path d="${d}" fill="none" stroke="${s}" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round" ${e}/>`,
 E=(x,y,a,b,f,e='')=>`<ellipse cx="${x}" cy="${y}" rx="${a}" ry="${b}" fill="${f}" ${e}/>`,R=(x,y,w,h,f,r=0,e='')=>`<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" fill="${f}" ${e}/>`;
const I='#1a100a';
const grad=(id,a,b,x2=0,y2=1)=>`<linearGradient id="${id}" x1="0" y1="0" x2="${x2}" y2="${y2}"><stop offset="0" stop-color="${a}"/><stop offset="1" stop-color="${b}"/></linearGradient>`;
// a hand: palm and four jointed fingers, turned where it is needed
const hand=(x,y,rot,flip,skin,shade)=>`<g transform="translate(${x} ${y}) rotate(${rot}) scale(${flip} 1)">${P('M-16-10q10-10 26-4l8 8q4 14-8 20q-18 6-28-4q-6-10 2-20Z',skin)}${[0,1,2,3].map(i=>P(`M${8} ${-8+i*7}q18-3 24 1q3 4-1 6q-10 0-22 1Z`,skin)+L(`M19 ${-6+i*7}v4`,shade,1)).join('')}${P('M-8-10q6-12 16-10q5 3 1 7l-8 7Z',skin)}${L('M-10 10q10 6 20 2',shade,1.4)}</g>`;
function sitter(look,mood,o={}){const[s,h,c,x,k]=[...look].map(Number),skin=['#f0c49c','#dba074','#bd8055','#9a623e'][s%4],shade=['#c48560','#ad724c','#8f5a38','#6e4128'][s%4],hair=['#2b1b13','#5c331e','#a14d28','#c3bcb1','#cc9c4a'][c%5],hi=['#5a3c2a','#8a5636','#d0744a','#e8e2d8','#f0c878'][c%5],coat=['#3d4b69','#7a2d37','#2e5e4f','#66567b','#8b6a38','#3b3c43','#9b9080'][k%7],n=(s*7+h*5+c*3+x*2+k)%6,woman=h===1||h===3||h===4||x===5;
  const wall=o.wall||'#4b5550',lamp=o.lamp||'#ffd9a0',mo=mood|0;
  let room=R(0,0,400,300,'url(#rw)',0,'stroke="none"')+Array.from({length:9},(_,i)=>L(`M${i*50} 0V220`,'#0003',2)).join('')
   +R(18,34,92,110,'#1c2430',2)+Array.from({length:9},(_,i)=>R(20,38+i*12,88,6,'#c9b98a',1,`opacity="${.5-i*.03}"`)).join('')+L('M24 36V150',"#8a7a55",1.5)
   +`<g transform="translate(336 58)">${E(0,0,27,27,'#efe8d4','stroke-width="4"')}${Array.from({length:12},(_,i)=>L(`M0-21v4`,I,1.6,`transform="rotate(${i*30})"`)).join('')}${L('M0 0l-9-11',I,3)}<path d="M0 3V-19" stroke="#b3261c" stroke-width="1.6"><animateTransform attributeName="transform" type="rotate" from="0" to="360" dur="60s" repeatCount="indefinite"/></path></g>`
   +R(296,104,82,58,'#6a4a30',2)+R(302,110,70,46,'#c9b990')+L('M308 120h40M308 130h54M308 140h30',I,1.4,'opacity=".6"');
  // the body leans in, sits back, or folds
  const lean=[0,2,-7,12][mo],tilt=[0,-4,3,9][mo],hy=[0,2,-3,18][mo];
  let body=P(woman?'M96 300q2-84 52-104q22-8 36-14h32q14 6 36 14q50 20 52 104Z':'M74 300q4-90 62-112q26-8 46-14h36q20 6 46 14q58 22 62 112Z','url(#rc)')
   +P('M176 176l24 62 24-62q-24 10-48 0Z','#ece4d0')+P(`M176 176l-18 14 30 70 12-22ZM224 176l18 14-30 70-12-22Z`,coat)+L('M200 240v60',I,1.6)+(n%3===0&&!woman?P('M200 196l-8 10 8 46 8-46Z',['#8e2620','#24405e','#b8922f'][k%3]):woman?L('M178 188q22 26 44 0','#d9b45a',2.4)+E(200,205,4,5,'#d9b45a'):E(200,262,3.5,3.5,'#e6dcc2')+E(200,284,3.5,3.5,'#e6dcc2'));
  body+=P(woman?'M240 200q30 20 36 100h-42q8-60 6-100Z':'M256 194q42 22 50 106h-52q10-60 2-106Z','url(#hatch)','stroke="none" opacity=".4"');
  // head
  let head=P('M182 150h36v30q-18 18-36 0Z',skin)+P('M182 158q18 16 36 0v12q-18 16-36 0Z',shade,'stroke="none" opacity=".65"');
  if(h===1||h===4)head+=P(h===4?'M136 112q0-84 64-84t64 84q10 60-8 112l-30-8q14-40 10-70h-72q-4 30 10 70l-30 8q-18-52-8-112Z':'M140 116q-6-86 60-86t60 86q4 40-10 66l-26-6q10-30 6-54h-60q-4 24 6 54l-26 6q-14-26-10-66Z',hair);
  head+=E(147,108,9,15,skin)+E(253,108,9,15,skin)+L('M146 101q7 6 1 15M254 101q-7 6-1 15',shade,2);
  head+=P(woman?'M150 96q0-58 50-58t50 58q0 40-20 60q-14 16-30 16t-30-16q-20-20-20-60Z':'M150 94q-2-56 50-56t50 56q4 26-6 48q-8 20-28 28q-16 8-32 0q-20-8-28-28q-10-22-6-48Z','url(#rs)');
  head+=P('M231 62q24 28 16 74q-6 24-30 36q22-24 24-46q4-34-10-64Z',shade,'stroke="none" opacity=".42"')+E(166,128,11,7,'#c25a45','stroke="none" opacity=".16"')+E(234,128,11,7,'#c25a45','stroke="none" opacity=".16"');
  head+=h===0?P('M147 98q-10-70 55-68q58 0 52 68q-6-18-14-34q-34 20-74 4q-12 10-19 30Z',hair):h===1||h===4?P('M148 94q4-64 60-62q42 8 42 60q-32-6-52-36q-18 26-50 38Z',hair):h===2?P('M149 112q-14-24 2-52q0 20 10 22q-10 10-12 30ZM251 112q14-24-2-52q0 20-10 22q10 10 12 30Z',hair)+L('M172 46q28-14 56 0',hair,2.5)+E(214,56,15,6,'#fff','stroke="none" opacity=".22"'):h===3?E(200,28,27,21,hair)+P('M149 96q0-60 51-60t51 60q-18-34-51-36q-33 2-51 36Z',hair):P('M148 92q4-68 68-60q42 6 34 64q-6-26-32-36q-28 18-70 32Z',hair);
  head+=L('M166 56q16-18 46-12M222 46q18 8 24 26',hi,2,'opacity=".6"')+L('M158 74q4-18 14-26M236 60q8 10 10 24',I,1,'opacity=".35"');
  // eyes: open, sliding away, narrowed, lowered
  const ey=104,px=[0,5,0,0][mo],py=[0,1,0,4][mo],op=[7.5,8,4.6,3.2][mo];
  for(const ex of[178,222])head+=E(ex,ey,12,op,'#fbf5e8')+E(ex+px,ey+py,5.2,Math.min(5.4,op),['#3a2314','#2c3c50','#3a4a2a','#241810'][(s+c)%4])+E(ex+px,ey+py,2.3,Math.min(2.4,op),I,'stroke="none"')+E(ex+px+2,ey+py-2,1.4,1.4,'#fff','stroke="none"')+L(`M${ex-13} ${ey-2}q13 ${-op-3} 26 0`,I,2.6)+`<ellipse cx="${ex}" cy="${ey}" rx="12.5" ry="0" fill="${skin}" stroke="none"><animate attributeName="ry" values="0;0;${op+1};0;0" keyTimes="0;.93;.955;.98;1" dur="${3.4+(n%3)*.7}s" repeatCount="indefinite"/></ellipse>`+L(`M${ex-10} ${ey+op+4}q10 3 20 0`,shade,1.2,'opacity=".7"');
  const brow=[['M163 86q15-8 29-1','M208 85q14-7 29 1'],['M163 84q14-2 29-9','M208 75q15 7 29 9'],['M163 80q15 4 29 14','M208 94q14-10 29-14'],['M163 90q14-4 29-10','M208 80q15 6 29 10']][mo];head+=L(brow[0],c===3?'#8b857b':hair,woman?4:6)+L(brow[1],c===3?'#8b857b':hair,woman?4:6);
  head+=L(n%2?'M202 102q2 22-10 30q8 7 18 1':'M198 104q-2 18-8 28q6 8 20 2',shade,2.6)+L('M192 134q3 3 7 2M210 135q-3 2-6 1',shade,1.6);
  const mouth=mo===0?P('M183 150q9-8 17-3q8-5 17 3q-17 13-34 0Z',woman?'#a93f38':'#a3605080')+L('M183 150q17 5 34 0','#5a241c',2):mo===1?P('M186 153q14-7 28 1q-13 8-28-1Z',woman?'#a93f38':'#9a5a4a')+L('M186 153q14 2 28 1','#4a1c16',2):mo===2?L('M184 156q16-6 32 0','#4a1c16',4)+L('M180 160l5-5M220 160l-5-5',shade,1.5):P('M184 154q16-10 32 0q-4 10-16 8q-12 2-16-8Z','#4a1c16')+L('M188 153q12-3 24 0','#f0e6da',3);
  head+=`<g>${mouth}</g>`+(o.talk?`<ellipse cx="200" cy="153" rx="11" ry="0" fill="#3a140e" stroke="none"><animate attributeName="ry" values="0;6;2;5;0;4;0" dur=".9s" repeatCount="3" fill="freeze"/></ellipse>`:'');
  if(x===2||x===4)head+=P('M152 122q2 66 48 66t48-66q-8 28-24 24q-24-12-48 0q-16 4-24-24Z',hair)+L('M172 168l6 12M200 176v10M228 168l-6 12',hi,1.6,'opacity=".55"')+L('M188 155q12 5 24 0','#5a241c',2.6);
  if(x===3)head+=P('M174 148q10-16 26-8q16-8 26 8q-14 3-26-4q-12 7-26 4Z',hair);
  if(x===1||x===4)head+=L('M160 104a18 15 0 1 0 36 0a18 15 0 1 0-36 0M204 104a18 15 0 1 0 36 0a18 15 0 1 0-36 0M196 100q4-5 8 0M160 100l-12-7M240 100l12-7',I,3)+L('M167 99l9-8M211 99l9-8','#fff',2.5,'opacity=".7"');
  if(x===5)head+=E(147,124,5,7,'#e6c46a')+E(253,124,5,7,'#e6c46a');
  if(c===3)head+=L('M168 68q32-8 64 0M162 122q-2 10 6 18M238 122q2 10-6 18',shade,1.4);
  if(mo===1||mo===3)head+=P('M243 66q9 13 0 17q-9-4 0-17Z','#9fd0ea','opacity=".9"')+P('M156 90q6 9 0 12q-6-3 0-12Z','#9fd0ea','opacity=".9"');
  // arms and hands say what the mouth does not
  const sleeve=(d)=>L(d,I,36)+L(d,coat,33)+L(d,'#fff',3,'opacity=".10"');
  const arms=mo===0?sleeve('M116 232q-8 44 44 48')+sleeve('M284 232q8 44-44 48')+hand(176,278,8,1,skin,shade)+hand(224,280,-8,-1,skin,shade)
   :mo===1?sleeve('M118 234q-10 48 44 48')+hand(170,281,4,1,skin,shade)+sleeve('M286 236q34 40-8 28q-30-30-42-84')+`<g>${hand(232,170,-118,1,skin,shade)}<animateTransform attributeName="transform" type="translate" values="0 0;-3 5;0 0;2 -3;0 0" dur="1.3s" repeatCount="indefinite"/></g>`
   :mo===2?sleeve('M112 236q14 52 160 20')+hand(280,250,-20,1,skin,shade)+sleeve('M290 236q-20 60-162 34')+hand(124,262,196,1,skin,shade)
   :sleeve('M120 246q-6 40 30 34q18-44 22-96')+sleeve('M280 246q6 40-30 34q-18-44-22-96')+hand(174,166,-78,1,skin,shade)+hand(226,166,258,-1,skin,shade);
  const table=P('M0 262h400v38H0Z','url(#rt)')+L('M0 262h400','#e8c890',2,'opacity=".45"')+Array.from({length:7},(_,i)=>L(`M${i*66-20} 270q30 4 58 0`,'#000',1.2,'opacity=".3"')).join('');
  const props=`<g transform="translate(36 270)">${R(0,-8,58,24,'#2c2a28',3)}${E(14,4,7,7,'#777')}${E(42,4,7,7,'#777')}<circle cx="52" cy="-3" r="2.6" fill="#e43b2e" stroke="none"><animate attributeName="opacity" values="1;.2;1" dur="1.4s" repeatCount="indefinite"/></circle></g><g transform="translate(338 262)">${P('M-13-4h26l-3 26h-20Z','#e8e2d2')}${L('M13 2q12 4-1 12',I,2)}<path d="M-4-10q-6-8 0-14t0-12M6-10q6-8 0-14" fill="none" stroke="#fff" stroke-width="2" opacity=".35"><animate attributeName="opacity" values=".1;.45;.1" dur="3s" repeatCount="indefinite"/></path></g>`;
  const cone=`<g pointer-events="none">${L('M200 0v12','#111',3)}${P('M172 34q4-24 28-24t28 24Z','#2e2a24')}${E(200,34,20,5,lamp,'stroke="none"')}<path d="M180 36L60 300H340L220 36Z" fill="${lamp}" opacity="${mo===3?.2:.11}" stroke="none"><animate attributeName="opacity" values=".11;.13;.10;.12;.11" dur="4s" repeatCount="indefinite"/></path></g>`;
  return`<svg class="sit" viewBox="0 0 400 300" preserveAspectRatio="xMidYMax slice" xmlns="http://www.w3.org/2000/svg"><defs>${grad('rw',wall,'#161412')}${grad('rc',coat,'#14100e')}${grad('rs',skin,shade,.6,1.4)}${grad('rt','#6a4528','#2a1a0e')}</defs><g stroke="${I}" stroke-width="1.8" stroke-linejoin="round">${room}<g transform="translate(0 ${lean})"><g><animateTransform attributeName="transform" type="translate" values="0 0;0 -2.200;0 0" dur="${mo===1||mo===3?1.7:3.8}s" repeatCount="indefinite"/>${body}<g transform="translate(0 ${hy}) rotate(${tilt} 200 165)">${head}</g></g></g>${table}${mo===3?'':''}<g transform="translate(0 ${mo===2?-12:0})">${arms}</g>${props}</g>${cone}<rect width="400" height="300" fill="url(#stip)" stroke="none" pointer-events="none"/><rect width="400" height="300" fill="url(#v)" pointer-events="none"/></svg>`}
window.Sitter=sitter;
})();
