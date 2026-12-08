package com.dan.fnetwork;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Eine Kante zwischen zwei {@link FNetworkNode}s im {@code FNetworkGraph}.
 *
 * <p>Reines Datenobjekt. Traegt neben der Konnektivitaet ({@link #getFrom()} /
 * {@link #getTo()}) zwei getrennte numerische Groessen mit klar verschiedener
 * Bedeutung:</p>
 * <ul>
 *   <li><b>{@code weight}</b> &ndash; Routing-Kosten (Distanz, Fahrzeit, Widerstand).
 *       Wird von Dijkstra/kuerzeste-Wege-Berechnungen gelesen. Beliebige Skala.</li>
 *   <li><b>{@code flow}</b> &ndash; normierte Auslastung {@code 0..1} fuer die
 *       Fluss-Animation (Sinus-Welle entlang der Kante) und die Farbabbildung
 *       Tuerkis&rarr;Weinrot. Live per {@code updateEdgeFlow(...)} setzbar.</li>
 * </ul>
 *
 * <p>{@code directed} steuert, ob die Kante gerichtet ist (Pfeil / einseitiger
 * Flussverlauf) oder ungerichtet (bidirektional). Standard: ungerichtet.</p>
 *
 * <p>Java-8-kompatibel, keine externen Abhaengigkeiten.</p>
 */
public class FNetworkEdge {

    private final long id;
    private final FNetworkNode from;
    private final FNetworkNode to;

    /** Routing-Kosten (Distanz/Zeit/Widerstand). Beliebige Skala, {@code >= 0}. */
    private double weight;

    /** Normierte Auslastung 0..1 fuer Fluss-Animation und Farbabbildung. */
    private double flow;

    /** Gerichtete Kante (Pfeil, einseitiger Fluss) vs. ungerichtet. */
    private boolean directed;

    /** Freier Gruppierungsschluessel (Layer-/Typname), z. B. "HAUPTSTRASSE". */
    private String category;

    /** Beliebige Zusatzattribute (Tooltip, Filter). Nie null. */
    private final Map<String, String> attributes;

    // ---------------------------------------------------------------------
    // Konstruktoren
    // ---------------------------------------------------------------------

    /**
     * Voll-Konstruktor.
     *
     * @param id       eindeutige Kanten-ID
     * @param from     Startknoten (nicht null)
     * @param to       Zielknoten (nicht null)
     * @param weight   Routing-Kosten ({@code >= 0})
     * @param directed {@code true} = gerichtet
     * @throws IllegalArgumentException wenn {@code from} oder {@code to} null ist
     */
    public FNetworkEdge(long id, FNetworkNode from, FNetworkNode to,
                        double weight, boolean directed) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("from/to duerfen nicht null sein");
        }
        this.id = id;
        this.from = from;
        this.to = to;
        this.weight = weight;
        this.directed = directed;
        this.flow = 0.0;
        this.attributes = new LinkedHashMap<String, String>();
    }

    /** Ungerichtete Kante mit Gewicht. */
    public FNetworkEdge(long id, FNetworkNode from, FNetworkNode to, double weight) {
        this(id, from, to, weight, false);
    }

    // ---------------------------------------------------------------------
    // Factories
    // ---------------------------------------------------------------------

    /** Ungerichtete Kante mit Gewicht. */
    public static FNetworkEdge of(long id, FNetworkNode from, FNetworkNode to, double weight) {
        return new FNetworkEdge(id, from, to, weight, false);
    }

    /** Gerichtete Kante mit Gewicht. */
    public static FNetworkEdge directed(long id, FNetworkNode from, FNetworkNode to, double weight) {
        return new FNetworkEdge(id, from, to, weight, true);
    }

    // ---------------------------------------------------------------------
    // Konnektivitaet
    // ---------------------------------------------------------------------

    public long getId() {
        return id;
    }

    public FNetworkNode getFrom() {
        return from;
    }

    public FNetworkNode getTo() {
        return to;
    }

    /**
     * Liefert bei gegebenem Endknoten den jeweils anderen &mdash; nuetzlich fuer
     * ungerichtete Traversierung (Routing, Nachbarschaft).
     *
     * @param n einer der beiden Endknoten
     * @return der gegenueberliegende Endknoten
     * @throws IllegalArgumentException wenn {@code n} kein Endknoten ist
     */
    public FNetworkNode other(FNetworkNode n) {
        if (from.equals(n)) {
            return to;
        }
        if (to.equals(n)) {
            return from;
        }
        throw new IllegalArgumentException("Knoten liegt nicht an dieser Kante");
    }

    /** Prueft, ob der Knoten Endknoten dieser Kante ist. */
    public boolean touches(FNetworkNode n) {
        return from.equals(n) || to.equals(n);
    }

    // ---------------------------------------------------------------------
    // Gewicht / Fluss / Richtung
    // ---------------------------------------------------------------------

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = weight;
    }

    public double getFlow() {
        return flow;
    }

    /** Setzt die normierte Auslastung; Werte werden auf {@code [0,1]} geklemmt. */
    public void setFlow(double flow) {
        if (flow < 0.0) {
            flow = 0.0;
        } else if (flow > 1.0) {
            flow = 1.0;
        }
        this.flow = flow;
    }

    public boolean isDirected() {
        return directed;
    }

    public void setDirected(boolean directed) {
        this.directed = directed;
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

    public FNetworkEdge put(String key, String val) {
        attributes.put(key, val);
        return this;
    }

    public String get(String key) {
        return attributes.get(key);
    }

    public Map<String, String> getAttributes() {
        return Collections.unmodifiableMap(attributes);
    }

    // ---------------------------------------------------------------------
    // equals/hashCode ueber ID
    // ---------------------------------------------------------------------

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FNetworkEdge)) {
            return false;
        }
        return id == ((FNetworkEdge) o).id;
    }

    @Override
    public int hashCode() {
        return (int) (id ^ (id >>> 32));
    }

    @Override
    public String toString() {
        return "FNetworkEdge{id=" + id + ", " + from.getId() + "->" + to.getId()
                + ", weight=" + weight + ", flow=" + flow
                + ", directed=" + directed + "}";
    }
}
