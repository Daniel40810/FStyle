package com.dan.fdepthsounder;

import java.util.EventListener;

/**
 * Benachrichtigungen von {@link FDepthSounder}.
 *
 * @author com.dan
 */
public interface FDepthSounderListener extends EventListener {

    /**
     * Nach jedem abgeschlossenen Renderdurchlauf.
     *
     * @param triangleCount gerasterte Dreiecke (alle Spuren und Schw&auml;rme)
     * @param renderMillis  Dauer des Durchlaufs
     */
    void profileRendered(int triangleCount, long renderMillis);

    /**
     * Eine Lotung wurde angeklickt.
     *
     * @param trackIndex    Index der Spur
     * @param soundingIndex Index der Lotung innerhalb der Spur
     * @param sounding      die Lotung
     */
    void soundingSelected(int trackIndex, int soundingIndex, FSounding sounding);

    /**
     * Die Lotung unter dem Mauszeiger hat gewechselt.
     *
     * @param trackIndex    Index der Spur oder -1
     * @param soundingIndex Index der Lotung oder -1
     * @param sounding      Lotung oder {@code null}
     */
    void soundingHovered(int trackIndex, int soundingIndex, FSounding sounding);

    /**
     * Eine Spur hat ihren Zustand gewechselt.
     *
     * <p>Der Moment, in dem der Grund so weit heraufkommt, dass es eng wird
     * &mdash; das eigentliche Ereignis dieser Darstellung. Wer eine Meldung, einen
     * Ton oder einen Eintrag im Logbuch daran koppeln will, h&ouml;rt hier zu.</p>
     */
    void trackStatusChanged(int trackIndex, FSoundingTrack track, FTrackStatus status);
}
