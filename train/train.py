"""Round 3 in Colab. Needs lora/ (round 2) and round3.json next to it. Writes out/ after every pass."""
import json, math, random, re, time, torch, shutil, os
from transformers import AutoTokenizer, AutoModelForImageTextToText
from peft import PeftModel
torch.manual_seed(0); random.seed(0); T0=time.time()
def say(*a): print(f"[{time.time()-T0:.0f}s]",*a,flush=True)
J=json.load(open("round3.json",encoding="utf8")); BS,EPOCHS,LR=16,2,2e-4
M="Qwen/Qwen3.5-0.8B"; tok=AutoTokenizer.from_pretrained("lora")
model=PeftModel.from_pretrained(AutoModelForImageTextToText.from_pretrained(M,dtype=torch.float32),"lora",is_trainable=True).cuda()
base=model.base_model.model
def prompt(s): return "<|im_start|>system\nTV command to JSON steps.<|im_end|>\n<|im_start|>user\n"+s+"<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n"
def enc(s,a):
    P=tok(prompt(s),add_special_tokens=False).input_ids; return P+tok(a+"<|im_end|>",add_special_tokens=False).input_ids,len(P)
items=[enc(*d) for d in J["train"]]; val,trn=items[:160],items[160:]
def loss_of(b):
    L=max(len(x) for x,_ in b); ids=torch.full((len(b),L),tok.pad_token_id); lab=torch.full((len(b),L),-100); att=torch.zeros(len(b),L,dtype=torch.long)
    for i,(x,p) in enumerate(b): t=torch.tensor(x); ids[i,:len(x)]=t; lab[i,p:len(x)]=t[p:]; att[i,:len(x)]=1
    ids,lab,att=ids.cuda(),lab.cuda(),att.cuda()
    with torch.autocast("cuda",dtype=torch.float16):
        h=base.model(input_ids=ids,attention_mask=att,use_cache=False).last_hidden_state[:,:-1]; m=lab[:,1:]!=-100; lg=base.lm_head(h[m])
    return torch.nn.functional.cross_entropy(lg.float(),lab[:,1:][m])
@torch.no_grad()
def vloss():
    model.eval(); r=sum(loss_of(val[i:i+16]).item() for i in range(0,160,16))/10; model.train(); return r
def batches():
    x=trn[:]; random.shuffle(x); out=[]
    for i in range(0,len(x),BS*40):
        c=sorted(x[i:i+BS*40],key=lambda y:len(y[0])); out+=[c[j:j+BS] for j in range(0,len(c),BS)]
    random.shuffle(out); return [b for b in out if len(b)==BS]
def norm(t):
    m=re.search(r"\[.*\]",t,re.S)
    try: return json.dumps(json.loads(m.group(0)),sort_keys=True,ensure_ascii=False).lower()
    except Exception: return None
@torch.no_grad()
def score():
    model.eval(); model.config.use_cache=True; res={}
    for name,tests in J["tests"].items():
        good=0
        for s,a in tests:
            e=tok(prompt(s),return_tensors="pt",add_special_tokens=False).to("cuda")
            with torch.autocast("cuda",dtype=torch.float16): g=model.generate(**e,max_new_tokens=100,do_sample=False,pad_token_id=tok.pad_token_id)
            r=tok.decode(g[0,e.input_ids.shape[1]:],skip_special_tokens=True).strip(); ok=norm(r)==json.dumps(a,sort_keys=True,ensure_ascii=False).lower(); good+=ok
            if not ok: print("   X",s,"=>",r[:160],flush=True)
        res[name]=f"{good}/{len(tests)}"; say("SCORE",name,res[name])
    model.train(); return res
say("tokens each",sum(len(x) for x,_ in items)//len(items),"longest",max(len(x) for x,_ in items)); say("val before",round(vloss(),4)); before=score()
ps=[p for p in model.parameters() if p.requires_grad]; opt=torch.optim.AdamW(ps,lr=LR,weight_decay=.01); sc=torch.amp.GradScaler("cuda")
steps=EPOCHS*len(batches()); st=0; run=[]; t1=time.time(); model.train(); say("steps",steps); saver=False
for ep in range(EPOCHS):
    for b in batches():
        lr=LR*min(1,(st+1)/40)*(.5*(1+math.cos(math.pi*st/steps))*.95+.05)
        for g in opt.param_groups: g["lr"]=lr
        try: l=loss_of(b); sc.scale(l).backward()
        except torch.OutOfMemoryError:
            if saver: raise
            saver=True; opt.zero_grad(set_to_none=True); torch.cuda.empty_cache(); say("using less memory from here")
            model.gradient_checkpointing_enable(gradient_checkpointing_kwargs={"use_reentrant":False}); model.enable_input_require_grads(); l=loss_of(b); sc.scale(l).backward()
        sc.unscale_(opt); torch.nn.utils.clip_grad_norm_(ps,1.); sc.step(opt); sc.update(); opt.zero_grad(set_to_none=True); st+=1; run.append(l.item())
        if st in (10,40) or st%100==0: say(f"step {st}/{steps} loss {sum(run[-100:])/len(run[-100:]):.4f} left~{(time.time()-t1)/st*(steps-st):.0f}s")
    say("pass",ep+1,"val",round(vloss(),4)); model.save_pretrained("out"); tok.save_pretrained("out")
if saver: model.gradient_checkpointing_disable()
after=score(); json.dump({"before":before,"after":after},open("out/scores.json","w")); shutil.copy("round3.json","out/"); shutil.make_archive("tv_model_round3","zip","out")
say("ALL DONE",before,after)
