package com.dan.fgeoattr;

import com.dan.fgeochart.FGeoFeature;

import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.Map;

/**
 * Datenmodell-Vertrag für {@link FGeoAttributeEditor}.
 *
 * Da {@code FGeoFeature} unveränderlich ist, hält das Modell einen
 * Edit-Puffer über den Original-Attributen; {@link #buildUpdatedFeature()}
 * erzeugt beim Speichern ein neues Feature mit identischer Geometrie.
 */
public interface FGeoAttributeModel {

    /** Das ursprüngliche, unveränderte Feature. */
    FGeoFeature getFeature();

    /** Layer-Name — Schlüssel für die ColorAdmin-Zuordnung (CA_GEOM_COLOR.layer_name). */
    String getLayerName();

    /** Editierbare Felder in Anzeigereihenfolge. */
    List<FAttributeField> getFields();

    /** Aktueller (ggf. bearbeiteter) Wert eines Attributs. */
    String getValue(String attributeName);

    /** Setzt einen Wert im Edit-Puffer und feuert PropertyChange. */
    void setValue(String attributeName, String value);

    /** Alle aktuellen Werte als unveränderliche Sicht. */
    Map<String, String> getValues();

    /** Ob mindestens ein Wert vom Original abweicht. */
    boolean isDirty();

    /** Verwirft alle Änderungen und stellt die Originalwerte wieder her. */
    void revert();

    /** Fehlermeldung je Feld (leer wenn alles gültig). */
    Map<String, String> validate();

    /** Erzeugt ein neues Feature mit den bearbeiteten Attributen und unveränderter Geometrie. */
    FGeoFeature buildUpdatedFeature();

    void addPropertyChangeListener(PropertyChangeListener l);

    void removePropertyChangeListener(PropertyChangeListener l);
}
