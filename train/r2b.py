# ROUND 2 extra: type or enter numbers in any app, and play channels inside other TV apps
TVAPPS=["ott navigator","ott navigator","sun nxt","sony liv","zee five","mx player","aha"]
def f_tnum():
    x=R.choice([R.randint(0,9999),R.randint(100,999),R.randint(1000,9999)]); s=num(x); st={"do":"type","text":str(x)}
    if s.startswith("o ") : s=str(x)
    if R.random()<.45:
        a=c(TVAPPS); return c([f"open {a} and type {s}",f"open {a} and enter the number {s}",f"in {a} enter {s}",f"{a} లో {s} type చెయ్యి",f"{a} open చేసి number {s} enter చెయ్యి"]),[O(a),st]
    return c([f"type {s}",f"enter the number {s}",f"type the number {s}",f"enter {s} here",f"number {s} type చెయ్యి",f"{s} అని enter చెయ్యి",f"type number {s} in the box"]),[st]
def f_ochn():
    x=chn(); s=num(x,R.random()<.4); a=c(TVAPPS); return c([f"open {a} and play {s}",f"open {a} and put channel {s}",f"{a} లో {s} పెట్టు",f"play channel {s} on {a}",f"{a} open చేసి channel {s} పెట్టు"]),[O(a),{"do":"channel","number":x}]
def f_oname():
    k_,v_=c(CH); a=c(TVAPPS); s=c(v_); return c([f"open {a} and play {s} channel",f"{a} లో {s} పెట్టు",f"play {s} on {a}"]).replace("channel channel","channel"),[O(a),{"do":"channel","name":k_}]
def f_box():
    t=c(TITLES); k_,a=app(c(VID)); return c([f"open {a} click search and type {t}",f"{a} open చేసి search నొక్కి {t} type చెయ్యి",f"open {a} then click search then type {t}"]),[O(k_),{"do":"select","name":"search"},{"do":"type","text":t}]
TEST3=[("open ott navigator and play one four zero four",[o("ott navigator"),n(1404)]),("go to ott navigator and enter the number five five two",[o("ott navigator"),ty("552")]),("type two zero two six",[ty("2026")]),("enter the number nine eight one here please",[ty("981")]),("ott navigator లో స్టార్ మా పెట్టవా",[o("ott navigator"),nm("star maa")]),("open youtube click search and type kerala boat race",[o("youtube"),sl("search"),ty("kerala boat race")]),("sony liv లో channel ఆరు వందల పది పెట్టు",[o("sony liv"),n(610)]),("open ott navigator",[o("ott navigator")])]
hold|={s for s,_ in TEST3}; R.seed(33); ex={}
while len(ex)<800:
    s,a=R.choices([f_tnum,f_ochn,f_oname,f_box],[4,3,2,2])[0]()
    if s not in hold and s not in new: ex[s]=json.dumps(a,ensure_ascii=False,separators=(",",":"))
DATA2=[d for d in DATA2 if d[0] not in hold]+list(ex.items()); R.shuffle(DATA2); TEST2=TEST2+TEST3
json.dump(DATA2,open("train2.json","w",encoding="utf8"),ensure_ascii=False); print("total",len(DATA2),"new tests",len(TEST2))
for s,a in list(ex.items())[:10]: print(s,"=>",a)