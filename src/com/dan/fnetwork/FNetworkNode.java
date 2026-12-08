package com.dan.fnetwork;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Ein Knoten im {@code FNetworkGraph}.
 *
 * <p>Reines Datenobjekt im Sinne der F-Style-Trennung
 * (<em>Daten &rarr; Model, Live-Zustand &rarr; Komponente</em>): Der Knoten haelt
 * Identitaet, Position, einen numerischen Metrikwert und freie Attribute.
 * Hover-, Selektions- und Puls-Zustand traegt ausschliesslich die Komponente
 * {@code FNetworkGraph}, niemals dieser Knoten.</p>
 *
 * <p>Die Position ist als geographische Koordinate (lon/lat) modelliert &mdash;
 * konsistent zu {@code com.dan.fgeochart.FGeoFeature} und direkt kompatibel mit
 * {@code FGeoChart.toScreenX(lon)} / {@code toScreenY(lat)}. Anders als das
 * immutable {@code FGeoFeature} ist die Position hier <b>mutierbar</b>, damit
 * derselbe Knotentyp sowohl fuer feste Geo-Koordinaten aus Oracle Spatial als
 * auch fuer Force-Directed- oder sonstige Layout-Engines dienen kann, die
 * Positionen zur Laufzeit fortschreiben.</p>
 *
 * <p>Java-8-kompatibel (Bytecode 52), keine externen Abhaengigkeiten.</p>
 */
public class FNetworkNode {

    private final long id;
    private String name;

    /** Geographische bzw. abstrakte Position. Mutierbar fuer Layout-Engines. */
    private double lon;
    private double lat;

    /** Numerischer Metrikwert (z. B. Verkehrsaufkommen, Auslastung) fuer Groesse/Farbe. */
    private double value;

    /** Freier Gruppierungsschluessel (Layer-/Typname), z. B. "KREUZUNG", "ANSCHLUSS". */
    private String category;

    /** Beliebige Zusatzattribute (Tooltip, Filter). Nie null. */
    private final Map<String, String> attributes;

    // ---------------------------------------------------------------------
    // Konstruktoren
    // ---------------------------------------------------------------------

    /**
     * Voll-Konstruktor.
     *
     * @param id       eindeutige Knoten-ID (z. B. Oracle-PK)
     * @param name     Anzeigename (Tooltip/Label); {@code null} wird zu ""
     * @param lon      Laenge (X)
     * @param lat      Breite (Y)
     * @param value    Metrikwert fuer Groessen-/Farb-Mapping
     * @param category Gruppierungsschluessel; {@code null} erlaubt
     */
    public FNetworkNode(long id, String name, double lon, double lat,
                        double value, String category) {
        this.id = id;
        this.name = (name != null) ? name : "";
        this.lon = lon;
        this.lat = lat;
        this.value = value;
        this.category = category;
        this.attributes = new LinkedHashMap<String, String>();
    }

    /** Kurzform ohne Metrik/Kategorie (value = 0). */
    public FNetworkNode(long id, String name, double lon, double lat) {
        this(id, name, lon, lat, 0.0, null);
    }

    // ---------------------------------------------------------------------
    // Factories (parallel zu FGeoFeature.point(...))
    // ---------------------------------------------------------------------

    /** Erzeugt einen Knoten ohne Metrik. */
    public static FNetworkNode of(long id, String name, double lon, double lat) {
        return new FNetworkNode(id, name, lon, lat);
    }

    /** Erzeugt einen Knoten mit Metrikwert. */
    public static FNetworkNode of(long id, String name, double lon, double lat, double value) {
        return new FNetworkNode(id, name, lon, lat, value, null);
    }

    // ---------------------------------------------------------------------
    // Getter / Setter (JavaBean)
    // ---------------------------------------------------------------------

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = (name != null) ? name : "";
    }

    public double getLon() {
        return lon;
    }

    public void setLon(double lon) {
        this.lon = lon;
    }

    public double getLat() {
        return lat;
    }

    public void setLat(double lat) {
        this.lat = lat;
    }

    /** Setzt Laenge und Breite in einem Aufruf (bequem fuer Layout-Engines). */
    public void setPosition(double lon, double lat) {
        this.lon = lon;
        this.lat = lat;
    }

    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    // ---------------------------------------------------------------------
    // Attribute
    // ---------------------------------------------------------------------

    /** Setzt ein Attribut (fluent). */
    public FNetworkNode put(String key, String val) {
        attributes.put(key, val);
        return this;
    }

    /** Liest ein Attribut oder {@code null}. */
    public String get(String key) {
        return attributes.get(key);
    }

    /** Unveraenderliche Sicht auf alle Attribute. */
    public Map<String, String> getAttributes() {
        return Collections.unmodifiableMap(attributes);
    }

    // ---------------------------------------------------------------------
    // equals/hashCode ueber ID (Knoten-Identitaet)
    // ---------------------------------------------------------------------

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FNetworkNode)) {
            return false;
        }
        return id == ((FNetworkNode) o).id;
    }

    @Override
    public int hashCode() {
        return (int) (id ^ (id >>> 32));
    }

    @Override
    public String toString() {
        return "FNetworkNode{id=" + id + ", name='" + name + "', lon=" + lon
                + ", lat=" + lat + ", value=" + value + "}";
    }
}
