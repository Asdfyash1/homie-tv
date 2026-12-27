import sys; sys.stdout.reconfigure(encoding="utf8")
for f in ("r1.py","r1_tests.py","r2.py","r2b.py","r3.py"): exec(compile(open(f,encoding="utf8").read(),f,"exec"),globals())
for s,a in R.sample(new_,45): print(s,"=>",a)
