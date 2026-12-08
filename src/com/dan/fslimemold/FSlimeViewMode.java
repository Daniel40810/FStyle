package com.dan.fslimemold;

/**
 * Welche Ebenen der Simulation gezeigt werden.
 *
 * <p>Der Modus ist der Hauptschalter; die einzelnen {@code showXxx}-Properties
 * der Komponente können jede Ebene zusätzlich abschalten. Sichtbar ist eine
 * Ebene also nur, wenn Modus <b>und</b> Property sie zulassen.</p>
 *
 * @author com.dan
 */
public enum FSlimeViewMode {

    /** Nur die Pheromonspur &mdash; das wachsende Adernetz. */
    PHEROMONE("Pheromon", true, false, false),

    /** Nur die Agenten als Punktwolke &mdash; zeigt die Bewegung roh. */
    AGENTS("Agenten", false, true, false),

    /** Nur der extrahierte Graph zwischen den Knoten. */
    NETWORK("Netz", false, false, true),

    /** Alles übereinander &mdash; Spur, Agenten und Graph. */
    COMBINED("Kombiniert", true, true, true);

    private final String  displayName;
    private final boolean trail;
    private final boolean agents;
    private final boolean links;

    FSlimeViewMode(String displayName, boolean trail, boolean agents, boolean links) {
        this.displayName = displayName;
        this.trail  = trail;
        this.agents = agents;
        this.links  = links;
    }

    public boolean showsTrail()  { return trail; }

    public boolean showsAgents() { return agents; }

    public boolean showsLinks()  { return links; }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
