package com.dan.fdetailpanel;

import java.awt.Color;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

/**
 * Fluent-Builder für {@link FDetailModel}.
 *
 * <pre>
 * FDetailModel m = new FDetailModelBuilder()
 *     .title("Feature: KI_0347")
 *     .subtitle("Polygon · 47 Vertices")
 *     .field("name").label("Name").string("Gemeinde Kiel").editable(true)
 *         .validator(FFieldValidator.NOT_EMPTY)
 *         .onChange(v -&gt; dao.updateName((String) v)).and()
 *     .field("color").label("Farbe").color(new Color(0x228B22)).editable(true).and()
 *     .field("validFrom").label("Gültig ab").date(LocalDate.of(2025,1,1)).editable(true).and()
 *     .build();
 * </pre>
 */
public final class FDetailModelBuilder {

    private final DefaultFDetailModel model = new DefaultFDetailModel();

    public FDetailModelBuilder title(String title) {
        model.setTitle(title);
        return this;
    }

    public FDetailModelBuilder subtitle(String subtitle) {
        model.setSubtitle(subtitle);
        return this;
    }

    public FDetailModelBuilder accent(Color color) {
        model.setAccentColor(color);
        return this;
    }

    /** Beginnt ein neues Feld; Rücksprung zum Modell-Builder über {@link FFieldBuilder#and()}. */
    public FFieldBuilder field(String name) {
        return new FFieldBuilder(name);
    }

    public FDetailModel build() {
        return model;
    }

    /** Feld-Ebene des Fluent-Builders. */
    public final class FFieldBuilder {

        private final DefaultFDetailField f;

        private FFieldBuilder(String name) {
            f = new DefaultFDetailField(name);
        }

        public FFieldBuilder label(String label)            { f.setLabel(label); return this; }
        public FFieldBuilder type(FFieldType type)          { f.setType(type); return this; }
        public FFieldBuilder value(Object value)            { f.initValue(value); return this; }
        public FFieldBuilder editable(boolean editable)     { f.setEditable(editable); return this; }
        public FFieldBuilder validator(FFieldValidator v)   { f.setValidator(v); return this; }
        public FFieldBuilder converter(FFieldConverter c)   { f.setConverter(c); return this; }
        public FFieldBuilder description(String d)          { f.setDescription(d); return this; }
        public FFieldBuilder onChange(Consumer<Object> l)   { f.setOnChange(l); return this; }

        // ---- Typ+Wert-Kurzformen ----

        public FFieldBuilder string(String v)   { f.setType(FFieldType.STRING);  f.initValue(v); return this; }
        public FFieldBuilder number(Number v)   { f.setType(FFieldType.NUMBER);  f.initValue(v); return this; }
        public FFieldBuilder color(Color v)     { f.setType(FFieldType.COLOR);   f.initValue(v); return this; }
        public FFieldBuilder date(LocalDate v)  { f.setType(FFieldType.DATE);    f.initValue(v); return this; }
        public FFieldBuilder bool(boolean v)    { f.setType(FFieldType.BOOLEAN); f.initValue(Boolean.valueOf(v)); return this; }
        public FFieldBuilder enumValue(Enum<?> v) { f.setType(FFieldType.ENUM);  f.initValue(v); return this; }
        public FFieldBuilder list(List<String> v) { f.setType(FFieldType.LIST);  f.initValue(v); return this; }

        /** Schließt das Feld ab und kehrt zum Modell-Builder zurück. */
        public FDetailModelBuilder and() {
            model.addField(f);
            return FDetailModelBuilder.this;
        }
    }
}
