"""Same text clean-up as Words.clean() in the app (checked by LogicTest.sameAsTraining)."""
import re
T1="సున్నా ఒకటి రెండు మూడు నాలుగు ఐదు ఆరు ఏడు ఎనిమిది తొమ్మిది పది పదకొండు పన్నెండు పదమూడు పద్నాలుగు పదిహేను పదహారు పదిహేడు పద్దెనిమిది పందొమ్మిది".split()
T10="ఇరవై ముప్పై నలభై యాభై అరవై డెబ్బై ఎనభై తొంభై".split()
BIG={"వందల","వందలు","వంద","నూట","వేల","వెయ్యి"}
UNIT={w:i for i,w in enumerate(T1)}; TENS={w:(i+2)*10 for i,w in enumerate(T10)}
D="zero one two three four five six seven eight nine".split(); DIGIT=set(D)|{"double"}
def pairs(s): w=s.split(); return dict(zip(w[::2],w[1::2]))
SLIP=pairs("a eight ate eight for four fore four to two too two won one tree three sex six o zero oh zero nein nine sevan seven fife five")
TYPO=pairs("opn open opne open oepn open opan open plya play paly play ply play pley play bak back bck back hom home hme home mut mute mutte mute unmut unmute nd and otg ott wat what jiio jio geo jio jeo jio gio jio jiyo jio vol volume secnd second dwn down rite right lft left")
def skel(w):
    b=""
    for c in w:
        if c not in "aeiouy" and b[-1:]!=c: b+=c
    return b
SOUND={w[0]+skel(w):w for w in "netflix youtube disney hotstar navigator volume increase decrease channel change scroll settings screen search select video".split()}
def spelling(s):
    out=[]
    for w in s.split(" "):
        if w in TYPO: out.append(TYPO[w]); continue
        r=SOUND.get(w[0]+skel(w)) if w else None
        out.append(r if r and len(skel(r))>2 and abs(len(r)-len(w))<3 else w)
    return " ".join(out)
def slips(s):
    w=s.split(" "); run=0
    for i in range(len(w)):
        if w[i] in DIGIT: run+=1; continue
        ends=i==len(w)-1 or w[i+1] in DIGIT or w[i+1] in SLIP
        if 2<=run<4 and ends and w[i] in SLIP: w[i]=SLIP[w[i]]; run+=1
        else: run=0
    return " ".join(w)
def english_digits(s):
    """Three or four spoken digits in a row become a number: "one four double three" -> 1433."""
    out=[]; run=[]
    def flush():
        n="";twice=False
        for x in run:
            if x=="double": twice=True
            else: n+=str(D.index(x))*(2 if twice else 1); twice=False
        out.extend([n] if 3<=len(n)<=4 and not twice else run); run.clear()
    for x in s.split(" "):
        if x in DIGIT: run.append(x)
        else: flush() if run else None; out.append(x)
    if run: flush()
    return " ".join(out)
def number(w):
    if not BIG&set(w):
        b="";i=0
        while i<len(w):
            t=TENS.get(w[i])
            if t is None: b+=str(UNIT[w[i]])
            else:
                if i+1<len(w) and 0<UNIT.get(w[i+1],0)<10: t+=UNIT[w[i+1]]; i+=1
                b+=str(t)
            i+=1
        return b
    tot=cur=0
    for x in w:
        if x in UNIT: cur+=UNIT[x]
        elif x in TENS: cur+=TENS[x]
        elif x=="నూట": tot+=100
        elif x=="వెయ్యి": tot+=1000
        elif x=="వేల": tot+=max(cur,1)*1000; cur=0
        else: tot+=max(cur,1)*100; cur=0
    return str(tot+cur)
def telugu_digits(s):
    out=[];run=[]
    for x in s.split(" "):
        if x in UNIT or x in TENS or x in BIG: run.append(x); continue
        if run: out.append(number(run)); run=[]
        out.append(x)
    if run: out.append(number(run))
    return " ".join(out)
def join_digits(s):
    out=[]
    for x in s.split(" "):
        if out and re.fullmatch("[0-9]+",x) and re.fullmatch("[0-9]+",out[-1]) and len(x)+len(out[-1])<5: out[-1]+=x
        else: out.append(x)
    return " ".join(out)
def clean(s):
    t=re.sub(r"\s+"," ",re.sub(r'[.,!?;:"“”\u200b-\u200d]'," " ,s.lower().replace("\u200c","")).strip())
    return join_digits(telugu_digits(english_digits(slips(spelling(t)))))
