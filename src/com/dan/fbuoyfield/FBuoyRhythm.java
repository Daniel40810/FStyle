package com.dan.fbuoyfield;

/**
 * <b>FBuoyRhythm</b> &mdash; Blinkkennung des Bojenlichts, angelehnt an die
 * Seezeichen-Kennungen der IALA.
 *
 * <p>In der Komponente transportiert der Rhythmus den <i>Status</i> einer Boje:
 * ein ruhiges Dauerlicht heißt "alles in Ordnung", ein schnelles Funkelfeuer
 * signalisiert Dringlichkeit, ein dunkles Licht eine ausgefallene Station. Die
 * Kennung ist dadurch schon aus der Entfernung ablesbar, ganz ohne Beschriftung
 * &mdash; genau wie auf See.</p>
 *
 * <p>Jeder Rhythmus beschreibt eine Periode in Sekunden und darin die Intervalle,
 * in denen das Licht brennt. {@link #intensityAt(float, float)} liefert daraus
 * einen weich auf- und abgeblendeten Helligkeitswert &mdash; hartes Ein/Aus
 * wirkt bei 60&nbsp;fps unruhig und flimmert bei kleinen Lichtpunkten.</p>
 *
 * @author com.dan
 */
public enum FBuoyRhythm {

    /** Dunkel — Station ausgefallen oder abgeschaltet. */
    OFF("Dunkel", 1f, new float[] { }),

    /** Festfeuer, brennt ununterbrochen — Normalbetrieb. */
    STEADY("Festfeuer", 1f, new float[] { 0f, 1f }),

    /** Gleichtaktfeuer: gleich lange Hell- und Dunkelphasen — Betrieb mit Hinweis. */
    ISO("Gleichtakt", 2f, new float[] { 0f, 1f }),

    /** Blinkfeuer: ein kurzer Blitz alle drei Sekunden — Beobachtung empfohlen. */
    FLASH("Blitz", 3f, new float[] { 0f, 0.55f }),

    /** Funkelfeuer: schnelle Folge kurzer Blitze — Warnung. */
    QUICK("Funkel", 0.8f, new float[] { 0f, 0.28f }),

    /** Gruppenblitz (2) — Störung. */
    GROUP2("Gruppe (2)", 5f, new float[] { 0f, 0.4f, 0.9f, 1.3f }),

    /** Gruppenblitz (3) — Alarm. */
    GROUP3("Gruppe (3)", 6f, new float[] { 0f, 0.35f, 0.8f, 1.15f, 1.6f, 1.95f });

    /** Weiche Flankenlänge in Sekunden — verhindert Flimmern kleiner Lichtpunkte. */
    private static final float EDGE = 0.09f;

    private final String displayName;
    private final float period;
    private final float[] intervals; // Paare (an, aus) in Sekunden ab Periodenbeginn

    FBuoyRhythm(String displayName, float period, float[] intervals) {
        this.displayName = displayName;
        this.period = period;
        this.intervals = intervals;
    }

    /** Klartextname für Tooltips und Legenden. */
    public String getDisplayName() {
        return displayName;
    }

    /** Dauer einer vollständigen Kennung in Sekunden. */
    public float getPeriod() {
        return period;
    }

    /**
     * Helligkeit des Lichts zum Zeitpunkt {@code seconds}, 0 (dunkel) bis 1 (voll).
     *
     * @param seconds     laufende Zeit in Sekunden
     * @param phaseOffset individueller Versatz in Sekunden, damit benachbarte
     *                    Bojen nicht im Gleichtakt blitzen
     */
    public float intensityAt(float seconds, float phaseOffset) {
        if (intervals.length == 0) {
            return 0f;
        }
        if (this == STEADY) {
            return 1f;
        }
        float t = (seconds + phaseOffset) % period;
        if (t < 0) {
            t += period;
        }

        float best = 0f;
        for (int i = 0; i + 1 < intervals.length; i += 2) {
            float on = intervals[i];
            float off = intervals[i + 1];
            // Anstieg vor "on", Abfall nach "off" — beide über EDGE Sekunden.
            float v;
            if (t < on - EDGE || t > off + EDGE) {
                v = 0f;
            } else if (t < on) {
                v = (t - (on - EDGE)) / EDGE;
            } else if (t <= off) {
                v = 1f;
            } else {
                v = 1f - (t - off) / EDGE;
            }
            if (v > best) {
                best = v;
            }
        }
        return best < 0f ? 0f : (best > 1f ? 1f : best);
    }
}
