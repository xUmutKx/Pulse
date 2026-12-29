/* Redoubt: small signs, weapons on the wall, and the faces of the crew. */
const ICON=(()=>{
const X=typeof PX!=='undefined'?PX:require('./pix.js'),D=typeof DATA!=='undefined'?DATA:require('./data.js');const{P,Mod,see,mix,ramp,hex}=X;
const PAL={k:0x18121f,d:0x4a4656,g:0x8b93a3,l:0xc8ccd6,w:0xfff8e4,y:0xffd24a,o:0xf0962e,r:0xd8432e,n:0x8a2a2a,b:0x3f83c6,c:0x8fe0f4,e:0x6fb04a,f:0xb6e05a,m:0x9a5ac8,p:0xff7aa0,t:0x8a5e3a,u:0xd9a441,v:0x9a6a28};
const MAP={
 spring:'....yyyy..../...yu...u.../...yyyyyy.../....u..uuu../...yyyyyy.../...uu..u..../...yyyyyy.../....u..uuu../...yyyyyy.../...uu..u..../....vvvv....',
 star:'.....y...../.....y...../....yyy..../....yyy..../yyyyywyyyyy/.yyyywyyyy./..yyyyyyy../..yyyyyyy../..yyy.uyy../.uuu...uuu./.u.......u.',
 core:'...ccccc.../..cwwcccb../.cwwccccbb./.cwccccccb./.ccccwcccb./.cccwwwccb./.ccccwcccb./.cccccccbb./..bccccbb../...bbbbb...',
 heart:'.rr...rr./rpprrrrrr/rprrrrrrr/rrrrrrrrn/.rrrrrrn./..rrrrn../...rrn.../....n....',
 boot:'..ttt...../..tut...../..ttt...../..ttt...../..tttt..../..tttttt../.kttttttt./.kkkkkkkk.',
 undo:'...y......./..yy......./.yyyyyyy.../yyyyyyyyy../.yyyyyyyyy./..yy...yyy./...y....yy./........yy./..yyyyyyyy./..yyyyyyy../...........',
 reset:'uuuuuuuuu/.wwwwwww./.wyyyyyw./..wyyyw../...wyw.../....w..../...w.w.../..w.y.w../.w.yyy.w./.wyyyyyw./uuuuuuuuu',
 end:'....uuu..../.u..uuu..u./.uuuuuuuuu./..uuukuuu../uuuukkkuuuu/uuukkkkkuuu/uuuukkkuuuu/..uuukuuu../.uuuuuuuuu./.u..uuu..u./....uuu....',
 menu:'yyyyyyyyy/yyyyyyyyy/........./yyyyyyyyy/yyyyyyyyy/........./yyyyyyyyy/yyyyyyyyy',
 back:'....yy..../...yy...../..yyyyyyyy/.yyyyyyyyy/..yyyyyyyy/...yy...../....yy....',
 wrench:'.ll....ll./.l......l./.ll....ll./.llllllll./..llllll../....gg..../....gg..../....gg..../....gg..../...ggg..../...gg.....',
 fire:'....y...../...yy...../...yyo..../.y.yoo.y../.yyoooyy../yyooroooy./yooryroooy/yoryyyrooy/.orywyroo./..oyyyoo../...oooo...',
 smoke:'...lll...../..lwwll..../.llwllllll./lwlllllwwll/lllllllwlll/gllgllllllg/.gggglllgg./...gggggg..',
 acid:'....f..../....f..../...fff.../...fwf.../..fwfff../.ffwffff./.fwffffe./.ffffffe./..ffeee../...eee...',
 ice:'....c..../.c..c..c./..c.c.c../...cwc.../ccccwcccc/...cwc.../..c.c.c../.c..c..c./....c....',
 shield:'wccccccccb/cwccccccbb/cccccccccb/cccwwwcccb/ccccwccccb/.cccwcccb./.ccccccbb./..cccccb../...cccb.../....cb....',
 web:'e...e...e/.e..e..e./..etete../...eee.../eeeeteeee/...eee.../..etete../.e..e..e./e...e...e',
 skull:'..wwwww../.wwwwwww./wwwwwwwww/wkkwwwkkw/wkkwwwkkw/wwwwkwwww/.wwwwwww./..wkwkw../..wkwkw../',
 push:'.....y..../.....yy.../yyyyyyyy../yyyyyyyyy./yyyyyyyy../.....yy.../.....y....',
 hit:'y...y...y/.y..y..y./..yywyy../..ywwwy../yywwwwwyy/..ywwwy../..yywyy../.y..y..y./y...y...y',
 block:'..nn...nn../.nrrn.nrrn./nrkkrnrkkrn/nrkkkrkkkrn/.nrkkkkkrn./..nrkkkrn../.nrkkkkkrn./nrkkkrkkkrn/nrkkrnrkkrn/.nrrn.nrrn./..nn...nn..',
 crack:'....o...../..o.kk.o../...kkkk.../.okkkkkko./okkkkkkkko/.okkkkkko./...kkkk.../..o.kk.o../.....o....',
 rock:'.....l...../....lgl..../....ggg..../..l.gggd.../.lglgggdd../.ggggggddd./lgggdgggddd/ggggddggddd',
 drop:'....c..../...cc..../...ccb.../..cwcb.../..cwccb../.cwcccbb./.cwcccbb./.ccccbbb./..cbbbb../...bbb...',
 house:'....rr..../...rrrr.../..rrrrrr../.rrrrrrrr./rrrrrrrrrr/.wwwwwwww./.wyywwttw./.wyywwttw./.wwwwwttw.',
 mill:'w...w..../.w..w.www/..w.ww.../...wt..../wwwtttw../...tttww./...ttt..w/..ttttt../..ttktt../..ttktt..',
 wagon:'......l..../.lllll...../tttttttttt./tuuuuuuuut./tttttttttt./.dd....dd../dddd..dddd./dkkd..dkkd./.dd....dd..',
 crate:'...www.../..wwrww../.wwwrwww./.w..w..w./..w.w.w../..ttttt../..tuuut../..tuuut../..ttttt..',
 people:'...uu...../..uuuu.oo./..uuuu.oo./...uu.oooo/.bbbbbboo./bbbbbbbbrr/bbbbbbbbrr/bbbbbbbbrr',
 clock:'..uuuuu../.uwwkwwu./uwwwkwwwu/uwwwkwwwu/uwwwkkkwu/uwwwwwwwu/.uwwwwwu./..uuuuu..',
 crown:'y...y...y/yy.yyy.yy/yyyyyyyyy/yyryyyryy/yyyyyyyyy/uuuuuuuuu',
 sound:'....l..../...ll..c./llllll..c/llllll.cc/llllll.cc/llllll..c/...ll..c./....l....',
 mute:'....l..../...ll..../lllllr.r./llllll.r./lllllr.r./llllll.../...ll..../....l....',
 music:'...yyyyyy/...yyyyyy/...y....y/...y....y/...y....y/.yyy..yyy/yyyy.yyyy/.yy...yy.',
 lock:'...lll.../..l...l../..l...l../.uuuuuuu./.uuuuuuu./.uuukuuu./.uuukuuu./.uuuuuuu./.vvvvvvv.',
 check:'........e./.......ee./......ee../e....ee.../ee..ee..../.eeee...../..ee......',
 cross:'rr....rr/.rr..rr./..rrrr../...rr.../..rrrr../.rr..rr./rr....rr',
 puzzle:'...yy...../..yyyy..../...yy...../yyyyyyyy../yyyyyyyyy./yyyyyyyyyy/yyyyyyyyy./yyyy..yyy./yyyy..yyy.',
 day:'....y..../.y..y..y./...yyy.../..ywwyy../yyywyyyyy/..yyyyy../...yyy.../.y..y..y./....y....',
 play:'yy....../yyyy..../yyyyyy../yyyyyyyy/yyyyyy../yyyy..../yy......',
 pause:'yyy.yyy/yyy.yyy/yyy.yyy/yyy.yyy/yyy.yyy/yyy.yyy/yyy.yyy',
 fast:'y...y..../yy..yy.../yyy.yyy../yyyyyyyy./yyy.yyy../yy..yy.../y...y....',
 bolt:'....yyy/...yyy./..yyy../.yyyyy./...yyy./..yyy../..yy.../.yy..../.y.....',
 wind:'.....ll../....l..l./lllllll../........./llllllllll/.........l/llllll..l./.....l.l../....ll....',
 wave:'..cc....cc./.c..c..c..c/c....cc..../.bb....bb../b..b..b..b./....bb....b',
 pit:'dddddddddd/dkkkkkkkkd/dkkkkkkkkd/.dkkkkkkd./..dkkkkd../...dkkd.../....dd....',
 belt:'.oo..oo../..oo..oo./...oo..oo/..oo..oo./.oo..oo../dddddddddd',
 vent:'....r..../..o.r.o../...oro.../..oryro../..ryyyr../.kkkkkkk./kkdkkkdkk',
 medal:'rr..b..rr/.rr.b.rr./..rrbrr../...uuu.../..uyyyu../.uyywyyu./.uywwwyu./.uyywyyu./..uyyyu../...uuu...',
 eye:'...wwwww.../.wwwbbbwww./wwwbbkbbwww/wwwbkkkbwww/.wwwbbbwww./...wwwww...',
 armor:'.gggg.gggg./ggllgggllgg/glllllllllg/.glllllllg./.gglllllgg./..ggggggg..'
};
/** A sign as pixels with a dark edge. */
const sign=k=>{const r=(MAP[k]||MAP.cross).split('/').filter(Boolean),w=Math.max(...r.map(q=>q.length)),p=new P(w+2,r.length+2);r.forEach((q,j)=>{for(let i=0;i<q.length;i++)if(q[i]!=='.')p.set(i+1,j+1,PAL[q[i]])});return p.outline(0x120e1a)};
/* ---- weapons ---- */
const DK=0x3b3a48,BR=0xc9963e,ST=0x9aa2b2,WD=0x8a5e3a,IR=0x5f6a7c,RD=0xb8442e;
const barrel=(m,r,l,c=IR,t=BR)=>{m.rod(-l,0,.3,l,0,.5,r,c,{mt:1});m.rod(l*.8,0,.48,l,0,.502,r*1.3,t);m.rod(l*.99,0,.5,l*1.03,0,.503,r*.8,0x120e18);m.box(-l*.6,0,.2,.1,.12,.12,WD)};
const haft=(m,z1=.85)=>m.rod(-.25,.05,.02,.12,-.02,z1,.04,WD);
const bell=(m,c=BR,k=1)=>{m.drum(0,0,.45*k,.28*k,.26*k,c,{tp:.45,mt:1});m.drum(0,0,.22*k,.32*k,.04*k,mix(c,0xffffff,.3));m.ball(0,0,.14*k,.08*k,.08*k,.08*k,DK);m.ball(0,0,.74*k,.09*k,.09*k,.07*k,c)};
const flask=(m,c,g=0xcfe4e8)=>{m.ball(0,0,.28,.27,.27,.26,c);m.drum(0,0,.62,.09,.14,g);m.drum(0,0,.78,.12,.035,BR);m.ball(.08,.1,.36,.06,.06,.06,0xffffff,{em:1})};
const WI={
 ramfist(m){m.rod(-.35,0,.3,.05,0,.34,.13,DK);m.box(.16,0,.36,.2,.24,.24,IR,{mt:1});m.box(.38,0,.36,.04,.25,.26,BR)},
 knocker(m){m.box(-.1,0,.45,.06,.3,.4,WD);m.ball(.02,0,.62,.1,.12,.12,BR);for(let i=0;i<9;i++){const a=i*.698;m.ball(.06,Math.sin(a)*.19,.4+Math.cos(a)*.19,.05,.06,.06,IR)}},
 bellmortar(m){bell(m)},
 censer(m){m.rod(0,0,.5,-.1,0,.95,.02,BR);m.ball(0,0,.3,.24,.24,.22,BR,{mt:1});m.drum(0,0,.32,.25,.03,DK);m.ball(.05,.05,.62,.14,.14,.12,0xa8a4b4);m.ball(-.08,-.02,.78,.1,.1,.09,0xc8c4d0)},
 bellows(m){m.box(0,0,.1,.28,.22,.05,WD);m.drum(0,0,.28,.22,.13,0x6a4a5a);m.box(0,0,.46,.28,.22,.05,WD);m.rod(.25,0,.28,.5,0,.28,.06,BR)},
 flue(m){m.drum(-.1,0,.45,.14,.4,IR);m.drum(-.1,0,.82,.17,.05,BR);m.rod(-.05,0,.25,.4,0,.32,.12,DK);m.ball(-.1,0,1,.12,.12,.1,0xa8a4b4)},
 sting(m){for(const[x,y,z,r]of[[0,0,.3,.26],[.2,.12,.42,.18],[-.18,.1,.44,.2],[0,-.1,.6,.2]])m.ball(x,y,z,r,r,r*.85,0x8a86a0);m.ball(.18,.05,.45,.05,.05,.05,RD,{em:1})},
 winch(m){m.rod(0,-.25,.4,0,.25,.4,.2,WD);for(const s of[-1,1])m.rod(0,s*.25,.4,0,s*.3,.4,.27,IR);m.rod(.1,0,.3,.42,0,.7,.03,DK);m.ball(.44,0,.72,.08,.08,.08,BR)},
 oar(m){m.rod(-.35,0,.05,.2,0,.7,.04,WD);m.box(.28,0,.8,.12,.04,.16,0xe8d6a8,{r:[0,.7,0]})},
 undertow(m){for(let i=0;i<7;i++){const a=i*.8,r=.08+i*.045;m.ball(Math.cos(a)*r,Math.sin(a)*r,.4-i*.03,.11,.11,.08,i&1?0x5fa8c0:0x3f83a6)}},
 torch(m){haft(m,.6);m.ball(.12,-.02,.7,.13,.13,.15,0xff8a2a,{em:1});m.ball(.12,-.02,.82,.08,.08,.14,0xffd45a,{em:1})},
 coals(m){m.drum(0,0,.14,.32,.1,IR,{tp:1.1});for(const[x,y]of[[0,0],[.15,.08],[-.15,.06],[.02,-.16]])m.ball(x,y,.3,.12,.12,.1,0x3a2a30);m.ball(.04,.04,.38,.07,.07,.06,0xff7a2a,{em:1});m.ball(-.14,-.06,.34,.05,.05,.05,0xffb23c,{em:1})},
 poker(m){m.rod(-.4,0,.05,.2,0,.7,.035,ST);m.rod(.2,0,.7,.34,0,.6,.035,ST);m.ball(.2,0,.71,.08,.08,.08,0xff8a2a,{em:1});m.ball(-.4,0,.05,.07,.07,.07,BR)},
 furnace(m){m.box(0,0,.35,.26,.26,.32,IR);m.box(.27,0,.32,.02,.15,.15,0xff8a2a,{em:1});m.box(0,0,.7,.29,.29,.03,BR);m.drum(-.1,-.1,.85,.08,.14,DK)},
 icelance(m){flask(m,0x9adcf0);for(const a of[0,2,4])m.rod(Math.cos(a)*.2,Math.sin(a)*.2,.4,Math.cos(a)*.42,Math.sin(a)*.42,.75,.07,0xe8fbff,{tp:.05})},
 icepick(m){haft(m);m.rod(-.14,-.04,.72,.42,-.02,.8,.07,ST,{tp:.1,mt:1});m.box(.1,-.02,.8,.07,.07,.08,BR)},
 plough(m){m.box(.12,.16,.35,.05,.26,.28,ST,{r:[0,0,.6],mt:1});m.box(.12,-.16,.35,.05,.26,.28,ST,{r:[0,0,-.6],mt:1});m.box(-.18,0,.3,.14,.1,.1,IR)},
 arcwhip(m){m.rod(-.35,0,.05,-.1,0,.4,.05,WD);const p=[[-.1,.4],[.1,.75],[.12,.45],[.34,.7],[.36,.3]];for(let i=0;i<4;i++)m.rod(p[i][0],0,p[i][1],p[i+1][0],0,p[i+1][1],.03,0xffe05a,{em:1})},
 kite(m){m.box(0,0,.6,.02,.26,.26,0x4a559c,{r:[.785,0,0]});m.box(.02,0,.6,.012,.3,.02,BR);m.box(.02,0,.6,.012,.02,.34,BR);m.rod(0,0,.24,-.2,0,.0,.015,0xffe05a);m.box(-.1,0,.12,.03,.07,.03,RD)},
 vane(m){m.rod(0,0,0,0,0,.5,.03,DK);m.rod(-.3,0,.42,.3,0,.42,.025,BR);m.ball(0,0,.65,.16,.05,.13,0x4a559c);m.ball(.15,0,.8,.07,.05,.07,0x4a559c);m.box(.15,0,.9,.06,.02,.04,RD);m.box(-.2,0,.78,.09,.03,.13,0xffe05a,{r:[0,-.5,0]});m.rod(.2,0,.8,.3,0,.78,.03,BR,{tp:.1})},
 coil(m){m.drum(0,0,.35,.12,.34,DK);for(const z of[.14,.28,.42,.56])m.drum(0,0,z,.22,.04,BR,{mt:1});m.ball(0,0,.76,.13,.13,.12,ST);m.rod(.1,0,.8,.38,0,.95,.02,0xffe05a,{em:1})},
 overarm(m){m.rod(-.3,0,.05,-.05,0,.5,.1,0x9a7a4e);m.rod(-.05,0,.5,.3,0,.62,.09,0x9a7a4e);m.ball(-.05,0,.5,.12,.12,.12,0xc8563a);m.ball(.35,0,.65,.12,.12,.12,0xc8563a)},
 whirl(m){m.drum(0,0,.12,.03,.12,DK,{tp:2});m.drum(0,0,.4,.1,.16,0x9a7a4e,{tp:3});m.drum(0,0,.58,.3,.04,0xc8563a);m.drum(0,0,.72,.05,.12,BR)},
 stonethrow(m){m.ball(0,0,.32,.32,.3,.28,0x8b8592);m.box(.05,.04,.4,.2,.2,.17,0x938d9a,{r:[.4,.3,.5]})},
 lens(m){m.rod(-.05,0,.5,.03,0,.5,.32,BR);m.rod(.03,0,.5,.06,0,.5,.26,0xd0fff0,{em:1});m.rod(0,0,.2,0,0,0,.05,WD);m.box(.08,.08,.6,.01,.04,.08,0xffffff,{em:1})},
 dome(m){m.drum(0,0,.08,.34,.06,IR);m.ball(0,0,.16,.3,.3,.42,0xbfece4);m.ball(.12,.12,.4,.05,.05,.07,0xffffff,{em:1})},
 mirror(m){m.box(0,0,.45,.05,.28,.36,DK);m.box(.05,0,.45,.01,.23,.31,0xb8e8e4,{em:1});m.box(.07,.05,.55,.005,.04,.16,0xffffff,{em:1,r:[.4,0,0]})},
 vitriol(m){flask(m,0xa8d23a)},
 flenser(m){m.rod(-.1,-.35,.4,-.1,.35,.4,.05,WD);m.box(.08,0,.38,.14,.26,.025,ST,{r:[0,.4,0],mt:1})},
 vat(m){m.drum(0,0,.3,.24,.24,0x7a8a3c,{tp:1.25});m.drum(0,0,.5,.32,.03,BR);m.drum(0,0,.55,.28,.01,0xc2dc5a,{em:1});m.rod(.28,.05,.45,.36,.05,.1,.05,0xc2dc5a,{em:1})},
 hides(m){m.box(0,0,.4,.05,.3,.34,0x7a4a2c);m.box(.05,0,.4,.02,.22,.26,0xa86a40);for(const s of[-1,1])m.box(0,s*.3,.66,.05,.08,.06,0x7a4a2c)},
 trader(m){m.rod(0,0,0,0,0,.8,.03,BR);m.rod(0,-.35,.75,0,.35,.75,.025,BR);for(const s of[-1,1]){m.rod(0,s*.33,.75,0,s*.33,.45,.012,DK);m.drum(0,s*.33,.42,.14,.04,s>0?0xb06a86:BR,{tp:1.4})}},
 signpost(m){m.rod(0,0,0,0,0,.95,.04,WD);m.box(.12,0,.75,.24,.03,.09,0xf0dca0,{r:[0,0,.3]});m.box(-.1,0,.48,.22,.03,.08,0xb06a86,{r:[0,0,-.4]})},
 porter(m){m.rod(-.1,0,.75,-.25,0,.45,.07,0xb06a86);m.rod(-.25,0,.45,.0,0,.12,.06,0xb06a86);m.box(.1,0,.07,.2,.12,.06,0xf0dca0);m.ball(-.25,0,.45,.09,.09,.09,BR)},
 quarry(m){haft(m,.75);m.box(.12,-.02,.78,.28,.15,.14,IR,{mt:1});m.box(.4,-.02,.78,.02,.16,.15,ST)},
 pike(m){m.rod(-.4,0,.0,.25,0,.72,.03,WD);m.rod(.22,0,.7,.44,0,.94,.09,ST,{tp:.05,mt:1});m.box(.2,0,.66,.03,.12,.03,BR)},
 buffer(m){for(const s of[-1,1]){m.rod(-.1,s*.15,.3,.25,s*.24,.4,.08,0xcbb98e);m.rod(.25,s*.24,.4,.42,s*.18,.72,.06,0xcbb98e,{tp:.1})}m.box(-.12,0,.32,.12,.22,.16,IR)},
 canister(m){barrel(m,.17,.32,DK);for(const[y,z]of[[-.2,.7],[0,.85],[.2,.7]])m.rod(.35,y*.6,.55,.5,y,z,.02,ST)},
 longgun(m){barrel(m,.085,.5)},
 needles(m){for(const[x,y]of[[-.2,0],[0,.1],[.2,-.05]])m.rod(x-.1,y,.95,x+.1,y,.15,.04,ST,{tp:.1,mt:1})},
 boulders(m){m.rod(-.25,-.2,.05,-.1,-.2,.6,.04,WD);m.rod(-.25,.2,.05,-.1,.2,.6,.04,WD);m.ball(.05,0,.6,.22,.22,.2,0x8b8592);m.box(-.1,0,.45,.05,.22,.02,0x6a4a3a)},
 mines(m){m.drum(0,0,.12,.3,.1,0x8a5a42,{tp:.8});m.ball(0,0,.24,.1,.1,.08,0xff6a3a,{em:1});for(const a of[0,1.57,3.14,4.71])m.box(Math.cos(a)*.25,Math.sin(a)*.25,.2,.04,.04,.06,DK)},
 frostring(m){for(let i=0;i<8;i++){const a=i*.785;m.rod(Math.cos(a)*.28,Math.sin(a)*.28,.1,Math.cos(a)*.34,Math.sin(a)*.34,.5+(i&1)*.15,.09,i&1?0xe8fbff:0x9adcf0,{tp:.05})}},
 mender(m){m.rod(-.25,0,.05,.12,0,.65,.05,ST);m.ball(.15,.1,.75,.09,.06,.14,ST);m.ball(.15,-.1,.75,.09,.06,.14,ST);m.box(-.05,0,.32,.05,.06,.12,RD,{r:[0,.55,0]})},
 avalanche(m){bell(m,0xb8d4e8);m.ball(0,0,.84,.2,.2,.08,0xffffff)},
 smokepot(m){for(const s of[-1,1]){m.ball(0,s*.18,.2,.16,.16,.18,0xa8623c);m.drum(0,s*.18,.38,.08,.05,0x8a4a2c)}m.ball(.02,.05,.62,.16,.16,.12,0xa8a4b4);m.ball(-.05,-.15,.72,.12,.12,.1,0xc8c4d0)},
 galehorn(m){m.rod(-.35,0,.1,0,0,.35,.05,BR,{tp:1.6});m.rod(0,0,.35,.35,0,.7,.08,BR,{tp:2.8,mt:1});m.rod(.35,0,.7,.36,0,.71,.2,0x5a3a18)},
 tidebell(m){m.rod(-.06,0,.42,.06,0,.42,.3,WD);m.rod(.06,0,.42,.08,0,.42,.1,BR);for(let i=0;i<8;i++){const a=i*.785;m.box(0,Math.cos(a)*.36,.42+Math.sin(a)*.36,.09,.03,.08,0xb8864a,{r:[a,0,0]})}},
 springs(m){m.box(0,0,.06,.24,.18,.05,IR);for(let i=0;i<5;i++)m.drum(0,0,.17+i*.12,.17,.03,BR,{mt:1});m.box(0,0,.78,.24,.18,.05,IR)},
 anvil(m){m.box(0,0,.08,.2,.16,.08,DK);m.box(0,0,.25,.1,.1,.12,IR);m.box(0,0,.45,.3,.16,.1,IR,{mt:1});m.rod(.28,0,.46,.5,0,.5,.1,IR,{tp:.2})},
 parts(m){m.drum(0,0,.12,.24,.07,BR);for(let i=0;i<8;i++){const a=i*.785;m.box(Math.cos(a)*.27,Math.sin(a)*.27,.12,.06,.06,.07,BR)}m.drum(0,0,.2,.08,.03,DK);m.rod(.1,-.15,.3,.2,-.05,.75,.07,ST);m.drum(.2,-.05,.78,.12,.05,ST)},
 lids(m){for(const s of[-1,1]){m.box(.02,s*.16,.08,.22,.1,.07,IR);m.box(-.1,s*.16,.3,.1,.09,.2,IR);m.box(-.1,s*.16,.48,.12,.1,.03,BR)}},
 g_cannon(m){barrel(m,.13,.36,0x5a606e)}
};
const weapon=k=>{const m=new Mod();(WI[k]||WI.ramfist)(m);return see(m,{w:44,h:40,ox:22,oy:30,k:.95})};
/* ---- faces: 44 x 44, light from the left ---- */
const hx=s=>typeof s==='string'?hex(s):s;
const HAIRS=[0x8a4b2c,0x2c2a30,0xc8803a,0x9a9a9a,0x1f1a22,0xd8c060,0x5a3020,0x3a2a1c,0x7a7a86,0x1c1c20,0xe8e0d0,0x4a2a18,0xa03c2c,0x28201c,0x4a3a5a],SKINS=[0xd9a07a,0xb98058,0xeec39a,0xa86c46,0xf0cda8,0x8a5a3c,0xc8906a],COATS=[0x5f7f8f,0x8a3c2c,0x7a5a9a,0x4a6a4a,0xc8a03c,0x3f8a8c,0x5a6a9a,0x7a8a3c];
function face(look,o={}){const[n,h0,s0,c0]=look,p=new P(44,44),h=ramp(hx(h0)),s=ramp(hx(s0)),c=ramp(hx(c0)),K=0x1a1420;const bg=o.bg||0x3a4258;p.rect(0,0,44,44,bg);for(let y=0;y<44;y++)for(let x=0;x<44;x++)if((x+y*2)%9===0||y<4&&(x+y)%2)p.set(x,y,mix(bg,0x000000,.16));p.ell(12,10,14,12,mix(bg,0xffffff,.1));
 /* coat */p.poly([[4,44],[8,35],[17,31],[27,31],[36,35],[40,44]],c[3]);p.poly([[27,31],[36,35],[40,44],[30,44]],c[2]);p.poly([[4,44],[8,35],[13,33],[11,44]],c[4]);p.poly([[17,31],[22,39],[27,31],[22,34]],s[2]);p.line(17,31,22,40,c[1]);p.line(27,31,22,40,c[1]);p.set(22,41,PAL.y);p.set(22,43,PAL.y);
 /* neck and head */p.rect(18,26,8,7,s[2]);p.rect(18,26,3,6,s[3]);const wide=[0,1,0,1,0,0,0,0,1,1,0,0,0,1,0,1][n]?1:0;p.ell(22,19,9+wide,11,s[3]);p.poly([[24,8],[31+wide,14],[31+wide,22],[26,30],[23,30],[27,22]],s[2]);p.ell(17,16,3,4,s[4]);p.rect(12-wide,18,2,5,s[3]);p.rect(31+wide,18,1,5,s[1]);
 /* back of the hair for long hair */const long=[1,0,1,0,1,0,1,0,1,0,1,0,1,0,1,0][n];
 /* eyes, brows, nose, mouth */for(const x of[16,25]){p.rect(x,18,4,3,0xf8f4ec);p.rect(x+1,18,2,3,n%3?0x3a2a20:0x3a6a7a);p.set(x+1,18,0xffffff);p.rect(x,17,4,1,h[0]);p.rect(x-1,15,5,1,h[1]);p.rect(x,21,4,1,s[2])}p.rect(22,19,1,4,s[4]);p.rect(21,23,3,1,s[1]);p.rect(23,20,1,3,s[2]);const md=o.mood||0;if(md===2){p.rect(19,26,6,1,0x6a2a28);p.set(18,27,0x6a2a28);p.set(25,27,0x6a2a28)}else{p.rect(19,26,6,1,0x7a3430);if(md===1||n%2===0){p.set(18,25,0x7a3430);p.set(25,25,0x7a3430);p.rect(20,27,4,1,s[4])}}
 const H=(pts,t=3)=>p.poly(pts,h[t]);
 const top=()=>{H([[12,17],[12,9],[17,5],[27,5],[32,10],[32,17],[29,12],[20,11],[14,13]]);H([[24,5],[27,5],[32,10],[32,17],[29,12]],1);p.line(15,8,20,7,h[4]);p.line(14,10,18,9,h[4])};
 const k=n%16;
 if(k===0){top();H([[11,14],[14,13],[13,30],[9,31]]);H([[31,14],[33,15],[35,31],[31,30]],1);p.rect(12,11,20,3,DK);for(const x of[14,24]){p.rect(x,10,6,5,BR);p.rect(x+1,11,4,3,0x9adcf0);p.set(x+1,11,0xffffff)}}
 else if(k===1){p.rect(13,8,18,3,h[2]);p.ell(22,9,9,4,h[2]);H([[13,22],[15,27],[19,24],[25,24],[29,27],[31,22],[30,31],[22,36],[14,31]]);H([[25,24],[29,27],[31,22],[30,31],[22,36]],1);p.rect(19,26,6,1,0x5a2020);p.line(14,28,17,31,h[4])}
 else if(k===2){top();p.ell(33,12,5,5,h[3]);p.ell(34,13,4,4,h[1]);p.ell(11,12,5,5,h[3]);p.ell(10,11,2.5,2.5,h[4]);p.rect(12,9,20,2,c[4]);for(const[x,y]of[[15,23],[17,24],[27,23],[29,24]])p.set(x,y,s[1])}
 else if(k===3){H([[12,16],[13,8],[18,6],[26,6],[31,8],[32,16],[30,12],[14,12]],4);H([[15,24],[20,24],[22,25],[24,24],[29,24],[27,28],[22,26],[17,28]],4);p.line(17,25,27,25,h[2]);p.poly([[10,11],[12,5],[32,5],[34,11]],c[2]);p.rect(9,10,26,3,c[1]);p.rect(12,5,20,2,c[3])}
 else if(k===4){top();H([[10,12],[13,12],[13,34],[9,36],[8,20]]);H([[31,12],[34,13],[36,22],[35,36],[31,34]],1);p.line(10,16,10,32,h[4]);p.rect(12,12,20,1,PAL.y);p.set(22,11,PAL.r);p.set(22,12,PAL.r);p.set(12,24,PAL.y);p.set(32,24,PAL.y)}
 else if(k===5){H([[11,16],[9,9],[14,8],[14,3],[20,6],[24,2],[27,6],[33,5],[31,10],[34,14],[31,16],[28,11],[22,12],[16,11],[13,14]]);H([[27,6],[33,5],[31,10],[34,14],[31,16],[28,11]],1);p.line(14,8,19,8,h[4])}
 else if(k===6){top();p.poly([[9,13],[22,8],[35,13],[34,16],[22,12],[10,16]],c[4]);p.poly([[22,8],[35,13],[34,16],[24,12]],c[3]);H([[11,16],[13,16],[13,28],[10,33]]);H([[31,16],[33,16],[35,33],[31,28]],1);p.line(15,24,18,25,s[1])}
 else if(k===7){top();for(const x of[14,24]){p.rect(x,17,7,1,PAL.u);p.rect(x,21,7,1,PAL.u);p.rect(x,17,1,5,PAL.u);p.rect(x+6,17,1,5,PAL.u)}p.rect(21,18,3,1,PAL.u);p.rect(20,25,4,1,h[2])}
 else if(k===8){H([[12,18],[12,8],[18,5],[27,5],[32,9],[32,18],[29,11],[15,11]],4);p.ell(22,4,6,4,h[3]);p.ell(20,3,2.5,1.6,h[5]);p.line(13,26,15,24,s[1]);p.line(29,26,28,24,s[1]);p.rect(15,13,5,1,s[2])}
 else if(k===9){p.rect(13,8,18,2,h[1]);p.ell(22,9,9,3.4,h[1]);p.line(26,14,28,23,s[1]);p.line(27,14,29,23,mix(s[3],0xffb0a0,.5));H([[16,24],[28,24],[27,26],[17,26]],1);H([[19,28],[25,28],[23,31],[21,31]],1)}
 else if(k===10){top();H([[10,13],[14,12],[12,24],[7,34]],4);H([[31,13],[34,14],[37,34],[32,24]],2);p.poly([[14,9],[30,9],[29,11],[15,11]],0x3a4a6a);p.ell(22,9,3,3,0x9adcf0);p.set(21,8,0xffffff)}
 else if(k===11){top();H([[12,14],[14,12],[14,20],[12,20]]);p.rect(30,9,3,5,PAL.y);p.rect(12,17,1,4,h[1]);p.rect(24,16,8,6,DK);p.rect(25,17,6,4,0xffe05a);p.rect(26,17,2,2,0xffffff);p.line(24,16,12,12,DK)}
 else if(k===12){top();for(const s_ of[0,1])for(let i=0;i<4;i++)p.ell(s_?34:10,18+i*4.4,2.6,2.6,h[s_?1:3+(i&1)]);p.rect(12,8,20,3,PAL.w);p.rect(12,10,20,1,PAL.l)}
 else if(k===13){p.ell(22,9,11,6,h[2]);p.ell(19,7,7,4,h[3]);for(let i=0;i<9;i++)p.ell(12+i*2.5,8+(i&1)*2,2.2,2.2,h[i&1?2:4])}
 else if(k===14){top();H([[12,12],[22,8],[31,12],[30,17],[22,12],[19,18],[14,20]]);H([[10,14],[13,13],[12,33],[8,34]]);H([[31,13],[34,14],[36,34],[32,33]],1);p.line(16,12,20,10,h[5])}
 else{H([[12,20],[12,12],[14,10],[15,20]],4);H([[30,10],[32,12],[32,20],[29,20]],3);H([[14,22],[17,24],[22,23],[27,24],[30,22],[30,30],[22,37],[14,30]],4);H([[24,24],[27,24],[30,22],[30,30],[22,37]],3);p.rect(19,26,6,1,0x7a3430);p.ell(22,8,11,4,c[2]);p.rect(11,7,22,3,c[1])}
 if(o.frame!==0){for(let i=0;i<44;i++){p.set(i,0,K);p.set(i,43,K);p.set(0,i,K);p.set(43,i,K)}}return p}
const MEN=['Bora','Cenk','Eren','Gani','Koray','Mert','Rauf','Tan','Yaman'];
const lookOf=q=>{if(q.id)return D.P[q.id].look;const f=q.f||0,men=MEN.includes(q.n.split(' ')[0]),l=men?[1,3,5,7,9,11,13,15,1,5]:[0,2,4,6,8,10,12,14,7,11];return[l[(f*7)%10],HAIRS[f%15],SKINS[(f>>2)%7],COATS[(f>>3)%8]]};
const CHIEF=[[3,0x8a5a3a,0xc8906a,0x4a6a4a],[4,0x2a2024,0xa86c46,0xb8703c],[1,0xc8c8d0,0xe8bf9a,0x4b6b9a],[9,0x3a3a40,0x8a5a3c,0x6a5a3a],[15,0xd0d0d0,0xd0a080,0x6a3a3a]];
return{sign,weapon,face,lookOf,MAP,CHIEF,PAL}})();
if(typeof module!=='undefined')module.exports=ICON;
