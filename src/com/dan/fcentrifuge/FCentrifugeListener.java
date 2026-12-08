package com.dan.fcentrifuge;

/**
 * Ereignisse des {@link FCentrifuge}.
 *
 * <p>Alle Callbacks laufen auf dem EDT.</p>
 *
 * @author com.dan
 */
public interface FCentrifugeListener {

    /** Der Lauf wurde gestartet, der Deckel schließt. */
    void runStarted(FCentrifuge centrifuge);

    /** Der Lauf hat die Phase gewechselt. */
    void phaseChanged(FCentrifuge centrifuge, FRotorPhase from, FRotorPhase to);

    /** Der Rotor steht wieder, die Proben sind getrennt. */
    void runFinished(FCentrifuge centrifuge);

    /**
     * Ein Becher wurde angeklickt.
     *
     * @param bucket Platznummer, {@code -1} bei aufgehobener Auswahl
     * @param sample Probe auf dem Platz, kann {@code null} sein
     */
    void sampleSelected(FCentrifuge centrifuge, int bucket, FSample sample);

    /**
     * Die Unwucht hat die Grenze überschritten.
     *
     * @param imbalance Unwucht 0..1, bezogen auf die Gesamtmasse
     */
    void imbalanceDetected(FCentrifuge centrifuge, double imbalance);

    /** Bequeme Basisklasse &mdash; überschreibt nur, was gebraucht wird. */
    class Adapter implements FCentrifugeListener {
        @Override public void runStarted(FCentrifuge c) { }
        @Override public void phaseChanged(FCentrifuge c, FRotorPhase f, FRotorPhase t) { }
        @Override public void runFinished(FCentrifuge c) { }
        @Override public void sampleSelected(FCentrifuge c, int b, FSample s) { }
        @Override public void imbalanceDetected(FCentrifuge c, double imbalance) { }
    }
}
