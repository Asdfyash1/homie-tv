# TRAINING COMMANDS (generated). The test commands are in the next cell and are written by hand.
import random, json, collections
R = random.Random(7)
SYSTEM = """You turn a spoken TV command (English, Telugu or mixed, sometimes misheard) into a JSON list of steps. Reply with JSON only.
Steps:
{"do":"open","app":A} A is jiotv, netflix, youtube, hotstar, prime or settings
{"do":"channel","number":N} or {"do":"channel","name":"..."}
{"do":"play","title":"..."} find and play a movie, show or song
{"do":"search","text":"..."}
{"do":"pick","n":N} the Nth item on the screen, -1 is the last
{"do":"volume","dir":"up" or "down","by":N} by is 3 unless said, 1 for a little, 8 for a lot
{"do":"mute"} {"do":"unmute"} {"do":"off"}
{"do":"move","dir":"up","down","left" or "right","by":N}
{"do":"press","key":"ok","back","home","play" or "pause"}
{"do":"ask"} when it is unclear which thing is meant
[] when it is not a TV command
Example: open geo tv plus and play six five eight
[{"do":"open","app":"jiotv"},{"do":"channel","number":658}]"""

APPS = {
 "jiotv": ["jio tv plus","jiotv","jio tv","jio tv plus","jio","geo tv plus","geo tv","gotv plus","grtv plus","got plus","g o tv plus","జియో టీవీ","జియో టీవీ ప్లస్","జియో","jio టీవీ"],
 "netflix": ["netflix","net flix","netflicks","నెట్‌ఫ్లిక్స్","నెట్ ఫ్లిక్స్"],
 "youtube": ["youtube","you tube","u tube","యూట్యూబ్","యూ ట్యూబ్"],
 "hotstar": ["hotstar","hot star","jio hotstar","disney plus hotstar","హాట్‌స్టార్","హాట్ స్టార్"],
 "prime": ["prime","prime video","amazon prime","amazon prime video","ప్రైమ్","ప్రైమ్ వీడియో","అమెజాన్ ప్రైమ్"],
 "settings": ["settings","tv settings","సెట్టింగ్స్"]}
VID = ["netflix","youtube","hotstar","prime"]
CH = [("disney",["disney","disney channel","డిస్నీ"]),("star maa",["star maa","star ma","స్టార్ మా"]),("gemini tv",["gemini tv","gemini","జెమిని టీవీ"]),
 ("zee telugu",["zee telugu","z telugu","జీ తెలుగు"]),("etv",["etv","e tv","ఈటీవీ"]),("tv9",["tv nine","tv9","టీవీ నైన్"]),("star sports",["star sports","స్టార్ స్పోర్ట్స్"]),
 ("pogo",["pogo","పోగో"]),("sony",["sony","sony tv","సోనీ"]),("ntv",["ntv","n tv","ఎన్టీవీ"]),("discovery",["discovery","discovery channel","డిస్కవరీ"]),("colors",["colors","colours"])]
TITLES = ["baahubali","pushpa","rrr","eega","magadheera","stranger things","money heist","squid game","wednesday","interstellar","inception","titanic","avatar","the matrix","jersey","arjun reddy","ala vaikunthapurramuloo","sye raa","dark","breaking bad","iron man","avengers endgame","spider man","frozen","moana","coco","toy story","dangal","three idiots","kgf chapter two","salaar","kalki","devara","rangasthalam","mahanati","fidaa","geetha govindam","sita ramam","karthikeya two","major","peppa pig","tom and jerry","mr bean","friends","the office","sherlock","narcos","lucifer","the crown","chhota bheem","lofi music","arijit singh songs","telugu melody songs","devotional songs","cricket highlights","cooking videos","బాహుబలి","పుష్ప","ఈగ","మగధీర","మహానటి","రంగస్థలం","దేవర","సీతా రామం","తెలుగు పాటలు"]
E1 = "zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen".split()
E10 = ["","","twenty","thirty","forty","fifty","sixty","seventy","eighty","ninety"]
T1 = "సున్నా ఒకటి రెండు మూడు నాలుగు ఐదు ఆరు ఏడు ఎనిమిది తొమ్మిది పది పదకొండు పన్నెండు పదమూడు పద్నాలుగు పదిహేను పదహారు పదిహేడు పద్దెనిమిది పందొమ్మిది".split()
T10 = ["","","ఇరవై","ముప్పై","నలభై","యాభై","అరవై","డెబ్బై","ఎనభై","తొంభై"]
def e2(n): return E1[n] if n<20 else E10[n//10]+(" "+E1[n%10] if n%10 else "")
def t2(n): return T1[n] if n<20 else T10[n//10]+(" "+T1[n%10] if n%10 else "")
def num(n, te=False):
    s=str(n); f=R.random()
    if f<.15: return s
    if f<.55 or n>999:
        w=[E1[int(c)] for c in s]
        if "zero" in w and R.random()<.4: w=["o" if x=="zero" else x for x in w]
        out=[];i=0
        while i<len(w):
            if i+1<len(w) and w[i]==w[i+1] and R.random()<.4: out+=["double",w[i]]; i+=2
            else: out.append(w[i]); i+=1
        return " ".join(out)
    if te and f<.68: return " ".join(T1[int(c)] for c in s)
    if n<100: return t2(n) if te and f<.85 else e2(n)
    h,r=divmod(n,100)
    if te and f<.85: return ("వంద" if n==100 else ("నూట" if h==1 else T1[h]+" వందల")+(" "+t2(r) if r else ""))
    if r>=10 and R.random()<.6: return E1[h]+" "+e2(r)
    return E1[h]+" hundred"+((" and " if R.random()<.5 else " ")+e2(r) if r else "")
def chn():
    f=R.random()
    return R.randint(100,999) if f<.8 else R.randint(1,99) if f<.9 else R.randint(1000,1999)
c=R.choice
def app(k=None):
    k=k or c(["jiotv"]*3+VID*2+["settings"]); return k,c(APPS[k])
O=lambda k:{"do":"open","app":k}
def f_open():
    k,a=app(); return c([f"open {a}",f"go to {a}",f"start {a}",f"launch {a}",f"put {a}",f"can you open {a}",f"{a} open cheyyi",f"{a} open చెయ్యి",f"{a} open చెయ్",f"{a} ఓపెన్ చెయ్యి",f"{a} పెట్టు",f"{a} start చెయ్యి",f"{a} కి వెళ్ళు",f"i want {a}",a]),[O(k)]
def f_num():
    n=chn(); te=R.random()<.5; s=num(n,te)
    t=c([f"{s} పెట్టు",f"channel {s} పెట్టు",f"ఛానెల్ {s} పెట్టు",f"{s} కి మార్చు",f"{s} play చెయ్యి",f"{s} channel పెట్టు",f"channel {s} pettu"]) if te else c([f"channel {s}",f"play {s}",f"go to {s}",f"change to {s}",f"change the channel to {s}",f"put {s}",f"channel number {s}",f"put channel {s}",f"the channel number is {s}",s,f"switch to channel {s}"])
    return t,[{"do":"channel","number":n}]
def f_appnum():
    n=chn(); te=R.random()<.5; s=num(n,te); a=c(APPS["jiotv"])
    t=c([f"{a} లో {s} పెట్టు",f"{a} open చేసి {s} పెట్టు",f"{a} lo {s} pettu",f"{a} లో channel {s} పెట్టు",f"{a} ఓపెన్ చేసి {s} play చెయ్యి"]) if te else c([f"open {a} and play {s}",f"play {s} on {a}",f"open {a} and enter {s}",f"open {a} and put channel {s}",f"go to {a} then {s}",f"{a} {s}",f"open {a} {s}",f"put {s} in {a}",f"open {a} and type the number {s}"])
    return t,[O("jiotv"),{"do":"channel","number":n}]
def f_name():
    k,v=c(CH); a=c(v); st={"do":"channel","name":k}
    if R.random()<.35:
        j=c(APPS["jiotv"]); return c([f"play {a} on {j}",f"open {j} and put {a}",f"{j} లో {a} పెట్టు",f"open {j} and play {a}"]),[O("jiotv"),st]
    if "channel" not in a: a2=a+" channel"
    else: a2=a
    return c([f"put {a2}",f"change to {a2}",f"play {a2}",f"{a2} పెట్టు",f"{a2} pettu",f"switch to {a2}",f"{a2} కి మార్చు"]),[st]
def f_title():
    t=c(TITLES); st={"do":"play","title":t}
    if R.random()<.6:
        k,a=app(c(VID)); return c([f"play {t} on {a}",f"open {a} and play {t}",f"{a} లో {t} పెట్టు",f"{a} open చేసి {t} play చెయ్యి",f"go to {a} and put {t}",f"{a} lo {t} pettu",f"open {a} find {t} and play it"]),[O(k),st]
    return c([f"play {t}",f"play the movie {t}",f"i want to watch {t}",f"put {t} movie",f"{t} సినిమా పెట్టు",f"{t} movie పెట్టు",f"{t} play చెయ్యి",f"start {t}"]),[st]
def f_search():
    t=c(TITLES); st={"do":"search","text":t}
    if R.random()<.6:
        k,a=app(c(VID)); return c([f"search {t} on {a}",f"open {a} and search for {t}",f"{a} లో {t} వెతుకు",f"{a} లో {t} search చెయ్యి"]),[O(k),st]
    return c([f"search for {t}",f"search {t}",f"find {t}",f"{t} వెతుకు",f"{t} search చెయ్యి"]),[st]
ORD=[(1,["first"],["మొదటి","first"]),(2,["second"],["రెండో","second"]),(3,["third"],["మూడో","third"]),(4,["fourth"],["నాలుగో","fourth"]),(5,["fifth"],["ఐదో","fifth"]),(6,["sixth"],["ఆరో","sixth"]),(-1,["last"],["చివరి","last"])]
def f_pick():
    n,e,t=c(ORD); st={"do":"pick","n":n}; e=c(e); t=c(t); w=c(["movie","one","video","show","item"])
    s=c([f"play the {e} {w}",f"open the {e} {w}",f"click the {e} {w}",f"select the {e} {w}",f"{e} {w}",f"play {e} {w}",f"{t} సినిమా పెట్టు",f"{t} movie play చెయ్యి",f"{t} video పెట్టు",f"{t}ది open చెయ్యి",f"{t}ది పెట్టు"])
    if R.random()<.3:
        k,a=app(c(VID)); return f"open {a} and {s}" if s.isascii() else f"{a} open చేసి {s}",[O(k),st]
    return s,[st]
def f_vol():
    d=c(["up","down"]); v=c(["volume","sound","సౌండ్","వాల్యూమ్"]); te=c(["పెంచు"]) if d=="up" else "తగ్గించు"; tr="penchu" if d=="up" else "tagginchu"; en=c(["increase","raise"]) if d=="up" else c(["reduce","decrease","lower"])
    f=R.random(); mk=lambda b:[{"do":"volume","dir":d,"by":b}]
    if f<.45: return c([f"{en} the {v}",f"{v} {d}",f"{v} {te}",f"{v} {tr}",f"turn {d} the {v}",f"turn the {v} {d}",f"{en} the tv {v}","make it louder" if d=="up" else "make it quieter","i can't hear it" if d=="up" else "it is too loud","sound తక్కువగా ఉంది" if d=="up" else "sound ఎక్కువగా ఉంది","సౌండ్ సరిపోవట్లేదు" if d=="up" else "సౌండ్ చాలా ఎక్కువ ఉంది"]),mk(3)
    if f<.65: return c([f"{en} the {v} a little",f"{v} {d} a bit",f"కొంచెం {v} {te}",f"{v} కొంచెం {te}",f"slightly {en} the {v}"]),mk(1)
    if f<.8: return c([f"{en} the {v} a lot",f"{v} {d} a lot",f"{v} బాగా {te}",f"చాలా {v} {te}"]),mk(8)
    n=R.randint(2,15); return c([f"{en} the {v} by {c([str(n),e2(n)])}",f"{v} {d} {c([str(n),e2(n)])}",f"{v} {t2(n)} {te}"]),mk(n)
def f_simple():
    P=lambda k:[{"do":"press","key":k}]
    x=c([(["mute","mute it","mute the tv","mute చెయ్యి","సౌండ్ ఆపు","turn off the sound","no sound"],[{"do":"mute"}]),
     (["unmute","unmute it","un mute the tv","unmute చెయ్యి","turn the sound back on","సౌండ్ మళ్ళీ పెట్టు"],[{"do":"unmute"}]),
     (["turn off the tv","switch off the tv","tv off","tv off చెయ్యి","టీవీ ఆపేయ్","టీవీ ఆఫ్ చెయ్యి","shut down the tv"],[{"do":"off"}]),
     (["go back","back","back వెళ్ళు","వెనక్కి వెళ్ళు","venakki vellu","previous screen","go to the previous page"],P("back")),
     (["go home","home","home screen","go to the home screen","home కి వెళ్ళు","హోమ్ కి వెళ్ళు"],P("home")),
     (["pause","pause it","pause the movie","pause చెయ్యి","stop the video","కొంచెం ఆపు","hold on pause it"],P("pause")),
     (["resume","continue","continue playing","resume the movie","మళ్ళీ play చెయ్యి","కొనసాగించు","unpause"],P("play")),
     (["ok","press ok","select","select it","click it","ok నొక్కు","select చెయ్యి","click చెయ్యి","press enter"],P("ok"))])
    return c(x[0]),x[1]
def f_move():
    d=c(["up","down","left","right"]); t={"up":"పైకి","down":"కిందకి","left":"ఎడమ వైపు","right":"కుడి వైపు"}[d]; n=1 if R.random()<.5 else R.randint(2,6)
    if n==1: s=c([f"go {d}",f"move {d}",d,f"{t} వెళ్ళు",f"press {d}",f"scroll {d}"])
    else:
        w=c([str(n),e2(n)]); s=c([f"go {d} {w} times",f"move {d} {w}",f"press {d} {w} times",f"{t} {t2(n)} సార్లు వెళ్ళు",f"{w} times {d}"])
    return s,[{"do":"move","dir":d,"by":n}]
def f_ask(): return c(["play that movie","open that","play it","put that one","play the movie","play something","అది పెట్టు","ఆ సినిమా పెట్టు","ఏదో ఒకటి పెట్టు","that channel","change the channel","సినిమా పెట్టు","play that song","open the app","put the other one","ఛానెల్ మార్చు"]),[{"do":"ask"}]
def f_none(): return c(["what are you doing","did you eat","come here","where are my keys","i will call you later","what time is it","are you coming tomorrow","అన్నం తిన్నావా","ఎక్కడ ఉన్నావ్","రేపు వస్తావా","నాకు ఆకలిగా ఉంది","amma ఎక్కడ","close the door","the food is ready","he said he is busy","turn off the fan","light off చెయ్యి","ఫ్యాన్ ఆపు","okay bye","thank you so much","homework చేశావా","call my brother","నువ్వు ఎలా ఉన్నావ్","it is raining outside","bring me some water","నీళ్ళు తీసుకురా"]),[]
W=[(f_open,9),(f_num,16),(f_appnum,16),(f_name,9),(f_title,15),(f_search,6),(f_pick,9),(f_vol,11),(f_simple,11),(f_move,6),(f_ask,2),(f_none,3)]
def one(): return R.choices([w[0] for w in W],[w[1] for w in W])[0]()
def sample():
    s,a=one()
    if R.random()<.18:
        for _ in range(20):
            s2,a2=R.choice([f_vol,f_simple,f_pick,f_move,f_open,f_num,f_title])()
            if a and a!=[{"do":"ask"}] and a2!=a and not (a2[0]["do"]=="open" and a[-1]["do"]=="open"):
                te=not (s+s2).isascii(); s=s+c([" తర్వాత "," and "," then "] if te else [" and "," then "," and then "," after that "])+s2; a=a+a2; break
    if R.random()<.18: s=c(["hey homie ","homie ","hey homie please ","హే హోమీ "])+s
    elif R.random()<.08: s=c(["please ","okay ","um ","bro ","can you "])+s
    if R.random()<.07: s=s+c([" please"," bro"," now"," రా"," అన్నా"])
    return s,a
seen={}
while len(seen)<5000:
    s,a=sample(); seen.setdefault(s,json.dumps(a,ensure_ascii=False,separators=(",",":")))
DATA=list(seen.items()); R.shuffle(DATA)
json.dump(DATA,open("train.json","w",encoding="utf8"),ensure_ascii=False)
print(len(DATA)); print(collections.Counter(d["do"] for _,a in DATA for d in json.loads(a)))
for s,a in DATA[:22]: print(s,"=>",a)