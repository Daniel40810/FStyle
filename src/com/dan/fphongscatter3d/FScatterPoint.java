package com.dan.fphongscatter3d;

/**
 * Ein einzelner Datenpunkt des {@link FPhongScatter3D}.
 *
 * <p>Ein Punkt trägt <b>fünf</b> Datendimensionen:</p>
 * <ul>
 *   <li>{@code x}, {@code y} — Position auf der Bodenebene</li>
 *   <li>{@code z} — Höhe über der Bodenebene (die Achse, die der Bodenschatten sichtbar macht)</li>
 *   <li>{@code size} — Rohwert für den Kugelradius</li>
 *   <li>{@code colorValue} — Rohwert für die Einfärbung über die {@link FColorScale}</li>
 * </ul>
 *
 * <p>Die Klasse ist unveränderlich (immutable) — das Model tauscht Punkte aus, statt sie zu
 * mutieren. Damit kann der Renderer eine Punktliste gefahrlos über mehrere Frames halten.</p>
 *
 * @author com.dan
 */
public final class FScatterPoint {

    private final double x;
    private final double y;
    private final double z;
    private final double size;
    private final double colorValue;
    private final String label;
    private final Object userObject;

    /** Minimalvariante: nur Position. Größe und Farbe leiten sich aus {@code z} ab. */
    public FScatterPoint(double x, double y, double z) {
        this(x, y, z, z, z, null, null);
    }

    /** Position + Größe + Farbwert, ohne Beschriftung. */
    public FScatterPoint(double x, double y, double z, double size, double colorValue) {
        this(x, y, z, size, colorValue, null, null);
    }

    /** Position + Größe + Farbwert + Beschriftung fürs Hover-Popup. */
    public FScatterPoint(double x, double y, double z, double size, double colorValue, String label) {
        this(x, y, z, size, colorValue, label, null);
    }

    /** Vollständiger Konstruktor inklusive frei wählbarem Nutzdatenobjekt. */
    public FScatterPoint(double x, double y, double z, double size, double colorValue,
                         String label, Object userObject) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.size = size;
        this.colorValue = colorValue;
        this.label = label;
        this.userObject = userObject;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /** Höhenachse — die Dimension, die der Bodenschatten visuell kodiert. */
    public double getZ() {
        return z;
    }

    public double getSize() {
        return size;
    }

    public double getColorValue() {
        return colorValue;
    }

    /** Beschriftung fürs Hover-Popup, darf {@code null} sein. */
    public String getLabel() {
        return label;
    }

    /** Beliebiges Anwendungsobjekt (Zeile, DTO, Primärschlüssel &hellip;), darf {@code null} sein. */
    public Object getUserObject() {
        return userObject;
    }

    /** Kopie mit geänderter Beschriftung. */
    public FScatterPoint withLabel(String newLabel) {
        return new FScatterPoint(x, y, z, size, colorValue, newLabel, userObject);
    }

    /** Kopie mit geändertem Nutzdatenobjekt. */
    public FScatterPoint withUserObject(Object newUserObject) {
        return new FScatterPoint(x, y, z, size, colorValue, label, newUserObject);
    }

    @Override
    public String toString() {
        return "FScatterPoint[" + x + ", " + y + ", " + z
                + ", size=" + size + ", color=" + colorValue
                + (label != null ? ", \"" + label + "\"" : "") + "]";
    }
}
