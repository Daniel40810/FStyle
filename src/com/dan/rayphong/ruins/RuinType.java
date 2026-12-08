package com.dan.rayphong.ruins;

import java.awt.Color;

/**
 * <b>RuinType</b> — Bauwerkstyp-Enum f&uuml;r den prozeduralen Ruinenstadt-Generator.
 *
 * <p>Das erste <em>architektonische</em> statt organische RayPhong-Biom:
 * w&auml;hrend alle bisherigen Formationen (Kristall, Kliff, Insel, D&uuml;ne, ...)
 * letztlich ein verformter Rotationsk&ouml;rper &uuml;ber {@link
 * com.dan.rayphong.TerrainFactory#lofted} sind, entstehen Ruinen aus
 * <em>zusammengesetzten Grundk&ouml;rpern</em> — S&auml;ulenschaft, Kapitell, Sturz,
 * Stufenblock — &auml;hnlich wie {@link com.dan.rayphong.forest.TreeMesh} einen
 * Baum aus Stamm und Krone zusammensetzt, nur mit eckigen statt runden
 * Bauteilen. Siehe {@link RuinMesh} f&uuml;r den Zusammenbau.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>COLUMN</b> — hohe, kannelierte S&auml;ule mit Kapitell, fast intakt</li>
 *   <li><b>COLUMN_STUMP</b> — kurzer, abgebrochener S&auml;ulenstumpf</li>
 *   <li><b>WALL_FRAGMENT</b> — Mauerst&uuml;ck mit zerklüfteter Bruchkante oben</li>
 *   <li><b>ARCHWAY</b> — Torbogen aus zwei Pfeilern und einem Sturzbalken</li>
 *   <li><b>STEPPED_PLATFORM</b> — gestufter Tempelsockel</li>
 *   <li><b>FALLEN_BLOCKS</b> — Haufen eingest&uuml;rzter, verkippter Quader</li>
 * </ul>
 *
 * @author com.dan
 */
public enum RuinType {

    /**
     * S&auml;ule — hoch, kanneliert, mit Kapitell, weitgehend intakt.
     */
    COLUMN(
            9.0f, 0.75f,
            RuinShape.COLUMN_SHAPE,
            new Color(0xC4, 0xBC, 0xA8),   // Stein: verwittertes Kalkstein-Beige
            new Color(0x74, 0x6C, 0x5C),   // Schatten/Ritzen: dunkles Steingrau
            new Color(0x4C, 0x74, 0x38),   // Efeu: sattes Gr&uuml;n
            new Color(0x6C, 0x7C, 0x50),   // Moos: gelbgr&uuml;n
            0.35f,
            0.18f, 0.66f, 0.16f, 28f),

    /**
     * S&auml;ulenstumpf — kurz, abgebrochen, stark &uuml;berwuchert.
     */
    COLUMN_STUMP(
            2.6f, 0.80f,
            RuinShape.STUMP_SHAPE,
            new Color(0xB8, 0xB0, 0x9C),   // Stein: helles Beige
            new Color(0x68, 0x60, 0x52),   // Schatten: Braungrau
            new Color(0x3E, 0x68, 0x2E),   // Efeu: dunkleres Gr&uuml;n
            new Color(0x62, 0x74, 0x46),   // Moos: gelbgr&uuml;n
            0.75f,
            0.20f, 0.68f, 0.10f, 14f),

    /**
     * Mauerfragment — flaches Wandst&uuml;ck mit zerkl&uuml;fteter Bruchkante oben.
     */
    WALL_FRAGMENT(
            5.5f, 3.2f,
            RuinShape.WALL_SHAPE,
            new Color(0xB0, 0xA6, 0x92),   // Stein: warmes Sandbeige
            new Color(0x60, 0x58, 0x4A),   // Schatten: dunkles Braungrau
            new Color(0x46, 0x70, 0x34),   // Efeu: kr&auml;ftiges Gr&uuml;n
            new Color(0x66, 0x76, 0x48),   // Moos: gelbgr&uuml;n
            0.50f,
            0.19f, 0.68f, 0.10f, 12f),

    /**
     * Torbogen — zwei Pfeiler, verbunden durch einen Sturzbalken.
     */
    ARCHWAY(
            7.5f, 0.65f,
            RuinShape.ARCH_SHAPE,
            new Color(0xC8, 0xC0, 0xAC),   // Stein: helles Kalkstein-Beige
            new Color(0x78, 0x70, 0x60),   // Schatten: Steingrau
            new Color(0x48, 0x72, 0x36),   // Efeu: Gr&uuml;n
            new Color(0x6A, 0x7A, 0x4E),   // Moos: gelbgr&uuml;n
            0.28f,
            0.18f, 0.66f, 0.14f, 24f),

    /**
     * Stufensockel — gestufter Tempelunterbau mit kleinem Aufbau oben.
     */
    STEPPED_PLATFORM(
            4.0f, 6.5f,
            RuinShape.PLATFORM_SHAPE,
            new Color(0xBC, 0xB2, 0x9C),   // Stein: Sandbeige
            new Color(0x64, 0x5C, 0x4C),   // Schatten: Braungrau
            new Color(0x40, 0x6C, 0x30),   // Efeu: Gr&uuml;n
            new Color(0x70, 0x80, 0x4E),   // Moos: gelbgr&uuml;n, deckt breite Fl&auml;chen
            0.20f,
            0.20f, 0.70f, 0.08f, 10f),

    /**
     * Trümmerhaufen — mehrere eingest&uuml;rzte, verkippte Quader.
     */
    FALLEN_BLOCKS(
            2.2f, 3.6f,
            RuinShape.RUBBLE_SHAPE,
            new Color(0xA8, 0x9E, 0x8A),   // Stein: staubiges Beige
            new Color(0x58, 0x50, 0x42),   // Schatten: dunkles Braun
            new Color(0x3A, 0x64, 0x2C),   // Efeu: dunkleres Gr&uuml;n
            new Color(0x64, 0x72, 0x46),   // Moos: gelbgr&uuml;n
            0.55f,
            0.20f, 0.70f, 0.08f, 10f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten. */
    public final float height;

    /**
     * Basisbreite bzw. -radius in Welt-Einheiten — bei S&auml;ulen der
     * Schaftradius, bei W&auml;nden die halbe Wandst&auml;rke, bei Sockeln/Trümmern
     * die grobe Ausdehnung am Boden.
     */
    public final float baseWidth;

    /** Bauform — steuert den Zusammenbau in {@link RuinMesh}. */
    public final RuinShape ruinShape;

    /** Steinfarbe (unbewachsene Fl&auml;chen). */
    public final Color stoneColor;

    /** Schatten-/Ritzenfarbe (Fugen, Bruchkanten, Aussparungen). */
    public final Color shadowColor;

    /** Efeufarbe (kletternder Bewuchs von unten nach oben). */
    public final Color vineColor;

    /** Moosfarbe (fleckiger Bewuchs auf flachen, waagerechten Fl&auml;chen). */
    public final Color mossColor;

    /**
     * Bewuchsgrad (0–1). Bestimmt, wie hoch der Efeu an der Formation
     * hochklettert — 1 bedeutet vollst&auml;ndig &uuml;berwuchert.
     */
    public final float vineCoverage;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Bauform der Ruinenformation.
     * <ul>
     *   <li>{@code COLUMN_SHAPE} — hohe, kannelierte S&auml;ule mit Kapitell</li>
     *   <li>{@code STUMP_SHAPE} — kurzer, abgebrochener S&auml;ulenstumpf</li>
     *   <li>{@code WALL_SHAPE} — flaches Mauerst&uuml;ck mit Bruchkante</li>
     *   <li>{@code ARCH_SHAPE} — zwei Pfeiler + Sturzbalken</li>
     *   <li>{@code PLATFORM_SHAPE} — gestufter Sockel</li>
     *   <li>{@code RUBBLE_SHAPE} — Haufen verkippter Quader</li>
     * </ul>
     */
    public enum RuinShape { COLUMN_SHAPE, STUMP_SHAPE, WALL_SHAPE, ARCH_SHAPE, PLATFORM_SHAPE, RUBBLE_SHAPE }

    // ---------------------------------------------------------------- Konstruktor

    RuinType(float height, float baseWidth, RuinShape ruinShape,
             Color stoneColor, Color shadowColor, Color vineColor, Color mossColor,
             float vineCoverage,
             float ambientK, float diffuseK, float specularK, float shininess) {
        this.height        = height;
        this.baseWidth      = baseWidth;
        this.ruinShape      = ruinShape;
        this.stoneColor     = stoneColor;
        this.shadowColor    = shadowColor;
        this.vineColor      = vineColor;
        this.mossColor      = mossColor;
        this.vineCoverage   = vineCoverage;
        this.ambientK       = ambientK;
        this.diffuseK       = diffuseK;
        this.specularK      = specularK;
        this.shininess      = shininess;
    }
}
