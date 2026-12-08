package com.dan.freactionchamber;

import java.awt.Color;

/**
 * Kategorie einer Reagenzglas-Probe. Die Kategorie bestimmt die <b>Farbe</b> der Flüssigkeit
 * (die Höhe kommt aus dem Datenwert) sowie die Glüh-/Glanzfarbe, mit der das Glas von innen
 * angeleuchtet wird.
 *
 * <p>Die Farbwerte folgen der ReagenzglasBar-Palette: unten die dunkle, gesättigte Variante,
 * oben die helle Oberflächenfarbe — der vertikale Gradient entsteht dadurch von selbst, weil
 * der Phong-Shader die Basisfarbe je nach Höhe unterschiedlich stark ausleuchtet.</p>
 *
 * <p>Java 8 kompatibel.</p>
 */
public enum FTubeCategory {

    /** Neutral / Referenzprobe — Türkis über Weinrot (Standard-Look der Bibliothek). */
    NEUTRAL("Neutral", new Color(0x00B5AD), new Color(0x8B0024)),
    /** Säure — warmes Orange über tiefem Weinrot. */
    ACID("Säure", new Color(0xFF8C00), new Color(0x6B0018)),
    /** Base / Lauge — Blaugrün über Tiefblau. */
    BASE("Lauge", new Color(0x3FC1FF), new Color(0x0A2E5C)),
    /** Lösungsmittel — helles Grün über Dunkelgrün. */
    SOLVENT("Lösungsmittel", new Color(0x00CC66), new Color(0x004422)),
    /** Katalysator — Violett über Tiefviolett. */
    CATALYST("Katalysator", new Color(0x9933FF), new Color(0x220055)),
    /** Giftig / Gefahrstoff — Giftgrün über Olivschwarz. */
    TOXIC("Giftstoff", new Color(0xC6FF00), new Color(0x2C3300)),
    /** Inert / leer — mattes Grau, bewusst unauffällig. */
    INERT("Inert", new Color(0x9FB0BF), new Color(0x2A343D));

    private final String displayName;
    private final Color liquidTop;
    private final Color liquidBottom;

    FTubeCategory(String displayName, Color liquidTop, Color liquidBottom) {
        this.displayName = displayName;
        this.liquidTop = liquidTop;
        this.liquidBottom = liquidBottom;
    }

    /** Anzeigename für Legende und Tooltip. */
    public String getDisplayName() {
        return displayName;
    }

    /** Helle Oberflächenfarbe der Flüssigkeit. */
    public Color getLiquidTop() {
        return liquidTop;
    }

    /** Dunkle Bodenfarbe der Flüssigkeit. */
    public Color getLiquidBottom() {
        return liquidBottom;
    }

    /**
     * Mischfarbe für das Phong-Basismaterial: der Rasterizer kennt keinen Vertex-Gradient,
     * deshalb wird die Flüssigkeit mit einer gemittelten Basisfarbe gerendert und der
     * Höhen-Gradient über den {@link com.dan.rayphong.PhongShader} und die Punktlichter erzeugt.
     *
     * @param t 0 = Bodenfarbe, 1 = Oberflächenfarbe
     */
    public Color blended(float t) {
        float c = Math.max(0f, Math.min(1f, t));
        int r = Math.round(liquidBottom.getRed() + (liquidTop.getRed() - liquidBottom.getRed()) * c);
        int g = Math.round(liquidBottom.getGreen() + (liquidTop.getGreen() - liquidBottom.getGreen()) * c);
        int b = Math.round(liquidBottom.getBlue() + (liquidTop.getBlue() - liquidBottom.getBlue()) * c);
        return new Color(r, g, b);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
