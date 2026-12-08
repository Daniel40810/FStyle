package com.dan.fgravityform;

/**
 * Definition eines Eingabefeldes im FGravityForm.
 */
public class FGravityFormField {

    private final String key;
    private final String label;
    private final FGravityFieldType type;
    private final String[] options;

    public FGravityFormField(String key, String label, FGravityFieldType type, String[] options) {
        this.key = key;
        this.label = label;
        this.type = type;
        this.options = options;
    }

    public String getKey()              { return key; }
    public String getLabel()            { return label; }
    public FGravityFieldType getType()  { return type; }
    public String[] getOptions()        { return options; }

    public static FGravityFormField text(String key, String label) {
        return new FGravityFormField(key, label, FGravityFieldType.TEXT, null);
    }

    public static FGravityFormField number(String key, String label) {
        return new FGravityFormField(key, label, FGravityFieldType.NUMBER, null);
    }

    public static FGravityFormField combo(String key, String label, String... options) {
        return new FGravityFormField(key, label, FGravityFieldType.COMBO, options);
    }

    public static FGravityFormField date(String key, String label) {
        return new FGravityFormField(key, label, FGravityFieldType.DATE, null);
    }
}
