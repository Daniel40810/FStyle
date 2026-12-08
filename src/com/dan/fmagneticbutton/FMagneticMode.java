package com.dan.fmagneticbutton;

/**
 * Verhalten des Kraftfelds, das der Cursor auf die Hülle eines
 * {@link FMagneticButton} ausübt.
 *
 * <p>Das Feld wirkt immer entlang der <b>Außennormalen</b> der Kontrollpunkte:
 * Punkte, deren Normale zum Cursor zeigt, werden nach außen gedrückt, Punkte
 * auf der abgewandten Seite nach innen gezogen. Dadurch <i>lehnt</i> sich die
 * Kapsel zum Cursor, statt nur zu wachsen.</p>
 *
 * @author com.dan
 */
public enum FMagneticMode {

    /** Die Hülle greift nach dem Cursor &mdash; der klassische Magnet-Look. */
    ATTRACT("Anziehen"),

    /** Die Hülle weicht dem Cursor aus &mdash; scheu, spielerisch, gut für "Nein"-Buttons. */
    REPEL("Abstoßen"),

    /** Kein Cursor-Feld: die Hülle wackelt nur auf Klicks und Tropfen (Wackelpudding). */
    JELLY("Wackelpudding");

    private final String displayName;

    FMagneticMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** Vorzeichen des Feldes: {@code +1} anziehend, {@code -1} abstoßend, {@code 0} aus. */
    public double sign() {
        switch (this) {
            case ATTRACT: return 1.0;
            case REPEL:   return -1.0;
            default:      return 0.0;
        }
    }
}
