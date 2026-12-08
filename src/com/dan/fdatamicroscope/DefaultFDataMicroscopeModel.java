package com.dan.fdatamicroscope;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Standardimplementierung von {@link FDataMicroscopeModel} auf Basis einer
 * {@link ArrayList}.
 *
 * <p>Kategorien werden in Reihenfolge ihres ersten Auftretens registriert —
 * damit bleibt die Farbzuordnung stabil, auch wenn Zellen einer Kategorie
 * spaeter wieder verschwinden. {@link #resetCategories()} raeumt auf.</p>
 *
 * <p>Alle mutierenden Methoden feuern {@link #PROP_DATA}, sofern nicht per
 * {@link #setAdjusting(boolean)} ein Stapel-Update laeuft.</p>
 *
 * @author com.dan
 */
public class DefaultFDataMicroscopeModel implements FDataMicroscopeModel, Serializable {

    private static final long serialVersionUID = 1L;

    private final List<FCell> cells = new ArrayList<FCell>();
    private final List<String> categories = new ArrayList<String>();
    private final transient PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final Random random = new Random(20240808L);

    private String valueUnit;
    private boolean adjusting;
    private boolean pendingChange;

    /** Feste Grenzen der Groessenrampe; {@code NaN} = automatisch aus den Daten. */
    private double fixedMin = Double.NaN;
    private double fixedMax = Double.NaN;

    public DefaultFDataMicroscopeModel() {
    }

    public DefaultFDataMicroscopeModel(Collection<FCell> initial) {
        if (initial != null) {
            for (FCell c : initial) {
                addCellSilently(c);
            }
        }
    }

    // ================================================================== Lesen

    @Override
    public int getCellCount() {
        return cells.size();
    }

    @Override
    public FCell getCell(int index) {
        return cells.get(index);
    }

    /** Unveraenderliche Sicht auf alle Zellen. */
    public List<FCell> getCells() {
        return Collections.unmodifiableList(cells);
    }

    @Override
    public double getMinValue() {
        if (!Double.isNaN(fixedMin)) {
            return fixedMin;
        }
        if (cells.isEmpty()) {
            return 0d;
        }
        double min = Double.POSITIVE_INFINITY;
        for (int i = 0; i < cells.size(); i++) {
            min = Math.min(min, cells.get(i).getValue());
        }
        return min;
    }

    @Override
    public double getMaxValue() {
        if (!Double.isNaN(fixedMax)) {
            return fixedMax;
        }
        if (cells.isEmpty()) {
            return 1d;
        }
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < cells.size(); i++) {
            max = Math.max(max, cells.get(i).getValue());
        }
        return max;
    }

    /** Feste Untergrenze der Groessenrampe; {@code Double.NaN} = automatisch. */
    public void setFixedMinValue(double v) {
        this.fixedMin = v;
        fireDataChanged();
    }

    /** Feste Obergrenze der Groessenrampe; {@code Double.NaN} = automatisch. */
    public void setFixedMaxValue(double v) {
        this.fixedMax = v;
        fireDataChanged();
    }

    @Override
    public String getValueUnit() {
        return valueUnit;
    }

    public void setValueUnit(String valueUnit) {
        this.valueUnit = valueUnit;
        fireDataChanged();
    }

    @Override
    public int getCategoryCount() {
        return categories.size();
    }

    @Override
    public String getCategory(int index) {
        return categories.get(index);
    }

    @Override
    public int indexOfCategory(String category) {
        return (category == null) ? -1 : categories.indexOf(category);
    }

    /** Unveraenderliche Sicht auf die registrierten Kategorien. */
    public List<String> getCategories() {
        return Collections.unmodifiableList(categories);
    }

    /**
     * Registriert Kategorien vorab in der gewuenschten Reihenfolge — nuetzlich,
     * wenn die Farbzuordnung unabhaengig von der Einfuegereihenfolge sein soll.
     */
    public void registerCategories(String... names) {
        if (names == null) {
            return;
        }
        for (String n : names) {
            if (n != null && !categories.contains(n)) {
                categories.add(n);
            }
        }
        fireDataChanged();
    }

    /** Entfernt alle Kategorien, die von keiner Zelle mehr verwendet werden. */
    public void resetCategories() {
        List<String> used = new ArrayList<String>();
        for (int i = 0; i < cells.size(); i++) {
            String c = cells.get(i).getCategory();
            if (c != null && !used.contains(c)) {
                used.add(c);
            }
        }
        categories.retainAll(used);
        fireDataChanged();
    }

    // ============================================================== Schreiben

    public void addCell(FCell cell) {
        addCellSilently(cell);
        fireDataChanged();
    }

    public void addCells(Collection<FCell> newCells) {
        if (newCells == null || newCells.isEmpty()) {
            return;
        }
        for (FCell c : newCells) {
            addCellSilently(c);
        }
        fireDataChanged();
    }

    /**
     * Legt eine Zelle mit zufaelliger, gleichverteilter Position in der Schale
     * an und haengt sie ein.
     *
     * @return die erzeugte Zelle
     */
    public FCell addRandomCell(double value, String category, FCellStatus status) {
        // Wurzel-Ziehung, damit die Flaechendichte gleichmaessig ist und sich
        // die Zellen nicht in der Schalenmitte ballen.
        double r = 0.92d * Math.sqrt(random.nextDouble());
        double a = random.nextDouble() * Math.PI * 2d;
        FCell cell = new FCell(r * Math.cos(a), r * Math.sin(a),
                random.nextDouble() * 2d - 1d, value, category, status, null);
        addCell(cell);
        return cell;
    }

    /**
     * Mitose: erzeugt eine Tochterzelle direkt neben {@code parent}, mit
     * halbiertem Messwert bei beiden Zellen (Masseerhaltung) und Status
     * {@link FCellStatus#DIVIDING} fuer die Tochter.
     *
     * <p>Die Komponente erkennt die neue Zelle und spielt automatisch die
     * Teilungsanimation ab.</p>
     *
     * @return die Tochterzelle oder {@code null}, wenn {@code parent} unbekannt ist
     */
    public FCell divide(FCell parent) {
        if (parent == null || !cells.contains(parent)) {
            return null;
        }
        double a = random.nextDouble() * Math.PI * 2d;
        double step = 0.06d;
        FCell daughter = new FCell(
                parent.getDishX() + Math.cos(a) * step,
                parent.getDishY() + Math.sin(a) * step,
                parent.getDepth(),
                parent.getValue() * 0.5d,
                parent.getCategory(),
                FCellStatus.DIVIDING,
                parent.getLabel());
        daughter.setColor(parent.getColor());
        daughter.setUserObject(parent.getUserObject());
        parent.setValue(parent.getValue() * 0.5d);
        addCell(daughter);
        return daughter;
    }

    /** Mitose der Zelle an Position {@code index}. */
    public FCell divide(int index) {
        return divide(cells.get(index));
    }

    public boolean removeCell(FCell cell) {
        boolean removed = cells.remove(cell);
        if (removed) {
            fireDataChanged();
        }
        return removed;
    }

    public FCell removeCell(int index) {
        FCell removed = cells.remove(index);
        fireDataChanged();
        return removed;
    }

    /**
     * Ersetzt den kompletten Bestand. Zellen, die auch in {@code newCells}
     * vorkommen (Objektidentitaet), loesen keine Teilungsanimation aus.
     */
    public void setCells(Collection<FCell> newCells) {
        cells.clear();
        if (newCells != null) {
            for (FCell c : newCells) {
                addCellSilently(c);
            }
        }
        fireDataChanged();
    }

    public void clear() {
        cells.clear();
        fireDataChanged();
    }

    /**
     * Sammelt mehrere Aenderungen zu einem einzigen Ereignis. Beim Beenden
     * ({@code false}) wird genau dann gefeuert, wenn zwischenzeitlich etwas
     * passiert ist.
     */
    public void setAdjusting(boolean adjusting) {
        if (this.adjusting == adjusting) {
            return;
        }
        this.adjusting = adjusting;
        if (!adjusting && pendingChange) {
            pendingChange = false;
            pcs.firePropertyChange(PROP_DATA, null, this);
        }
    }

    public boolean isAdjusting() {
        return adjusting;
    }

    /** Meldet Datenaenderungen — auch nach direkter Mutation einer {@link FCell}. */
    public void fireDataChanged() {
        if (adjusting) {
            pendingChange = true;
            return;
        }
        pcs.firePropertyChange(PROP_DATA, null, this);
    }

    private void addCellSilently(FCell cell) {
        if (cell == null) {
            return;
        }
        cells.add(cell);
        String c = cell.getCategory();
        if (c != null && !c.isEmpty() && !categories.contains(c)) {
            categories.add(c);
        }
    }

    // =============================================================== Listener

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
