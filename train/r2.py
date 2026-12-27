# ROUND 2: Telugu numbers by plain code, navigation by name, and more "not for the TV" talk
UNIT={w:i for i,w in enumerate(T1)}; TENS={w:i*10 for i,w in enumerate(T10) if w}
def _run(w):
    if not any(x in ("వందల","వందలు","వంద","నూట","వేల","వెయ్యి") for x in w):
        out="";i=0
        while i<len(w):
            if w[i] in TENS:
                v_=TENS[w[i]]
                if i+1<len(w) and 0<UNIT.get(w[i+1],0)<10: v_+=UNIT[w[i+1]]; i+=1
                out+=str(v_)
            else: out+=str(UNIT[w[i]])
            i+=1
        return out
    tot=cur=0
    for x in w:
        if x in UNIT: cur+=UNIT[x]
        elif x in TENS: cur+=TENS[x]
        elif x=="నూట": tot+=100
        elif x=="వెయ్యి": tot+=1000
        elif x=="వేల": tot+=max(cur,1)*1000; cur=0
        else: tot+=max(cur,1)*100; cur=0
    return str(tot+cur)
NW=set(UNIT)|set(TENS)|{"వందల","వందలు","వంద","నూట","వేల","వెయ్యి"}
def te_digits(s):
    out=[];run=[]
    for x in s.split()+[None]:
        if x in NW: run.append(x)
        else:
            if run: out.append(_run(run)); run=[]
            if x is not None: out.append(x)
    return " ".join(out)
bad_=[n_ for n_ in range(1,1000) if te_digits((("నూట" if n_//100==1 else T1[n_//100]+" వందల")+(" "+t2(n_%100) if n_%100 else "") if n_>=100 and n_!=100 else "వంద" if n_==100 else t2(n_)))!=str(100 if n_==100 else n_)]
print("Telugu numbers 1-999 wrong:",bad_[:5],len(bad_),"|",te_digits("jio tv లో ఆరు వందల యాభై ఎనిమిది పెట్టు"),"|",te_digits("వెయ్యి నాలుగు వందల నాలుగు పెట్టు"),"|",te_digits("ఆరు ఐదు ఎనిమిది"))
def prompt(s): return tok.apply_chat_template([{"role":"system","content":SYSTEM},{"role":"user","content":te_digits(s)}],tokenize=False,add_generation_prompt=True,enable_thinking=False)

LABELS=["continue watching","my list","trending now","subscriptions","library","history","display","network","wifi","bluetooth","accounts","about","storage","apps","picture","date and time","language","accessibility","sign in","skip intro","next episode","watch now","play now","resume","subtitles","audio","kids","profile","sports","news","movies","tv shows","live tv","new releases","top ten","watch later","cancel","done","save","more info","trailer","episodes","season two","telugu","hindi","english","anupama","bigg boss","detective conan","emily in paris","shorts","gaming","music","home tab","apps tab","screensaver","device preferences"]
MORE=["sun nxt","media player","sony liv","zee five","aha","spotify","ott navigator","etv win","mx player","play store","vlc","twitch"]
def f_sel():
    l=c(LABELS); st={"do":"select","name":l}
    s=c([f"select {l}",f"click {l}",f"click on {l}",f"choose {l}",f"tap {l}",f"press {l} button",f"go to {l} and open it",f"open {l} option",f"{l} select చెయ్యి",f"{l} మీద click చెయ్యి",f"{l} నొక్కు",f"{l} option open చెయ్యి"])
    if R.random()<.35:
        k_,a=app(c(VID+["settings"]*3)); return c([f"open {a} and click {l}",f"go to {a} and select {l}",f"{a} open చేసి {l} నొక్కు",f"{a} లో {l} select చెయ్యి",f"open {a} then {l}"]),[O(k_),st]
    return s,[st]
def f_find():
    l=c(LABELS+TITLES[:40]); return c([f"scroll down until you see {l}",f"scroll to {l}",f"keep going till {l}",f"find {l} on the screen",f"{l} కనిపించే వరకు కిందకి వెళ్ళు",f"take me to the {l} row",f"move to {l}"]),[{"do":"find","name":l}]
def f_type():
    t=c(TITLES); return c([f"type {t}",f"enter the text {t}",f"write {t} in the search box",f"{t} అని type చెయ్యి",f"{t} type చెయ్యి"]),[{"do":"type","text":t}]
def f_more():
    a=c(MORE); return c([f"open {a}",f"open the {a} app",f"launch {a}",f"start {a}",f"{a} open చెయ్యి",f"{a} app పెట్టు",f"{a} app open cheyyi"]),[O(a)]
TH=["fan","light","ac","laptop","phone","music in the car","geyser","motor","washing machine","stove","gas","heater","lamp","radio","computer","charger","router","mixer","cooler","tap"]; PL=["","in the hall","in the bedroom","upstairs","in the bathroom","outside","please"]
def f_none2():
    a,b=c(TH),c(PL)
    if R.random()<.5: return " ".join(c([f"turn off the {a} {b}",f"turn on the {a} {b}",f"switch on the {a} {b}",f"switch off the {a} {b}",f"{a} off చెయ్యి",f"{a} on చెయ్యి",f"{a} ఆపు"]).split()),[]
    w=c(["amma","nanna","my friend","ravi","my sister","the driver","my boss","he","she"]); v_=c(["is coming now","went to the office","is sleeping","called me yesterday","is not at home","ఇంటికి వచ్చాడా","ఎక్కడికి వెళ్ళారు","ఫోన్ చేశారు","wants some tea"])
    return c([f"{w} {v_}",f"i am going to {c(['the market','school','college','sleep','the temple','work','eat'])}",f"{c(['did you','will you','can you'])} {c(['finish the homework','bring the milk','wash the plates','lock the gate','pay the bill','call me later'])}",f"{c(['టీ','కాఫీ','అన్నం','నీళ్ళు','పాలు'])} {c(['తీసుకురా','కావాలి','తిన్నావా','ఎక్కడ ఉంది'])}"]),[]
def f_ask2():
    return c([f"{c(['play','open','put','start','select','click'])} {c(['that','this','that one','this one','the other one','that movie','this movie','that channel','this channel','that song','that app'])}",f"{c(['ఆ','ఈ'])} {c(['channel','ఛానెల్','సినిమా','movie','పాట','video','app','show'])} {c(['పెట్టు','open చెయ్యి','play చెయ్యి'])}"]),[{"do":"ask"}]
def f_off2(): return c([f"{c(['turn off','switch off','shut down','power off'])} {c(['the tv','tv','this tv','the television'])}",f"{c(['tv','టీవీ','television'])} {c(['off చెయ్యి','ఆఫ్ చెయ్యి','ఆపేయ్','ఆపు','off చెయ్'])}"]),[{"do":"off"}]
W2=[(f_sel,22),(f_find,10),(f_type,6),(f_more,8),(f_none2,14),(f_ask2,7),(f_off2,3),(f_name,8),(f_appnum,6),(f_num,6),(f_title,6),(f_pick,4)]
R.seed(21); new={}; tries=0
while len(new)<3200 and tries<60000:
    tries+=1; fn=R.choices([w[0] for w in W2],[w[1] for w in W2])[0]; s,a=fn()
    if a and a[0]["do"]!="ask" and R.random()<.25:
        s2,a2=c([f_sel,f_vol,f_simple,f_pick,f_move,f_find])(); s=s+c([" and "," then "," and then "," తర్వాత "])+s2; a=a+a2
    if R.random()<.15: s=c(["hey homie ","homie ","please ","bro "])+s
    if R.random()<.06: s+=c([" please"," రా"," now"])
    if s not in seen: new.setdefault(s,json.dumps(a,ensure_ascii=False,separators=(",",":")))
NAV=[("click on continue watching",[{"do":"select","name":"continue watching"}])]  # placeholder so the format is clear
def sl(x): return {"do":"select","name":x}
def fi(x): return {"do":"find","name":x}
def ty(x): return {"do":"type","text":x}
TEST2=[("tap on recently added",[sl("recently added")]),("choose parental controls",[sl("parental controls")]),("open settings and click sound",[o("settings"),sl("sound")]),("go into settings then select system update",[o("settings"),sl("system update")]),("remind me button నొక్కు",[sl("remind me")]),("popular on netflix select చెయ్యి",[sl("popular on netflix")]),
("scroll down till you see action movies",[fi("action movies")]),("scroll to comedy shows",[fi("comedy shows")]),("horror movies కనిపించే వరకు కిందకి వెళ్ళు",[fi("horror movies")]),
("type rajinikanth movies",[ty("rajinikanth movies")]),("write minecraft in the search box",[ty("minecraft")]),("open jio cinema",[o("jio cinema")]),("launch the plex app",[o("plex")]),
("go home open netflix and play the second movie",[k("home"),o("netflix"),pk(2)]),("open youtube click subscriptions and play the first video",[o("youtube"),sl("subscriptions"),pk(1)]),("go back and select the third one",[k("back"),pk(3)]),("open netflix click my list and then volume down",[o("netflix"),sl("my list"),v("down")]),
("put off the light in the balcony",[]),("switch on the water pump",[]),("grandma is coming on sunday",[]),("could you close the window",[]),("are you hungry",[]),("ఈరోజు వర్షం పడుతుందా",[]),
("ఆ పాట పెట్టు",ASK),("click this one",ASK),("start that show",ASK),("television off చెయ్యి please",[{"do":"off"}]),
("వెయ్యి నాలుగు వందల నాలుగు పెట్టు",[n(1404)]),("jio tv open చేసి తొమ్మిది వందల ఇరవై ఆరు పెట్టు",[J,n(926)]),("one four zero four పెట్టు",[n(1404)]),("నాలుగు వందల పదిహేడు channel కి వెళ్ళు",[n(417)]),("put zee telugu on jio tv",[J,nm("zee telugu")]),("ఈటీవీ పెట్టవా",[nm("etv")])]
hold={s for s,_ in TEST+TEST2}
new={s:a for s,a in new.items() if s not in hold}
old=[d for d in DATA if d[0] not in hold]; R.shuffle(old); DATA2=list(new.items())+old[:2400]; R.shuffle(DATA2)
json.dump(DATA2,open("train2.json","w",encoding="utf8"),ensure_ascii=False)
print("new",len(new),"total",len(DATA2),"new tests",len(TEST2),collections.Counter(d["do"] for _,a in new.items() for d in json.loads(a)))
for s,a in list(new.items())[:14]: print(s,"=>",a)