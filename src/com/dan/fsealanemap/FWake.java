package com.dan.fsealanemap;

import com.dan.rayphong.Vec3;

/**
 * <b>FWake</b> &mdash; das Kielwasser eines Schiffs: der zur&uuml;ckgelegte Weg.
 *
 * <p>Ein Ringpuffer aus Weltpunkten mit Alter. Neue Punkte kommen nur dazu, wenn
 * das Schiff sich sp&uuml;rbar bewegt hat &mdash; nicht bei jedem Frame. Sonst bek&auml;me
 * ein langsames Schiff hunderte Punkte auf einem Meter und ein schnelles kaum
 * einen, und die Spur w&uuml;rde die Geschwindigkeit genau falsch herum abbilden.</p>
 *
 * <p><b>Was die Spur erz&auml;hlt:</b> woher etwas kam, und wie lange es dazu
 * gebraucht hat. Bei Stau sammeln sich die Spuren, weil viele Schiffe langsam
 * durch dieselbe Stelle kriechen und ihre Spuren dort lange stehen bleiben
 * &mdash; die Historie wird zur Aussage, ohne dass irgendwo eine Zahl steht.</p>
 *
 * <p>Die Alterung l&auml;uft in Sekunden und ist von der Bildrate unabh&auml;ngig. Das
 * ist wichtiger, als es klingt: Eine framebasierte Alterung w&uuml;rde die Spuren
 * auf einem schnellen Rechner k&uuml;rzer machen als auf einem langsamen &mdash; und
 * damit dieselben Daten verschieden darstellen.</p>
 *
 * @author com.dan
 */
public class FWake {

    private final Vec3[] points;
    private final float[] birth;
    private int head = -1;
    private int size;

    /**
     * Ab dem Wievielfachen des Mindestschritts ein Weiterr&uuml;cken als Sprung gilt.
     *
     * <p>Gro&szlig;z&uuml;gig gew&auml;hlt: Eine kurze Bildratenl&uuml;cke darf keine Spur
     * zerrei&szlig;en. Ein echter Sprung &mdash; Routenwechsel, Umlauf, Ausrei&szlig;er
     * &mdash; ist um Gr&ouml;&szlig;enordnungen gr&ouml;&szlig;er als das.</p>
     */
    private static final float JUMP_FACTOR = 12f;

    private float lifetime = 9f;
    private float minStep = 0.14f;

    public FWake(int capacity) {
        int c = Math.max(4, capacity);
        this.points = new Vec3[c];
        this.birth = new float[c];
    }

    public int capacity() { return points.length; }

    public int size() { return size; }

    public float getLifetime() { return lifetime; }

    /** Lebensdauer eines Spurpunkts in Sekunden. */
    public void setLifetime(float seconds) { this.lifetime = Math.max(0.2f, seconds); }

    public float getMinStep() { return minStep; }

    /** Mindestabstand zwischen zwei Spurpunkten in Weltkoordinaten. */
    public void setMinStep(float v) { this.minStep = Math.max(0.001f, v); }

    /**
     * Vermerkt eine Position. Liegt sie zu dicht an der letzten, passiert nichts
     * &mdash; die Spur folgt dem Weg, nicht der Zeit.
     *
     * @param now Zeitstempel in Sekunden
     * @return {@code true}, wenn ein Punkt hinzugekommen ist
     */
    public boolean record(Vec3 p, float now) {
        if (p == null) {
            return false;
        }
        if (head >= 0) {
            Vec3 last = points[head];
            float dx = p.x - last.x;
            float dz = p.z - last.z;
            float d2 = dx * dx + dz * dz;
            if (d2 < minStep * minStep) {
                return false;
            }
            // Sprung statt Fahrt: Das Schiff hat die Route gewechselt, ist ans
            // Ziel gesetzt worden oder die Meldung war ein Ausreisser. Wer den
            // Punkt einfach anhaengt, zieht einen kerzengeraden Balken quer
            // ueber die Karte -- und der sieht aus wie eine gefahrene Strecke,
            // obwohl niemand sie gefahren ist. Die Spur beginnt neu.
            float jump = minStep * JUMP_FACTOR;
            if (d2 > jump * jump) {
                clear();
            }
        }
        head = (head + 1) % points.length;
        points[head] = p;
        birth[head] = now;
        if (size < points.length) {
            size++;
        }
        return true;
    }

    /** Punkt {@code i} von hinten gez&auml;hlt: 0 ist der j&uuml;ngste. */
    public Vec3 point(int i) {
        if (i < 0 || i >= size) {
            return null;
        }
        int idx = head - i;
        while (idx < 0) {
            idx += points.length;
        }
        return points[idx];
    }

    /**
     * Verbleibende Frische von Punkt {@code i}, 1 = eben entstanden, 0 = verfallen.
     */
    public float freshness(int i, float now) {
        if (i < 0 || i >= size) {
            return 0f;
        }
        int idx = head - i;
        while (idx < 0) {
            idx += points.length;
        }
        float age = now - birth[idx];
        if (age <= 0f) {
            return 1f;
        }
        float f = 1f - age / lifetime;
        return f < 0f ? 0f : (f > 1f ? 1f : f);
    }

    /** Vergisst die gesamte Spur &mdash; etwa beim Wechsel der Route. */
    public void clear() {
        head = -1;
        size = 0;
    }
}
