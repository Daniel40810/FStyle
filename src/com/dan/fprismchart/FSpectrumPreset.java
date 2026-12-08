package com.dan.fprismchart;

import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;
import java.awt.Color;

/**
 * Farbzuordnung der gebrochenen Strahlen.
 *
 * <p>{@link #VISIBLE} entspricht dem sichtbaren Spektrum (Rot → Violett) und ist die
 * physikalisch stimmige Voreinstellung. Die übrigen Presets bleiben näher am F-Stil-Theme.</p>
 *
 * @author com.dan
 */
public enum FSpectrumPreset {

    /** Sichtbares Spektrum: Rot (geringste Ablenkung) bis Violett (stärkste Ablenkung). */
    VISIBLE {
        @Override
        public Color colorAt(int index, int count) {
            float t = norm(index, count);
            // Rot (Hue 0) -> Violett (Hue 0.78); Sättigung leicht abfallend für Glas-Optik
            float hue = 0.0f + 0.78f * t;
            return Color.getHSBColor(hue, 0.86f - 0.10f * t, 1.0f);
        }
    },

    /** Warme Hälfte des Spektrums: Bernstein → Karmesin (F-Stil Weinrot-Ende). */
    WARM {
        @Override
        public Color colorAt(int index, int count) {
            float t = norm(index, count);
            return FColors.blend(new Color(0xFF, 0xC8, 0x4A), new Color(0xB3, 0x00, 0x1B), t);
        }
    },

    /** Kalte Hälfte: Türkis → Indigo. */
    COOL {
        @Override
        public Color colorAt(int index, int count) {
            float t = norm(index, count);
            return FColors.blend(new Color(0x4A, 0xF5, 0xE4), new Color(0x3B, 0x2C, 0xC8), t);
        }
    },

    /** Theme-gebunden: Primärfarbe → Akzentfarbe des aktiven {@link FTheme}. */
    THEME {
        @Override
        public Color colorAt(int index, int count) {
            FTheme theme = FTheme.getInstance();
            float t = norm(index, count);
            return FColors.blend(theme.getPrimary(), theme.getAccent(), t);
        }
    },

    /** Monochrom türkis, nur über Helligkeit differenziert (dezente Dashboards). */
    MONO {
        @Override
        public Color colorAt(int index, int count) {
            float t = norm(index, count);
            return FColors.blend(new Color(0x9C, 0xFF, 0xF6), new Color(0x00, 0x6A, 0x66), t);
        }
    };

    /**
     * @param index Segmentindex
     * @param count Gesamtzahl der Segmente
     * @return Grundfarbe des Strahls (ohne Hover-/Glow-Aufhellung)
     */
    public abstract Color colorAt(int index, int count);

    static float norm(int index, int count) {
        if (count <= 1) {
            return 0f;
        }
        float t = index / (float) (count - 1);
        return t < 0f ? 0f : (t > 1f ? 1f : t);
    }
}
