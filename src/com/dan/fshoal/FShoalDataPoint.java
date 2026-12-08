package com.dan.fshoal;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Ein Datenpunkt des Schwarms &mdash; im Bild: <b>ein Fisch</b>.
 *
 * <p>Die drei Kern-Eigenschaften werden direkt auf die Darstellung abgebildet:</p>
 * <ul>
 *   <li>{@link #getValue() value} &rarr; Gr&ouml;&szlig;e des Fisches</li>
 *   <li>{@link #getCategory() category} &rarr; Farbe des Fisches</li>
 *   <li>Abweichung des Werts vom Kategorie-Mittel &rarr; <i>Konformit&auml;t</i>, und damit
 *       die St&auml;rke, mit der der Fisch im Schwarm mitschwimmt (siehe {@link FBoidRules})</li>
 * </ul>
 *
 * <p>Die Klasse ist ein einfacher JavaBean (no-arg Konstruktor + Getter/Setter) und damit
 * NetBeans-freundlich. Zus&auml;tzliche Detailfelder f&uuml;r das Klick-Overlay k&ouml;nnen
 * &uuml;ber {@link #putDetail(String, String)} abgelegt werden.</p>
 *
 * @author com.dan
 */
public class FShoalDataPoint {

    private String id = "";
    private String label = "";
    private String category = "";
    private double value = 1.0;

    /** Zusatzfelder f&uuml;r das Detail-Overlay, Reihenfolge bleibt erhalten. */
    private final Map<String, String> details = new LinkedHashMap<String, String>();

    public FShoalDataPoint() {
    }

    public FShoalDataPoint(String id, String label, String category, double value) {
        this.id = id == null ? "" : id;
        this.label = label == null ? "" : label;
        this.category = category == null ? "" : category;
        this.value = value;
    }

    // ---------------------------------------------------------------- Bean

    public String getId() { return id; }
    public void setId(String id) { this.id = id == null ? "" : id; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label == null ? "" : label; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category == null ? "" : category; }

    public double getValue() { return value; }
    public void setValue(double value) { this.value = value; }

    // ------------------------------------------------------------- Details

    /** Legt ein zus&auml;tzliches Detailfeld ab (wird im Klick-Overlay angezeigt). */
    public FShoalDataPoint putDetail(String key, String value) {
        if (key != null) {
            details.put(key, value == null ? "" : value);
        }
        return this;
    }

    public String getDetail(String key) { return details.get(key); }

    public Map<String, String> getDetails() { return Collections.unmodifiableMap(details); }

    public void clearDetails() { details.clear(); }

    @Override
    public String toString() {
        return "FShoalDataPoint[" + id + " / " + label + " / " + category + " = " + value + "]";
    }
}
