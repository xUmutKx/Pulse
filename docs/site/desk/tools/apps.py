# id | en | tr | launch svg | 11 colour | 7 | xp | 95 | store category
APPS='''
pc|This PC|Bu bilgisayar|=pc|phone|l_pc|l_pc|l_pc|sys
bin|Recycle Bin|Geri Dönüşüm Kutusu|=bin|trash|l_recycle|l_recycle|l_recycle|sys
files|File Explorer|Dosya Gezgini|files|folder|l_files|l_files|l_files|prod
settings|Settings|Ayarlar|=settings|settings|l_settings|services|settings|sys
control|Control Panel|Denetim Masası|=control|properties|l_cp|l_control|l_cp|sys
taskmgr|Task Manager|Görev Yöneticisi||performance|l_taskmgr|processes|performance|sys
terminal|Terminal|Terminal|terminal|code|l_cmd|l_cmd|l_cmd|sys
notepad|Notepad|Not Defteri||paper|l_notepad|l_notepad|l_notepad|prod
paint|Paint|Paint|paint|palette|l_paint|l_paint|l_paint|media
calc|Calculator|Hesap makinesi|calc|calc|l_calc|l_calc|calc|prod
games|Games|Oyunlar|gamehub|dice|l_games|l_games|l_games|games
maps|Maps|Haritalar|maps|flag|compass|compass|dns|maps
music|Music|Müzik|music|music|extraMusic|l_music|music|media
video|Video|Video|video|video|extraVideo|@7:extraVideo|video|media
ytx|YTXTube|YTXTube|ytx|play|play|@7:play|@7:play|media
photos|Photos|Fotoğraflar|photos|image|extraPhotos|photos|image|media
camera|Camera|Kamera|camera|screenshot|screenshot|screenshot|screenshot|media
browser|Browser|Tarayıcı|browser|globe|globe|link|globe|talk
keyboard|Keyboard|Klavye|keyboard|touch|extraKeyboard|@7:extraKeyboard|@7:extraKeyboard|prod
messages|Messages|Mesajlar|messages|chat|extraMessages|l_messages|messages|talk
contacts|Contacts|Kişiler|contacts|users|extraContacts|users|@7:person|talk
calendar|Calendar|Takvim|calendar|calendar|calendar|stopwatch|@7:sortDate|prod
clock|Clock|Saat|clock|clock|clock|@7:clock|stopwatch|prod
weather|Weather|Hava durumu|weather|weather|@11:weather|weather|light|maps
notes|Notes|Notlar|notes|notes|extraNotes|@7:note|clipboard|prod
office|Office|Office|office|table|tool_office|@7:tool_office|ft_doc|prod
code|Code|Kod|code|edit|code|@7:code|apps|prod
books|Books|Kitaplar|books|book|book|@7:book|@7:book|prod
ai|Pulse AI|Pulse AI|ai|bolt|starOn|heart|@7:starOn|prod
studio|Studio|Studio|studio|restore|widgets|desktop|widgets|media
photocraft|PhotoCraft|PhotoCraft|photocraft|scale|extraPaint|@7:extraPaint|scale|media
filmcraft|FilmCraft|FilmCraft|filmcraft|motion|video|@7:video|ft_video|media
soundcraft|SoundCraft|SoundCraft|soundcraft|decibel|ft_audio|volume|volume|media
noise|White noise|Beyaz gürültü|noise|volume|extraWhiteNoise|@7:extraWhiteNoise|@7:extraWhiteNoise|media
voice|Voice recorder|Ses kaydedici|voice|voice|l_voice|@7:l_voice|@7:l_voice|media
screenrec|Screen recorder|Ekran kaydı|screenrec|record|extraScreenRec|@7:extraScreenRec|exit|media
gym|Health and gym|Sağlık ve spor|health|act_gym|@11:act_gym|@11:act_gym|@11:act_gym|prod
store|Store|Mağaza|store|download|extraStore|@7:extraStore|installer|sys
share|Share|Paylaş|localsend|share|extraLocalSend|share|share|talk
notifhist|Notification history|Bildirim geçmişi|notifhist|history|l_notifhist|history|history|sys
cts|Circle to Search|Çevreleyerek Ara|cts|search|search|search|search|sys
island|Island|Ada|island|sensors|extraIsland|gpu|network|sys
cover|Screen cover|Ekran örtüsü|panels|light|light|light|power|sys
blackout|BlackOut|BlackOut|blackout|eyeOff|gpu|@7:gpu|@7:gpu|sys
palette|Palette|Palette|palette|tag|extraPalette|@7:extraPalette|@7:extraPalette|sys
toolkit|Toolkit|Araç kutusu||wrench|toolkit|toolkit|toolkit|sys
tempmail|TempMail|TempMail|tempmail|mail|mail|mail|mail|talk
bookmarks|Bookmarks|Yer imleri|bookmarks|bookmark|bookmark|bookmark|bookmark|talk
setedit|SetEdit|SetEdit|setedit|services|properties|font|services|sys
applock|App lock|Uygulama kilidi||lock|tool_applock|lock|lock|sys
buds|Device manager|Cihaz yöneticisi||usb|tool_buds|@7:tool_buds|@7:tool_buds|sys
netlab|NetLab|NetLab||wifi|tool_netusage|network|network|sys
installer|Installer|Yükleyici||bigFile|installer|installer|ft_apk|sys
cleaner|Cleaner|Temizleyici||clean|clean|dv_internal|@7:clean|sys
battery|Battery|Pil||battery|battery|battery|battery|sys
get|Get Pulse|Pulse'ı indir|=get|star|download|download|installer|sys
'''
APPS=[l.split('|') for l in APPS.strip().split('\n')]
# more pictures every look needs: folders, drives, file kinds, places
EXTRA='''
folder|folder|folder|folder|folder
drive|disk|dv_internal|dv_internal|@7:dv_internal
drive2|sdcard|dv_sd|dv_sd|@7:dv_sd
docs|document|fd_docs|fd_docs|document
pics|image|fd_pictures|fd_pictures|image
tunes|music|fd_music|fd_music|music
down|download|fd_downloads|@7:fd_downloads|extract
txt|paper|ft_text|ft_text|ft_text
img|image|ft_image|photos|ft_image
snd|music|ft_audio|@7:ft_audio|ft_audio
zip|zip|ft_archive|zip|zip
binfull|trash|recycle|recycleFull|recycleFull
user|person|users|users|@7:person
net|globe|network|network|network
vol|volume|volume|volume|volume
help|question|question|help|help
run|run|run|run|run
power|power|power|power|power
search|search|search|search|search
'''
EXTRA=[l.split('|') for l in EXTRA.strip().split('\n')]
