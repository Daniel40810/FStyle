package com.dan.ffilechooser;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Was die Vorschau von {@link FFileChooser} zu einer Datei zeigt: ein Bild oder einen Textanfang, darunter
 * einige Zeilen mit Eckdaten. Alles ist freiwillig.
 */
public final class FFilePreview {

    private final BufferedImage image;
    private final String text;
    private final List<String> details;

    private FFilePreview(BufferedImage image, String text, List<String> details) {
        this.image = image;
        this.text = text;
        this.details = List.copyOf(details);
    }

    /** Ein Bild, schon auf die gewünschte Größe gebracht, mit Zeilen darunter (etwa „1920 × 1080 Pixel“). */
    public static FFilePreview ofImage(BufferedImage image, String... details) {
        return new FFilePreview(image, null, zeilen(details));
    }

    /** Ein Textanfang mit Zeilen darunter. */
    public static FFilePreview ofText(String text, String... details) {
        return new FFilePreview(null, text, zeilen(details));
    }

    /** Nur Eckdaten. */
    public static FFilePreview ofDetails(String... details) {
        return new FFilePreview(null, null, zeilen(details));
    }

    private static List<String> zeilen(String... details) {
        List<String> l = new ArrayList<>();
        if (details != null) {
            for (String d : details) {
                if (d != null && !d.isBlank()) {
                    l.add(d);
                }
            }
        }
        return l;
    }

    /** Dieselbe Vorschau mit weiteren Zeilen davor (der Dialog setzt Art, Größe und Zeit dazu). */
    FFilePreview mit(List<String> davor) {
        List<String> l = new ArrayList<>(davor);
        l.addAll(details);
        return new FFilePreview(image, text, l);
    }

    public BufferedImage getImage() {
        return image;
    }

    public String getText() {
        return text;
    }

    public List<String> getDetails() {
        return details;
    }
}
