package com.dan.fhelixinput;

/**
 * Definition eines Eingabefeldes im FHelixInput.
 */
public class FHelixFormField {

    private final String key;
    private final String label;
    private final FHelixFieldType type;
    private final String[] options;

    public FHelixFormField(String key, String label, FHelixFieldType type, String[] options) {
        this.key = key;
        this.label = label;
        this.type = type;
        this.options = options;
    }

    public String getKey()             { return key; }
    public String getLabel()           { return label; }
    public FHelixFieldType getType()   { return type; }
    public String[] getOptions()       { return options; }

    public static FHelixFormField text(String key, String label) {
        return new FHelixFormField(key, label, FHelixFieldType.TEXT, null);
    }

    public static FHelixFormField number(String key, String label) {
        return new FHelixFormField(key, label, FHelixFieldType.NUMBER, null);
    }

    public static FHelixFormField combo(String key, String label, String... opts) {
        return new FHelixFormField(key, label, FHelixFieldType.COMBO, opts);
    }

    public static FHelixFormField date(String key, String label) {
        return new FHelixFormField(key, label, FHelixFieldType.DATE, null);
    }
}
