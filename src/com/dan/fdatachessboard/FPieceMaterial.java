package com.dan.fdatachessboard;

import com.dan.fstyle.FColors;
import com.dan.rayphong.PhongMaterial;

import java.awt.Color;

/**
 * Materialklasse einer Schachfigur — die <b>dritte Datendimension</b> des
 * {@link FDataChessboard}. Zeile und Spalte kodieren zwei Dimensionen, die Figurenhöhe
 * den Wert, das Material eine zusätzliche kategoriale Dimension (z. B. Signifikanz,
 * Datenqualität, Cluster-Zugehörigkeit).
 *
 * <p>Jede Konstante baut über {@link #build(Color)} ein passendes {@link PhongMaterial}
 * für den Software-Rasterizer aus {@code com.dan.rayphong}:</p>
 * <ul>
 *   <li>{@link #MATTE} — hoher Diffusanteil, praktisch kein Glanzpunkt (Gips/Ton).</li>
 *   <li>{@link #GLOSSY} — enger, heller Glanzpunkt (lackiert).</li>
 *   <li>{@link #GLASS} — aufgehellter Körper, breiter Rim, Fresnel-Reflexion
 *       (prozeduraler Himmel-Fallback im {@code PhongShader}).</li>
 * </ul>
 *
 * @author com.dan
 */
public enum FPieceMaterial {

    /** Matt: Wert zählt, kein Glanz — ruhigster Eindruck. */
    MATTE("Matt"),

    /** Glänzend: lackierter Look, klarer Glanzpunkt. */
    GLOSSY("Glänzend"),

    /** Gläsern: heller, halbtransparent wirkender Körper mit Fresnel-Kante. */
    GLASS("Gläsern");

    private final String displayName;

    FPieceMaterial(String displayName) {
        this.displayName = displayName;
    }

    /** Anzeigename für Legende und Tooltip. */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Baut das Rendermaterial für diese Klasse aus der Wertfarbe.
     *
     * @param base Grundfarbe aus der Farbrampe, nie {@code null}
     */
    public PhongMaterial build(Color base) {
        switch (this) {
            case GLOSSY:
                return new PhongMaterial(base, Color.WHITE, 0.12f, 0.62f, 0.85f, 110f);
            case GLASS:
                return new PhongMaterial(
                        FColors.lighten(base, 0.38f), Color.WHITE,
                        0.24f, 0.30f, 1.0f, 190f,
                        null, null, null, 1f,
                        null, 0.45f, 0.06f);
            case MATTE:
            default:
                return new PhongMaterial(base, Color.WHITE, 0.20f, 0.88f, 0.06f, 6f);
        }
    }

    /**
     * Variante desselben Materials für die hervorgehobene (gehoverte oder selektierte) Figur:
     * aufgehellt und mit kräftigerem Glanz, damit sie sich ohne Farbwechsel abhebt.
     *
     * @param base Grundfarbe aus der Farbrampe
     * @param amount Hervorhebungsstärke 0..1
     */
    public PhongMaterial buildHighlighted(Color base, float amount) {
        float a = Math.max(0f, Math.min(1f, amount));
        Color lifted = FColors.lighten(base, 0.30f * a);
        switch (this) {
            case GLOSSY:
                return new PhongMaterial(lifted, Color.WHITE, 0.12f + 0.18f * a, 0.62f, 0.95f, 140f);
            case GLASS:
                return new PhongMaterial(
                        FColors.lighten(lifted, 0.30f), Color.WHITE,
                        0.24f + 0.20f * a, 0.30f, 1.0f, 220f,
                        null, null, null, 1f,
                        null, 0.55f, 0.08f);
            case MATTE:
            default:
                return new PhongMaterial(lifted, Color.WHITE, 0.20f + 0.22f * a, 0.88f, 0.20f, 18f);
        }
    }
}
