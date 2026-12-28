package com.homie.tv;

import static org.junit.Assert.*;
import org.junit.Test;

public class LogicTest {
    @Test public void numbers() {
        assertEquals("jio tv లో 658 పెట్టు", Words.clean("jio tv లో ఆరు వందల యాభై ఎనిమిది పెట్టు"));
        assertEquals("1404 పెట్టు", Words.clean("వెయ్యి నాలుగు వందల నాలుగు పెట్టు"));
        assertEquals("658", Words.clean("ఆరు ఐదు ఎనిమిది"));
        assertEquals("145", Words.clean("నూట నలభై ఐదు"));
    }
    @Test public void slips() {
        assertEquals("play 658", Words.clean("Play six five a."));
        assertEquals("1404", Words.clean("one four zero for"));
        assertEquals("open a movie", Words.clean("open a movie"));
        assertEquals("move right two times", Words.clean("move right two times"));
    }
    @Test public void spelling() {
        assertEquals("open jio tv and play 1404", Words.clean("opn jio tv nd ply 1404"));
        assertEquals("netflix open chey", Words.clean("ntflix opn chey"));
        assertEquals("volume increase", Words.clean("volum incrse"));
        assertEquals("open ott navigator enter 1404", Words.clean("opne otg navigater enter 1404"));
        assertEquals("play disney on jio tv +", Words.clean("pley dosney on jiio tv +"));
        for (String same : new String[]{"play the dark knight", "play drishyam", "play forest gump", "play pushpa in youtube", "sound tagginchu", "open sun nxt app", "move left two times", "play the secret", "select videos"})
            assertEquals(same, Words.clean(same));
    }
    /** The model must see exactly the clean-up it was trained on (train/clean.py wrote this file). */
    @Test public void sameAsTraining() throws Exception {
        int n = 0;
        for (String l : new String(getClass().getResourceAsStream("/parity.tsv").readAllBytes(), "UTF-8").split("\n")) {
            String[] p = l.split("\t", -1); assertEquals(p[0], p[1], Words.clean(p[0])); n++;
        }
        assertTrue(n > 600);
    }
    @Test public void repeatedDigits() throws Exception {
        assertEquals("1433", Words.clean("one four double three"));
        assertEquals("1433", Words.clean("one four three three"));
        assertEquals("move right two times", Words.clean("move right two times"));
        assertEquals(1433, Brain.sameNumber("jio tv 1433 pettu", Brain.steps("[{\"do\":\"open\",\"app\":\"jiotv\"},{\"do\":\"channel\",\"number\":143}]")).get(1).getInt("number"));
        assertEquals(1404, Brain.sameNumber("1404 or 658", Brain.steps("[{\"do\":\"channel\",\"number\":1404}]")).get(0).getInt("number"));
    }
    @Test public void seesTheSelectedTile() {
        int w = 1280, h = 720; int[] px = new int[w * h];
        assertNull(Eyes.focus(px, w, h));
        for (int y = 200; y < 380; y++) for (int x = 100; x < 420; x++) { // a rounded white frame, 4 thick
            boolean edge = y < 204 || y >= 376 || x < 104 || x >= 416, corner = (x < 110 || x >= 410) && (y < 210 || y >= 370);
            px[y * w + x] = edge && !corner ? 0xFFFFFFFF : 0xFF336699;
        }
        for (int y = 220; y < 230; y++) for (int x = 600; x < 800; x++) px[y * w + x] = 0xFFFFFFFF; // white text-like bar
        int[] f = Eyes.focus(px, w, h);
        assertNotNull(f); assertEquals(100, f[0], 12); assertEquals(200, f[1], 4); assertEquals(420, f[2], 12); assertEquals(379, f[3], 4);
        for (int y = 500; y < 700; y++) for (int x = 700; x < 1100; x++) px[y * w + x] = 0xFFFFFFFF; // a solid white button
        assertEquals(700, Eyes.focus(px, w, h)[0], 12);
    }
    @Test public void wholePicture() { assertTrue(Tv.whole(new byte[]{1, 'I', 'E', 'N', 'D', 1, 2, 3, 4})); assertFalse(Tv.whole(new byte[]{1, 'I', 'E', 'N', 'D', 1})); }
    private static String video(String id, String title, String len) { return "{\"videoRenderer\":{\"videoId\":\"" + id + "\",\"title\":{\"runs\":[{\"text\":\"" + title + "\"}]},\"lengthText\":{\"simpleText\":\"" + len + "\"}}}"; }
    @Test public void skipsAdverts() throws Exception {
        java.util.List<Tube.Video> l = Tube.videos(new org.json.JSONObject("{\"c\":[{\"adSlotRenderer\":{\"x\":" + video("AAAAAAAAAAA", "Vikram full movie app", "2:00:00") + "}}," + video("BBBBBBBBBBB", "Vikram trailer", "2:10") + "," + video("CCCCCCCCCCC", "Vikram Telugu Full Movie HD", "2:46:55") + "]}"));
        assertEquals(2, l.size()); assertEquals(10015, l.get(1).seconds);
        assertEquals("CCCCCCCCCCC", Tube.best(l, "Vikram full movie", false).id); assertEquals("CCCCCCCCCCC", Tube.best(l, "some movie", true).id);
        assertNull(Tube.best(new java.util.ArrayList<>(), "x", false));
        assertTrue(Words.anything("play something in youtube")); assertFalse(Words.anything("play doraemon"));
    }
    private static String q(String s) { String[] a = Words.quick(Words.clean(s)); return a == null ? "-" : String.join(" ", a).replace("  ", " "); }
    @Test public void inACall() {
        assertEquals("pick 2", q("okay play that second one")); assertEquals("pick 3", q("the third video")); assertEquals("pick 2", q("number two")); assertEquals("pick 1", q("number one"));
        assertEquals("move left 2", q("move some left")); assertEquals("move left 1", q("left")); assertEquals("move down 2", q("okay to move some down")); assertEquals("move right 3", q("right right right")); assertEquals("move down 1", q("కిందకి"));
        assertEquals("press ok 1", q("play this one")); assertEquals("press ok 1", q("select")); assertEquals("press back 1", q("go back")); assertEquals("another 1", q("play another one"));
        for (String s : new String[]{"play doraemon", "1433", "play the second season of friends", "play", "play one", "turn it down", "open youtube", "okay", "play 658"}) assertEquals(s, "-", q(s));
        assertTrue(Words.bye("okay bye homie")); assertTrue(Words.bye("that's all")); assertFalse(Words.bye("play bye bye song")); assertTrue(Words.nod("okay")); assertFalse(Words.nod("okay play it"));
    }
    @Test public void skipping() {
        for (String x : new String[]{"skip", "skip that", "click skip", "okay skip it"}) assertEquals(x, "skip 1", q(x));
        for (String x : new String[]{"skip the ad", "skip button", "click skip but on the screen", "click skippard on the screen", "skip ad", "press the skip button", "close the ad", "ad skip chey"}) assertEquals(x, "skip ad 1", q(x));
        assertEquals("press ok 1", q("click ok"));
        for (String x : new String[]{"skip 30 seconds", "skip to the end", "play skip marley", "add friends"}) assertEquals(x, "-", q(x));
        assertEquals("skip button", Words.best(java.util.Arrays.asList("philips ke button", "philips ki button", "skip button")));
        Screen s = new Screen(); s.items.add(at("Skip 90+", 1112, 640)); assertNotNull(s.skip()); s.items.clear(); s.items.add(at("Skipping school vlog", 100, 600)); assertNull(s.skip());
    }
    @Test public void whiteButtons() {
        int w = 100, h = 60; int[] px = new int[w * h];
        for (int y = 10; y < 30; y++) for (int x = 10; x < 50; x++) px[y * w + x] = (x + y) % 5 == 0 ? 0xff101010 : 0xfff5f5f5;
        assertTrue(Eyes.lit(px, w, h, 15, 12, 45, 28)); assertFalse(Eyes.lit(px, w, h, 60, 12, 90, 28));
        assertTrue(Eyes.share(px, w, new int[]{10, 10, 50, 30}) > .55); assertEquals(0, Eyes.share(px, w, new int[]{55, 10, 95, 30}), 0);
    }
    @Test public void telegram() throws Exception {
        Bot.Msg m = Bot.read(new org.json.JSONObject("{'update_id':5,'message':{'date':100,'text':' play 1404 ','chat':{'id':7,'type':'private'},'from':{'id':7}}}"));
        assertEquals("play 1404", m.text); assertTrue(m.direct); assertEquals(7, m.from); assertEquals(100, m.date);
        m = Bot.read(new org.json.JSONObject("{'update_id':6,'callback_query':{'id':'q','data':'yab','from':{'id':9},'message':{'date':1,'text':'Turn the TV off?','chat':{'id':9,'type':'private'},'from':{'id':1}}}}"));
        assertEquals("yab", m.button); assertEquals(9, m.from); assertEquals("", m.text);
        assertFalse(Bot.read(new org.json.JSONObject("{'message':{'text':'x','chat':{'id':-1,'type':'group'},'from':{'id':7}}}")).direct);
        assertNull(Bot.read(new org.json.JSONObject("{'update_id':1}")));
        assertTrue(Bot.looksRight("123456789:" + "a".repeat(35))); assertFalse(Bot.looksRight("hello"));
    }
    @Test public void links() {
        for (String x : new String[]{"https://youtu.be/FholFzpRB4E?si=abc", "play this https://www.youtube.com/watch?v=FholFzpRB4E&t=5s", "https://m.youtube.com/watch?app=desktop&v=FholFzpRB4E", "https://youtube.com/shorts/FholFzpRB4E?feature=share"}) assertEquals(x, "FholFzpRB4E", Tube.link(x));
        for (String x : new String[]{"play youtube", "https://example.com/watch", "https://youtu.be/short", "https://youtu.be/FholFzpRB4E';reboot"}) assertTrue(x, Tube.link(x) == null || Tube.link(x).equals("FholFzpRB4E"));
    }
    @Test public void channelNames() {
        Screen s = new Screen(); s.items.add(at("1435", 52, 480)); s.items.add(at("Star Maa Gold", 116, 480)); s.items.add(at("1433 : Star Maa Movies", 330, 533)); s.items.add(at("War 2", 330, 560)); s.items.add(at("1432", 52, 668)); s.items.add(at("Star Maa Movies HD", 116, 668));
        assertEquals("{1432=Star Maa Movies HD, 1433=Star Maa Movies, 1435=Star Maa Gold}", s.channels(1433).toString()); assertTrue(s.channels(1404).isEmpty());
        assertEquals("maa=1433\nstar maa gold=1435", Pilot.withNames("maa=1433", java.util.Map.of(1433, "Star Maa Movies", 1435, "Star Maa Gold")));
    }
    @Test public void slowCores() { assertTrue(Brain.slow("/background")); assertFalse(Brain.slow("/foreground")); assertFalse(Brain.slow("/top-app")); assertFalse(Brain.slow("")); }
    @Test public void chatting() {
        for (String x : new String[]{"hi bro", "hello", "i am sad today", "you are smart", "how are you", "nenu bagunna", "నాకు బోర్ కొడుతోంది"}) assertTrue(x, Words.ponder(x));
        for (String x : new String[]{"hi bro play 1404", "you open youtube", "i want to watch pushpa movie", "sound penchu", "1404", "zee telugu pettu", "off the tv"}) assertFalse(x, Words.chat(x));
        java.util.List<String> press = java.util.List.of("move", "press");
        assertTrue(Words.wildGuess("bro that is so funny", press)); assertTrue(Words.wildGuess("ok bro see you", press));
        for (String x : new String[]{"press ok", "ok", "go back", "move left and select", "aapu", "ఆపు", "pause the video"}) assertFalse(x, Words.wildGuess(x, press));
        assertFalse(Words.wildGuess("bro louder", java.util.List.of("volume"))); assertFalse(Words.wildGuess("hello", java.util.List.of()));
        for (String x : new String[]{"play it again", "same channel", "the older one", "no the tamil version", "malli pettu"}) assertTrue(x, Words.follow(x));
        for (String x : new String[]{"turn it off", "play 1404 again", "open youtube", "sound it up"}) assertFalse(x, Words.follow(x));
    }
    @Test public void onlyTalking() {
        for (String x : new String[]{"hi bro", "what is my name", "my name is ravi and i like prabhas", "i am feeling low today", "who is the hero in pushpa movie", "how many days in a week", "why is the sky blue"}) assertTrue(x, Words.talk(x));
        for (String x : new String[]{"play 1404", "suggest a movie for me", "what can i see here", "what should i watch", "no the older one", "sound penchu", "i want to watch pushpa", "who is on the screen"}) assertFalse(x, Words.talk(x));
    }
    @Test public void remembering() {
        java.util.List<String[]> past = java.util.List.of(new String[]{"App: tv. Just talking. Said: my name is ravi", "{}"}, new String[]{"play 1404", "{}"}, new String[]{"App: tv. Just talking. Said: what is my name", "{}"});
        assertEquals(" They told you: my name is ravi.", Words.reminder("what is my name", past)); assertEquals("", Words.reminder("hi bro", past)); assertEquals(" They told you: nothing about that yet.", Words.reminder("what is my name", java.util.List.of())); assertEquals(" They told you: my name is ravi.", Words.reminder("play something for her", past)); assertEquals(" They told you: my name is ravi.", Words.reminder("put a song for my dad", past));
        assertEquals("Your name is Ravi.", Words.yours("what is my name", "My name is Ravi.")); assertEquals("Yes, your name is Ravi.", Words.yours("do you remember my name", "Yes, my name is Ravi.")); assertEquals("You like Prabhas!", Words.yours("which actor do i like", "I like Prabhas!"));
        assertEquals("I don't know yet.", Words.yours("what is my name", "I don't know yet.")); assertEquals("My name is Homie.", Words.yours("what is your name", "My name is Homie."));
    }
    @Test public void memory() throws Exception {
        java.util.List<String[]> l = new java.util.ArrayList<>();
        for (int i = 0; i < 57; i++) { l.add(new String[]{"" + i, "a"}); l = Talk.trim(l); assertTrue(l.size() <= 10); assertEquals("" + i, l.get(l.size() - 1)[0]); }
        org.json.JSONObject a = new org.json.JSONObject(Talk.answer("He said \"hi\"\nok", java.util.List.of(new org.json.JSONObject().put("do", "channel").put("number", 1404))));
        assertEquals("He said \"hi\" ok", a.getString("say")); assertEquals(1404, a.getJSONArray("steps").getJSONObject(0).getInt("number"));
    }
    @Test public void meaning() throws Exception {
        for (String x : new String[]{"play 1404", "1433", "open youtube", "sound penchu", "volume up", "play pushpa on netflix", "click retry", "zee telugu pettu", "mute", "turn off the tv", "go home"}) assertTrue(x, Words.order(x));
        for (String x : new String[]{"retry", "try again", "hit retry on tv", "kids are sleeping", "i cant hear anything", "play something for her", "nothing is coming", "malli pettu", "what is 15 plus 6", "sound baaga ekkuva undi", "open the cricket one", "my son wants cartoons"}) assertFalse(x, Words.order(x));
        for (String x : new String[]{"nothing is coming", "retry", "its stuck", "emi raavatledu", "why is it black"}) assertTrue(x, Words.trouble(x));
        assertFalse(Words.trouble("kids are sleeping")); assertTrue(Words.greeting("hi bro")); assertFalse(Words.greeting("hi bro play eega")); assertFalse(Words.greeting("i cant hear"));
        assertEquals("sound ekkuva (ekkuva = too much)", Words.gloss("sound ekkuva", java.util.Map.of("ekkuva", "too much")));
        String e = Smart.grammar("a FIX | b", "Network error. Please check your connection and try again. | Retry | Exit");
        assertEquals("a | \"{\\\"need\\\":\\\"fix\\\",\" \"\\\"name\\\":\\\"\" (\"Retry\") \"\\\",\" \"\\\"say\\\":\\\"\" text \"\\\"}\" | b", e);
        org.json.JSONObject fix = Smart.steps(new org.json.JSONObject("{'need':'fix','name':'Retry','say':'x'}")).get(0); assertEquals("select", fix.getString("do")); assertEquals("Retry", fix.getString("name")); assertEquals(0, Smart.steps(new org.json.JSONObject("{'need':'talk','say':'x'}")).size());
        assertEquals("play", Smart.steps(new org.json.JSONObject("{'need':'watch','title':'Eega','say':'x'}")).get(1).getString("do"));
        assertTrue(Smart.grammar("a FIX | b", "Eega Trailer | Morning Yoga").contains("choose")); assertEquals("a | b", Smart.grammar("a FIX | b", ""));
        Smart.Answer a = new Smart.Answer(); a.need = "pause"; a.steps.add(new org.json.JSONObject().put("do", "press").put("key", "pause")); Smart.live(a); assertEquals("mute", a.steps.get(0).getString("do")); assertEquals(1, a.steps.size());
    }
    @Test public void volume() {
        for (String x : new String[]{"um vloume decease only 2 percent", "volume decrease only 2 percent", "reduce sound by 2", "sound 2 tagginchu", "vloume down 2%", "decrese the volume two"}) assertEquals(x, "volume down 2", q(x));
        assertEquals("volume up 5", q("volume up")); assertEquals("volume up 5", q("sound penchu")); assertEquals("volume up 2", q("incrase the sound a little")); assertEquals("volume up 10", q("volume up by 10"));
        assertEquals("volume to 30", q("set volume to 30")); assertEquals("volume to 20", q("volume 20"));
        for (String x : new String[]{"dont increase the volume", "sound is too low", "play sound of music", "turn it down"}) assertEquals(x, "-", q(x));
        assertEquals(23, Pilot.level("- STREAM_MUSIC:\n Muted: false\n Max: 100\n Current: 2 (speaker): 23, 8 (headphone): 40\n Devices: speaker")); assertEquals(-1, Pilot.level("")); assertEquals(1, Words.apart("decease", "decrease"));
    }
    @Test public void hearing() {
        for (String x : new String[]{"grandma cant hear", "grandpa cant hear the news", "i can't hear anything", "chaala takkuva sound undi", "konchem takkuva sound undi", "em matladutunnaro vinapadatledu", "sound is too low", "volume is very less"}) assertEquals(x, "louder", Words.hears(x));
        for (String x : new String[]{"sound baaga ekkuva undi", "sound ekkuva ayindi", "its too loud", "its so loud my ears hurt", "volume is too high"}) assertEquals(x, "quieter", Words.hears(x));
        for (String x : new String[]{"i am feeling low today", "kids are sleeping", "i cant hear the doorbell because of tv", "play low volume songs", "hi bro", "did you hear the news", "today is less work"}) assertNull(x, Words.hears(x));
        assertEquals("root ::= \"{\\\"need\\\":\\\"louder\\\",\\\"say\\\":\\\"\" text \"\\\"}\"\ntext ::= x", Smart.only("root ::= a FIX \ntext ::= x", "louder"));
    }
    @Test public void directOrders() {
        assertTrue(Words.broken("Network error | Retry")); assertFalse(Words.broken("How to retry an exam | Eega")); assertTrue(Words.trouble("not coming only yaar"));
        String g = Smart.repair("root ::= \"pause\" FIX \ntext ::= [a-z]\n", "Network error | Retry"); assertTrue(g.contains("\"Retry\"")); assertTrue(g.contains("talk")); assertFalse(g.contains("pause")); assertTrue(g.endsWith("\ntext ::= [a-z]\n"));
        for (String x : new String[]{"click ok", "ur not clicking ok", "press again ok", "press gaian ok", "bro press the ok button"}) assertEquals(x, "press ok 1", q(x));
        for (String x : new String[]{"retry", "try again", "yes retry", "hit retry on tv", "click on retry", "retry the channel"}) assertEquals(x, "select retry 1", q(x));
        assertEquals("move down 1", q("like move down")); assertEquals("move left 2", q("bro move left 2 times"));
        for (String x : new String[]{"dont press ok", "press ok and move left", "try again and play 1404", "like this song"}) assertEquals(x, "-", q(x));
        Screen s = new Screen(); s.items.add(at("Network error while playing", 140, 293)); s.items.add(at("Retry", 618, 382)); assertEquals("Retry", s.retry().label); assertEquals("", s.on());
        s.focus = at("", 600, 370); assertEquals("Retry", s.on()); s.items.remove(1); assertNull(s.retry());
    }
    @Test public void whatGoogleWrote() {
        assertEquals("", Words.afterWake("hey how many")); assertEquals("play 1433", Words.afterWake("hey homing play 1433")); assertNull(Words.afterWake("how many channels"));
        assertEquals("1433", Words.corrected("you kept 3143 i said 1433")); assertEquals("play 1433", Words.corrected("play 1433"));
    }
    private static Screen.Item at(String l, int x, int y) { Screen.Item i = new Screen.Item(); i.label = l; i.l = x; i.t = y; i.r = x + 80; i.b = y + 30; return i; }
    @Test public void channelBox() {
        Screen s = new Screen(); assertNull(s.channelBox());
        s.items.add(at("Channel", 1016, 165)); s.items.add(at("3143|", 1089, 160)); assertEquals("3143", s.channelBox());
        s.items.clear(); s.items.add(at("Channel 314", 1016, 165)); assertEquals("314", s.channelBox());
        s.items.clear(); s.items.add(at("1433 : Star Maa Movies", 330, 630)); assertNull(s.channelBox());
    }
    @Test public void whoThinks() {
        for (String yes : new String[]{"who is the hero in pushpa", "play something funny", "manchi cinema pettu", "ఏదైనా సినిమా పెట్టు"}) assertTrue(yes, Words.ponder(yes));
        for (String no : new String[]{"play 1433", "open youtube", "sound tagginchu", "play pushpa on netflix", "go home"}) assertFalse(no, Words.ponder(no));
    }
    @Test public void googleGuesses() {
        assertEquals("open jio tv and play 658", Words.clean("Open Geo TV and play 6:58"));
        assertEquals("play 1404", Words.clean("play 1,404"));
        assertEquals("open jio tv", Words.best(java.util.Arrays.asList("open zoo tree", "open jio tv")));
        assertEquals("reduce the sound", Words.best(java.util.Arrays.asList("reduce the sound", "produce the sound")));
        assertEquals("", Words.best(new java.util.ArrayList<>()));
    }
    @Test public void wake() {
        assertEquals("open netflix", Words.afterWake("hay homey open netflix"));
        assertEquals("", Words.afterWake("Hey Homie"));
        assertEquals("658 పెట్టు", Words.afterWake("హే హోమీ 658 పెట్టు"));
        assertNull(Words.afterWake("open netflix"));
        assertNull(Words.afterWake("go home"));
    }
    @Test public void steps() throws Exception {
        assertEquals(2, Brain.steps("[{\"do\":\"open\",\"app\":\"jiotv\"},{\"do\":\"channel\",\"number\":658}]").size());
        assertEquals(0, Brain.steps("[]").size());
        for (String bad : new String[]{"hello", "[{\"do\":\"press\",\"key\":\"close\"}]", "[{\"do\":\"channel\",\"number\":1000000000}]", "[{\"do\":\"shell\"}]"})
            assertThrows(org.json.JSONException.class, () -> Brain.steps(bad));
    }
    private static String n(String label, int l, int t, int r, int b, boolean f) {
        return "<node text=\"\" content-desc=\"" + label + "\" clickable=\"true\" focused=\"" + f + "\" bounds=\"[" + l + "," + t + "][" + r + "," + b + "]\"/>";
    }
    @Test public void screen() throws Exception {
        Screen s = Screen.parse("junk<?xml version='1.0'?><hierarchy><node bounds=\"[0,0][1280,720]\">" + n("Netflix", 100, 300, 260, 400, true) + n("YouTube", 280, 300, 440, 400, false)
                + n("Prime Video", 460, 300, 620, 400, false) + n("Drishyam: The Conclusion", 100, 500, 400, 660, false) + n("Buy now", 700, 600, 800, 640, false) + "</node></hierarchy>");
        assertEquals("YouTube", s.find("you tube").label);
        assertEquals("Drishyam: The Conclusion", s.find("drishyam").label);
        assertNull(s.find("hotstar"));
        assertEquals("YouTube", s.nth(2).label);
        assertEquals("Prime Video", s.nth(-1).label);
        assertNull(s.nth(9));
        assertTrue(Screen.risky("Buy now")); assertFalse(Screen.risky("Play now"));
    }
    /** Android refuses a bare } in a pattern, though desktop Java accepts it. */
    @Test public void patternsWorkOnAndroid() throws Exception {
        java.util.regex.Pattern call = java.util.regex.Pattern.compile("(?:compile|matches|replaceAll|split)\\(\"((?:[^\"\\\\]|\\\\.)*)\"");
        int seen = 0;
        for (java.io.File f : new java.io.File("src/main/java/com/homie/tv").listFiles()) {
            java.util.regex.Matcher m = call.matcher(new String(java.nio.file.Files.readAllBytes(f.toPath()), "UTF-8"));
            while (m.find()) {
                seen++;
                String p = m.group(1).replace("\\\\", "\\");
                String left = p.replaceAll("\\\\[pP]\\{\\w+\\}", "").replaceAll("\\\\.", "").replaceAll("\\{\\d+(,\\d*)?\\}", "");
                assertFalse(f.getName() + ": " + p, left.contains("{") || left.contains("}"));
            }
        }
        assertTrue(seen > 8);
    }
}
