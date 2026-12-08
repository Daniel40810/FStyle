package com.dan.fgeofilter;

/**
 * Wird benachrichtigt, wenn der Anwender im {@link FGeoFilterPanel} auf
 * "Anwenden" klickt. {@code model} ist zu diesem Zeitpunkt bereits
 * validiert (siehe {@link FGeoFilterModel#isValid()}).
 */
@FunctionalInterface
public interface FGeoFilterListener {

    void filterApplied(FGeoFilterModel model);
}
