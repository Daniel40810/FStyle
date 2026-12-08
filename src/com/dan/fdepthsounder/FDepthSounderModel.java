package com.dan.fdepthsounder;

import java.beans.PropertyChangeListener;

/**
 * Datenvertrag f&uuml;r {@link FDepthSounder}. Die Komponente rendert ausschlie&szlig;lich
 * aus dem Model und zeichnet neu, sobald ein {@code PropertyChangeEvent} mit dem
 * Namen {@link #PROP_DATA} eintrifft.
 *
 * @author com.dan
 */
public interface FDepthSounderModel {

    /** Property-Name, unter dem Daten&auml;nderungen gemeldet werden. */
    String PROP_DATA = "data";

    /** Anzahl der Messspuren; Index 0 ist die vorderste. */
    int getTrackCount();

    /**
     * Spur an Position {@code index}.
     *
     * @throws IndexOutOfBoundsException bei ung&uuml;ltigem Index
     */
    FSoundingTrack getTrack(int index);

    /**
     * Gr&ouml;&szlig;te Gesamtlast &uuml;ber <b>alle</b> Spuren.
     *
     * <p>Der gemeinsame Ma&szlig;stab der Wassers&auml;ule. W&uuml;rde jede Spur gegen ihr
     * eigenes Maximum skaliert, l&auml;gen die B&ouml;den scheinbar gleich hoch, und der
     * Vergleich zwischen heute und gestern &mdash; der einzige Grund, sie
     * hintereinanderzustellen &mdash; w&auml;re unm&ouml;glich.</p>
     */
    double getScale();

    /** Einheit f&uuml;r Tooltips, z.&nbsp;B. {@code "GB"}; darf {@code null} sein. */
    String getValueUnit();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
