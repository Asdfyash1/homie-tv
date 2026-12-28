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

    private static final Set<String> COMMON = new HashSet<>(Arrays.asList(("skip button click ad ads open play channel search volume sound mute unmute netflix youtube hotstar jio tv ott navigator prime home back select next last first second third movie song songs enter type number up down left right scroll pause stop increase decrease reduce settings disney zee telugu gemini app "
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
        String[] t = "opn open opne open oepn open opan open plya play paly play ply play pley play bak back bck back hom home hme home mut mute mutte mute unmut unmute nd and otg ott wat what jiio jio geo jio jeo jio gio jio jiyo jio vol volume secnd second dwn down rite right lft left decease decrease deceased decrease decrise decrease dicrease decrease descrease decrease redce reduce reduse reduce inrease increase incresa increase loder louder luder louder".split(" ");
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
    static boolean ponder(String cleaned) { return PONDER.matcher(cleaned).matches() || chat(cleaned); }

    private static Set<String> set(String s) { return new HashSet<>(Arrays.asList(s.split(" "))); }
    private static final Set<String> TV = set("ad ads open play channel search volume sound mute unmute netflix youtube hotstar jio jiotv tv ott prime movie movies song songs video watch pause stop skip press click select settings increase decrease reduce cinema paata paatalu pettu chey cheyi cheyyi penchu tagginchu marchu aapu aapandi chudali choodali ఓపెన్ పెట్టు చెయ్యి చేయి పెంచు తగ్గించు మార్చు ఆపు ప్లే ఛానల్ టీవీ సౌండ్ వాల్యూమ్ సినిమా పాట పాటలు");
    private static final java.util.regex.Pattern CHAT = java.util.regex.Pattern.compile("(?:hi+|hello|helo|hey|good (?:morning|night|evening|afternoon)|thanks|thank you|bro|i|i'?m|im|my|you|u|your|are|do|did|am|is|can you talk|nenu|naaku|naku|nuvvu|nuvu|ela|em|emi|bagunnava|నేను|నాకు|నువ్వు|హాయ్|హలో|ఎలా)(?: .*)?");

    /** Talk between people, with nothing about the TV in it. */
    static boolean chat(String cleaned) {
        if (!CHAT.matcher(cleaned).matches() || cleaned.matches(".*[0-9].*")) return false;
        for (String w : cleaned.split(" ")) if (TV.contains(w)) return false;
        return true;
    }

    /** Only talking or asking: the answer is words, nothing for the TV to do. */
    static boolean talk(String cleaned) {
        if (cleaned.matches(".*\\b(see|screen|showing|here|playing|watch)\\b.*")) return false;
        if (chat(cleaned) || cleaned.matches("(who|whose|when|why|how (many|much|old|big|tall|far|long|is|are|was|were|do|does|did))\\b.*")) return true;
        if (!cleaned.matches("(what|which|where|tell me)\\b.*")) return false;
        for (String w : cleaned.split(" ")) if (TV.contains(w)) return false;
        return true;
    }

    private static final String ASKS = "(?:what|who|whose|which|where|when|how|do you|did i|am i|tell me|can you tell)(?: .*)?";

    /** For a question about themselves, or about "him" or "my dad": what this person told before. The small model finds it better right beside the message. */
    static String reminder(String said, List<String[]> past) {
        boolean own = said.matches(ASKS) && (" " + said + " ").matches(".* (?:my|i|me) .*");
        if (!own && !(" " + said + " ").matches(".* (?:him|her|them|he|she|they|his|(?:my|our) [^ ]+|amma|nanna|mom|dad) .*")) return "";
        List<String> l = new ArrayList<>();
        for (String[] x : past) {
            String s = x[0].substring(x[0].lastIndexOf("Said: ") < 0 ? 0 : x[0].lastIndexOf("Said: ") + 6);
            if (s.matches("(?:.* )?(?:my|i|we|our|im|i'm)(?: .*)?") && !s.matches(ASKS)) l.add(s.length() > 80 ? s.substring(0, 80) : s);
        }
        return l.isEmpty() ? own ? " They told you: nothing about that yet." : "" : " They told you: " + String.join("; ", l) + ".";
    }

    /** Adds the meaning of common Telugu words: "sound ekkuva" becomes "sound ekkuva (ekkuva = too much)". */
    static String gloss(String said, Map<String, String> telugu) {
        List<String> l = new ArrayList<>();
        for (String w : said.split(" ")) if (telugu.containsKey(w)) l.add(w + " = " + telugu.get(w));
        return l.isEmpty() ? said : said + " (" + String.join(", ", l) + ")";
    }

    /** A screen that says something went wrong. */
    static boolean error(String screen) { return screen.matches("(?is).*(retry|try again|error|failed|wrong|offline|no internet|not available|reload).*"); }

    /** An error with a button that tries again. */
    static boolean broken(String screen) { for (String x : screen.split("\\|")) if (key(x).matches("retry|try again|reload|refresh")) return true; return false; }

    /** Somebody plainly can't hear it, or it is plainly too loud: "louder", "quieter" or null. */
    static String hears(String cleaned) {
        String s = " " + cleaned + " ";
        if (s.matches(".* (?:because|over|dont|don't|make|want|you|play|open|channel) .*")) return null;
        boolean up = s.matches("(?U).* (?:(?:cant|can't|cannot|can not|couldnt|couldn't|not able to|unable to|not) (?:\\w+ )?hear(?:ing)?|not audible|vinapadatledu|vinapadatle|vinabadatledu|vinipinchatledu|వినపడట్లేదు|వినిపించట్లేదు|(?:sound|volume|voice|audio) (?:\\w+ ){0,3}(?:low|less|soft|takkuva|thakkuva|తక్కువ)|(?:takkuva|thakkuva|low|less|తక్కువ) (?:\\w+ )?(?:sound|volume|voice|audio|సౌండ్)) .*"), down = s.matches("(?U).* (?:too loud|so loud|very loud|too noisy|(?:sound|volume|audio) (?:\\w+ ){0,3}(?:ekkuva|yekkuva|high|loud|ఎక్కువ)|(?:ekkuva|yekkuva|high|ఎక్కువ) (?:\\w+ )?(?:sound|volume|సౌండ్)) .*");
        return up == down ? null : up ? "louder" : "quieter";
    }

    /** Maybe a complaint about what the TV shows, so it is worth looking. */
    static boolean trouble(String cleaned) { return (" " + cleaned + " ").matches(".* (not|isnt|isn't|nothing|wrong|error|black|blank|stuck|stop|stopped|gone|retry|refresh|reload|try|again|fix|happen|happened|working|loading|buffering|raavatledu|ravatledu|raavatle|ravatle|raadam|raadu|ledu|malli|agipoindi|aagipoindi|avvatledu|internet|network|problem|why|screen|see|మళ్ళీ|మళ్లీ|రావట్లేదు|రావడం|లేదు|ఆగిపోయింది) .*"); }

    /** Nothing but a greeting. */
    static boolean greeting(String cleaned) { return cleaned.matches("(hi+|hello+|hey+|namaste|namaskaram|good (morning|afternoon|evening)|హాయ్|హలో|నమస్తే)( (bro|homie|anna|boss|there|dear|all|sir))*( how are you| ela unnav| bagunnava)?|how are you( bro| homie)?|bagunnava|ela unnav"); }

    private static final java.util.regex.Pattern ORDER = java.util.regex.Pattern.compile("(?:please |ok |okay |can you |just )*(?:open|launch|play|search|find|type|mute|unmute|pause|resume|stop|volume|sound|increase|decrease|reduce|raise|lower|press|click|select|choose|pick|move|go|next|previous|turn|switch|off|home|back|channel|louder|quieter|full|put|watch)\\b.*|.* (?:pettu|pettandi|chey|cheyi|cheyyi|cheyandi|open|penchu|tagginchu|marchu|aapu|nokku|పెట్టు|పెట్టండి|చెయ్యి|చేయి|పెంచు|తగ్గించు|మార్చు|ఆపు|నొక్కు|ఓపెన్)");

    /** A clear order, which the small trained model does at once. Everything else is for the one that thinks. */
    static boolean order(String cleaned) {
        String s = " " + cleaned + " ";
        if (cleaned.matches("(?:please |ok |just )*(?:click|press|hit|tap|select|push) (?:on )?(?:the )?(?:retry|try again|reload|refresh)(?: button)?")) return true;
        if (s.matches(".* (?:retry|again|malli|it|that|this|him|her|them|he|she|they|his|something|anything|some|any|one|these|those|because|so|good|nice|funny|everything|instead|not|dont|don't|edaina|emaina|manchi|too|undi|is|are|was|were|ekkuva|yekkuva|takkuva) .*")) return false;
        if (s.matches(".*(?<![0-9])[0-9]{2,4}(?![0-9]).*") && !s.matches(".* (?:what|how|why|who|when|plus|minus|times|into|years?|old|rupees|percent) .*")) return true;
        return cleaned.split(" ").length <= 8 && !cleaned.matches(ASKS) && ORDER.matcher(cleaned).matches();
    }

    /** "What is my name?" "My name is Ravi." The model mixes up whose name it is; turn it round. */
    static String yours(String said, String say) {
        if (!said.matches(ASKS) || !(" " + said + " ").matches(".* (?:my|i) .*")) return say;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^((?:Yes|Yeah|Sure|Of course|No)[,!.] )?(My|my|I)( (?!don't|do not|can|can't|know|am|remember|think|will|would|have no|hear|see).*)$").matcher(say);
        return m.matches() ? (m.group(1) == null ? "" : m.group(1)) + (m.group(2).equals("I") ? m.group(1) == null ? "You" : "you" : m.group(1) == null ? "Your" : "your") + m.group(3) : say;
    }

    private static final Set<String> KEY = set("press click select choose pick hit tap button enter back home play pause stop resume start continue open forward rewind next previous prev skip cursor scroll move left right up down aapu aapandi aapey aagu venakki venakku mundu munduku nokku pettu ఆపు ఆపండి వెనక్కి ముందుకు హోమ్ ఓకే నొక్కు ప్లే పెట్టు");

    /** The model wants to press buttons although nothing said sounds like a button. */
    static boolean wildGuess(String cleaned, List<String> steps) {
        for (String s : steps) if (!s.equals("press") && !s.equals("move")) return false;
        String[] w = cleaned.split(" ");
        for (String x : w) if (KEY.contains(x) || WAY.containsKey(x) || w.length < 3 && x.matches("ok|okay")) return false;
        return !steps.isEmpty();
    }

    /** Only makes sense together with what was said before. */
    static boolean follow(String cleaned) {
        if (cleaned.matches(".*\\b(on|off|up|down|volume|sound|mute|unmute|louder|[0-9]{2,4})\\b.*")) return false;
        return (" " + cleaned + " ").matches("(?: no| not) .*|.* (?:again|same|it|instead|before|earlier|previous|(?:other|older|old|newer|new|first|that) one|malli|ade|adhe|మళ్ళీ|మళ్లీ|అదే) .*");
    }

    private static final java.util.regex.Pattern HEARD = java.util.regex.Pattern.compile("^(?:hey|hay|hi) (?:how many|how me|how meni|how mani|homing|hominy|home me|home ie|honey|hobby|romy)(?: |$)(.*)$");
    private static final java.util.regex.Pattern AGAIN = java.util.regex.Pattern.compile("^.*\\b(?:i said|i mean|i meant|i told|kaadu|కాదు)\\b ?(\\S.*)$");

    private static final Set<String> FILL = new HashSet<>(Arrays.asList("ok okay now then please just go move scroll the a to bit little and more side again it once come konchem jarupu ఇంకా కొంచెం".split(" ")));
    private static final Set<String> THAT = new HashSet<>(Arrays.asList("play open select choose pick that this the one video number a ok okay yes yeah please it now adi pettu".split(" ")));
    private static final Map<String, String> WAY = new HashMap<>(); private static final Map<String, Integer> NTH = new HashMap<>();
    static {
        String[] d = "left left right right up up down down edama left kudi right paina up paiki up kinda down kindaki down kindiki down ఎడమ left ఎడమకి left కుడి right కుడికి right పైకి up పైన up కిందకి down కిందికి down కింద down".split(" ");
        for (int i = 0; i < d.length; i += 2) WAY.put(d[i], d[i + 1]);
        String[] n = "first second third fourth fifth sixth|1st 2nd 3rd 4th 5th 6th|modati rendo moodo nalugo aido aaro|మొదటి రెండో మూడో నాలుగో ఐదో ఆరో|మొదటిది రెండోది మూడోది నాలుగోది ఐదోది ఆరోది".split("\\|");
        for (String l : n) { String[] w = l.split(" "); for (int i = 0; i < w.length; i++) NTH.put(w[i], i + 1); }
    }

    /** How many letters must change to turn a into b. */
    static int apart(String a, String b) {
        int[] d = new int[b.length() + 1]; for (int j = 0; j <= b.length(); j++) d[j] = j;
        for (int i = 1; i <= a.length(); i++) { int was = d[0]; d[0] = i; for (int j = 1; j <= b.length(); j++) { int t = d[j]; d[j] = Math.min(Math.min(d[j], d[j - 1]) + 1, was + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1)); was = t; } }
        return d[b.length()];
    }
    private static boolean like(String x, String words) { for (String w : words.split(" ")) if (x.equals(w) || w.length() > 5 && x.length() > 4 && x.charAt(0) == w.charAt(0) && apart(x, w) < 3) return true; return false; }

    /** The number of volume steps they named, or 5. */
    static int amount(String cleaned) {
        String n = null;
        for (String x : cleaned.replace("%", " ").split(" ")) { int k = NAMES.indexOf(x); if (x.matches("[1-9][0-9]?")) n = x; else if (k > 0 && !x.equals("one")) n = "" + k; }
        if (n != null) return Math.min(50, Integer.parseInt(n));
        return cleaned.matches(".*\\b(little|bit|slightly|konchem)\\b.*|.*కొంచెం.*") ? 2 : 5;
    }

    /** "Decrease the volume only 2 percent", with typing slips too: {volume, up/down/to, how much}, or null. The volume is never guessed. */
    static String[] loud(String cleaned) {
        String[] w = cleaned.replace("%", " ").trim().split("\\s+"); String way = null; boolean sound = false, number = false;
        if (w.length > 10) return null;
        for (String x : w) {
            if (x.matches("dont|don't|not|never|play|open|channel|song|movie|and|then|why|how|what|too|is|was|undi|no|gone|100|0")) return null;
            if (x.equals("sound") || x.equals("audio") || x.equals("సౌండ్") || x.equals("వాల్యూమ్") || like(x, "volume")) { sound = true; continue; }
            String d = like(x, "up increase raise higher louder penchu penchandi పెంచు") ? "up" : like(x, "down decrease reduce lower quieter softer tagginchu tagginchandi thagginchu తగ్గించు") ? "down" : null;
            if (d != null) { if (way != null && !way.equals(d)) return null; way = d; }
            if (x.matches("[1-9][0-9]?")) number = true;
        }
        if (!sound) return null;
        if (number && (way == null || cleaned.matches(".*\\b(to|till|until)\\b.*"))) return cleaned.matches(".*\\bby\\b.*") ? null : new String[]{"volume", "to", "" + amount(cleaned.replaceAll("\\b(two|for|won)\\b", ""))};
        return way == null ? null : new String[]{"volume", way, "" + amount(cleaned)};
    }

    /** Short replies in a call that need no thinking: {what, detail, how many}, or null. */
    static String[] quick(String said) {
        // "like move down", "bro click ok": the order is what follows
        String cleaned = said.replaceFirst("^(?:(?:like|bro|anna|dude|man|yaar|no|so|now|then|please|ok|okay|just|i said|can you|could you|you|u) )+(?=(?:move|go|press|click|hit|tap|select|scroll|up|down|left|right|back|retry|try|skip)\\b)", "");
        String[] w = cleaned.split(" "), loud = loud(cleaned);
        if (loud != null) return loud;
        boolean dont = (" " + said + " ").matches(".* (?:dont|don't|do not|never|stop) .*"), more = (" " + said + " ").matches(".* (?:and|then|move|play|open|search|type|volume|channel|song|movie|[0-9]+) .*");
        if (!dont && !more && w.length <= 7 && cleaned.matches("(?:.* )?(?:click|press|hit|tap|push)(?:ing|ed)? (?:.* )?(?:ok|okay)(?: .*)?")) return new String[]{"press", "ok", "1"};
        if (!dont && !(" " + said + " ").matches(".* (?:and|then|play|open|search|type|volume|song|movie|[0-9]+) .*") && w.length <= 7 && cleaned.matches("(?:.* )?(?:retry|try again|reload|refresh)(?: .*)?")) return new String[]{"select", "retry", "1"};
        if (cleaned.matches("(please |ok |okay )?(go )?back")) return new String[]{"press", "back", "1"};
        if (cleaned.matches("(ok |okay |yes |yeah )?(play|open|select|choose|pick|press|click|hit|tap)? ?(on )?(that|this|this one|that one|it|select|adi|idi)( only| one)?( pettu)?")) return new String[]{"press", "ok", "1"};
        if (cleaned.matches("(no |not this |not that |play |show |put )*(another|another one|another video|different one|not this one|not this|something else|change the video|inkokati|inkoti|ఇంకోటి|ఇంకొకటి)( pettu| please| పెట్టు)?")) return new String[]{"another", "", "1"};
        if (cleaned.matches("(please |ok |okay |can you |just )*(click |press |hit |tap |select |push )?(on )?(the )?skip\\w*( it| that| this)?( now| please| chey| cheyi| cheyyi)?")) return new String[]{"skip", "", "1"};
        if (cleaned.matches("(please |ok |okay |can you |just )*(click |press |hit |tap |select |push |close |stop |remove )*(on )?(the |this |that )?(skip\\w*|ad|ads)( the| this| that| on| in)*( ad| ads| add| but| button| screen)+( on| in| the| a| screen| please| now| chey| cheyi| cheyyi)*|(ad|ads|add) skip( chey| cheyi| cheyyi)?|యాడ్ స్కిప్.*|స్కిప్.*|(close|remove|stop) (the |this )?(ad|ads)")) return new String[]{"skip", "ad", "1"};
        if (cleaned.matches("(click|press|hit|tap|push) (on )?(the )?(ok|okay)( button)?")) return new String[]{"press", "ok", "1"};
        String way = null; int by = 0, times = 0; boolean fits = true;
        for (String x : w) {
            int d = NAMES.indexOf(x);
            if (WAY.containsKey(x)) { if (way != null && !way.equals(WAY.get(x))) fits = false; way = WAY.get(x); times++; }
            else if (x.matches("[1-9]")) by = Integer.parseInt(x);
            else if (d > 0) by = d;
            else if (x.equals("some") || x.equals("few")) by = 2;
            else if (!FILL.contains(x) && !x.equals("times") && !x.equals("time")) fits = false;
        }
        if (fits && way != null) return new String[]{"move", way, "" + Math.max(by, times)};
        int n = 0; boolean number = Arrays.asList(w).contains("number");
        for (String x : w) {
            int k = NTH.getOrDefault(x, 0);
            if (k == 0 && number && x.matches("[1-9]")) k = Integer.parseInt(x);
            if (k == 0 && number && !x.equals("one")) k = Math.max(0, NAMES.indexOf(x));
            if (k > 0) { if (n > 0) return null; n = k; } else if (!THAT.contains(x)) return null;
        }
        if (n == 0 && cleaned.matches(".*number one")) n = 1;
        return n == 0 ? null : new String[]{"pick", "", "" + n};
    }

    /** Ends a call. */
    static boolean bye(String cleaned) { return cleaned.matches("(ok |okay |thanks |thank you )*(bye|bye bye|goodbye|good bye|hang up|end call|end the call|cut the call|that'?s all|that'?s it|that is all|nothing|stop listening|chalu|బై|చాలు)( homie| thanks| thank you| bye)*"); }

    /** Only a sound of agreement: nothing to do. */
    static boolean nod(String cleaned) { return cleaned.matches("(ok|okay|yes|yeah|hmm|hm|good|nice|super|thanks|thank you|సరే|sare)( ok| okay| good| homie)*"); }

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
