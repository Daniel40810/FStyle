package com.dan.forbitfield;

import java.awt.Color;

/**
 * Validierungs-/Anzeige-Zustand fuer {@link FOrbitField}.
 *
 * <p>Der Zustand steuert die Farbe des Orbit-Rings, die Puls-Frequenz und
 * optional eine Shake-Animation. Rein visuell &ndash; die Text-API des
 * {@code JTextField} ist davon nicht betroffen.</p>
 *
 * @author com.dan
 */
public enum FOrbitFieldState {

    /** Ruhezustand &ndash; Orbit-Ring in Tuerkis, ruhige Rotation. */
    DEFAULT(new Color(0x00, 0xB5, 0xAD), 1.0f, false),

    /** Erfolgreich validiert &ndash; gruener Ring, ruhige Rotation. */
    VALID(new Color(0x2E, 0xCC, 0x71), 1.0f, false),

    /** Warnung &ndash; gelber Ring, leicht schnelleres Pulsieren. */
    WARNING(new Color(0xF1, 0xC4, 0x0F), 1.3f, false),

    /** Fehler &ndash; roter Ring, schnelles Pulsieren + einmaliger Shake. */
    ERROR(new Color(0xE7, 0x4C, 0x3C), 1.6f, true),

    /** Ladezustand &ndash; violetter Ring, kreisender Planet als Spinner. */
    LOADING(new Color(0xA6, 0x7A, 0xE5), 1.0f, false);

    private final Color color;
    private final float pulseMultiplier;
    private final boolean shake;

    FOrbitFieldState(Color color, float pulseMultiplier, boolean shake) {
        this.color = color;
        this.pulseMultiplier = pulseMultiplier;
        this.shake = shake;
    }

    /** Grundfarbe des Orbit-Rings in diesem Zustand. */
    public Color getColor() {
        return color;
    }

    /** Multiplikator fuer die Puls-Frequenz (1.0 = Standard). */
    public float getPulseMultiplier() {
        return pulseMultiplier;
    }

    /** Ob dieser Zustand einen einmaligen horizontalen Shake ausloest. */
    public boolean isShake() {
        return shake;
    }
}
