const {chromium}=require('playwright'),http=require('http'),fs=require('fs');const [,,n,w,h]=process.argv;
const page=`<body style="margin:0;background:#000"><canvas id=c width=${w} height=${h}></canvas><script>
async function run(){const L=await(await fetch('/${n}.json')).json(),B=await(await fetch('/${n}.bin')).arrayBuffer();const gl=document.getElementById('c').getContext('webgl',{alpha:false,antialias:false,preserveDrawingBuffer:true});gl.getExtension('OES_element_index_uint');gl.getExtension('OES_standard_derivatives');gl.getExtension('EXT_shader_texture_lod');const O={0:null},U={},er=[];let dr=0;
const ob=i=>i==0?null:O[i];
for(const q of L){const f=q[0];const a=q.slice(1);try{
if(f=='glCreateProgram')O[a[0]]=gl.createProgram();else if(f=='glCreateShader')O[a[0]]=gl.createShader(a[1]);else if(f=='glShaderSource')gl.shaderSource(O[a[0]],a[1]);
else if(f=='glCompileShader'){gl.compileShader(O[a[0]]);if(!gl.getShaderParameter(O[a[0]],gl.COMPILE_STATUS))er.push(gl.getShaderInfoLog(O[a[0]]))}
else if(f=='glLinkProgram'){gl.linkProgram(O[a[0]]);if(!gl.getProgramParameter(O[a[0]],gl.LINK_STATUS))er.push('link '+gl.getProgramInfoLog(O[a[0]]))}
else if(f=='glGetUniformLocation')U[a[0]]=gl.getUniformLocation(O[a[1]],a[2]);
else if(/^glGen(Buffers|Textures|Framebuffers|Renderbuffers)/.test(f))O[a[0]]=gl['create'+f.slice(5,-1)]();else if(f.startsWith('glDelete')&&f!='glDeleteShader'){gl['delete'+f.slice(8,-1)](ob(a[0]))}else if(f=='glDeleteShader');
else if(f=='glAttachShader')gl.attachShader(O[a[0]],O[a[1]]);else if(f=='glBindAttribLocation')gl.bindAttribLocation(O[a[0]],a[1],a[2]);
else if(f=='glUseProgram')gl.useProgram(ob(a[0]));else if(/^glBind(Buffer|Texture|Framebuffer|Renderbuffer)$/.test(f))gl[f[2].toLowerCase()+f.slice(3)](a[0],ob(a[1]));
else if(f=='glFramebufferTexture2D')gl.framebufferTexture2D(a[0],a[1],a[2],O[a[3]],a[4]);else if(f=='glFramebufferRenderbuffer')gl.framebufferRenderbuffer(a[0],a[1]==0x8D00?gl.DEPTH_STENCIL_ATTACHMENT:a[1],a[2],O[a[3]]);
else if(f=='glRenderbufferStorage')gl.renderbufferStorage(a[0],gl.DEPTH_STENCIL,a[2],a[3]);
else if(f=='glBufferData'){if(a[2]<0)gl.bufferData(a[0],a[1],a[3]);else gl.bufferData(a[0],new Uint8Array(B,a[2],a[1]),a[3])}else if(f=='glBufferSubData')gl.bufferSubData(a[0],a[1],new Uint8Array(B,a[3],a[2]));
else if(f=='glTexImage2D')gl.texImage2D(gl.TEXTURE_2D,0,gl.RGBA,a[0],a[1],0,gl.RGBA,gl.UNSIGNED_BYTE,a[2]<0?null:new Uint8Array(B,a[2],a[0]*a[1]*4));
else if(f=='glUniformMatrix4fv')gl.uniformMatrix4fv(U[a[0]],false,a[1]);else if(f.startsWith('glUniform'))gl[f[2].toLowerCase()+f.slice(3)](U[a[0]],...a.slice(1));
else if(f=='glReadPixels'){const d=new Uint8Array(a[2]*a[3]*4);gl.readPixels(...a,gl.RGBA,gl.UNSIGNED_BYTE,d);(window.S=window.S||[]).push(d)}
else{if(f=='glDrawArrays')dr++;gl[f[2].toLowerCase()+f.slice(3)](...a)}}catch(e){er.push(f+' '+e.message)}
}gl.finish();if(window.S){const N=Math.sqrt(S[0].length/4),W=10,c=document.createElement('canvas');c.id='s';c.width=N*W;c.height=N*Math.ceil(S.length/W);const x=c.getContext('2d');S.forEach((d,i)=>{const m=x.createImageData(N,N);for(let y=0;y<N;y++)m.data.set(d.subarray((N-1-y)*N*4,(N-y)*N*4),y*N*4);for(let k=3;k<m.data.length;k+=4)m.data[k]=255;x.putImageData(m,(i%W)*N,Math.floor(i/W)*N)});document.body.appendChild(c)}return 'draws '+dr+' err '+gl.getError()+' '+er.slice(0,4).join('|')}
</script>`;
const s=http.createServer((q,r)=>{if(q.url=='/')return r.end(page);r.end(fs.readFileSync(__dirname+'/'+n.replace(/[^\/]*$/,'')+q.url.split('/').pop()))}).listen(0,async()=>{const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--ignore-gpu-blocklist']});const p=await b.newPage({viewport:{width:+w,height:+h}});p.on('console',m=>console.log(m.text()));p.on('pageerror',e=>console.log(e.message));await p.goto('http://127.0.0.1:'+s.address().port+'/',{timeout:90000});console.log(await p.evaluate(()=>run()));await p.locator('#c').screenshot({timeout:90000,path:__dirname+'/'+n+'.png'});if(await p.locator('#s').count()){const u=await p.evaluate(()=>document.getElementById('s').toDataURL());fs.writeFileSync(__dirname+'/'+n+'s.png',Buffer.from(u.split(',')[1],'base64'))}await b.close();s.close()});
