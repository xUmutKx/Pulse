import re
def sub(p,f):
    s=open(p,encoding='utf-8').read()
    if 'yuzyil' in s: print('has',p);return
    n=f(s); assert n!=s,p; open(p,'w',encoding='utf-8').write(n); print('ok',p)
def after(a,x):
    def f(s): assert s.count(a)==1,(a,s.count(a)); return s.replace(a,a+x)
    return f
E_=["A Century Apart","Yüzyıl Arayla"]; D_=["Two people in one place, a hundred years apart, and a radio between them.","İki kişi, tek bir yer, aralarında yüz yıl ve bir telsiz."]
sub('docs/site/games.json',lambda s:after('"incehava", ','"yuzyil", ')(re.sub(r'(\n"gecit": )',lambda m:'\n"yuzyil": {"g":"big","t":["%s","%s"],"d":["%s","%s"],"k":"puz","c":"#e0a85a","d2":"#0e2a2c"},'%(*E_,*D_)+m[1],s,1)))
sub('app/src/main/assets/console/games.json',lambda s:s.replace('{"id":"incehava",','{"id":"yuzyil","g":"big","t":["%s","%s"],"d":["%s","%s"],"k":"puz","c":"#e0a85a","d2":"#0e2a2c"},{"id":"incehava",'%(*E_,*D_),1))
sub('extras/src/arcade/salon/library.js',lambda s:s.replace('incehava:[','yuzyil:["%s","%s",\'b\',\'#e0a85a\',"Two people, a hundred years apart.","İki kişi, yüz yıl arayla."],incehava:['%(E_[0],E_[1]),1))
sub('extras/src/arcade/salon/shelf.js',lambda s:s.replace("['incehava',","['yuzyil','%s','%s','Two people, one place, a hundred years.','İki kişi, tek yer, yüz yıl.',0xe0a85a],['incehava',"%(E_[0],E_[1]),1))
sub('docs/site/icons.js',lambda s:s.replace("  incehava: [","""  yuzyil: ['#f2b661', '#c8703a', () => c(24, 44, 13, '#fff0c0') + b(50, -2, 54, 104, 0, '#1c4a50>#08181c') + op(.9, c(80, 24, 7, '#9fe0d4')) + p('M-2 76Q24 62 50 72V102H-2Z', '#7a8a3c>#3e4a24') + p('M50 72Q76 64 102 78V102H50Z', '#2c5440>#10241e') + op(.75, p('M44 27L-2 14V44Z', '#fff2c0')) + p('M41 36H50V78H37Z', '#fffdf4>#e0d4bc', O) + p('M50 36H59L63 78H50Z', '#6a8478>#34483e', O) + p('M40.300 44H50V54H39.300Z', '#d8402f') + p('M50 44H59.700L60.700 54H50Z', '#6a3a34') + b(38, 32, 24, 5, 1.5, '#3a3440', O, 1.8) + p('M42 32V21H50V32Z', '#ffe08a', O, 1.8) + p('M50 32V21H58V32Z', '#20383a', O, 1.8) + p('M40 21Q42 12 50 11V21Z', '#d8402f', O) + p('M60 21Q58 12 50 11V21Z', '#5a3430', O) + l('M50 6V96', '#14101a', 1.6) + p('M61 78Q70 66 66 56Q76 62 72 78', '#4aa860', O, 1.6)],
  incehava: [""",1))
sub('README.md',lambda s:s.replace('<a href="https://xumutkx.github.io/Pulse/incehava/">','<a href="https://xumutkx.github.io/Pulse/yuzyil/"><img src="docs/media/games/c/yuzyil.webp" width="32%" alt="A Century Apart"></a>\n<a href="https://xumutkx.github.io/Pulse/incehava/">',1))
sub('extras/src/arcade/_GELISTIRME.md',lambda s:re.sub(r'(\n\| `yumurcak` [^\n]*)',lambda m:m[1]+"\n| `yuzyil` | A Century Apart | 14 | `_net.js` | bölümler ekleniyor |",s,1))
K='app/src/main/java/com/umutk/pulse/extras/gamehub/'
sub(K+'GameTexts.kt',lambda s:s.replace('\nincehava|','\nyuzyil|A co-op riddle game: the same rooms in 2027 and 2127, two players and a radio.|İki kişilik bulmaca oyunu: aynı odalar 2027’de ve 2127’de, iki oyuncu ve bir telsiz.\nincehava|',1))
sub(K+'WebRacks.kt',lambda s:s.replace('PUZZLE to ids("gecit','PUZZLE to ids("yuzyil gecit',1))
