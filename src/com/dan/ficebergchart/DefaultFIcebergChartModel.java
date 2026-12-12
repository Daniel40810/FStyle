package com.dan.ficebergchart;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Mutable Standard-Implementierung von {@link FIcebergChartModel}.
 *
 * <p>Die Bezugsgr&ouml;&szlig;e {@link #getMaxTotal()} wird lazy berechnet und bei jeder
 * Daten&auml;nderung verworfen. Alle mutierenden Methoden feuern
 * {@link FIcebergChartModel#PROP_DATA}.</p>
 *
 * <p>{@link #layoutRing(float)} und {@link #layoutScatter(float, long)} verteilen
 * die Eisberge auf der Wasserfl&auml;che, wenn keine fachlichen Koordinaten
 * vorliegen. Das ist der Normalfall: Ein Posten hat selten eine geografische
 * Position, aber die K&ouml;rper d&uuml;rfen sich nicht durchdringen.</p>
 *
 * @author com.dan
 */
public class DefaultFIcebergChartModel implements FIcebergChartModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final List<FIceberg> bergs = new ArrayList<FIceberg>();

    private String valueUnit;
    private boolean maxValid;
    private double maxTotal;
    private double referenceTotal;

    /** Leeres Model &mdash; JavaBean-tauglicher No-Arg-Konstruktor. */
    public DefaultFIcebergChartModel() { }

    public DefaultFIcebergChartModel(Collection<FIceberg> initial) {
        if (initial != null) {
            bergs.addAll(initial);
        }
    }

    // ------------------------------------------------------------ Datenzugriff

    @Override
    public int getIcebergCount() {
        return bergs.size();
    }

    @Override
    public FIceberg getIceberg(int index) {
        return bergs.get(index);
    }

    /** Unver&auml;nderliche Sicht auf alle Eisberge. */
    public List<FIceberg> getIcebergs() {
        return Collections.unmodifiableList(bergs);
    }

    @Override
    public double getMaxTotal() {
        ensureMax();
        return maxTotal;
    }

    /**
     * Ein Bezugswert für die Größe der Eisberge: Der größte Berg steht für den
     * größeren aus diesem Wert und dem größten Eintrag. Mehrere Diagramme mit
     * demselben Bezug zeigen gleiche Werte gleich groß. 0 hebt ihn auf.
     */
    public void setReferenceTotal(double reference) {
        this.referenceTotal = Math.max(0, reference);
        maxValid = false;
        fireDataChanged();
    }

    public double getReferenceTotal() {
        return referenceTotal;
    }

    @Override
    public String getValueUnit() {
        return valueUnit;
    }

    public void setValueUnit(String valueUnit) {
        this.valueUnit = valueUnit;
        fireDataChanged();
    }

    /** Alle vorkommenden Kategorien in Einf&uuml;gereihenfolge (stabile Farbzuordnung). */
    public Set<String> getCategories() {
        Set<String> out = new LinkedHashSet<String>();
        for (int i = 0; i < bergs.size(); i++) {
            String c = bergs.get(i).getCategory();
            if (c != null && !c.isEmpty()) {
                out.add(c);
            }
        }
        return out;
    }

    /** Summe aller sichtbaren Anteile. */
    public double sumVisible() {
        double s = 0;
        for (int i = 0; i < bergs.size(); i++) {
            s += bergs.get(i).getVisibleValue();
        }
        return s;
    }

    /** Summe aller verborgenen Anteile. */
    public double sumHidden() {
        double s = 0;
        for (int i = 0; i < bergs.size(); i++) {
            s += bergs.get(i).getHiddenValue();
        }
        return s;
    }

    // ------------------------------------------------------------ Mutation

    public DefaultFIcebergChartModel add(FIceberg berg) {
        if (berg != null) {
            bergs.add(berg);
            fireDataChanged();
        }
        return this;
    }

    /** Kurzweg f&uuml;r Label und Wertepaar; Position kommt aus einem der Layouts. */
    public DefaultFIcebergChartModel add(String label, double visible, double hidden) {
        return add(new FIceberg(label, visible, hidden));
    }

    /** Kurzweg inklusive Kategorie und Status. */
    public DefaultFIcebergChartModel add(String label, String category,
                                          double visible, double hidden, FIcebergStatus status) {
        FIceberg b = new FIceberg(label, visible, hidden);
        b.setCategory(category);
        b.setStatus(status);
        return add(b);
    }

    public DefaultFIcebergChartModel addAll(Collection<FIceberg> list) {
        if (list != null && !list.isEmpty()) {
            bergs.addAll(list);
            fireDataChanged();
        }
        return this;
    }

    public void remove(int index) {
        bergs.remove(index);
        fireDataChanged();
    }

    public void clear() {
        if (!bergs.isEmpty()) {
            bergs.clear();
            fireDataChanged();
        }
    }

    /**
     * Verteilt alle Eisberge gleichm&auml;&szlig;ig auf einem Kreis um den Ursprung.
     *
     * <p>Bei wenigen Posten die ruhigste Anordnung: gleiche Abst&auml;nde, keine
     * Verdeckung, und beim Drehen der Kamera kommt jeder K&ouml;rper einmal nach
     * vorn. Der Radius w&auml;chst leicht mit der Anzahl mit, damit gr&ouml;&szlig;ere
     * Datens&auml;tze nicht enger stehen.</p>
     */
    public DefaultFIcebergChartModel layoutRing(float radius) {
        int n = bergs.size();
        if (n == 0) {
            return this;
        }
        float r = (n <= 1) ? 0f : radius * (float) Math.min(1.6, 0.55 + n * 0.09);
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            FIceberg b = bergs.get(i);
            b.setX((float) (Math.cos(a) * r));
            b.setZ((float) (Math.sin(a) * r));
            b.setHeadingDegrees((float) Math.toDegrees(a) + 40f);
        }
        fireDataChanged();
        return this;
    }

    /**
     * Streut die Eisberge deterministisch &uuml;ber ein quadratisches Feld und h&auml;lt
     * dabei einen Mindestabstand ein (einfaches Verwerfungsverfahren mit
     * begrenzten Versuchen &mdash; genug f&uuml;r die &uuml;bliche Gr&ouml;&szlig;enordnung von ein
     * paar Dutzend Posten).
     */
    public DefaultFIcebergChartModel layoutScatter(float extent, long seed) {
        int n = bergs.size();
        if (n == 0) {
            return this;
        }
        java.util.Random rnd = new java.util.Random(seed);
        float minDist = extent * 1.6f / (float) Math.sqrt(n + 1.0);
        float[] xs = new float[n];
        float[] zs = new float[n];

        for (int i = 0; i < n; i++) {
            float bx = 0, bz = 0;
            float bestScore = -1f;
            for (int attempt = 0; attempt < 24; attempt++) {
                float cx = (rnd.nextFloat() * 2f - 1f) * extent;
                float cz = (rnd.nextFloat() * 2f - 1f) * extent;
                float nearest = Float.MAX_VALUE;
                for (int k = 0; k < i; k++) {
                    float dx = cx - xs[k];
                    float dz = cz - zs[k];
                    float d = (float) Math.sqrt(dx * dx + dz * dz);
                    if (d < nearest) {
                        nearest = d;
                    }
                }
                if (i == 0) {
                    nearest = Float.MAX_VALUE;
                }
                if (nearest > bestScore) {
                    bestScore = nearest;
                    bx = cx;
                    bz = cz;
                }
                if (nearest >= minDist) {
                    break;
                }
            }
            xs[i] = bx;
            zs[i] = bz;
            FIceberg b = bergs.get(i);
            b.setX(bx);
            b.setZ(bz);
            b.setHeadingDegrees(rnd.nextFloat() * 360f);
        }
        fireDataChanged();
        return this;
    }

    /**
     * Meldet eine Daten&auml;nderung. Muss aufgerufen werden, wenn ein bereits
     * eingef&uuml;gter {@link FIceberg} von au&szlig;en mutiert wurde.
     */
    public void fireDataChanged() {
        maxValid = false;
        pcs.firePropertyChange(PROP_DATA, null, bergs.size());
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

    private void ensureMax() {
        if (maxValid) {
            return;
        }
        double m = referenceTotal;
        for (int i = 0; i < bergs.size(); i++) {
            double t = bergs.get(i).total();
            if (t > m) {
                m = t;
            }
        }
        maxTotal = (m < 1e-9) ? 1d : m;
        maxValid = true;
    }
}
