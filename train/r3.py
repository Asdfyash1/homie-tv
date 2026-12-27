# ROUND 3: messy spelling, Telugu in English letters, Google's Telugu wording, "next one", channel up/down
from clean import clean
CHEY=["chey","chey","cheyi","cheyyi","cheyyandi","cheyandi","cheyyava","chesey","cheseyi","chei","cheyi ra"]
PET=["pettu","pettu","petu","pettandi","pettava","pettey","petteyi","pettu ra","pettara","peduthava"]
CHT=["చేయి","చెయ్యి","చెయ్","చేయండి","చేయవా","చేసేయ్"]; PTT=["పెట్టు","పెట్టు","పెట్టండి","పెట్టవా","పెట్టేయ్"]
THEN=[" chesi "," chesi "," tarvata "," taruvata "," and "," nd "," then "," inka "]
RD="sunna okati rendu moodu nalugu aidu aaru edu enimidi tommidi".split(); RD2="sunna okati rendu mudu naalugu aidhu aru yedu enimidhi thommidi".split()
RAPP={"jiotv":["jio tv","jio","jiotv","jio tv plus","jio tv +"],"netflix":["netflix","ntflix","netflx"],"youtube":["youtube","yutub","youtub","you tube","yt"],"hotstar":["hotstar","hot star","jio hotstar"],"prime":["prime","prime video","amazon prime"],"settings":["settings","setings"]}
TAPP={"jiotv":["జియో టీవీ","జియో టీవీ ప్లస్","జియో"],"netflix":["నెట్ఫ్లిక్స్","నెట్‌ఫ్లిక్స్","నెట్ ఫ్లిక్స్"],"youtube":["యూట్యూబ్","యూ ట్యూబ్"],"hotstar":["హాట్స్టార్","హాట్ స్టార్"],"prime":["ప్రైమ్","ప్రైమ్ వీడియో","అమెజాన్ ప్రైమ్"],"settings":["సెట్టింగ్స్"]}
KEYS3=["jiotv","jiotv","netflix","youtube","youtube","hotstar","prime","settings"]
RCH=[("zee telugu",["zee telugu","zee telgu","z telugu","ji telugu","zeetelugu","jee telugu"],["జీ తెలుగు","జి తెలుగు","జీ తెలుగు ఛానల్"]),("star maa",["star maa","star ma","starmaa","star maa tv"],["స్టార్ మా","స్టార్ మా టీవీ"]),
 ("gemini tv",["gemini","gemini tv","jemini tv","jemini"],["జెమిని","జెమినీ టీవీ","జెమిని టీవీ"]),("etv",["etv","e tv","etv telugu"],["ఈటీవీ","ఈ టీవీ"]),("disney",["disney","disny","disney channel"],["డిస్నీ","డిస్నీ ఛానల్"]),
 ("tv9",["tv9","tv 9","tv nine"],["టీవీ9","టీవీ నైన్"]),("star sports",["star sports","star sport"],["స్టార్ స్పోర్ట్స్"]),("sony",["sony","sony tv"],["సోనీ"]),("ntv",["ntv","n tv"],["ఎన్టీవీ"]),("pogo",["pogo"],["పోగో"]),("discovery",["discovery","discovry"],["డిస్కవరీ"]),("cartoon network",["cartoon network","cartoon netwrk"],["కార్టూన్ నెట్వర్క్"]),("zee telugu hd",["zee telugu hd"],["జీ తెలుగు హెచ్ డి"])]
MT=["pushpa","pushpa 2","baahubali","rrr","kgf","salaar","kalki","devara","eega","hanuman","jersey","khaleja","athadu","pokiri","magadheera","arya","tagore","murari","okkadu","dookudu","temper","janatha garage","srimanthudu","vakeel saab","bheemla nayak","jailer","leo","vikram","master","animal","jawan","pathaan","tiger 3","game changer","og","hit 3","court","thandel","daaku maharaaj","squid game","dark","money heist","stranger things","mr beast","carry minati","doraemon","motu patlu","shinchan"]
SF=["","","",""," songs"," songs"," patalu"," trailer"," movie"," full movie"," comedy scenes"," video songs"," interview"," climax"]
MTT=["పుష్ప","బాహుబలి","దేవర","సలార్","కల్కి","ఈగ","హనుమాన్","జెర్సీ","అతడు","పోకిరి","ఖలేజా","ఆర్య","మురారి","ఒక్కడు","దూకుడు","ప్రభాస్","మహేష్ బాబు","చిరంజీవి","ఎన్టీఆర్","అల్లు అర్జున్","బాలు","ఘంటసాల","భక్తి","పిల్లల"]
SFT=["",""," పాటలు"," పాటలు"," సాంగ్స్"," ట్రైలర్"," సినిమా"," కామెడీ సీన్స్"," వీడియో సాంగ్స్"," ఇంటర్వ్యూ"]
ART=["sid sriram","anirudh","thaman","dsp","spb","arijit singh","ilayaraja","chinmayi","ar rahman","weeknd","coldplay","brahmanandam","sudigali sudheer","jabardasth"]
def mt():
    if R.random()<.2: return c(ART)+c([" songs"," songs",""," live"," comedy"," hits"])
    return c(MT)+c(SF)
def nn():
    f=R.random()
    if f<.45: x=R.randint(1000,1999)
    elif f<.9: x=R.randint(100,999)
    else: x=R.randint(1,99)
    if R.random()<.35: x=int(c(["%d%d%d%d"%(1,a,b,b) for a in range(10) for b in range(10)]+["%d%d%d"%(a,b,b) for a in range(1,10) for b in range(10)]+["1%d%d%d"%(a,a,b) for a in range(10) for b in range(10)]))
    return x
def ns(x,te=False):
    s=str(x); f=R.random()
    if f<.62: return s
    if te and f<.75: return " ".join((RD if R.random()<.5 else RD2)[int(d)] for d in s)
    if te and f<.85: return " ".join(T1[int(d)] for d in s)
    return num(x)
def ap(): k=c(KEYS3); return k,O(k)
OPN=["open {}","opn {}","{} open "+"{c}","{} opn {c}","{} teruvu","{} on {c}","start {}","{} ki vellu","{} kavali","{} loki vellu","open {} app","{} app open {c}"]
def h_open():
    k,st=ap()
    if R.random()<.35: a=c(TAPP[k]); return c([f"{a} ఓపెన్ {c(CHT)}",f"{a} {c(PTT)}",f"{a} open {c(CHT)}",f"{a} యాప్ ఓపెన్ {c(CHT)}",f"ఓపెన్ {a}",f"{a} కావాలి"]),[st]
    return c(OPN).replace("{c}",c(CHEY)).replace("{}",c(RAPP[k])),[st]
def h_num():
    x=nn(); st={"do":"channel","number":x}
    if R.random()<.3:
        s=ns(x,True); t=c([f"{s} {c(PTT)}",f"ఛానల్ {s} {c(PTT)}",f"{s} ఛానల్ {c(PTT)}",f"{s} నెంబర్ {c(PTT)}",f"{s} ప్లే {c(CHT)}",f"{s} కి మార్చు",f"{s} నొక్కు"])
        if R.random()<.45: a=c(TAPP["jiotv"]); return c([f"{a} ఓపెన్ చేసి {t}",f"{a} లో {t}"]),[O("jiotv"),st]
        return t,[st]
    s=ns(x,R.random()<.4); t=c([f"{s} {c(PET)}",f"{s} channel {c(PET)}",f"channel {s} {c(PET)}",f"play {s}",f"enter {s}",f"put {s}",f"{s} number {c(PET)}",f"{s} ki marchu",f"change to {s}",f"{s} play {c(CHEY)}",f"{s} kottu",f"channel no {s}",f"ch {s}",s])
    if R.random()<.45: a=c(RAPP["jiotv"]); return c([f"open {a}{c([' and ',' nd ',' then ',' '])}{t}",f"{a} open chesi {t}",f"{a} lo {t}",f"{a} {t}"]),[O("jiotv"),st]
    return t,[st]
def h_name():
    k,r,t=c(RCH); st={"do":"channel","name":k}; j=R.random()<.3
    if R.random()<.35:
        s=f"{c(t)} {c([c(PTT),'ఛానల్ '+c(PTT),'ప్లే '+c(CHT)])}".replace("ఛానల్ ఛానల్","ఛానల్"); return (f"{c(TAPP['jiotv'])} లో {s}" if j else s),([O("jiotv"),st] if j else [st])
    a=c(r); s=c([f"{a} {c(PET)}",f"{a} channel {c(PET)}",f"{a} chanel {c(PET)}",f"put {a} channel",f"{a} ki marchu",f"play {a} channel",f"{a} play {c(CHEY)}"]).replace("channel channel","channel")
    return (f"{c(RAPP['jiotv'])} lo {s}" if j else s),([O("jiotv"),st] if j else [st])
def h_title():
    te=R.random()<.4; k=c(VID+["youtube"]*2); se=R.random()<.4
    if te:
        t=c(MTT)+c(SFT); a=c(TAPP[k]); s=c([f"{t} సెర్చ్ {c(CHT)}",f"{t} వెతుకు",f"{t} వెతకండి",f"{t} కోసం వెతుకు"]) if se else c([f"{t} {c(PTT)}",f"{t} ప్లే {c(CHT)}",f"{t} కావాలి",f"{t} చూడాలి",f"{t} వేయి"])
        pre=c([f"{a} లో ",f"{a} ఓపెన్ చేసి ",f"{a}లో "])
    else:
        t=mt(); a=c(RAPP[k]); s=c([f"{t} search {c(CHEY)}",f"{t} serch {c(CHEY)}",f"{t} vethuku",f"{t} vetuku",f"search {t}",f"serch {t}",f"{t} kosam vethuku"]) if se else c([f"{t} {c(PET)}",f"{t} play {c(CHEY)}",f"play {t}",f"{t} kavali",f"{t} chudali",f"{t} veyi",f"i wanna watch {t}",f"put {t}"])
        pre=c([f"{a} lo ",f"{a} open chesi ",f"open {a} and ",f"{a} opn chesi ",f"open {a} nd "])
    st={"do":"search","text":t} if se else {"do":"play","title":t}
    return (pre+s,[O(k),st]) if R.random()<.6 else (s,[st])
RO=[(1,["modati","first","1st","motta modati"],["మొదటి","ఫస్ట్"]),(2,["rendo","rendava","second","2nd"],["రెండో","రెండవ","సెకండ్"]),(3,["moodo","mudo","third","3rd"],["మూడో","మూడవ","థర్డ్"]),(4,["nalugo","fourth","4th"],["నాలుగో","నాలుగవ"]),(5,["aido","fifth","5th"],["ఐదో","ఐదవ"]),(6,["aaro","sixth","6th"],["ఆరో"]),(-1,["chivari","last"],["చివరి","లాస్ట్"])]
def h_pick():
    n_,r,t=c(RO); st={"do":"pick","n":n_}
    if R.random()<.35: x=c(t); return c([f"{x} వీడియో {c(PTT)}",f"{x} వీడియో ప్లే {c(CHT)}",f"{x} సినిమా {c(PTT)}",f"{x}ది సెలెక్ట్ {c(CHT)}",f"{x} దాని మీద క్లిక్ {c(CHT)}",f"{x}ది ఓపెన్ {c(CHT)}"]),[st]
    x=c(r); w=c(["video","vedio","movie","cinema","di","one","song","item"]); return c([f"{x} {w} {c(PET)}",f"{x} {w} play {c(CHEY)}",f"{x} {w} select {c(CHEY)}",f"play {x} {w}",f"select {x} {w}",f"{x} {w} open {c(CHEY)}",f"click {x} {w}"]),[st]
def h_vol():
    up=R.random()<.5; f=R.random(); by=1 if f<.2 else 8 if f<.35 else R.randint(2,15) if f<.5 else 3
    st=[{"do":"volume","dir":"up" if up else "down","by":by}]
    if R.random()<.35:
        v=c(["సౌండ్","వాల్యూమ్","సౌండు"]); p={1:"కొంచెం ",8:"బాగా ",3:""}.get(by) if f<.35 or by==3 else None
        w=c([c(["పెంచు","పెంచండి","పెంచవా","ఎక్కువ చేయి","పెద్దగా చేయి"]) if up else c(["తగ్గించు","తగ్గించండి","తగ్గించవా","తక్కువ చేయి","చిన్నగా చేయి"])])
        return (f"{v} {p}{w}" if p is not None else f"{v} {by} {w}"),st
    v=c(["sound","volume","sond","volum","tv sound"]); p={1:c(["konchem ","konchm ","koncham ","little "]),8:c(["baaga ","baga ","full ","chala "]),3:""}.get(by) if f<.35 or by==3 else None
    w=c(["penchu","pencu","penchandi","peddaga chey","pedda chey","ekkuva chey","ekkuva cheyyi","pencheyi","increase chey","up chey"]) if up else c(["tagginchu","taginchu","thagginchu","tagginchandi","takkuva chey","thakkuva cheyyi","chinnaga chey","decrease chey","down chey","tagginchey"])
    return (f"{v} {p}{w}" if p is not None else c([f"{v} {by} {w}",f"{v} {'up' if up else 'down'} {by}"])),st
def h_simple():
    P=lambda k:[{"do":"press","key":k}]
    r,a=c([(["mute chey","sound aapu","sound apu","sound apey","mute cheyyi ra","మ్యూట్ చేయి","సౌండ్ ఆపేయ్","సౌండ్ మ్యూట్ చేయండి"],[{"do":"mute"}]),(["unmute chey","mute teesey","mute tiseyi","sound malli pettu","అన్‌మ్యూట్ చేయి","మ్యూట్ తీసేయ్"],[{"do":"unmute"}]),
     (["tv aapu","tv apu","tv off chey","tv apey","tv aapeyi","tv band chey","టీవీ ఆఫ్ చేయి","టీవీ ఆపేయండి"],[{"do":"off"}]),
     (["venakki vellu","venakki","back vellu","back ki vellu","back chey","venaki po","వెనక్కి వెళ్ళు","బ్యాక్ వెళ్ళు","వెనక్కి","బ్యాక్"],P("back")),(["home ki vellu","homeki vellu","home screen ki vellu","home chey","హోమ్ కి వెళ్ళు","హోమ్ స్క్రీన్","హోమ్"],P("home")),
     (["movie aapu","video apu","cinema aapu","pause chey","video aapey","paws chey","song aapu","show apu","video stop chey","వీడియో ఆపు","పాజ్ చేయి","సినిమా ఆపు","పాట ఆపు"],P("pause")),(["malli play chey","play chey","continue chey","resume chey","modalu pettu","video play chey","మళ్ళీ ప్లే చేయి","ప్లే చేయి","కంటిన్యూ చేయి"],P("play")),
     (["ok kottu","ok nokku","ok chey","select chey","click chey","ok press chey","dani meeda nokku","ఓకే నొక్కు","సెలెక్ట్ చేయి","క్లిక్ చేయి","ఓకే"],P("ok")),
     (["next channel","channel up","tarvati channel","next channel pettu","next chanel","go to the next channel","tarvatha channel pettu","తర్వాత ఛానల్ పెట్టు","నెక్స్ట్ ఛానల్","one channel up"],P("chup")),(["previous channel","channel down","mundu channel","mundu channel pettu","last channel ki vellu","go to the previous channel","ముందు ఛానల్ పెట్టు","prev channel","one channel down"],P("chdown")),
     (["forward","forward chey","skip forward","fast forward","munduku jarupu","konchem forward chey","skip this part","ఫార్వర్డ్ చేయి","ముందుకు జరుపు"],P("forward")),(["rewind","rewind chey","go back ten seconds","venakki jarupu","replay that part","skip back","రివైండ్ చేయి","వెనక్కి జరుపు"],P("rewind")),
     (["next one select chey","select next one","next one open chey","next di select chey","open the next one","play the next one","next video play chey","next one pettu","pakkana unnadi select chey","తర్వాతది సెలెక్ట్ చేయి","నెక్స్ట్ వీడియో పెట్టు","పక్కది ఓపెన్ చేయి"],[{"do":"move","dir":"right","by":1},{"do":"press","key":"ok"}])])
    return c(r),a
def h_move():
    d=c(["up","down","left","right"]); n_=1 if R.random()<.55 else R.randint(2,6); r=c({"up":["paiki","pyki","up"],"down":["kindaki","kindiki","kinda","down"],"left":["edama vaipu","left ki","left"],"right":["kudi vaipu","right ki","right","pakkaki"]}[d]); t={"up":"పైకి","down":"కిందకి","left":"ఎడమ వైపు","right":"కుడి వైపు"}[d]
    if R.random()<.3: return (f"{t} {c(['వెళ్ళు','జరుగు','వెళ్ళండి'])}" if n_==1 else f"{t} {n_} సార్లు {c(['వెళ్ళు','జరుగు'])}"),[{"do":"move","dir":d,"by":n_}]
    return (f"{r} {c(['vellu','po','jarugu','velu','move chey'])}" if n_==1 else f"{r} {c([str(n_),RD[n_]])} {c(['sarlu','times'])} {c(['vellu','jarugu','po'])}"),[{"do":"move","dir":d,"by":n_}]
def h_sel():
    l=c(LABELS); w=c([("select",f"{l} select {c(CHEY)}"),("select",f"{l} meeda nokku"),("select",f"{l} nokku"),("select",f"{l} click {c(CHEY)}"),("select",f"{l} option open {c(CHEY)}"),("select",f"{l} సెలెక్ట్ {c(CHT)}"),("select",f"{l} మీద క్లిక్ {c(CHT)}"),("find",f"{l} kanipinche varaku kindaki vellu"),("find",f"{l} ekkada undo chudu"),("find",f"{l} dorike varaku scroll chey")])
    return w[1],[{"do":w[0],"name":l}]
def h_type():
    if R.random()<.4: x=str(nn()); return c([f"{x} type {c(CHEY)}",f"{x} ani type {c(CHEY)}",f"number {x} type {c(CHEY)}"]),[{"do":"type","text":x}]
    t=mt(); return c([f"{t} ani type {c(CHEY)}",f"{t} type {c(CHEY)}",f"{t} ani rayi",f"type {t}"]),[{"do":"type","text":t}]
def h_ask(): return c(["adi pettu","idi pettu","aa movie pettu","aa cinema pettu","ee video pettu","edaina pettu","edo okati pettu","aa channel pettu","manchi cinema pettu","aa song pettu","dani pettu","అది ప్లే చేయి","ఏదైనా పెట్టు","మంచి సినిమా పెట్టు","ఆ వీడియో పెట్టు","channel marchu","ఛానల్ మార్చు"]),ASK
def h_none(): return c([f"{c(['amma','nanna','akka','anna','ravi','thatha','bava','వాడు','అమ్మ'])} {c(['ekkada unnadu','vachada','em chestunnadu','phone chesadu','intiki vachesadu','ఎక్కడ ఉన్నారు','వచ్చారా','ఫోన్ చేశారా'])}",f"{c(['annam','tea','coffee','neellu','tiffin','అన్నం','టిఫిన్'])} {c(['tinnava','kavala','teesukura','petti ivvu','tagava','అయిందా','తీసుకురా'])}",f"{c(['fan','light','ac','motor','phone','laptop','gas','geyser','ఫ్యాన్','లైట్'])} {c(['aapu','off chey','on chey','veyi','apey','ఆపు','ఆఫ్ చేయి','వేయి'])}",f"{c(['repu','ivala','ee roju','sayantram','రేపు'])} {c(['bayataki veldama','school undha','holiday aa','market ki vellali','vastava','వస్తావా'])}",c(["em chestunnav","ela unnav","ekkada unnav","pani ayipoyinda","nidra vastundi","chala vedi ga undi","talupu veyi","karentu poyindi","haha super","sare bye","okka nimisham","homework chesava","ninna em jarigindi","ఏం చేస్తున్నావ్","ఎలా ఉన్నావ్","తలుపు వేయి"])]),[]
W3=[(h_open,9),(h_num,20),(h_name,10),(h_title,22),(h_pick,9),(h_vol,12),(h_simple,18),(h_move,6),(h_sel,7),(h_type,4),(h_ask,3),(h_none,8)]
KEEP=set("mute unmute left right up down home back last first next prev and nd off on ntv etv".split())
def noise(s,a):
    """Slips of the finger in command words. Words that must be copied into the answer stay as typed."""
    held={w for d in a if d["do"] in ("play","search","type","select","find") for v_ in d.values() for w in str(v_).lower().split()}
    out=[]
    for w in s.split():
        if w.isascii() and w.isalpha() and len(w)>3 and w not in held and w not in KEEP and R.random()<.22:
            i=R.randint(1,len(w)-1); f=R.random(); vow=[j for j in range(1,len(w)) if w[j] in "aeiou"]
            if f<.4 and vow: j=c(vow); w=w[:j]+w[j+1:]
            elif f<.6: w=w[:i]+w[i+1:]
            elif f<.8 and i<len(w)-1: w=w[:i]+w[i+1]+w[i]+w[i+2:]
            else: w=w[:i]+w[i]+w[i:]
        out.append(w)
    return " ".join(out)
def V(d,b=3): return [{"do":"volume","dir":d,"by":b}]
NEXT=[mv("right"),k("ok")]
TEST4=[("nxt one select chey",NEXT),("sond peddaga chey",V("up")),("zee telgu pettu",[nm("zee telugu")]),("movie apu",[k("pause")]),("yutub opn chesi pushpa songs serch chey",[o("youtube"),s_("pushpa songs")]),
("జీ తెలుగు పెట్టు",[nm("zee telugu")]),("పుష్ప పాటలు ప్లే చేయండి",[p("పుష్ప పాటలు")]),("యూట్యూబ్ లో పుష్ప పాటలు పెట్టు",[o("youtube"),p("పుష్ప పాటలు")]),("జియో టీవీ ఓపెన్ చేసి 1433 పెట్టు",[J,n(1433)]),("సౌండ్ కొంచెం తగ్గించండి",V("down",1)),("నెట్ఫ్లిక్స్ ఓపెన్ చేయండి",[o("netflix")]),("రెండవ వీడియో ప్లే చేయి",[pk(2)]),
("jio tv opn cheyi 1433 pettu",[J,n(1433)]),("1433 petu",[n(1433)]),("channl one four double three",[n(1433)]),("jio lo 1100 pettara",[J,n(1100)]),("aaru aidu enimidi pettu",[n(658)]),("play chanel 1455 plz",[n(1455)]),("jio tv nd 1229",[J,n(1229)]),("okati nalugu sunna nalugu pettu",[n(1404)]),
("sound thaginchu ra",V("down")),("volum konchem penchu",V("up",1)),("sound baga ekuva undi",V("down")),("tv sound 5 penchu",V("up",5)),("vedio aapu",[k("pause")]),("cinema malli play chey",[k("play")]),("venaki vellu",[k("back")]),("home ki po",[k("home")]),("tv off cheseyi",[{"do":"off"}]),("mute chei",[{"do":"mute"}]),("mute theesey",[{"do":"unmute"}]),
("next chanel ki vellu",[k("chup")]),("previous channel pettu",[k("chdown")]),("forward it a bit",[k("forward")]),("video konchem venakki jarupu",[k("rewind")]),
("modati vedio pettu",[pk(1)]),("moodo cinema select chey",[pk(3)]),("last di open chey",[pk(-1)]),("youtube open chesi rendo video pettu",[o("youtube"),pk(2)]),
("netflix lo money heist petu",[o("netflix"),p("money heist")]),("yt lo sid sriram songs pettu",[o("youtube"),p("sid sriram songs")]),("guntur karam trailer kavali",[p("guntur karam trailer")]),("youtub lo telugu news search cheyi",[o("youtube"),s_("telugu news")]),("open yutube nd ply lofi beats",[o("youtube"),p("lofi beats")]),("prime opn chesi pushpa 2 vetuku",[o("prime"),s_("pushpa 2")]),("open netflx and serch extraction",[o("netflix"),s_("extraction")]),
("star ma pettu",[nm("star maa")]),("jemini chanel pettandi",[nm("gemini tv")]),("jio tv lo etv petu",[J,nm("etv")]),("subscriptions meeda click cheyi",[sl("subscriptions")]),("skip ads nokku",[sl("skip ads")]),("comedy kanipinche varaku kindaki po",[fi("comedy")]),("kindaki moodu sarlu vellu",[mv("down",3)]),("right ki jarugu",[mv("right")]),("balayya ani type cheyi",[ty("balayya")]),
("aa video pettu ra",ASK),("edanna manchi movie pettu",ASK),("annam ayinda",[]),("fan speed penchu",[]),("nanna office ki velladu",[]),("light veyi",[]),("repu exam undi",[]),("nuvvu em chestunnav",[])]
TESTS={"round1":TEST,"round2":TEST2,"round3":TEST4}
hold={clean(s) for t in TESTS.values() for s,_ in t}
R.seed(77); r3={}; tries=0
while len(r3)<9000 and tries<200000:
    tries+=1; s,a=R.choices([w[0] for w in W3],[w[1] for w in W3])[0](); a=list(a)
    if a and a!=ASK and R.random()<.16:
        s2,a2=c([h_vol,h_simple,h_pick,h_move,h_sel,h_num])()
        if a2!=a: s=s+c([" తర్వాత "," చేసి "] if not (s+s2).isascii() else THEN)+s2; a=a+list(a2)
    if R.random()<.12: s=c(["hey homie ","homie ","please ","bro ","arey ","ok ","హే హోమీ ","anna "])+s
    if R.random()<.1: s+=c([" please"," plz"," ra"," bro"," now"," anna"," రా"," ప్లీజ్"])
    x=clean(noise(s,a) if R.random()<.55 else s)
    if x not in hold: r3.setdefault(x,json.dumps(a,ensure_ascii=False,separators=(",",":")))
allold={}
for s,a in DATA+DATA2:
    x=clean(s)
    if x not in hold and x not in r3: allold.setdefault(x,a if isinstance(a,str) else json.dumps(a))
def bad(s,a):
    """An answer may only copy words that are really in the sentence."""
    for d in json.loads(a):
        for key in ("title","text"):
            if key in d and clean(d[key]) not in s: return True
    return False
old_=[d for d in allold.items() if not bad(*d)]; new_=[d for d in r3.items() if not bad(*d)]
print("dropped old/new:",len(allold)-len(old_),len(r3)-len(new_),[s for s,a in r3.items() if bad(s,a)][:6])
R.shuffle(old_); DATA3=new_+old_[:6500]; R.shuffle(DATA3)
json.dump({"train":DATA3,"tests":{k_:[[clean(s),a] for s,a in v_] for k_,v_ in TESTS.items()}},open("round3.json","w",encoding="utf8"),ensure_ascii=False)
print("total",len(DATA3),"new",len(new_),"tests",{k_:len(v_) for k_,v_ in TESTS.items()})
print(collections.Counter(d["do"] for _,a in DATA3 for d in json.loads(a)))
