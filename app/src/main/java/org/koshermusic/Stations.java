package org.koshermusic;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The fixed list of Jewish music stations. These are the only addresses the app ever opens.
 * Each station has one or more addresses, tried in turn when one fails. Checked from GitHub
 * with tools/probe_streams.py on every build.
 *
 * <p>Kol Chai Music (kcm.fm) has its live station and dozens of themed channels; each channel's
 * address is live.kcm.fm/&lt;channel&gt;/hls.m3u8 (the channel list is on kcm.fm's home page).
 */
public final class Stations {

    public static final class Station {
        public final String id, name, group;
        /** A short line under the name, or null. */
        public final String note;
        public final String[] addresses;

        Station(String id, String name, String group, String note, String... addresses) {
            this.id = id;
            this.name = name;
            this.group = group;
            this.note = note;
            this.addresses = addresses;
        }
    }

    private static final String MAIN = "Stations";
    private static final String KCM_STYLES = "Kol Chai Music: styles";
    private static final String KCM_MOODS = "Kol Chai Music: moods and occasions";
    private static final String KCM_SINGERS = "Kol Chai Music: singers";

    private static Station s(String id, String name, String group, String note, String... addresses) {
        return new Station(id, name, group, note, addresses);
    }

    /** One of Kol Chai Music's channels. */
    private static Station kcm(String channel, String name, String group) {
        return new Station("kcm" + channel, name, group, null, "https://live.kcm.fm/" + channel + "/hls.m3u8");
    }

    public static final List<Station> ALL = Collections.unmodifiableList(Arrays.asList(
            s("kcm", "Kol Chai Music 102.5 FM", MAIN, "קול חי מיוזיק · Israel",
                    "https://live.kcm.fm/livemusic/hls.m3u8",
                    "https://live.kcm.fm/livemusic",
                    "https://media2.93fm.co.il/livemusic"),
            s("nsn", "Nachum Segal Network", MAIN, "JM in the AM and more · New York",
                    "https://nsn.streamguys1.com/nsnstream"),
            s("kolplay", "Kol Barama Music (Kol Play)", MAIN, "קול פליי · Israel",
                    "https://cdn.cybercdn.live/Kol_Barama/Music/icecast.audio"),
            s("kolbarama", "Kol Barama 92.1 FM", MAIN, "קול ברמה · music and talk · Israel",
                    "http://kb.cdnwz.net/kol_barama"),
            s("kolchai", "Kol Chai 93 FM", MAIN, "קול חי · music and talk · Israel",
                    "https://media2.93fm.co.il/live-new"),
            s("chabad", "Chabad.org Jewish Music", MAIN, null,
                    "https://stream.radio.co/sdfd68a101/listen"),
            s("jms", "Jewish Music Stream", MAIN, null,
                    "https://stream.jewishmusicstream.com:8000/",
                    "http://stream2.jewishmusicstream.com:10000/stream"),
            s("breslev", "Radio Breslev", MAIN, "רדיו ברסלב · Israel",
                    "https://stream.radiobreslev.co.il/live"),

            kcm("14", "ווקאלי", KCM_STYLES),
            kcm("10", "נעימות", KCM_STYLES),
            kcm("05", "בטעם של פעם", KCM_STYLES),
            kcm("35", "הפלייליסט", KCM_STYLES),
            kcm("04", "ים תיכוני", KCM_STYLES),
            kcm("19", "קומזיץ", KCM_STYLES),
            kcm("53", "אידיש", KCM_STYLES),
            kcm("28", "מוזיקה אלקטרונית", KCM_STYLES),
            kcm("08", "על הפארנצע'ס", KCM_STYLES),
            kcm("09", "770", KCM_STYLES),
            kcm("12", "חזנות", KCM_STYLES),
            kcm("03", "ישראלי אלטרנטיבי", KCM_STYLES),
            kcm("59", "שנות התש״מ", KCM_STYLES),
            kcm("22", "english classics", KCM_STYLES),
            kcm("60", "שנות התש״נ", KCM_STYLES),
            kcm("52", "הדואטים הגדולים", KCM_STYLES),
            kcm("20", "צעד תימני", KCM_STYLES),
            kcm("13", "פיוטים", KCM_STYLES),
            kcm("06", "רק ילדים", KCM_STYLES),
            kcm("76", "מזרחית של פעם", KCM_STYLES),
            kcm("50", "שירת התורה", KCM_STYLES),
            kcm("118", "שירי ירושלים", KCM_STYLES),
            kcm("117", "חסידיש רוטבלט", KCM_STYLES),
            kcm("120", "רחל אמנו", KCM_STYLES),
            kcm("665", "שרים רפואה", KCM_STYLES),
            kcm("17", "תענוג לשבת", KCM_STYLES),
            kcm("47", "שעת כושר", KCM_MOODS),
            kcm("18", "בדרך לרשב״י", KCM_MOODS),
            kcm("02", "נכנסים לקצב", KCM_MOODS),
            kcm("69", "שירים שילדים אוהבים", KCM_MOODS),
            kcm("40", "עם הקפה של הבוקר", KCM_MOODS),
            kcm("25", "לרקוד בחתונה", KCM_MOODS),
            kcm("27", "מנגינה של תקווה", KCM_MOODS),
            kcm("42", "להתרגש", KCM_MOODS),
            kcm("77", "עם הצ'ולנט בליל שישי", KCM_MOODS),
            kcm("46", "צועדים לשמחה", KCM_MOODS),
            kcm("11", "בין הערביים", KCM_MOODS),
            kcm("80", "הלב בוכה", KCM_MOODS),
            kcm("49", "מתחת לחופה", KCM_MOODS),
            kcm("79", "סעודה שלישית", KCM_MOODS),
            kcm("34", "הופעות", KCM_MOODS),
            kcm("41", "תודה לאבא", KCM_MOODS),
            kcm("107", "פלייליסט השמחות של פריגת", KCM_MOODS),
            kcm("48", "בדרך לכותל", KCM_MOODS),
            kcm("78", "להתכונן לשבת באווירה מזרחית", KCM_MOODS),
            kcm("58", "נפתלי קמפה", KCM_SINGERS),
            kcm("16", "מרדכי בן דוד", KCM_SINGERS),
            kcm("39", "ישי ריבו", KCM_SINGERS),
            kcm("15", "אברהם פריד", KCM_SINGERS),
            kcm("30", "שוואקי", KCM_SINGERS),
            kcm("63", "בני פרידמן", KCM_SINGERS),
            kcm("67", "שמילי אונגר", KCM_SINGERS),
            kcm("32", "בעלז", KCM_SINGERS),
            kcm("54", "ברוך לוין", KCM_SINGERS),
            kcm("26", "חיים ישראל", KCM_SINGERS),
            kcm("68", "מיכאל שניצלער", KCM_SINGERS),
            kcm("73", "משה גולדמן", KCM_SINGERS),
            kcm("31", "מיאמי", KCM_SINGERS),
            kcm("62", "בערי וועבר", KCM_SINGERS),
            kcm("66", "שלומי גרטנר", KCM_SINGERS),
            kcm("65", "מרדכי שפירא", KCM_SINGERS),
            kcm("82", "רבי אלתר", KCM_SINGERS),
            kcm("21", "גרין", KCM_SINGERS),
            kcm("33", "ליפא שמלצער", KCM_SINGERS),
            kcm("61", "גד אלבז", KCM_SINGERS),
            kcm("85", "שאבעס שוק", KCM_SINGERS),
            kcm("64", "אוהד מושקוביץ", KCM_SINGERS),
            kcm("07", "קרליבך", KCM_SINGERS),
            kcm("29", "משה לאופר", KCM_SINGERS),
            kcm("75", "אהרן רזאל", KCM_SINGERS),
            kcm("23", "חיים בנט", KCM_SINGERS),
            kcm("72", "שלמה כהן", KCM_SINGERS),
            kcm("51", "האסק", KCM_SINGERS),
            kcm("74", "אייבי רוטנברג", KCM_SINGERS),
            kcm("70", "איציק אשל", KCM_SINGERS),
            kcm("55", "דדי גראוכר", KCM_SINGERS),
            kcm("56", "מיכאל שטרייכר", KCM_SINGERS),
            kcm("57", "מנדי וואלד", KCM_SINGERS),
            kcm("999", "אברימי רוט", KCM_SINGERS),
            kcm("115", "מנדי ג'רופי", KCM_SINGERS),
            kcm("116", "יידל ורדיגר", KCM_SINGERS),
            kcm("113", "ממתק לשבת", KCM_SINGERS)
    ));

    public static Station byId(String id) {
        if (id == null) return null;
        for (Station s : ALL) if (s.id.equals(id)) return s;
        return null;
    }

    private Stations() {}
}
