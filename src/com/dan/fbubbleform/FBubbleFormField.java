package com.dan.fbubbleform;

/**
 * Definition eines Eingabefeldes im FBubbleForm.
 */
public class FBubbleFormField {

    private final String key;
    private final String label;
    private final FBubbleFieldType type;
    private final String[] options;   // nur für COMBO

    public FBubbleFormField(String key, String label, FBubbleFieldType type) {
        this(key, label, type, null);
    }

    public FBubbleFormField(String key, String label, FBubbleFieldType type, String[] options) {
        this.key = key;
        this.label = label;
        this.type = type;
        this.options = options;
    }

    public String getKey()              { return key; }
    public String getLabel()            { return label; }
    public FBubbleFieldType getType()   { return type; }
    public String[] getOptions()        { return options; }

    // ---- Factory-Methoden ----

    public static FBubbleFormField text(String key, String label) {
        return new FBubbleFormField(key, label, FBubbleFieldType.TEXT);
    }

    public static FBubbleFormField number(String key, String label) {
        return new FBubbleFormField(key, label, FBubbleFieldType.NUMBER);
    }

    public static FBubbleFormField combo(String key, String label, String... options) {
        return new FBubbleFormField(key, label, FBubbleFieldType.COMBO, options);
    }

    public static FBubbleFormField date(String key, String label) {
        return new FBubbleFormField(key, label, FBubbleFieldType.DATE);
    }
}
