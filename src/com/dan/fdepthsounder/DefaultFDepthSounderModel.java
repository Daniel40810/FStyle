package com.dan.fdepthsounder;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Mutable Standard-Implementierung von {@link FDepthSounderModel}.
 *
 * <p>{@link #getScale()} wird lazy berechnet und bei jeder Daten&auml;nderung
 * verworfen; dabei bekommt jede Spur ihren Status neu abgeleitet. Alle
 * mutierenden Methoden feuern {@link FDepthSounderModel#PROP_DATA}.</p>
 *
 * @author com.dan
 */
public class DefaultFDepthSounderModel implements FDepthSounderModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FSoundingTrack> tracks = new ArrayList<FSoundingTrack>();

    private String valueUnit;
    private boolean scaleValid;
    private double scale;
    private double headroom = 1.15;

    /** Leeres Model &mdash; JavaBean-tauglicher No-Arg-Konstruktor. */
    public DefaultFDepthSounderModel() { }

    public DefaultFDepthSounderModel(Collection<FSoundingTrack> initial) {
        if (initial != null) {
            tracks.addAll(initial);
        }
    }

    // ------------------------------------------------------------ Datenzugriff

    @Override
    public int getTrackCount() {
        return tracks.size();
    }

    @Override
    public FSoundingTrack getTrack(int index) {
        return tracks.get(index);
    }

    public List<FSoundingTrack> getTracks() {
        return Collections.unmodifiableList(tracks);
    }

    @Override
    public double getScale() {
        ensureScale();
        return scale;
    }

    @Override
    public String getValueUnit() {
        return valueUnit;
    }

    public void setValueUnit(String unit) {
        this.valueUnit = unit;
        fireDataChanged();
    }

    public double getHeadroom() { return headroom; }

    /**
     * Luft &uuml;ber dem gr&ouml;&szlig;ten Messwert, als Faktor.
     *
     * <p>Ohne diesen Zuschlag ber&uuml;hrte die h&ouml;chste Spitze im Datensatz exakt die
     * Wasseroberfl&auml;che &mdash; und zwar <i>immer</i>, weil sie den Ma&szlig;stab selbst
     * setzt. "Grundber&uuml;hrung" w&auml;re damit kein Befund mehr, sondern eine
     * Eigenschaft der Skalierung. Mit 15&nbsp;% Luft bleibt oben Platz, und ein
     * Anstoßen an die Oberfl&auml;che bedeutet wieder etwas.</p>
     */
    public void setHeadroom(double factor) {
        this.headroom = Math.max(1.0, factor);
        fireDataChanged();
    }

    /** Alle vorkommenden Kategorien in Einf&uuml;gereihenfolge. */
    public Set<String> getCategories() {
        Set<String> out = new LinkedHashSet<String>();
        for (int i = 0; i < tracks.size(); i++) {
            String c = tracks.get(i).getCategory();
            if (c != null && !c.isEmpty()) {
                out.add(c);
            }
        }
        return out;
    }

    /** Die vorderste Spur oder {@code null}. */
    public FSoundingTrack current() {
        return tracks.isEmpty() ? null : tracks.get(0);
    }

    /** Anzahl Spuren mit dem angegebenen Zustand. */
    public int countWithStatus(FTrackStatus status) {
        ensureScale();
        int n = 0;
        for (int i = 0; i < tracks.size(); i++) {
            if (tracks.get(i).getStatus() == status) {
                n++;
            }
        }
        return n;
    }

    /** Schlechtester Zustand &uuml;ber alle Spuren. */
    public FTrackStatus worstStatus() {
        ensureScale();
        FTrackStatus worst = FTrackStatus.CLEAR;
        for (int i = 0; i < tracks.size(); i++) {
            FTrackStatus s = tracks.get(i).getStatus();
            if (s.getSeverity() > worst.getSeverity()) {
                worst = s;
            }
        }
        return worst;
    }

    // ------------------------------------------------------------ Mutation

    public DefaultFDepthSounderModel add(FSoundingTrack track) {
        if (track != null) {
            tracks.add(track);
            fireDataChanged();
        }
        return this;
    }

    /** Legt eine leere Spur an und liefert sie zur&uuml;ck. */
    public FSoundingTrack addTrack(String name) {
        FSoundingTrack t = new FSoundingTrack(name);
        tracks.add(t);
        fireDataChanged();
        return t;
    }

    public DefaultFDepthSounderModel addAll(Collection<FSoundingTrack> list) {
        if (list != null && !list.isEmpty()) {
            tracks.addAll(list);
            fireDataChanged();
        }
        return this;
    }

    public void remove(int index) {
        tracks.remove(index);
        fireDataChanged();
    }

    public void clear() {
        if (!tracks.isEmpty()) {
            tracks.clear();
            fireDataChanged();
        }
    }

    /**
     * Erzeugt eine plausible Beispielspur.
     *
     * <p>Die Grundlast folgt einer langsamen Welle mit Rauschen, die Spitzen
     * treten in Gruppen auf &mdash; so verh&auml;lt sich echte Last, und nur so pr&uuml;ft
     * man, ob die Darstellung auch dann noch lesbar ist, wenn die Daten nicht
     * gef&auml;llig sind.</p>
     *
     * @param name     Name der Spur
     * @param count    Anzahl Lotungen
     * @param baseMean mittlere Grundlast
     * @param peakMean mittlere Spitze
     * @param seed     Zufallssaat
     */
    public FSoundingTrack addSyntheticTrack(String name, int count,
                                            double baseMean, double peakMean, long seed) {
        FSoundingTrack t = new FSoundingTrack(name);
        Random rnd = new Random(seed);
        double phase = rnd.nextDouble() * Math.PI * 2;
        int burst = 0;
        for (int i = 0; i < Math.max(2, count); i++) {
            double w = Math.sin(phase + i * 0.22) * 0.28 + Math.sin(phase * 1.7 + i * 0.07) * 0.16;
            double base = baseMean * (1d + w) * (0.9 + rnd.nextDouble() * 0.2);
            if (burst > 0) {
                burst--;
            } else if (rnd.nextDouble() < 0.18) {
                burst = 1 + rnd.nextInt(3);
            }
            double peak = (burst > 0)
                    ? peakMean * (0.8 + rnd.nextDouble() * 1.4)
                    : peakMean * rnd.nextDouble() * 0.35;
            t.add(new FSounding(Math.max(0, base), Math.max(0, peak), label(i, count)));
        }
        tracks.add(t);
        fireDataChanged();
        return t;
    }

    /** Stundenmarken r&uuml;ckw&auml;rts vom Jetzt: die letzte Lotung ist "jetzt". */
    private static String label(int i, int count) {
        int hoursAgo = count - 1 - i;
        return (hoursAgo == 0) ? "jetzt" : ("-" + hoursAgo + " h");
    }

    /**
     * Meldet eine Daten&auml;nderung. Muss aufgerufen werden, wenn eine bereits
     * eingef&uuml;gte Spur von au&szlig;en mutiert wurde &mdash; etwa nach
     * {@link FSoundingTrack#push}.
     */
    public void fireDataChanged() {
        scaleValid = false;
        pcs.firePropertyChange(PROP_DATA, null, tracks.size());
    }

    // ------------------------------------------------------------ Listener

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    // ---------------------------------------------------------------- intern

    private void ensureScale() {
        if (scaleValid) {
            return;
        }
        double m = 0;
        for (int i = 0; i < tracks.size(); i++) {
            double t = tracks.get(i).maxTotal();
            if (t > m) {
                m = t;
            }
        }
        scale = (m < 1e-9) ? 1d : m * headroom;
        for (int i = 0; i < tracks.size(); i++) {
            tracks.get(i).deriveStatus(scale);
        }
        scaleValid = true;
    }
}
