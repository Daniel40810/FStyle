package com.dan.forbitdashboard;

/**
 * Darstellungsmodus des {@link FOrbitDashboard}.
 *
 * <ul>
 *   <li>{@code KEPLER}   – Elliptische Keplersche Bahnen (Standardmodus)</li>
 *   <li>{@code CIRCULAR} – Kreisbahnen gleichmäßig verteilt</li>
 *   <li>{@code SPIRAL}   – Spiralförmige Anordnung (mehr Planeten ohne Überlappung)</li>
 * </ul>
 */
public enum FOrbitMode {
    /** Echte Kepler-Ellipsen mit flächengleichen Zeiten (2. Keplersches Gesetz). */
    KEPLER("Kepler"),
    /** Kreisbahnen, einfache gleichmäßige Verteilung. */
    CIRCULAR("Kreisbahn"),
    /** Spiralförmige Anordnung — ideal für viele Planeten. */
    SPIRAL("Spirale");

    private final String displayName;
    FOrbitMode(String n) { this.displayName = n; }
    public String getDisplayName() { return displayName; }
    @Override public String toString() { return displayName; }
}
