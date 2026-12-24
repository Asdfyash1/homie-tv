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
}
