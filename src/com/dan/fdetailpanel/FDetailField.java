package com.dan.fdetailpanel;

/**
 * Ein Feld im {@link FDetailModel}: Name, Wert, Typ, Editierbarkeit,
 * Validierung und Wert↔Text-Konvertierung.
 */
public interface FDetailField {

    /** Technischer Name (eindeutig im Modell). */
    String getName();

    /** Anzeigename; fällt auf {@link #getName()} zurück, wenn leer. */
    String getLabel();

    /** Aktueller (ggf. ungespeicherter) Wert. */
    Object getValue();

    /**
     * Setzt den Wert nach Validierung.
     * @return true, wenn der Validator den Wert akzeptiert hat.
     */
    boolean setValue(Object value);

    /** Zuletzt committeter bzw. initialer Wert. */
    Object getOriginalValue();

    /** true, wenn Wert und Originalwert abweichen. */
    boolean isDirty();

    FFieldType getType();

    boolean isEditable();

    FFieldValidator getValidator();

    FFieldConverter getConverter();

    /** Beschreibung für Tooltip; darf null sein. */
    String getDescription();

    /** Übernimmt den aktuellen Wert als Original (nach Modell-Commit). */
    void commit();

    /** Setzt den Wert auf das Original zurück. */
    void revert();
}
