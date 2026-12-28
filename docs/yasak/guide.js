/* Hush Word: how a turn goes, on the first card. */
{const q=s=>document.querySelector(s),mode=()=>alone?'one':'first';
Guide.page({id:'yasak',look:{bg:'#2a1033f8',edge:'#ffffff30',accent:'#ffd27a',on:'#3b1746',head:'#ffd27a',radius:18,z:9},hold(v){q('#main').dataset.p=v?'2':''},key:mode,
 when:()=>(q('#main').dataset.p||'2')==='2'&&!!(q('.card')&&q('#bar .g')||alone&&q('.clues')),
 first:()=>mode()==='one'?[{h:t('Find the word','Kelimeyi bul'),p:t('This is a clue. Choose the word it belongs to; a wrong one costs 2 points.','Bu bir ipucu. Hangi kelimeye aitse ona bas; yanlış 2 puan götürür.'),at:()=>[q('.clues'),q('.pick')]},{h:t('Not sure?','Emin değil misin?'),p:t('Ask for one more clue. The fewer you use, the more points.','Bir ipucu daha iste. Ne kadar az kullanırsan o kadar çok puan.'),at:'#bar button'}]:
 [{h:t('One tells, the team guesses','Biri anlatır, takımı bilir'),p:t('Only the teller looks at the phone. Make your team say the word on top.','Telefona yalnız anlatan bakar. Takımına en üstteki kelimeyi söylet.'),at:()=>q('.card')&&q('.card').firstElementChild},
  {h:t('But not with these','Ama bunları söyleme'),p:t('You may not say any of these five, nor a part of the word itself.','Bu beşini de, kelimenin kendisini ya da bir parçasını da söylemek yasak.'),at:()=>q('.card ul')},
  {h:t('Three buttons','Üç düğme'),p:t('Red: you said a forbidden word, minus one. Yellow: pass, three times a turn. Green: they knew it, plus one.','Kırmızı: yasak kelimeyi söyledin, eksi bir. Sarı: pas, her turda üç hak. Yeşil: bildiler, artı bir.'),at:()=>[...document.querySelectorAll('#bar button')]},
  {h:t('Pass it on','Sonra sıra onlarda'),p:t('When the sand runs out, give the phone to the other team.','Kum bitince telefonu öteki takıma ver.'),go:t('Start','Başla'),at:'#top .time'}],
 menu:[{in:()=>q('#main').dataset.p==='1'&&q('#main .opts'),cls:'',go:'#main .opts .big'}]})}
