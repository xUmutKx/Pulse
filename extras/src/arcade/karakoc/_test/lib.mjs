import {createRequire} from 'module';const require=createRequire(import.meta.url);
const {chromium}=require('/opt/node22/lib/node_modules/playwright');
import http from 'http';import fs from 'fs';import path from 'path';
import {fileURLToPath} from 'url';const HERE=path.dirname(fileURLToPath(import.meta.url));export const ROOT=path.join(HERE,'../..');
/** Pictures go outside the game: SHOTS=/some/folder */
export const S=process.env.SHOTS||'/tmp/karakoc';fs.mkdirSync(S+'/shots',{recursive:true});
const MT={html:'text/html',js:'text/javascript',webp:'image/webp',woff2:'font/woff2',jpg:'image/jpeg'};
export async function open(o={}){const srv=http.createServer((q,r)=>{const f=path.join(ROOT,decodeURIComponent(q.url.split('?')[0]));fs.readFile(f,(e,b)=>{if(e){r.writeHead(404);r.end();return}r.writeHead(200,{'content-type':MT[f.split('.').pop()]||'text/plain'});r.end(b)})});const port=o.port||8731;await new Promise(k=>srv.listen(port,k));
 const br=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader','--ignore-gpu-blocklist']});
 const ctx=await br.newContext({viewport:{width:o.w||390,height:o.h||844},deviceScaleFactor:o.dpr||1,locale:o.loc||'en-US',hasTouch:true});const pg=await ctx.newPage();const errs=[];pg.on('crash',()=>console.log('PAGE CRASHED'));br.on('disconnected',()=>console.log('BROWSER GONE'));pg.on('console',m=>{if(m.type()==='error'||m.type()==='log')errs.push(m.text())});pg.on('pageerror',e=>errs.push('PAGE '+e.stack));
 if(o.init)await pg.addInitScript(o.init);await pg.goto(`http://localhost:${port}/karakoc/index.html`);await pg.waitForTimeout(o.wait||1500);
 return{pg,br,errs,ctx,shot:n=>pg.screenshot({path:`${S}/shots/${n}.png`}),close:async()=>{await br.close();srv.close()}}}
