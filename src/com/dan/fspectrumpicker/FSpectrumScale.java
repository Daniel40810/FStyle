package com.dan.fspectrumpicker;

/**
 * Der dargestellte Wellenlängenbereich der {@link FSpectrumPicker}-Skala.
 *
 * <p>Legt fest, welcher Ausschnitt des Spektrums auf die Breite des
 * Spektralbalkens abgebildet wird. {@link #CUSTOM} überlässt die Grenzen den
 * Properties {@code customMin}/{@code customMax} der Komponente &mdash; nützlich,
 * wenn die Einträge gar keine echten Wellenlängen tragen, sondern nur
 * gleichmäßig verteilt werden sollen.</p>
 *
 * @author com.dan
 */
public enum FSpectrumScale {

    /** Sichtbares Licht, 380&ndash;750&nbsp;nm. */
    VISIBLE("Sichtbar", 380.0, 750.0),

    /** UV bis sichtbar, 200&ndash;780&nbsp;nm. */
    UV_VIS("UV/VIS", 200.0, 780.0),

    /** Nahes Infrarot, 700&ndash;1400&nbsp;nm. */
    NEAR_IR("NIR", 700.0, 1400.0),

    /** Voller Messbereich eines typischen Spektrometers, 200&ndash;2500&nbsp;nm. */
    FULL("Voll", 200.0, 2500.0),

    /** Freie Grenzen aus den Komponenten-Properties. */
    CUSTOM("Eigen", 0.0, 1.0);

    private final String label;
    private final double min;
    private final double max;

    FSpectrumScale(String label, double min, double max) {
        this.label = label;
        this.min = min;
        this.max = max;
    }

    /** Kurzbezeichnung für Anzeigen und Legenden. */
    public String getLabel() { return label; }

    /** Untere Bereichsgrenze in nm (bei {@link #CUSTOM} bedeutungslos). */
    public double getMin() { return min; }

    /** Obere Bereichsgrenze in nm (bei {@link #CUSTOM} bedeutungslos). */
    public double getMax() { return max; }

    /** Spannweite in nm. */
    public double getSpan() { return max - min; }

    @Override
    public String toString() { return label; }
}
