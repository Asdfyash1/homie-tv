# TEST COMMANDS, written by hand, never trained on. Many use titles, mishearings and wording that are not in the training list.
def o(a): return {"do":"open","app":a}
def n(x): return {"do":"channel","number":x}
def nm(x): return {"do":"channel","name":x}
def p(x): return {"do":"play","title":x}
def s_(x): return {"do":"search","text":x}
def pk(x): return {"do":"pick","n":x}
def v(d,b=3): return {"do":"volume","dir":d,"by":b}
def mv(d,b=1): return {"do":"move","dir":d,"by":b}
def k(x): return {"do":"press","key":x}
J=o("jiotv"); ASK=[{"do":"ask"}]
TEST=[
("open jio tv plus and play six five eight",[J,n(658)]),("hey homie play six fifty two on geo tv plus",[J,n(652)]),("open grtv plus and play 658 gotv plus geo",[J,n(658)]),
("change the channel to six five two",[n(652)]),("could you switch over to channel four eighteen",[n(418)]),("i want channel nine hundred and seven",[n(907)]),("put on one double three",[n(133)]),
("jio tv లో ఆరు వందల యాభై ఎనిమిది పెట్టు",[J,n(658)]),("జియో టీవీ లో ఆరు ఐదు రెండు పెట్టు",[J,n(652)]),("నాకు channel two zero nine కావాలి",[n(209)]),("ఏడు వందల ముప్పై మూడు పెట్టవా",[n(733)]),
("homie jio lo six five eight pettu ra",[J,n(658)]),("open jio t v and go to number eleven twenty",[J,n(1120)]),("three one six channel కి వెళ్ళు",[n(316)]),("geotv plus open chesi five zero five pettu",[J,n(505)]),
("ఐదు వందల పన్నెండు channel పెట్టు",[n(512)]),("take me to eight sixty four",[n(864)]),("type two seven one on jio tv",[J,n(271)]),("go tv plus and then seven eight nine",[J,n(789)]),("నూట నలభై ఐదు పెట్టు",[n(145)]),
("put disney on jio tv plus",[J,nm("disney")]),("i want to see star maa channel",[nm("star maa")]),("జెమిని టీవీ పెట్టవా",[nm("gemini tv")]),("switch it to star sports",[nm("star sports")]),("disney channel పెట్టు please",[nm("disney")]),("జియో లో జీ తెలుగు పెట్టు",[J,nm("zee telugu")]),
("open netflix",[o("netflix")]),("netflix ఓపెన్ చెయ్",[o("netflix")]),("take me to youtube",[o("youtube")]),("could you start prime video for me",[o("prime")]),("హాట్ స్టార్ open చెయ్యవా",[o("hotstar")]),("get netflix up",[o("netflix")]),("యూట్యూబ్ పెట్టు రా",[o("youtube")]),("open the settings on the tv",[o("settings")]),("bring up amazon prime",[o("prime")]),("jio tv plus open cheyyi",[J]),
("open netflix and play the gray man",[o("netflix"),p("the gray man")]),("play oppenheimer on prime",[o("prime"),p("oppenheimer")]),("netflix లో lucky baskhar పెట్టు",[o("netflix"),p("lucky baskhar")]),("i feel like watching hi nanna",[p("hi nanna")]),("youtube lo sid sriram songs pettu",[o("youtube"),p("sid sriram songs")]),("put on the dark knight",[p("the dark knight")]),("hotstar లో loki play చెయ్యి",[o("hotstar"),p("loki")]),("play paw patrol on youtube please",[o("youtube"),p("paw patrol")]),("హనుమాన్ సినిమా పెట్టు",[p("హనుమాన్")]),("go to netflix and start one piece",[o("netflix"),p("one piece")]),("prime lo mirzapur pettu",[o("prime"),p("mirzapur")]),("let's watch john wick on netflix",[o("netflix"),p("john wick")]),
("search for yoga for beginners on youtube",[o("youtube"),s_("yoga for beginners")]),("look for the witcher on netflix",[o("netflix"),s_("the witcher")]),("youtube లో biryani recipe వెతుకు",[o("youtube"),s_("biryani recipe")]),("search telugu comedy scenes",[s_("telugu comedy scenes")]),
("play the second movie",[pk(2)]),("open the third one",[pk(3)]),("రెండో సినిమా play చెయ్యి",[pk(2)]),("మూడోది open చెయ్",[pk(3)]),("choose the first video",[pk(1)]),("open netflix and play the second movie on the home screen",[o("netflix"),pk(2)]),("the last one please",[pk(-1)]),("start the fourth episode",[pk(4)]),("youtube open చేసి మొదటి video పెట్టు",[o("youtube"),pk(1)]),("నాలుగో movie పెట్టు",[pk(4)]),
("reduce the tv sound",[v("down")]),("sound తగ్గించు",[v("down")]),("volume పెంచవా",[v("up")]),("turn it up a little",[v("up",1)]),("కొంచెం సౌండ్ తగ్గించు రా",[v("down",1)]),("volume up by five",[v("up",5)]),("the sound is too much",[v("down")]),("sound penchu",[v("up")]),("సౌండ్ బాగా పెంచు",[v("up",8)]),("lower the volume by ten",[v("down",10)]),("can't hear anything raise the volume",[v("up")]),
("mute the sound",[{"do":"mute"}]),("un mute it",[{"do":"unmute"}]),("unmute cheyyi",[{"do":"unmute"}]),("సౌండ్ mute చెయ్యి",[{"do":"mute"}]),("switch the tv off",[{"do":"off"}]),("టీవీ off చెయ్ రా",[{"do":"off"}]),
("go back please",[k("back")]),("వెనక్కి వెళ్ళు రా",[k("back")]),("take me home",[k("home")]),("pause the show",[k("pause")]),("keep playing",[k("play")]),("hit ok",[k("ok")]),("home screen కి వెళ్ళు",[k("home")]),("video pause చెయ్",[k("pause")]),
("move right three times",[mv("right",3)]),("go down twice",[mv("down",2)]),("కిందకి వెళ్ళు",[mv("down")]),("one step left",[mv("left")]),("పైకి రెండు సార్లు వెళ్ళు",[mv("up",2)]),
("go back and open youtube",[k("back"),o("youtube")]),("open netflix and turn the volume down",[o("netflix"),v("down")]),("jio tv లో six five eight పెట్టి sound తగ్గించు",[J,n(658),v("down")]),("move right two times and press ok",[mv("right",2),k("ok")]),("go home then open prime and play jawan",[k("home"),o("prime"),p("jawan")]),("mute it and go to channel three three zero",[{"do":"mute"},n(330)]),
("play that one",ASK),("ఆ channel పెట్టు",ASK),
("have you finished your work",[]),("భోజనం అయిందా",[]),("switch off the light in the kitchen",[]),("i am going to the shop",[])]
tr={s for s,_ in DATA}
print(len(TEST),"tests; exact sentences also in training:",[s for s,_ in TEST if s in tr])
TEST=[t for t in TEST if t[0] not in tr]; print("used:",len(TEST))