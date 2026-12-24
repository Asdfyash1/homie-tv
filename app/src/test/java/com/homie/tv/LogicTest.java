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
        assertEquals("play six five eight", Words.clean("Play six five a."));
        assertEquals("one four zero four", Words.clean("one four zero for"));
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
