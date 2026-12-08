package com.dan.fpropertygrid;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Eine einzelne Zeile im {@link FPropertyGrid}. Liest/schreibt über
 * {@link Supplier}/{@link Consumer} — bindet sich damit an beliebige
 * Bean-Properties ohne Reflection, z. B. {@code bean::getName, bean::setName}.
 */
public interface FPropertyItem {

    String getName();

    /** Optionale Gruppierung — Zeilen mit gleicher (aufeinanderfolgender) Kategorie
     *  erhalten eine gemeinsame Kopfzeile. {@code null} = keine Gruppe. */
    String getCategory();

    FPropertyType getType();

    Object getValue();

    void setValue(Object value);

    /** Nur relevant für {@link FPropertyType#ENUM} — die zyklisch durchschaltbaren Werte. */
    String[] getEnumValues();

    boolean isEditable();

    class DefaultFPropertyItem implements FPropertyItem {
        private final String name;
        private final String category;
        private final FPropertyType type;
        private final Supplier<Object> getter;
        private final Consumer<Object> setter;
        private final String[] enumValues;
        private final boolean editable;

        public DefaultFPropertyItem(String name, FPropertyType type, Supplier<Object> getter, Consumer<Object> setter) {
            this(name, null, type, getter, setter, null, true);
        }

        public DefaultFPropertyItem(String name, String category, FPropertyType type,
                                     Supplier<Object> getter, Consumer<Object> setter) {
            this(name, category, type, getter, setter, null, true);
        }

        public DefaultFPropertyItem(String name, String category, FPropertyType type,
                                     Supplier<Object> getter, Consumer<Object> setter,
                                     String[] enumValues, boolean editable) {
            this.name = name;
            this.category = category;
            this.type = type;
            this.getter = getter;
            this.setter = setter;
            this.enumValues = enumValues;
            this.editable = editable;
        }

        public static DefaultFPropertyItem ofEnum(String name, String category, String[] values,
                                                    Supplier<Object> getter, Consumer<Object> setter) {
            return new DefaultFPropertyItem(name, category, FPropertyType.ENUM, getter, setter, values, true);
        }

        public static DefaultFPropertyItem readOnly(String name, String category, FPropertyType type, Supplier<Object> getter) {
            return new DefaultFPropertyItem(name, category, type, getter, v -> { }, null, false);
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getCategory() {
            return category;
        }

        @Override
        public FPropertyType getType() {
            return type;
        }

        @Override
        public Object getValue() {
            return getter.get();
        }

        @Override
        public void setValue(Object value) {
            if (editable) {
                setter.accept(value);
            }
        }

        @Override
        public String[] getEnumValues() {
            return enumValues;
        }

        @Override
        public boolean isEditable() {
            return editable;
        }
    }
}
