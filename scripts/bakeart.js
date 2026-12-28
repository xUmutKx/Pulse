#!/usr/bin/env node
/* Draws the style sheet pictures of the web games into <game>/art/*.webp, from the painters in the games themselves (see extras/src/arcade/_pics.js).
   Needs playwright and a Chromium:  node scripts/bakeart.js [game...]   (CHROMIUM=/path/to/chrome if playwright has none of its own) */
const fs=require('fs'),path=require('path'),http=require('http');
let pw;try{pw=require('playwright')}catch(e){pw=require(process.env.PLAYWRIGHT||'playwright-core')}
const root=path.join(__dirname,'..','extras','src','arcade'),types={'.js':'text/javascript','.html':'text/html; charset=utf-8','.css':'text/css','.woff2':'font/woff2','.webp':'image/webp','.jpg':'image/jpeg','.png':'image/png'};
const server=http.createServer((q,r)=>{let p=path.join(root,decodeURIComponent(q.url.split('?')[0]));if(p.endsWith('/'))p+='index.html';fs.readFile(p,(e,d)=>{if(e){r.writeHead(404);return r.end()}r.writeHead(200,{'content-type':types[path.extname(p)]||'application/octet-stream'});r.end(d)})});
// pixel art is kept without loss
const SHARP={sogutlu:1,lufer:1};
(async()=>{await new Promise(k=>server.listen(0,k));const port=server.address().port;
  const games=process.argv.slice(2).length?process.argv.slice(2):fs.readdirSync(root).filter(g=>{try{return fs.readdirSync(path.join(root,g)).some(f=>/\.(js|html)$/.test(f)&&fs.readFileSync(path.join(root,g,f),'utf8').includes('Pics.file'))}catch(e){return false}});
  const b=await pw.chromium.launch({executablePath:process.env.CHROMIUM||undefined,args:['--no-sandbox','--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']});
  for(const g of games){const p=await b.newPage({viewport:{width:844,height:390},locale:'en-US'});await p.addInitScript(q=>{window.__bake={};window.__bakeQ=q},SHARP[g]?1:.92);
    const errs=[];p.on('pageerror',e=>errs.push(e.message));await p.goto(`http://127.0.0.1:${port}/${g}/`);await p.waitForTimeout(3000);
    const made=await p.evaluate(()=>window.__bake),dir=path.join(root,g,'art');fs.rmSync(dir,{recursive:true,force:true});fs.mkdirSync(dir,{recursive:true});let n=0;
    for(const[k,u]of Object.entries(made)){if(!u.startsWith('data:image/webp;base64,'))throw new Error(g+' '+k+': not drawn');const d=Buffer.from(u.slice(23),'base64');fs.writeFileSync(path.join(dir,k+'.webp'),d);n+=d.length}
    console.log(g,Object.keys(made).length,'pictures',Math.round(n/1024)+' KB',errs.join(' / '));await p.close()}
  await b.close();server.close()})();
