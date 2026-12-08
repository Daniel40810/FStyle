package com.dan.fbeaconcoast;

/**
 * <b>FBeaconRhythm</b> &mdash; die Kennung eines Leuchtfeuers.
 *
 * <p>An einer echten K&uuml;ste tragen alle Feuer dasselbe wei&szlig;e Licht; unterschieden
 * werden sie ausschlie&szlig;lich &uuml;ber ihren <i>Rhythmus</i>. Ein Seefahrer erkennt
 * "Blitz alle 5 Sekunden" auch dann, wenn Farbe, Entfernung und Wetter nichts
 * mehr hergeben. Genau diese Eigenschaft wird hier &uuml;bernommen: Die Kennung
 * tr&auml;gt <b>keine Kennzahl</b>, sie ist die Identit&auml;t des Systems.</p>
 *
 * <p>Das ist der Grund, sie nicht an Daten zu binden, so verlockend das w&auml;re.
 * W&uuml;rde der Rhythmus mit einem Messwert schwanken, verl&ouml;re man genau das, was
 * ihn brauchbar macht &mdash; die Wiedererkennung &uuml;ber Tage hinweg. Auslastung
 * und Durchsatz stecken deshalb in Drehzahl und Strahl, nicht hier.</p>
 *
 * <p>Die Muster folgen den Bezeichnungen der Seekarte: {@code Fl} Blitzfeuer,
 * {@code Fl(2)} Gruppenblitz, {@code Iso} Gleichtaktfeuer, {@code Q} Funkelfeuer,
 * {@code F} Festfeuer.</p>
 *
 * @author com.dan
 */
public enum FBeaconRhythm {

    /** Festfeuer (F) &mdash; brennt gleichm&auml;&szlig;ig durch. */
    STEADY("F", 1f, new float[] { }),

    /** Blitzfeuer (Fl) &mdash; ein kurzer Blitz alle 5 Sekunden. */
    FLASH("Fl", 5.0f, new float[] { 0.0f, 0.55f }),

    /** Gruppenblitz (Fl 2) &mdash; zwei Blitze, dann Pause. */
    GROUP2("Fl(2)", 6.0f, new float[] { 0.0f, 0.45f, 1.1f, 1.55f }),

    /** Gruppenblitz (Fl 3) &mdash; drei Blitze, dann lange Pause. */
    GROUP3("Fl(3)", 9.0f, new float[] { 0.0f, 0.4f, 1.0f, 1.4f, 2.0f, 2.4f }),

    /** Gleichtaktfeuer (Iso) &mdash; hell und dunkel gleich lang. */
    ISO("Iso", 4.0f, new float[] { 0.0f, 2.0f }),

    /** Funkelfeuer (Q) &mdash; schnelles, gleichm&auml;&szlig;iges Funkeln. */
    QUICK("Q", 1.0f, new float[] { 0.0f, 0.35f }),

    /** Erloschen &mdash; kein Licht. */
    OFF("aus", 1f, null);

    private final String chart;
    private final float periodSeconds;
    /** Paare aus Ein- und Ausschaltzeitpunkt innerhalb der Periode; leer = Dauerlicht. */
    private final float[] marks;

    FBeaconRhythm(String chart, float periodSeconds, float[] marks) {
        this.chart = chart;
        this.periodSeconds = periodSeconds;
        this.marks = marks;
    }

    /** K&uuml;rzel wie in der Seekarte, z.&nbsp;B. {@code Fl(2)}. */
    public String getChartSymbol() {
        return chart;
    }

    /** Dauer einer vollen Kennung in Sekunden. */
    public float getPeriodSeconds() {
        return periodSeconds;
    }

    /**
     * Helligkeit dieser Kennung zum Zeitpunkt {@code t}, 0..1.
     *
     * <p>Die Flanken sind bewusst weich statt rechteckig: Eine reale Optik hat
     * Tr&auml;gheit, und ein hart geschalteter Blitz wirkt am Bildschirm wie ein
     * Bildfehler. Der Anstieg ist dabei k&uuml;rzer als der Abfall &mdash; ein Feuer
     * z&uuml;ndet schneller, als es ausgl&uuml;ht.</p>
     *
     * @param timeSeconds fortlaufende Zeit
     * @param phase       Versatz, damit nicht alle Feuer gleichzeitig blitzen
     */
    public float intensityAt(float timeSeconds, float phase) {
        if (this == OFF) {
            return 0f;
        }
        if (marks == null || marks.length == 0) {
            return 1f;
        }
        float t = (timeSeconds + phase) % periodSeconds;
        if (t < 0) {
            t += periodSeconds;
        }
        float best = 0f;
        for (int i = 0; i + 1 < marks.length; i += 2) {
            float on = marks[i];
            float off = marks[i + 1];
            float span = off - on;
            if (span <= 0f) {
                continue;
            }
            float rise = Math.min(0.12f, span * 0.3f);
            float fall = Math.min(0.34f, span * 0.7f);
            float v;
            if (t < on - fall || t > off + fall) {
                v = 0f;
            } else if (t < on) {
                v = 0f;
            } else if (t < on + rise) {
                v = (t - on) / rise;
            } else if (t <= off) {
                v = 1f;
            } else {
                v = 1f - (t - off) / fall;
            }
            if (v > best) {
                best = v;
            }
        }
        return best < 0f ? 0f : (best > 1f ? 1f : best);
    }

    /**
     * Tolerante Umwandlung aus einem Datenbankwert; unbekannte Eingaben ergeben
     * {@link #FLASH}, das gebr&auml;uchlichste Muster.
     */
    public static FBeaconRhythm parse(String raw) {
        if (raw == null) {
            return FLASH;
        }
        String s = raw.trim().toUpperCase();
        for (FBeaconRhythm r : values()) {
            if (r.name().equals(s)) {
                return r;
            }
        }
        return FLASH;
    }

    @Override
    public String toString() {
        return chart;
    }
}
