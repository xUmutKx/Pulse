import os,re,glob
os.chdir('/home/claude/pulse/extras/src/arcade')
s=open('/tmp/_pad.js',encoding='utf8').read();open('_pad.js','w',encoding='utf8').write(s)
maps=set(re.findall(r'MAPS\.(\w+)=',s))|set(re.findall(r"'(\w+)'",re.search(r"for\(const g of\[(.*?)\]\)MAPS",s)[1]))
L='<script src="../_lang.js"></script>';n=0
for d in sorted(os.listdir('.')):
    f=d+'/index.html'
    if d.startswith('_') or not os.path.isfile(f):continue
    h=open(f,encoding='utf8',newline='').read()
    if '_pad.js' in h:continue
    t=''.join(open(x,encoding='utf8',errors='replace').read() for x in glob.glob(d+'/**/*',recursive=True) if re.search(r'\.(js|html)$',x) and '/_test' not in x and '/tools' not in x)
    if 'getGamepads' in t or d not in maps or h.count(L)!=1:print('left',d);continue
    open(f,'w',encoding='utf8',newline='').write(h.replace(L,L+'<script src="../_pad.js"></script>'));n+=1
g=open('_GELISTIRME.md',encoding='utf8').read()
if '_pad.js' not in g:
    a='| `_net.js`, `_online.js` |';assert a in g
    g=g.replace(a,'| `_pad.js` | Oyun kontrolcüsü ve tuşu olmayan oyunlarda ok tuşlarıyla imleç. Sayfaya `_lang.js` satırından hemen sonra konur; düğmeler dosyanın içindeki `MAPS` tablosunda ya da oyunda `Pad.map({...})` ile. Kontrolcüyü kendi okuyan oyunda durur |\n'+a,1)
    open('_GELISTIRME.md','w',encoding='utf8').write(g)
print(n)
