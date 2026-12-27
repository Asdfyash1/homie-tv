"""Tries the thinking prompt on the phone's own engine. Usage: smart.py http://127.0.0.1:18799"""
import json, sys, time, urllib.request, concurrent.futures as cf
sys.stdout.reconfigure(encoding="utf8")
SYSTEM=open("../app/src/main/assets/smart.txt",encoding="utf8").read().strip()
GRAM=open("../app/src/main/assets/smart.gbnf",encoding="utf8").read()
def prompt(app,screen,said): return f"<|im_start|>system\n{SYSTEM}<|im_end|>\n<|im_start|>user\nApp: {app}."+(f" On screen: {screen}." if screen else "")+f" Said: {said}<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n"
YT="Pushpa Full Video Song | Mr Beast Island | Brahmanandam Best Comedy Scenes | India vs Australia Highlights | Kids Rhymes Telugu"
T=[("youtube","","play something funny"),("home","","i am bored suggest a good telugu movie"),("youtube",YT,"which one is about cricket, play that"),("youtube",YT,"what is on the screen"),("home","","who is the hero in pushpa"),
("home","","play that allu arjun movie where he smuggles red sandalwood"),("home","","my kid is crying put something for him"),("home","","manchi comedy cinema edaina pettu"),("home","","ఈరోజు ఏం చూడాలి చెప్పు"),("youtube",YT,"open the comedy one"),
("jiotv","","it's too loud i am on a call"),("home","","what is the capital of india"),("home","","thank you homie"),("netflix","Who's watching? | Yash | Kids","choose the first profile")]
def ask(t):
    q=urllib.request.Request(sys.argv[1]+"/completion",json.dumps({"prompt":prompt(*t),"n_predict":160,"temperature":0,"cache_prompt":True,"grammar":GRAM}).encode(),{"Content-Type":"application/json"})
    a=time.time(); r=json.load(urllib.request.urlopen(q,timeout=170)); m=r["timings"]
    return f"{time.time()-a:.1f}s (read {m['prompt_n']} at {m['prompt_per_second']:.0f}/s, wrote {m['predicted_n']} at {m['predicted_per_second']:.1f}/s) {t[2]} => {r['content']}"
if __name__=="__main__":
    a,b=(int(sys.argv[2]),int(sys.argv[3])) if len(sys.argv)>3 else (0,99); t0=time.time()
    H=f"<|im_start|>system\n{SYSTEM}<|im_end|>\n<|im_start|>user\nApp: "
    urllib.request.urlopen(urllib.request.Request(sys.argv[1]+"/completion",json.dumps({"prompt":H,"n_predict":0,"cache_prompt":True}).encode(),{"Content-Type":"application/json"}),timeout=60).read(); print("rules read",round(time.time()-t0,1))
    for t in T[a:b]:
        print(ask(t),flush=True)
        if time.time()-t0>85: print("time up"); break
