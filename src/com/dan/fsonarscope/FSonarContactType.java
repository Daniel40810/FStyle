package com.dan.fsonarscope;

/**
 * Art eines Sonar-Kontakts. Steuert Markerform, Anzeigename und relative Blip-Groesse.
 */
public enum FSonarContactType {

    /** Fahrzeug / Schiff in Bewegung. */
    VESSEL("Fahrzeug", 1.0f),
    /** Wrack am Meeresboden. */
    WRECK("Wrack", 1.15f),
    /** Untiefe / Sandbank. */
    SHOAL("Untiefe", 1.3f),
    /** Fischschwarm oder biologische Streuschicht. */
    SCHOOL("Schwarm", 0.9f),
    /** Verankerte Boje oder Messstation. */
    BUOY("Boje", 0.8f),
    /** Unklassifizierte Anomalie. */
    ANOMALY("Anomalie", 1.05f);

    /** Anzeigename fuer Detailkarte und Legende. */
    public final String displayName;

    /** Relativer Groessenfaktor des Blips. */
    public final float sizeFactor;

    FSonarContactType(String displayName, float sizeFactor) {
        this.displayName = displayName;
        this.sizeFactor = sizeFactor;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
