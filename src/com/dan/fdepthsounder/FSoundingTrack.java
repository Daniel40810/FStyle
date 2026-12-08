package com.dan.fdepthsounder;

import java.awt.Color;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * <b>FSoundingTrack</b> &mdash; eine Messspur: der komplette Lotstreifen einer
 * Reihe, von der &auml;ltesten zur j&uuml;ngsten Lotung.
 *
 * <p>Mehrere Spuren stehen im {@link FDepthSounder} hintereinander gestaffelt,
 * die vorderste zuerst. Was dahinter liegt, entscheidet der Aufrufer: der
 * gestrige Verlauf derselben Kennzahl, oder eine Nachbarreihe. Beides ist
 * dieselbe Geometrie &mdash; und beides beantwortet dieselbe Frage, n&auml;mlich ob der
 * Grund fr&uuml;her tiefer lag.</p>
 *
 * <p>Der {@link #getStatus()} wird nicht gespeichert, sondern aus den Daten
 * abgeleitet ({@link #deriveStatus(double)}): aus dem geringsten freien Wasser
 * &uuml;ber dem Grund. Ein Status, den man von Hand setzen kann, w&auml;re bei einer
 * Zeitreihe die erste Angabe, die veraltet.</p>
 *
 * @author com.dan
 */
public class FSoundingTrack implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private String category;
    private Color color;
    private final List<FSounding> soundings = new ArrayList<FSounding>();

    private transient FTrackStatus status = FTrackStatus.CLEAR;
    private transient float minClearance = 1f;

    public FSoundingTrack() { }

    public FSoundingTrack(String name) {
        this.name = name;
    }

    public FSoundingTrack(String name, Collection<FSounding> initial) {
        this(name);
        if (initial != null) {
            soundings.addAll(initial);
        }
    }

    // ------------------------------------------------------------ Daten

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }

    public void setCategory(String category) { this.category = category; }

    public Color getColor() { return color; }

    /** &Uuml;berschreibt die aus der Staffelung abgeleitete Farbe. */
    public void setColor(Color color) { this.color = color; }

    public int getSoundingCount() { return soundings.size(); }

    public FSounding getSounding(int index) { return soundings.get(index); }

    public List<FSounding> getSoundings() { return Collections.unmodifiableList(soundings); }

    public FSoundingTrack add(FSounding s) {
        if (s != null) {
            soundings.add(s);
        }
        return this;
    }

    /** Kurzweg f&uuml;r Grundlast und Spitze. */
    public FSoundingTrack add(double baseline, double peak) {
        return add(new FSounding(baseline, peak));
    }

    /** Kurzweg mit Zeitmarke. */
    public FSoundingTrack add(double baseline, double peak, String label) {
        return add(new FSounding(baseline, peak, label));
    }

    public FSoundingTrack addAll(Collection<FSounding> list) {
        if (list != null) {
            soundings.addAll(list);
        }
        return this;
    }

    public void clear() {
        soundings.clear();
    }

    /**
     * H&auml;ngt eine Lotung hinten an und wirft vorne die &auml;lteste heraus, sobald
     * {@code capacity} &uuml;berschritten ist.
     *
     * <p>Das laufende Band eines echten Echolots. F&uuml;r ein Wallboard die einzig
     * sinnvolle Betriebsart: Der Streifen bleibt gleich lang, und was
     * herausl&auml;uft, ist alt genug, um vergessen zu werden.</p>
     */
    public void push(FSounding s, int capacity) {
        if (s == null) {
            return;
        }
        soundings.add(s);
        int cap = Math.max(2, capacity);
        while (soundings.size() > cap) {
            soundings.remove(0);
        }
    }

    // ------------------------------------------------------------ Ableitungen

    /** Gr&ouml;&szlig;te Gesamtlast dieser Spur. */
    public double maxTotal() {
        double m = 0;
        for (int i = 0; i < soundings.size(); i++) {
            double t = soundings.get(i).total();
            if (t > m) {
                m = t;
            }
        }
        return m;
    }

    /** Mittlere Grundlast dieser Spur. */
    public double averageBaseline() {
        if (soundings.isEmpty()) {
            return 0d;
        }
        double s = 0;
        for (int i = 0; i < soundings.size(); i++) {
            s += soundings.get(i).getBaseline();
        }
        return s / soundings.size();
    }

    /**
     * Rechnet Status und geringstes freies Wasser gegen den Bezugswert des
     * gesamten Datensatzes neu.
     *
     * @param scale gr&ouml;&szlig;te Gesamtlast &uuml;ber alle Spuren
     */
    public void deriveStatus(double scale) {
        double sc = (scale < 1e-9) ? 1d : scale;
        float worst = 1f;
        for (int i = 0; i < soundings.size(); i++) {
            float free = (float) (1d - soundings.get(i).total() / sc);
            if (free < worst) {
                worst = free;
            }
        }
        this.minClearance = worst < 0f ? 0f : worst;
        this.status = FTrackStatus.fromClearance(this.minClearance);
    }

    /** Zustand der Spur; g&uuml;ltig nach {@link #deriveStatus(double)}. */
    public FTrackStatus getStatus() {
        return status == null ? FTrackStatus.CLEAR : status;
    }

    /** Kleinstes freies Wasser &uuml;ber dem Grund, 0..1. */
    public float getMinClearance() { return minClearance; }

    /** Name oder ein Ersatzname, nie {@code null}. */
    public String displayName() {
        return (name == null || name.isEmpty()) ? "Spur" : name;
    }

    @Override
    public String toString() {
        return displayName() + " (" + soundings.size() + " Lotungen)";
    }
}
