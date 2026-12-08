package com.dan.fgeofilter;

/**
 * Feste Auswahl der Filter-Geometrie-Arten von {@link FGeoFilterPanel}.
 * Palette-tauglich: erscheint in NetBeans automatisch als Dropdown.
 */
public enum FGeoFilterMode {

    BOUNDS("Rechteck", "Begrenzung durch minX/minY/maxX/maxY (Bounding Box)"),
    RADIUS("Radius", "Umkreissuche um einen Mittelpunkt (Meter)"),
    POLYGON("Polygon", "Frei gezeichnetes oder eingegebenes Gebiet");

    private final String label;
    private final String description;

    FGeoFilterMode(String label, String description) {
        this.label = label;
        this.description = description;
    }

    /** Deutscher Anzeigename, z. B. für Combo-Dropdown und Tooltips. */
    public String getLabel() {
        return label;
    }

    /** Kurzbeschreibung für Tooltips/Statuszeile. */
    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return label;
    }
}
