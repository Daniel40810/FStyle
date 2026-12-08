package com.dan.fdetailpanel;

import java.util.function.Consumer;

/**
 * Standard-Implementierung von {@link FDetailField}.
 * Wird üblicherweise über den {@link FDetailModelBuilder} erzeugt.
 */
public class DefaultFDetailField implements FDetailField {

    private final String name;
    private String label;
    private Object value;
    private Object originalValue;
    private FFieldType type = FFieldType.STRING;
    private boolean editable = false;
    private FFieldValidator validator = FFieldValidator.ACCEPT_ALL;
    private FFieldConverter converter = FFieldConverter.DEFAULT;
    private String description;
    private Consumer<Object> onChange;

    /** Wird vom Modell gesetzt, damit setValue() Change-Events feuern kann. */
    DefaultFDetailModel owner;

    public DefaultFDetailField(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Feldname darf nicht leer sein");
        }
        this.name = name;
    }

    @Override public String getName() { return name; }

    @Override
    public String getLabel() {
        return (label == null || label.isEmpty()) ? name : label;
    }

    public void setLabel(String label) { this.label = label; }

    @Override public Object getValue() { return value; }

    @Override
    public boolean setValue(Object newValue) {
        if (!validator.isValid(newValue)) {
            return false;
        }
        Object old = this.value;
        this.value = newValue;
        if (onChange != null) {
            onChange.accept(newValue);
        }
        if (owner != null) {
            owner.fireFieldChanged(this, old, newValue);
        }
        return true;
    }

    /** Setzt Wert UND Original (für den initialen Aufbau, ohne Events). */
    public void initValue(Object v) {
        this.value = v;
        this.originalValue = v;
    }

    @Override public Object getOriginalValue() { return originalValue; }

    @Override
    public boolean isDirty() {
        if (value == null) {
            return originalValue != null;
        }
        return !value.equals(originalValue);
    }

    @Override public FFieldType getType() { return type; }
    public void setType(FFieldType type) {
        this.type = (type == null) ? FFieldType.STRING : type;
    }

    @Override public boolean isEditable() { return editable; }
    public void setEditable(boolean editable) { this.editable = editable; }

    @Override public FFieldValidator getValidator() { return validator; }
    public void setValidator(FFieldValidator v) {
        this.validator = (v == null) ? FFieldValidator.ACCEPT_ALL : v;
    }

    @Override public FFieldConverter getConverter() { return converter; }
    public void setConverter(FFieldConverter c) {
        this.converter = (c == null) ? FFieldConverter.DEFAULT : c;
    }

    @Override public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Consumer<Object> getOnChange() { return onChange; }
    public void setOnChange(Consumer<Object> onChange) { this.onChange = onChange; }

    @Override
    public void commit() {
        this.originalValue = this.value;
    }

    @Override
    public void revert() {
        Object old = this.value;
        this.value = this.originalValue;
        if (owner != null) {
            owner.fireFieldChanged(this, old, this.value);
        }
    }

    @Override
    public String toString() {
        return name + "=" + converter.toDisplay(value);
    }
}
