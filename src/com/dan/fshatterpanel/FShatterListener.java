package com.dan.fshatterpanel;

/**
 * Rueckmeldung ueber Uebergaenge eines {@link FShatterPanel}.
 *
 * <p>Beide Methoden sind {@code default} &ndash; implementiere nur die, die du
 * brauchst.</p>
 *
 * @author com.dan
 */
public interface FShatterListener {

    /**
     * Der Uebergang beginnt; der neue Inhalt ist noch nicht sichtbar.
     *
     * @param source   das Panel
     * @param fromName Name des bisherigen Inhalts, ggf. {@code null}
     * @param toName   Name des Ziel-Inhalts
     */
    default void transitionStarted(FShatterPanel source, String fromName, String toName) { }

    /**
     * Der Uebergang ist fertig; der neue Inhalt ist wieder ein normales,
     * bedienbares Kind.
     *
     * @param source      das Panel
     * @param contentName Name des jetzt sichtbaren Inhalts
     */
    default void transitionFinished(FShatterPanel source, String contentName) { }
}
