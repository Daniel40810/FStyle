package com.dan.faquarium;

/**
 * Geometrische Form eines schwebenden Datenpunktes im {@link FDataAquarium}.
 *
 * <p>Die Form ist bewusst eine feste Auswahlmenge (Enum statt int-Konstanten), damit
 * NetBeans im Property-Sheet automatisch ein Dropdown anbietet. Die eigentlichen Meshes
 * werden gecached in {@link FAquariumMeshes} erzeugt — das Enum kennt nur seine Identitaet
 * und eine kurze Beschreibung fuer das Hover-Popup.</p>
 */
public enum FAquariumShape {

    /** Glatte Kugel — der Standard-Datenpunkt, wirkt organisch und ruhig. */
    SPHERE("Kugel"),

    /** Oktaeder — acht Flaechen, kantiger Glanz, gut fuer hervorgehobene Werte. */
    OCTAHEDRON("Oktaeder"),

    /** Wuerfel — harte Kanten, guter Kontrast zu Kugeln in gemischten Datensaetzen. */
    CUBE("Wuerfel"),

    /** Ikosaeder — 20 Flaechen, zwischen Kugel und Oktaeder. */
    ICOSAHEDRON("Ikosaeder");

    private final String displayName;

    FAquariumShape(String displayName) {
        this.displayName = displayName;
    }

    /** Anzeigename fuer Hover-Popups und Legenden (deutsch, ohne Umlaute-Sonderfaelle). */
    public String getDisplayName() {
        return displayName;
    }
}
