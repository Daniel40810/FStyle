package com.dan.fgeoattr;

/**
 * Schema-Beschreibung eines editierbaren Attributs: technischer
 * Attributname (Schlüssel in {@code FGeoFeature.getAttributes()}),
 * Anzeigename, Typ, Pflicht-Flag und Editierbarkeit.
 */
public final class FAttributeField {

    private final String name;
    private final String displayName;
    private final FAttributeType type;
    private final boolean required;
    private final boolean editable;

    public FAttributeField(String name, String displayName, FAttributeType type,
                            boolean required, boolean editable) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Attributname darf nicht leer sein");
        }
        this.name = name;
        this.displayName = displayName == null ? name : displayName;
        this.type = type == null ? FAttributeType.STRING : type;
        this.required = required;
        this.editable = editable;
    }

    /** Editierbares, optionales Textfeld. */
    public static FAttributeField of(String name, String displayName) {
        return new FAttributeField(name, displayName, FAttributeType.STRING, false, true);
    }

    /** Editierbares, optionales Feld eines bestimmten Typs. */
    public static FAttributeField of(String name, String displayName, FAttributeType type) {
        return new FAttributeField(name, displayName, type, false, true);
    }

    /** Editierbares Pflichtfeld. */
    public static FAttributeField required(String name, String displayName, FAttributeType type) {
        return new FAttributeField(name, displayName, type, true, true);
    }

    /** Nur-Lese-Feld (z. B. technische ID, berechneter Wert). */
    public static FAttributeField readOnly(String name, String displayName) {
        return new FAttributeField(name, displayName, FAttributeType.STRING, false, false);
    }

    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return displayName;
    }

    public FAttributeType getType() {
        return type;
    }

    public boolean isRequired() {
        return required;
    }

    public boolean isEditable() {
        return editable;
    }

    /**
     * Validiert einen Wert gegen Typ und Pflicht-Flag.
     *
     * @return null wenn gültig, sonst eine deutsche Fehlermeldung
     */
    public String validate(String value) {
        if (required && FAttributeType.isBlank(value)) {
            return "Pflichtfeld";
        }
        if (!type.isValid(value)) {
            return "Erwartet: " + type.getLabel();
        }
        return null;
    }

    @Override
    public String toString() {
        return displayName + " (" + type + (required ? ", Pflicht" : "") + ")";
    }
}
