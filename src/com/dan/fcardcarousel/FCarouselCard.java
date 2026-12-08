package com.dan.fcardcarousel;

/**
 * Definition einer einzelnen Karte im FCardCarousel.
 */
public class FCarouselCard {

    private final String key;
    private final String label;
    private final String description;
    private final FCardFieldType type;
    private final String[] options;

    public FCarouselCard(String key, String label, String description,
                         FCardFieldType type, String[] options) {
        this.key = key;
        this.label = label;
        this.description = description;
        this.type = type;
        this.options = options;
    }

    public String getKey()              { return key; }
    public String getLabel()            { return label; }
    public String getDescription()      { return description; }
    public FCardFieldType getType()     { return type; }
    public String[] getOptions()        { return options; }

    // ---- Factory-Methoden ----

    public static FCarouselCard text(String key, String label, String description) {
        return new FCarouselCard(key, label, description, FCardFieldType.TEXT, null);
    }

    public static FCarouselCard number(String key, String label, String description) {
        return new FCarouselCard(key, label, description, FCardFieldType.NUMBER, null);
    }

    public static FCarouselCard combo(String key, String label, String description,
                                      String... options) {
        return new FCarouselCard(key, label, description, FCardFieldType.COMBO, options);
    }

    public static FCarouselCard date(String key, String label, String description) {
        return new FCarouselCard(key, label, description, FCardFieldType.DATE, null);
    }

    public static FCarouselCard multiline(String key, String label, String description) {
        return new FCarouselCard(key, label, description, FCardFieldType.MULTILINE, null);
    }
}
