package com.dan.fgeoattr;

import com.dan.fgeochart.FGeoFeature;

import java.util.Map;

/** Ereignisse des {@link FGeoAttributeEditor}. */
public interface FGeoAttributeEditorListener {

    /**
     * Attribute wurden erfolgreich gespeichert.
     *
     * @param original das unveränderte Ausgangs-Feature
     * @param updated  neues Feature mit den bearbeiteten Attributen — der
     *                 Aufrufer muss es im Layer austauschen, da
     *                 {@code FGeoFeature} unveränderlich ist
     */
    default void featureSaved(FGeoFeature original, FGeoFeature updated) {
    }

    /** Eine ColorAdmin-Farbe wurde dem Feature zugeordnet. */
    default void colorAssigned(FGeoFeature feature, FColorAdminBinding.ColorOption color) {
    }

    /** Speichern wurde wegen Validierungsfehlern abgelehnt (Feldname → Meldung). */
    default void validationFailed(Map<String, String> errors) {
    }

    /** Bearbeitung wurde verworfen. */
    default void editCancelled(FGeoFeature feature) {
    }
}
