package com.dan.rayphong.weather;

import java.awt.Color;

/**
 * <b>FogParams</b> — Nebel-Konfiguration für {@link FogRenderer}.
 *
 * <p>Einfache, unveränderliche Datenklasse. Eine neue Instanz wird bei jedem
 * {@link WeatherType}-Wechsel angelegt.</p>
 *
 * <h3>Modell</h3>
 * <p>Exponentieller Nebel: {@code fogAmount = 1 − e^(−density × depth)}</p>
 * <p>Der Nebel-Anteil steigt von 0 (Kamera-nah) sanft auf 1 (fern).</p>
 *
 * @author com.dan
 */
public final class FogParams {

    /** Nebelfarbe (ARGB; Alpha wird ignoriert — Nebel ist immer opak). */
    public final Color  color;

    /**
     * Exponentieller Dichte-Koeffizient (m⁻¹).
     * <ul>
     *   <li>0.000 = kein Nebel</li>
     *   <li>0.005 = leichter Dunst</li>
     *   <li>0.015 = mäßiger Nebel</li>
     *   <li>0.030 = dichter Nebel</li>
     * </ul>
     */
    public final float  density;

    /**
     * Minimale lineare Sichtweite (m), unterhalb derer kein Nebel einsetzt.
     * Schützt Objekte direkt vor der Kamera vor Nebel-Verflachung.
     */
    public final float  startDepth;

    /**
     * Vollständige Nebelung ab dieser linearen Tiefe (m).
     * Objekte jenseits dieses Wertes erscheinen fast vollständig in {@link #color}.
     * Nur für ergänzende Clamp-Logik; der echte Verlauf ist exponentiell.
     */
    public final float  endDepth;

    // ---------------------------------------------------------------- Konstruktor

    /**
     * @param color      Nebelfarbe
     * @param density    Dichte-Koeffizient (m⁻¹)
     * @param startDepth Nebel setzt ein ab (m)
     * @param endDepth   Näherungsweise Sättigungstiefe (m)
     */
    public FogParams(Color color, float density, float startDepth, float endDepth) {
        this.color      = color;
        this.density    = density;
        this.startDepth = startDepth;
        this.endDepth   = endDepth;
    }

    /**
     * Bequemer Konstruktor mit sinnvollen Standardwerten (startDepth=5, endDepth=300).
     *
     * @param color   Nebelfarbe
     * @param density Dichte-Koeffizient (m⁻¹)
     */
    public FogParams(Color color, float density) {
        this(color, density, 5f, 300f);
    }

    // ---------------------------------------------------------------- Factory

    /**
     * Erzeugt {@code FogParams} direkt aus einem {@link WeatherType}.
     *
     * @param type Wettertyp
     * @return passende Nebel-Parameter
     */
    public static FogParams from(WeatherType type) {
        return new FogParams(type.fogColor, type.fogDensity);
    }

    /** @return {@code true} wenn Nebel aktiv (density &gt; 0). */
    public boolean isEnabled() {
        return density > 0f;
    }

    @Override
    public String toString() {
        return "FogParams{density=" + density + ", start=" + startDepth + "}";
    }
}
