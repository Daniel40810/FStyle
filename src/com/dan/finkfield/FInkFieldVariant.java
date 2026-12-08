package com.dan.finkfield;

import java.awt.Color;

/**
 * Tinten-Varianten fuer {@link FInkField} im <b>ReagenzglasBar-Glasstil</b>
 * der {@code com.dan}-Bibliothek.
 *
 * <p>Jede Variante liefert das Farbpaar, aus dem die Tinte gemischt wird:
 * {@code inkStart} laeuft von der Cursorposition nach links,
 * {@code inkEnd} nach rechts. In der Mitte &ndash; also am Caret &ndash;
 * treffen sich beide Farben.</p>
 *
 * <p>Enums sind palette-freundlich: NetBeans erzeugt daraus automatisch ein
 * Dropdown im Property-Sheet.</p>
 *
 * @author com.dan
 */
public enum FInkFieldVariant {

    /** Klassisch: Weinrot laeuft nach links, Tuerkis nach rechts. */
    LABORATORY("Laboratory", new Color(0x8B, 0x00, 0x24), new Color(0x00, 0xB5, 0xAD)),

    /** Reines Tuerkis in zwei Tiefen &ndash; ruhig, fuer Formulare mit vielen Feldern. */
    TEAL("Tuerkis", new Color(0x0A, 0x6E, 0x86), new Color(0x00, 0xD5, 0xC8)),

    /** Weinrot in zwei Tiefen &ndash; fuer betonte oder kritische Eingaben. */
    WINE("Weinrot", new Color(0x4D, 0x00, 0x10), new Color(0xC4, 0x1E, 0x46)),

    /** Violett &rarr; Indigo &ndash; fuer Sekundaerbereiche. */
    VIOLET("Violett", new Color(0x3B, 0x1E, 0x6E), new Color(0x9A, 0x6C, 0xFF)),

    /** Bernstein &rarr; Gold &ndash; fuer Hinweis-/Warnfelder. */
    AMBER("Bernstein", new Color(0x7A, 0x3E, 0x00), new Color(0xFF, 0xB3, 0x3C));

    private final String displayName;
    private final Color inkStart;
    private final Color inkEnd;

    FInkFieldVariant(String displayName, Color inkStart, Color inkEnd) {
        this.displayName = displayName;
        this.inkStart = inkStart;
        this.inkEnd = inkEnd;
    }

    /** Anzeigename fuer UI und Property-Sheet. */
    public String getDisplayName() { return displayName; }

    /** Farbe, die vom Caret aus nach links laeuft. */
    public Color getInkStart() { return inkStart; }

    /** Farbe, die vom Caret aus nach rechts laeuft. */
    public Color getInkEnd() { return inkEnd; }

    /** Farbe der Leuchtspur hinter dem Caret (helle Variante von {@link #getInkEnd()}). */
    public Color getTrailColor() {
        return new Color(
                Math.min(255, inkEnd.getRed() + 60),
                Math.min(255, inkEnd.getGreen() + 60),
                Math.min(255, inkEnd.getBlue() + 60));
    }

    @Override
    public String toString() { return displayName; }
}
