"""Scores the phone file with the phone's own engine on the test commands. Usage: check.py tv.gguf round3.json"""
import json, re, subprocess, sys, time, urllib.request
from concurrent.futures import ThreadPoolExecutor
P=18080; srv=subprocess.Popen(["bin/llama-server","-m",sys.argv[1],"--port",str(P),"-c","4096","-np","4","-t","4","--no-webui"],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
def up():
    try: return urllib.request.urlopen(f"http://127.0.0.1:{P}/health",timeout=2).status==200
    except Exception: return False
for _ in range(90):
    if up(): break
    time.sleep(1)
def ask(s):
    p="<|im_start|>system\nTV command to JSON steps.<|im_end|>\n<|im_start|>user\n"+s+"<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n"
    q=urllib.request.Request(f"http://127.0.0.1:{P}/completion",json.dumps({"prompt":p,"n_predict":140,"temperature":0}).encode(),{"Content-Type":"application/json"})
    return json.load(urllib.request.urlopen(q,timeout=120))["content"]
def norm(t):
    m=re.search(r"\[.*\]",t,re.S)
    try: return json.dumps(json.loads(m.group(0)),sort_keys=True,ensure_ascii=False).lower()
    except Exception: return None
total=0
with ThreadPoolExecutor(4) as ex:
    for name,t in json.load(open(sys.argv[2],encoding="utf8"))["tests"].items():
        r=list(ex.map(ask,[s for s,_ in t])); ok=[norm(x)==json.dumps(a,sort_keys=True,ensure_ascii=False).lower() for x,(_,a) in zip(r,t)]; total+=sum(ok)
        print("SCORE",name,sum(ok),"/",len(t)); [print("   X",s,"=>",x[:150]) for (s,_),x,o in zip(t,r,ok) if not o]
srv.kill(); print("TOTAL",total); sys.exit(total<160)
