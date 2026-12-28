/* every rope of every place: hold up from its foot, you must end standing at its top; hold down from there, you must come back */
const load=require('./node.js');const ctx=load(['base.js','data.js','level.js','fight.js','law.js','foes.js','story.js','game.js']);const X=ctx.X;
ctx.PROPS={a:['f',44,48],b:['f',30,60],c:['w',44,44],e:['h',20,64]};
X(`(()=>{for(const id of[...Object.keys(PLACE),'kulis'])SETS_LITE[id]={out:['mahalle','bostan','deniz'].includes(id),props:PROPS,gate:null}})()`);
X(`globalThis.A={play(){},music(){}};globalThis.UI=new Proxy({},{get:()=>()=>{}})`);X('loadSave')();
X(`globalThis.ropes=()=>{const bad={};let n=0;for(let s=0;s<6;s++)for(const id of Object.keys(PLACE)){if(BOSS[id])continue;GAME.night();GAME.place(id);V.foes.length=0;const w=L.w,H=L.h;for(let x=0;x<w;x++)for(let y=1;y<H;y++)if(L.at(x,y)===ROPE&&L.at(x,y+1)!==ROPE){let t=y;while(L.at(x,t-1)===ROPE)t--;n++;const h=V.h;const g=()=>{V.foes.length=0;V.hz&&(V.hz.length=0);RUN.hp=99999;beat(1/60)};
 h.st='climb';h.x=(x+.5)*T;h.y=(y+.8)*T;h.vy=0;h.vx=0;IN.x=0;IN.y=-1;let ok=0,k=0;for(;k<900;k++){g();if(h.ground&&h.st!=='climb'){ok=h.y<=t*T+2;break}}if(!ok){const q=id+':top '+[0,1,2].map(i=>L.at(x,t-1+i)).join('')+' '+h.st+' dy'+Math.round(h.y-t*T);bad[q]=(bad[q]||0)+1}
 if(ok){IN.y=1;const y0=h.y;for(k=0;k<90;k++)g();if(h.y<y0+20){const q=id+':down '+L.at(x,t-1)+L.at(x,t)+' '+h.st;bad[q]=(bad[q]||0)+1}}IN.y=0}}return{n,bad}}`);
console.log(JSON.stringify(X('ropes')(),null,1));
