package com.homie.tv;

import java.util.*;

/** Turns what the speech model wrote into the text the command model was trained on. */
final class Words {
    private static final String[] T1 = "సున్నా ఒకటి రెండు మూడు నాలుగు ఐదు ఆరు ఏడు ఎనిమిది తొమ్మిది పది పదకొండు పన్నెండు పదమూడు పద్నాలుగు పదిహేను పదహారు పదిహేడు పద్దెనిమిది పందొమ్మిది".split(" ");
    private static final String[] T10 = "ఇరవై ముప్పై నలభై యాభై అరవై డెబ్బై ఎనభై తొంభై".split(" ");
    private static final Set<String> BIG = new HashSet<>(Arrays.asList("వందల", "వందలు", "వంద", "నూట", "వేల", "వెయ్యి"));
    private static final Map<String, Integer> UNIT = new HashMap<>(), TENS = new HashMap<>();
    private static final Set<String> DIGIT = new HashSet<>(Arrays.asList("zero one two three four five six seven eight nine double".split(" ")));
    private static final Map<String, String> SLIP = new HashMap<>();
    static {
        for (int i = 0; i < T1.length; i++) UNIT.put(T1[i], i);
        for (int i = 0; i < T10.length; i++) TENS.put(T10[i], (i + 2) * 10);
        String[] s = "a eight ate eight for four fore four to two too two won one tree three sex six o zero oh zero nein nine sevan seven fife five".split(" ");
        for (int i = 0; i < s.length; i += 2) SLIP.put(s[i], s[i + 1]);
    }

    static String clean(String s) {
        String t = s.toLowerCase(Locale.ROOT).replace("\u200c", "").replaceAll("[.,!?;:\"“”\u200b-\u200d]", " ").trim().replaceAll("\\s+", " ");
        return joinDigits(teluguDigits(englishDigits(digitSlips(spelling(t)))));
    }

    /** Speech often splits a channel number: "6:58" and "1,404" arrive as "6 58" and "1 404". */
    static String joinDigits(String s) {
        List<String> out = new ArrayList<>();
        for (String x : s.split(" ")) {
            int last = out.size() - 1;
            if (last >= 0 && x.matches("[0-9]+") && out.get(last).matches("[0-9]+") && x.length() + out.get(last).length() < 5) out.set(last, out.get(last) + x);
            else out.add(x);
        }
        return String.join(" ", out);
    }

    private static final Set<String> COMMON = new HashSet<>(Arrays.asList(("open play channel search volume sound mute unmute netflix youtube hotstar jio tv ott navigator prime home back select next last first second third movie song songs enter type number up down left right scroll pause stop increase decrease reduce settings disney zee telugu gemini app "
            + "pettu chey cheyi cheyyi penchu tagginchu marchu vellu ఓపెన్ పెట్టు చెయ్యి చేయి పెంచు తగ్గించు మార్చు వెళ్ళు వెతుకు ప్లే ఛానల్ టీవీ జియో సౌండ్ వాల్యూమ్ నెట్ఫ్లిక్స్ యూట్యూబ్ సినిమా పాట పాటలు").split(" ")));

    /** Google's guesses come best first; one further down wins only if it looks clearly more like a TV command. */
    static String best(List<String> guesses) {
        String win = ""; double top = -99;
        for (int i = 0; i < guesses.size(); i++) {
            String[] w = clean(guesses.get(i)).split(" ");
            double hit = 0; for (String x : w) if (COMMON.contains(x) || x.matches("[0-9]{1,4}")) hit++;
            double score = 2 * hit / w.length - .25 * i;
            if (score > top) { top = score; win = guesses.get(i); }
        }
        return win;
    }

    private static final Map<String, String> TYPO = new HashMap<>(), SOUND = new HashMap<>();
    static {
        String[] t = "opn open opne open oepn open opan open plya play paly play ply play pley play bak back bck back hom home hme home mut mute mutte mute unmut unmute nd and otg ott wat what jiio jio geo jio jeo jio gio jio jiyo jio vol volume secnd second dwn down rite right lft left".split(" ");
        for (int i = 0; i < t.length; i += 2) TYPO.put(t[i], t[i + 1]);
        for (String w : "netflix youtube disney hotstar navigator volume increase decrease channel change scroll settings screen search select video".split(" ")) SOUND.put(w.charAt(0) + skeleton(w), w);
    }

    /** The letters of a word that people rarely get wrong: no vowels, no doubled letters. */
    private static String skeleton(String w) {
        StringBuilder b = new StringBuilder();
        for (char c : w.toCharArray()) if ("aeiouy".indexOf(c) < 0 && (b.length() == 0 || b.charAt(b.length() - 1) != c)) b.append(c);
        return b.toString();
    }

    /** Repairs misspelled command words and app names ("ntflix", "volum incrse"). Other words, like film titles, stay as typed. */
    static String spelling(String s) {
        String[] w = s.split(" ");
        for (int i = 0; i < w.length; i++) {
            if (TYPO.containsKey(w[i])) { w[i] = TYPO.get(w[i]); continue; }
            String right = w[i].isEmpty() ? null : SOUND.get(w[i].charAt(0) + skeleton(w[i]));
            if (right != null && skeleton(right).length() > 2 && Math.abs(right.length() - w[i].length()) < 3) w[i] = right;
        }
        return String.join(" ", w);
    }

    /** "six five a" -> "six five eight": sound-alikes count only straight after two spoken digits. */
    static String digitSlips(String s) {
        String[] w = s.split(" ");
        int run = 0;
        for (int i = 0; i < w.length; i++) {
            if (DIGIT.contains(w[i])) { run++; continue; }
            boolean endsHere = i == w.length - 1 || DIGIT.contains(w[i + 1]) || SLIP.containsKey(w[i + 1]);
            if (run >= 2 && run < 4 && endsHere && SLIP.containsKey(w[i])) { w[i] = SLIP.get(w[i]); run++; } else run = 0;
        }
        return String.join(" ", w);
    }

    private static final List<String> NAMES = Arrays.asList("zero one two three four five six seven eight nine".split(" "));

    /** Three or four spoken digits in a row become a number: "one four double three" -> 1433. */
    static String englishDigits(String s) {
        List<String> out = new ArrayList<>(), run = new ArrayList<>();
        for (String x : (s + " \n").split(" ")) {
            if (DIGIT.contains(x)) { run.add(x); continue; }
            StringBuilder n = new StringBuilder(); boolean twice = false;
            for (String r : run) {
                if (r.equals("double")) { twice = true; continue; }
                int d = NAMES.indexOf(r); n.append(d); if (twice) n.append(d); twice = false;
            }
            if (n.length() > 2 && n.length() < 5 && !twice) out.add(n.toString()); else out.addAll(run);
            run.clear();
            if (!x.equals("\n")) out.add(x);
        }
        return String.join(" ", out);
    }

    static String teluguDigits(String s) {
        List<String> out = new ArrayList<>(), run = new ArrayList<>();
        for (String x : s.split(" ")) {
            if (UNIT.containsKey(x) || TENS.containsKey(x) || BIG.contains(x)) { run.add(x); continue; }
            if (!run.isEmpty()) { out.add(number(run)); run.clear(); }
            out.add(x);
        }
        if (!run.isEmpty()) out.add(number(run));
        return String.join(" ", out);
    }

    private static String number(List<String> w) {
        if (Collections.disjoint(w, BIG)) {
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < w.size(); i++) {
                Integer t = TENS.get(w.get(i));
                if (t == null) { b.append(UNIT.get(w.get(i))); continue; }
                Integer u = i + 1 < w.size() ? UNIT.get(w.get(i + 1)) : null;
                if (u != null && u > 0 && u < 10) { t += u; i++; }
                b.append(t);
            }
            return b.toString();
        }
        int tot = 0, cur = 0;
        for (String x : w) {
            if (UNIT.containsKey(x)) cur += UNIT.get(x);
            else if (TENS.containsKey(x)) cur += TENS.get(x);
            else if (x.equals("నూట")) tot += 100;
            else if (x.equals("వెయ్యి")) tot += 1000;
            else if (x.equals("వేల")) { tot += Math.max(cur, 1) * 1000; cur = 0; }
            else { tot += Math.max(cur, 1) * 100; cur = 0; }
        }
        return String.valueOf(tot + cur);
    }

    private static final java.util.regex.Pattern PONDER = java.util.regex.Pattern.compile("^(who|what|when|why|how|which|where|suggest|recommend|tell me)\\b.*|.*\\b(suggest|recommend|funny|bored|anything|something|edaina|edanna|emaina|manchi)\\b.*|.*(ఎవరు|ఏంటి|ఏమిటి|ఏదైనా|మంచి|ఏం చూడాలి).*");

    /** Questions and wishes that need thought, not a plain command. */
    static boolean ponder(String cleaned) { return PONDER.matcher(cleaned).matches(); }

    private static final java.util.regex.Pattern HEARD = java.util.regex.Pattern.compile("^(?:hey|hay|hi) (?:how many|how me|how meni|how mani|homing|hominy|home me|home ie|honey|hobby|romy)(?: |$)(.*)$");
    private static final java.util.regex.Pattern AGAIN = java.util.regex.Pattern.compile("^.*\\b(?:i said|i mean|i meant|i told|kaadu|కాదు)\\b ?(\\S.*)$");

    /** "Play something": any good one will do. */
    static boolean anything(String cleaned) { return (" " + cleaned + " ").matches(".* (something|anything|some|any|edaina|ఏదైనా|ఏదైన) .*"); }

    /** "You put 3143, I said 1433" means 1433. */
    static String corrected(String cleaned) { java.util.regex.Matcher m = AGAIN.matcher(cleaned); return m.matches() ? m.group(1).trim() : cleaned; }

    /** Text after the wake words, or null when they were not said. */
    static String afterWake(String s) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(?:\\S+ )?(?:(?:hey|hay|hi|he|a|హే|హాయ్) ?)?(?:homie|homey|homi|homy|home e|hommie|హోమీ|హోమి|హోమ్లీ)(?: |$)(.*)$").matcher(clean(s));
        if (m.matches()) return m.group(1).trim();
        m = HEARD.matcher(clean(s)); // what Google writes when it hears "Hey Homie"
        return m.matches() ? m.group(1).trim() : null;
    }

    static String key(String s) { return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{N}]+", " ").trim(); }
}
