package com.dan.fmolecule;

/**
 * Anordnung der Atome einer Schale um den Kern.
 *
 * <p>Der Layout-Typ liefert zu jedem Atom-Index den Winkel (Radiant, 0 = rechts,
 * im Uhrzeigersinn wachsend wegen Bildschirmkoordinaten) und einen Radius-Faktor.
 * Er kennt keine Pixel &mdash; der konkrete Radius steckt in
 * {@link FMoleculeMenu#setRadius(int)}.</p>
 *
 * <pre>
 * RING     alle 360&deg;, gleichmaessig verteilt  (freistehendes Radialmenue)
 * ARC      Faecher ueber 180&deg;                 (Menue an einer Kante)
 * QUARTER  Faecher ueber 90&deg;                  (Menue in einer Ecke)
 * SPIRAL   1,25 Umlaeufe mit wachsendem Radius   (viele Punkte, verspielt)
 * </pre>
 *
 * @author com.dan
 */
public enum FShellLayout {

    RING("Ring (360\u00b0)", Math.PI * 2.0, false),
    ARC("Fächer (180\u00b0)", Math.PI, false),
    QUARTER("Ecke (90\u00b0)", Math.PI / 2.0, false),
    SPIRAL("Spirale", Math.PI * 2.5, true);

    private final String displayName;
    private final double sweep;
    private final boolean spiral;

    FShellLayout(String displayName, double sweep, boolean spiral) {
        this.displayName = displayName;
        this.sweep = sweep;
        this.spiral = spiral;
    }

    /** Anzeigename, direkt in einer FComboBox verwendbar. */
    public String getDisplayName() {
        return displayName;
    }

    /** Gesamter ueberstrichener Winkel in Radiant. */
    public double getSweep() {
        return sweep;
    }

    /** {@code true}, wenn der Radius mit dem Index waechst. */
    public boolean isSpiral() {
        return spiral;
    }

    /**
     * Winkel des Atoms relativ zum Startwinkel.
     *
     * @param index Atom-Index (0-basiert)
     * @param count Gesamtzahl der Atome der Schale (&gt;= 1)
     * @return Winkel in Radiant
     */
    public double angle(int index, int count) {
        if (count <= 1) {
            return this == RING ? 0.0 : sweep * 0.5;
        }
        if (this == RING) {
            // Voller Kreis: kein doppelt belegter Platz am Nahtpunkt.
            return sweep * index / (double) count;
        }
        return sweep * index / (double) (count - 1);
    }

    /**
     * Radius-Faktor des Atoms. Fuer alle Layouts ausser {@link #SPIRAL} immer 1,0.
     *
     * @param index Atom-Index (0-basiert)
     * @param count Gesamtzahl der Atome der Schale (&gt;= 1)
     * @return Faktor im Bereich 0,55 .. 1,0
     */
    public double radiusFactor(int index, int count) {
        if (!spiral || count <= 1) {
            return 1.0;
        }
        double t = index / (double) (count - 1);
        return 0.55 + 0.45 * t;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
