package com.dan.fgeoattr;

import java.awt.Color;
import java.util.List;

/**
 * Abstraktion über die ColorAdmin-Farbzuordnung eines Features.
 *
 * Bewusst als Interface statt direkter {@code ColorAdminDAO}-Nutzung:
 * so bleibt der Editor headless testbar und in Umgebungen ohne
 * Oracle-Verbindung lauffähig (In-Memory-Implementierung).
 */
public interface FColorAdminBinding {

    /** Eine wählbare Farbe (entspricht einer Zeile aus {@code CA_COLOR}). */
    final class ColorOption {
        private final int colorId;
        private final String name;
        private final Color color;

        public ColorOption(int colorId, String name, Color color) {
            this.colorId = colorId;
            this.name = name;
            this.color = color;
        }

        public int getColorId() {
            return colorId;
        }

        public String getName() {
            return name;
        }

        public Color getColor() {
            return color;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    /** Auswählbare Farben (z. B. eine Palette oder alle Farben eines Tags). */
    List<ColorOption> availableColors();

    /** Aktuell zugeordnete Farbe des Features, oder null. */
    ColorOption findAssignedColor(String layerName, String featureId);

    /** Ordnet dem Feature eine Farbe zu ({@code CA_GEOM_COLOR}). */
    void assignColor(String layerName, String featureId, int colorId);
}
