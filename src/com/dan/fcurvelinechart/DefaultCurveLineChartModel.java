package com.dan.fcurvelinechart;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.EventListenerList;

/**
 * Veraenderbare Standard-Implementierung von {@link FCurveLineChartModel}.
 *
 * <p>Kategorien und Serien werden ueber die {@code set*}/{@code add*}-Methoden
 * gepflegt; jede Mutation feuert automatisch einen {@link ChangeEvent}, sodass
 * ein gebundener {@link FCurveLineChart} sich selbst aktualisiert.</p>
 *
 * <pre>{@code
 * DefaultCurveLineChartModel m = new DefaultCurveLineChartModel();
 * m.setCategories("Jan", "Feb", "Mar", "Apr");
 * m.addSeries("Umsatz", new double[]{500, 600, 200, 480});
 * chart.setModel(m);
 * }</pre>
 *
 * <p>Neu hinzugefuegten Serien ohne explizite Farben wird automatisch ein
 * Gradient-Paar aus der ReagenzglasBar-Palette zugewiesen (Tuerkis, Weinrot,
 * Orange, Lila, Gruen, ...).</p>
 */
public class DefaultCurveLineChartModel implements FCurveLineChartModel {

    /** Automatisch vergebene Gradient-Paare (start, end) in Zuweisungsreihenfolge. */
    private static final Color[][] AUTO_PALETTE = {
        {new Color(0x00B5AD), new Color(0x00E0D2)}, // Tuerkis
        {new Color(0x8B0024), new Color(0xD81E4A)}, // Weinrot
        {new Color(0xFF8C00), new Color(0xFFC04D)}, // Orange
        {new Color(0x9933FF), new Color(0xC28BFF)}, // Lila
        {new Color(0x00CC66), new Color(0x5BE39B)}, // Gruen
        {new Color(0x0099F7), new Color(0x66C4FF)}, // Blau
    };

    private final List<String> categories = new ArrayList<String>();
    private final List<FCurveSeries> seriesList = new ArrayList<FCurveSeries>();
    private final EventListenerList listeners = new EventListenerList();

    public DefaultCurveLineChartModel() {
    }

    // --- Kategorien -----------------------------------------------------

    public void setCategories(String... cats) {
        setCategories(cats == null ? null : Arrays.asList(cats));
    }

    public void setCategories(List<String> cats) {
        categories.clear();
        if (cats != null) {
            categories.addAll(cats);
        }
        fireChange();
    }

    @Override
    public List<String> getCategories() {
        return Collections.unmodifiableList(categories);
    }

    // --- Serien ---------------------------------------------------------

    /** Fuegt eine Serie mit Auto-Farbe hinzu und gibt sie zurueck. */
    public FCurveSeries addSeries(String name, double[] values) {
        Color[] pal = AUTO_PALETTE[seriesList.size() % AUTO_PALETTE.length];
        FCurveSeries s = new FCurveSeries(name, values, pal[0], pal[1]);
        addSeries(s);
        return s;
    }

    /** Fuegt eine Serie mit explizitem Gradient hinzu und gibt sie zurueck. */
    public FCurveSeries addSeries(String name, double[] values, Color colorStart, Color colorEnd) {
        FCurveSeries s = new FCurveSeries(name, values, colorStart, colorEnd);
        addSeries(s);
        return s;
    }

    public void addSeries(FCurveSeries series) {
        if (series != null) {
            seriesList.add(series);
            fireChange();
        }
    }

    public void removeSeries(int index) {
        if (index >= 0 && index < seriesList.size()) {
            seriesList.remove(index);
            fireChange();
        }
    }

    @Override
    public List<FCurveSeries> getSeriesList() {
        return Collections.unmodifiableList(seriesList);
    }

    /** Loescht Kategorien und Serien. */
    public void clear() {
        categories.clear();
        seriesList.clear();
        fireChange();
    }

    /**
     * Stoesst manuell einen Change an &ndash; aufzurufen, wenn eine bereits
     * eingefuegte {@link FCurveSeries} nachtraeglich direkt veraendert wurde.
     */
    public void fireChanged() {
        fireChange();
    }

    // --- Listener -------------------------------------------------------

    @Override
    public void addChangeListener(ChangeListener listener) {
        listeners.add(ChangeListener.class, listener);
    }

    @Override
    public void removeChangeListener(ChangeListener listener) {
        listeners.remove(ChangeListener.class, listener);
    }

    protected void fireChange() {
        ChangeEvent evt = new ChangeEvent(this);
        ChangeListener[] ls = listeners.getListeners(ChangeListener.class);
        for (int i = ls.length - 1; i >= 0; i--) {
            ls[i].stateChanged(evt);
        }
    }
}
