/* Pictures without reading a canvas back. Browsers that guard against fingerprinting (Brave, Firefox) hand back blank or altered pixels from
   toDataURL and getImageData, and every panel and button drawn that way was gone. So:
   - Pics.file(name, paint): a picture the style sheet needs. It lies drawn in art/<name>.webp (scripts/bakeart.js draws them again from paint).
   - Pics.of(key) with Pics.set(key, canvas): an address that stands for a canvas drawn now; every element showing it gets the canvas itself. */
var Pics=(()=>{
  const bake=window.__bake,live=new Map(),BLANK='data:image/gif;base64,R0lGODlhAQABAAAAACH5BAEKAAEALAAAAAABAAEAAAICTAEAOw==',RE=/#pic~([\w-]+)~/,ALL='[style*="#pic~"],img[src*="#pic~"]';
  const id=k=>String(k).replace(/[^\w-]/g,'-');
  const file=(name,paint)=>{if(bake)bake[name]=paint().toDataURL('image/webp',window.__bakeQ||.92);else{const i=new Image();i.onerror=()=>document.documentElement.classList.add('noart');i.src='art/'+name+'.webp'}return'art/'+name+'.webp'};
  const of=k=>BLANK+'#pic~'+id(k)+'~';
  // a rule written for img holds for the canvas that takes its place (same weight, right after the rule)
  const IMG=/(^|[\s>+~,(])img(?![\w-])/g;
  const walk=g=>{let l;try{l=g.cssRules}catch(e){return}for(let i=0;i<l.length;i++){const r=l[i];if(r.cssRules&&!r.selectorText){walk(r);continue}const s=r.selectorText;IMG.lastIndex=0;if(!s||!IMG.test(s)||s.includes('.picimg')||s.includes('[data-pic]'))continue;
    try{g.insertRule(s.replace(IMG,'$1canvas:where(.picimg)')+r.cssText.slice(r.cssText.indexOf('{')),++i)}catch(e){}}};
  const mirror=()=>{for(const s of document.styleSheets)if(!s.picDone){s.picDone=1;walk(s)}};
  function lay(el){
    const img=el.tagName==='IMG',m=RE.exec(el.getAttribute(img?'src':'style')||'');
    // an <img> stays where it is (the game may hold it and give it another src), unseen, with the canvas right after it
    if(img){const c=m&&live.get(m[1]);let n=el.picN;if(!c){if(n){n.remove();el.picN=null;el.removeAttribute('data-pic')}return}mirror();
      if(!n||n.parentNode!==el.parentNode){if(n)n.remove();n=el.picN=document.createElement('canvas');el.after(n)}el.setAttribute('data-pic','');
      for(const a of el.attributes)if(!/^(src|alt|width|height|id|data-pic)$/.test(a.name))n.setAttribute(a.name,a.value);n.classList.add('picimg');
      for(const d of['width','height'])if(el.hasAttribute(d))n.style[d]=el.getAttribute(d)+'px';
      if(n.of!==c||n.v!==c.v){n.of=c;n.v=c.v;n.width=c.width;n.height=c.height;n.getContext('2d').drawImage(c,0,0)}return}
    let n=el.querySelector(':scope>canvas.pic');const c=m&&live.get(m[1]);if(!c){if(n)n.remove();return}
    if(!n){n=document.createElement('canvas');n.className='pic';n.setAttribute('aria-hidden','true');el.appendChild(n);const s=getComputedStyle(el);
      if(s.position==='static')el.style.position='relative';el.style.isolation='isolate';n.style.objectFit=/cover|contain/.exec(s.backgroundSize)?.[0]||'fill'}
    if(n.of===c&&n.v===c.v)return;n.of=c;n.v=c.v;n.width=c.width;n.height=c.height;n.getContext('2d').drawImage(c,0,0)}
  const scan=e=>{if(e.matches&&e.matches(ALL))lay(e);if(e.querySelectorAll)e.querySelectorAll(ALL).forEach(lay)};
  const set=(k,c)=>{k=id(k);c.v=(c.v||0)+1;live.set(k,c);document.querySelectorAll('[style*="#pic~'+k+'~"],img[src*="#pic~'+k+'~"]').forEach(lay)};
  const css=document.createElement('style');
  /* a rule of the page for its own canvas (the whole screen) must not reach a picture that became one */
  css.textContent='img[data-pic]{display:none!important}html canvas:where(.picimg){position:static;inset:auto;width:auto;height:auto}canvas.pic{position:absolute;left:0;top:0;width:100%;height:100%;z-index:-1;border-radius:inherit;pointer-events:none;margin:0;padding:0}'
    // a picture that did not come still leaves panels and buttons to be seen and pressed
    +'.noart button,.noart .btn{background:#2c3a66!important;color:#fff!important;border-style:solid!important;border-color:#c9a35a!important}.noart .p,.noart .pap,.noart .card,.noart .box{background:#1b1f33!important;color:#fff!important;border-color:#c9a35a!important}';
  (document.head||document.documentElement).appendChild(css);
  new MutationObserver(l=>{for(const m of l){if(m.type==='childList')m.addedNodes.forEach(n=>n.nodeType===1&&scan(n));else lay(m.target)}}).observe(document.documentElement,{subtree:true,childList:true,attributes:true,attributeFilter:['style','src']});
  return{file,of,set,has:k=>live.has(id(k)),baking:!!bake}})();
