import re,sys,os
D=os.path.dirname(os.path.abspath(__file__))
src=open(sys.argv[1],encoding='utf-8').read()
rd=lambda n:open(os.path.join(D,n),encoding='utf-8').read()
def rep(a,b,cnt=1):
    global src
    n=src.count(a)
    assert n==cnt,(n,a[:120])
    src=src.replace(a,b)
# A. three.js and credits
src,n=re.subn(r'<script src="https://cdnjs\.cloudflare\.com/ajax/libs/three\.js/r128/three\.min\.js"></script>','<script src="three.min.js"></script>',src);assert n==1
src,n=re.subn(r'Sounds: Moodist library[^<]*','Sounds: Pulse White Noise ambience, the rest made in the game.',src);assert n==1
# settings store
rep("let lang=0;try{lang=+localStorage.getItem('yitik_tr')||0}catch(e){}","let lang=0;try{lang=+localStorage.getItem('yitik_tr')||0}catch(e){}\nconst SET={vol:1,amb:1,mus:1,sens:1,inv:0,grass:1,q:0,hor:1,cmp:1};try{Object.assign(SET,JSON.parse(localStorage.getItem('yitik_set')||'{}'))}catch(e){}")
# B. sound
src,n=re.subn(r'const AU=\{"a": \{.*?\}, "i"','const AU={"a": {}, "i"',src,flags=re.S);assert n==1
rep("let ac,mas,rev,nb,amb={},B={},snd=true,mus={},lastF={};","let ac,mas,rev,nb,amb={},B={},snd=true,mus={},lastF={};\n"+rd('snd.js'))
rep("mas.gain.value=snd?.95:0;","mas.gain.value=snd?.95*SET.vol:0;")
src,n=re.subn(r"for\(const k of\['steps','wind-in-trees','m0','crickets','birds','howling-wind','m1','river','m2',\.\.\.Object\.keys\(AU\.a\)\]\)\{if\(B\[k\]\)continue;try\{.*?AU\.a\[k\]=''\}catch\(e\)\{B\[k\]=null;continue\}",
 "for(const k of['steps','wind-in-trees','m0','crickets','birds','howling-wind','m1','river','m2','waterfall','waves','campfire','frog','droplets','owl','wolf','crows']){if(B[k])continue;try{B[k]=await ambLoad(k);if(!B[k])continue}catch(e){B[k]=null;continue}",src,flags=re.S);assert n==1
rep("q.buffer=B[k];q.loop=true;g.gain.value=0;","q.buffer=B[k];q.loop=true;if(AMBF[k])q.playbackRate.value=AMBF[k][1];g.gain.value=0;")
rep("amb[k].gain.setTargetAtTime(v*(1-H2.si),","amb[k].gain.setTargetAtTime(v*(1-H2.si)*(/^m\\d$/.test(k)?SET.mus:SET.amb),")
rep("mas.gain.setTargetAtTime(snd?.9:0,","mas.gain.setTargetAtTime(snd?.9*SET.vol:0,")
# look speed / invert
rep("yaw-=(e.clientX-lk.x)*s;pit=cl(pit-(e.clientY-lk.y)*s,","yaw-=(e.clientX-lk.x)*s*SET.sens;pit=cl(pit-(e.clientY-lk.y)*s*SET.sens*(SET.inv?-1:1),")
# quality
rep("let Q=1,Qm=1;","let Q=1,Qm=SET.q||1;")
rep("if(slow>36&&Qm>.6)","if(!SET.q&&slow>36&&Qm>.6)")
# C. grass
rep("if(ch){im.instanceMatrix.needsUpdate=true;im.instanceColor.needsUpdate=true}}}","if(ch){im.instanceMatrix.needsUpdate=true;im.instanceColor.needsUpdate=true}};F.im=im;return F}")
rep("scene.add(im);const c=new T.Color;\n return(px,pz)=>{","scene.add(im);const c=new T.Color;\n const F=(px,pz)=>{")
rep("f1(x,z);f2(x,z);f3(x,z)","grass(x,z)",2)
i=src.index("const f3=follow(");j=src.index("\n",i)
src=src[:j+1]+"""/* far grass: two thinner layers reaching much farther than the first, so the meadow does not end a few steps away */
const f4=follow(cross(1.25,.9),mt.tuft,3600,96,(x,z,c)=>{if(!okG(x,z))return 0;const b=weights(x,z);if(R()>gd[b])return 0;groundCol(x,z,c);c.multiplyScalar(1.1);return .62});
const f5=follow(cross(1.5,1),mt.tuft,3000,170,(x,z,c)=>{if(!okG(x,z))return 0;const b=weights(x,z);if(R()>gd[b])return 0;groundCol(x,z,c);c.multiplyScalar(1.05);return .72});
function grass(x,z){f1(x,z);f2(x,z);f3(x,z);const g=SET.grass;f4.im.visible=g>0;f5.im.visible=g>1;if(g>0)f4(x,z);if(g>1)f5(x,z)}
"""+src[j+1:]
# D. houses
i=src.index("const DM=[");src=src[:i]+rd('lay.js')+src[i:]
src,n=re.subn(r'IN=\["#{17}".*?\],icx=','icx=',src,flags=re.S);assert n==1
rep("dop=(x,z)=>x>4300?(IN[M.floor((z+25.5)/3)]||'')[M.floor((x-icx(x)+25.5)/3)]=='.':","dop=(x,z)=>x>4300?inDop(x,z):")
rep("doors.push({x:v.x,z:v.z,a:o.ry,k})","doors.push({x:v.x,z:v.z,a:o.ry,k:doors.length%NS})")
i=src.index("function interiors(){");j=src.index("const eyeG2=")
src=src[:i]+rd('int.js')+src[j:]
# E. events in the houses
i=src.index("   const k=M.round((x-4500)/200);hT+=dt;");j=src.index("\n",src.index("   for(const p of peek){",i))
seg=src[i:j];assert seg.endswith("}}}"),seg[-20:]
src=src[:i]+"   inTick(dt)}}"+src[j:]
i=src.index("function horTick(dt)");src=src[:i]+rd('run.js')+src[i:]
rep("yaw-=ret.yaw;snap=true;cool=.5;cur=-1;creak()}","yaw-=ret.yaw;snap=true;cool=.5;cur=-1;creak();inVisit(k)}")
rep("function leave(){const q=inRet","function leave(){inLeave();const q=inRet")
rep("if(started&&bi!=cur&&hy(x-p.x,z-p.z)<75)","if(started&&x<4300&&bi!=cur&&hy(x-p.x,z-p.z)<75)")
# F/G. start, settings, gate, ending
i=src.rindex("}</script></body></html>");src=src[:i]+rd('ui.js')+"\n"+src[i:]
open(sys.argv[2],'w',encoding='utf-8').write(src)
print(len(src))
