package com.dan.fgeoattr;

import com.dan.fgeochart.FGeoFeature;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Standard-Implementierung mit Edit-Puffer über einem unveränderlichen
 * {@code FGeoFeature}.
 */
public class DefaultFGeoAttributeModel implements FGeoAttributeModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);
    private final FGeoFeature feature;
    private final String layerName;
    private final List<FAttributeField> fields = new ArrayList<>();
    private final Map<String, String> original = new LinkedHashMap<>();
    private final Map<String, String> buffer = new LinkedHashMap<>();

    public DefaultFGeoAttributeModel(FGeoFeature feature, String layerName) {
        if (feature == null) {
            throw new IllegalArgumentException("feature darf nicht null sein");
        }
        this.feature = feature;
        this.layerName = layerName;
        original.putAll(feature.getAttributes());
        buffer.putAll(original);
    }

    /** Fügt ein Schema-Feld hinzu; fehlende Attribute starten mit leerem Wert. */
    public DefaultFGeoAttributeModel addField(FAttributeField field) {
        fields.add(field);
        if (!buffer.containsKey(field.getName())) {
            buffer.put(field.getName(), "");
            original.put(field.getName(), "");
        }
        return this;
    }

    public DefaultFGeoAttributeModel addFields(List<FAttributeField> list) {
        for (FAttributeField f : list) {
            addField(f);
        }
        return this;
    }

    /**
     * Leitet das Schema aus den vorhandenen Attributen des Features ab
     * (alle als editierbare Textfelder) — praktisch, wenn kein festes
     * Schema existiert.
     */
    public DefaultFGeoAttributeModel deriveFieldsFromFeature() {
        for (Map.Entry<String, String> e : feature.getAttributes().entrySet()) {
            addField(FAttributeField.of(e.getKey(), e.getKey()));
        }
        return this;
    }

    @Override
    public FGeoFeature getFeature() {
        return feature;
    }

    @Override
    public String getLayerName() {
        return layerName;
    }

    @Override
    public List<FAttributeField> getFields() {
        return Collections.unmodifiableList(fields);
    }

    @Override
    public String getValue(String attributeName) {
        String v = buffer.get(attributeName);
        return v == null ? "" : v;
    }

    @Override
    public void setValue(String attributeName, String value) {
        String old = getValue(attributeName);
        String next = value == null ? "" : value;
        if (old.equals(next)) {
            return;
        }
        buffer.put(attributeName, next);
        pcs.firePropertyChange("value", old, next);
    }

    @Override
    public Map<String, String> getValues() {
        return Collections.unmodifiableMap(buffer);
    }

    @Override
    public boolean isDirty() {
        for (Map.Entry<String, String> e : buffer.entrySet()) {
            String orig = original.get(e.getKey());
            if (orig == null) {
                orig = "";
            }
            if (!orig.equals(e.getValue())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void revert() {
        buffer.clear();
        buffer.putAll(original);
        pcs.firePropertyChange("reverted", null, buffer);
    }

    @Override
    public Map<String, String> validate() {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FAttributeField f : fields) {
            String err = f.validate(getValue(f.getName()));
            if (err != null) {
                errors.put(f.getName(), err);
            }
        }
        return errors;
    }

    @Override
    public FGeoFeature buildUpdatedFeature() {
        int n = feature.getPointCount();
        double[] coords = new double[n * 2];
        for (int i = 0; i < n; i++) {
            coords[i * 2] = feature.getLon(i);
            coords[i * 2 + 1] = feature.getLat(i);
        }
        Map<String, String> attrs = new LinkedHashMap<>(buffer);
        return new FGeoFeature(feature.getId(), feature.getName(), feature.getGeometryType(),
                coords, feature.getValue(), attrs);
    }

    /** Übernimmt den aktuellen Puffer als neuen Ausgangszustand (nach erfolgreichem Speichern). */
    public void commit() {
        original.clear();
        original.putAll(buffer);
        pcs.firePropertyChange("committed", null, buffer);
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }
}
