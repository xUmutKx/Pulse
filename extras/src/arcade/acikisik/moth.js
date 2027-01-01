'use strict';
/* The Moth: what goes to the light. Shut, it is a broken trunk among broken trunks. Open, it is three metres of wing with two eyes on them that see nothing and a small face that does. */
const Moth=(()=>{
  const F=MAT.FUR,B=MAT.BARK,T=MAT.TAG;let body,wing,NU=13,NV=30;
  // how far the wing reaches at a given height, upper and lower wing in one, with a notch between
  const reach=v=>{const a=v<.84?Math.max(0,1-((.84-v)/.46)**1.7):Math.max(0,1-((v-.84)/.17)**2),b=Math.max(0,1-((v-.22)/.25)**2),rag=.07*Math.sin(v*61)+.05*Math.sin(v*37+1);return .1+Math.max(2.25*Math.pow(a,.7),1.35*Math.pow(b,.6))*(1+rag)};
  const make=()=>{const m=new Mesh(),R=rnd(99);
    // belly, chest, a ruff of fur
    m.tube([[0,.02,.02,.05],[0,.28,.03,.13],[0,.7,.03,.19],[0,1.15,.02,.2],[0,1.6,0,.22],[0,1.95,-.01,.25],[0,2.2,-.02,.19],[0,2.32,-.03,.1]],12,F,.95);
    for(let i=0;i<150;i++){const a=R()*6.283,y=1.55+R()*.72,r=.17+.06*Math.sin((y-1.5)*4),l=.1+R()*.16,c=Math.cos(a),s=Math.sin(a),b=m.p(c*r-s*.016,y,s*r+c*.016,c,.3,s,0,0,T,.8);m.p(c*r+s*.016,y,s*r-c*.016,c,.3,s,.03,0,T,.8);m.p(c*(r+l),y-.06-R()*.1,s*(r+l),c,.3,s,0,.2,T,1);m.tri(b,b+1,b+2)}
    // the head: small, tipped a little forward (front is -z)
    m.ball(0,2.47,-.1,.15,.18,.16,14,F,1);for(const s of[-1,1]){m.ball(s*.095,2.49,-.19,.085,.1,.075,14,MAT.EYE,1);
      const P=[];for(let k=0;k<=9;k++){const t=k/9;P.push([s*(.05+t*.42),2.62+Math.sin(t*2.1)*.34,-.14-t*.24,.014*(1-t*.7)])}m.tube(P,4,T,1);
      for(let k=1;k<10;k++)for(const e of[-1,1]){const p=P[k],l=.15*Math.sin(k/10*Math.PI)+.03;m.tube([[p[0],p[1],p[2],.006],[p[0]+s*l*.25,p[1]+e*l*.9,p[2]-l*.5,.002]],3,T,.95)}
      // two long arms held folded, like somebody who waits; the hands are almost hands
      m.tube([[s*.2,2.02,-.05,.04],[s*.37,1.6,-.14,.03],[s*.3,1.28,-.3,.026],[s*.1,1.46,-.44,.022]],6,F,.9);for(let f=0;f<4;f++){const o=(f-1.5)*.03;m.tube([[s*.1,1.46,-.44,.013],[s*(.05+o*.4),1.58+f*.012,-.49-o*.3,.01],[s*(.02-o),1.72+f*.03,-.47-f*.01,.004]],4,T,1)}
      m.tube([[s*.16,1.5,-.08,.028],[s*.3,1.05,-.12,.02],[s*.2,.72,-.25,.016],[s*.26,.5,-.2,.006]],5,F,.8);m.tube([[s*.09,.6,0,.05],[s*.16,.28,-.03,.03],[s*.13,-.02,-.05,.02]],5,F,.7)}
    // a tongue rolled up like a spring
    const Q=[];for(let k=0;k<=22;k++){const t=k/22,a=t*11,r=.055*(1-t*.8);Q.push([0,2.33-Math.cos(a)*r-.01,-.25-Math.sin(a)*r,.009])}m.tube(Q,4,T,1);
    body=m;
    const w=wing=new Mesh();for(const s of[-1,1]){const b=w.n;for(let j=0;j<=NV;j++)for(let i=0;i<=NU;i++){const v=j/NV,u=i/NU,l=reach(v)*u;w.p(s*l,v*2.9,0,0,0,-1,l,v*2.55,MAT.WING,.95)}for(let j=0;j<NV;j++)for(let i=0;i<NU;i++){const A=b+j*(NU+1)+i,C=A+NU+1;s<0?w.quad(A,A+1,C+1,C):w.quad(A,C,C+1,A+1)}}};
  /** Bends the wings: open 0 a trunk, 1 spread; beat is the stroke of the wing, -1..1. */
  const shape=(d,open,beat,t)=>{let n=0;for(const s of[-1,1])for(let j=0;j<=NV;j++){const v=j/NV,L=reach(v),shut=1-open,tot=3.5*shut+.42*open,len=L*open+(.62+.9*Math.sin(Math.min(1,v*1.25)*Math.PI*.55+.35))*shut,lift=open*1.0;let x=s*.03,z=.24-.04*open,th=(1.15*beat-.12)*open-.12*shut;const wob=Math.sin(v*13+s)*.045*shut;
      for(let i=0;i<=NU;i++){const k=(j*(NU+1)+i+(s>0?(NU+1)*(NV+1):0))*10,u=i/NU;if(i){th+=tot/NU;const ds=len/NU;x+=s*Math.cos(th)*ds;z-=Math.sin(th)*ds}const y=v*2.72*(1-open*.05)+.02+u*u*lift*(v-.3)+Math.sin(t*9+u*3+v*2)*.02*open;
        d[k]=x*(1+wob);d[k+1]=y;d[k+2]=z*(1+wob)-Math.max(0,v-.9)*.6*shut;d[k+6]=reach(v)*u*open+u*1.7*shut;d[k+3]=s*Math.sin(th);d[k+4]=.08;d[k+5]=-Math.cos(th);/* which way is out does not matter: the light takes the side that faces the eye */n++}}return n};
  return{make,shape,get body(){return body},get wing(){return wing}}})();
