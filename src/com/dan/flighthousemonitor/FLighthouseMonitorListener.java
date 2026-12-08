package com.dan.flighthousemonitor;

import java.util.EventListener;

/**
 * Ereignisse des {@link FLighthouseMonitor}.
 *
 * @author com.dan
 */
public interface FLighthouseMonitorListener extends EventListener {

    /** Der Lichtkegel hat den Datenpunkt gerade erfasst (Vorderflanke). */
    void dataPointRevealed(FLighthouseMonitor source, FLighthouseDataPoint dataPoint);

    /** Der Anwender hat einen Datenpunkt angeklickt. */
    void dataPointClicked(FLighthouseMonitor source, FLighthouseDataPoint dataPoint);

    /** Der Systemzustand hat gewechselt (Blinkfrequenz/Farbe/Nebel ändern sich). */
    void statusChanged(FLighthouseMonitor source, FLighthouseStatus status);
}
