package com.dan.rayphong.particles;

/**
 * <b>Particle</b> — ein einzelnes, wiederverwendbares Partikel im Object-Pool.
 *
 * <p>Alle Felder sind öffentlich und veränderbar, damit der {@link ParticleSystem}-Pool
 * ohne Heap-Allokationen arbeiten kann: statt neue Objekte anzulegen werden inaktive
 * Partikel per {@code active = true} reaktiviert und ihre Felder überschrieben.</p>
 *
 * <h3>Lebenszyklus</h3>
 * <pre>
 *   initParticle() → active=true, life=maxLife
 *   update()-Schleife: life -= dt  (jede Sekunde)
 *   wenn life ≤ 0 → active = false  (Partikel kehrt in Pool zurück)
 * </pre>
 *
 * <h3>Farbe</h3>
 * <p>Farbe wird von {@code startArgb} nach {@code endArgb} über die Lebenszeit
 * interpoliert. Beide Werte sind im ARGB-Format verpackt
 * ({@code 0xAARRGGBB}). Das Alpha-Byte wird mit interpoliert — so können
 * Partikel sanft aus- oder einblenden.</p>
 *
 * @author com.dan
 */
public final class Particle {

    // ---------------------------------------------------------------- Position

    /** Weltkoordinate X (Meter). */
    public float x;
    /** Weltkoordinate Y (Meter). */
    public float y;
    /** Weltkoordinate Z (Meter). */
    public float z;

    // ---------------------------------------------------------------- Geschwindigkeit

    /** Geschwindigkeit in X-Richtung (m/s). */
    public float vx;
    /** Geschwindigkeit in Y-Richtung (m/s). */
    public float vy;
    /** Geschwindigkeit in Z-Richtung (m/s). */
    public float vz;

    // ---------------------------------------------------------------- Beschleunigung

    /** Beschleunigung in X-Richtung (m/s²). Typisch 0 oder Wind. */
    public float ax;
    /** Beschleunigung in Y-Richtung (m/s²). Typisch -9.81 (Schwerkraft) oder Auftrieb. */
    public float ay;
    /** Beschleunigung in Z-Richtung (m/s²). Typisch 0 oder Wind. */
    public float az;

    // ---------------------------------------------------------------- Darstellung

    /**
     * Billboard-Halbgröße in Welt-Einheiten.
     * Der Renderer zeichnet ein (2*size × 2*size)-Pixel-Quadrat (gerundet).
     */
    public float size;

    /**
     * Aktuelle Rotation des Billboards um die Blickachse (Bogenmaß).
     * Wird pro Frame um {@link #spinSpeed} erhöht; beeinflusst heute nur
     * quadratische Billboards minimal — reserviert für texturierte Sprites.
     */
    public float spin;

    /** Rotationsgeschwindigkeit (Bogenmaß/s). */
    public float spinSpeed;

    // ---------------------------------------------------------------- Lebenszeit

    /** Verbleibende Lebenszeit (Sekunden). Wird von {@link ParticleSystem} dekrementiert. */
    public float life;

    /** Gesamte Lebenszeit bei Spawn (Sekunden). Unveränderlich nach {@code initParticle}. */
    public float maxLife;

    // ---------------------------------------------------------------- Farbe

    /**
     * Startfarbe (bei life == maxLife) im ARGB-Format ({@code 0xAARRGGBB}).
     */
    public int startArgb;

    /**
     * Endfarbe (bei life == 0) im ARGB-Format ({@code 0xAARRGGBB}).
     */
    public int endArgb;

    // ---------------------------------------------------------------- Pool-Steuerung

    /** {@code true}: Partikel ist aktiv und wird gerendert + aktualisiert. */
    public boolean active;

    // ---------------------------------------------------------------- Berechnungen

    /**
     * Lebenszeit-Verhältnis: {@code 1.0} bei Spawn, {@code 0.0} bei Tod.
     *
     * @return Wert im Bereich [0, 1]; wird auf diesen Bereich geklemmt.
     */
    public float lifeRatio() {
        if (maxLife <= 0f) return 0f;
        float r = life / maxLife;
        return r < 0f ? 0f : (r > 1f ? 1f : r);
    }

    /**
     * Interpolierte Farbe für den aktuellen Lebens-Fortschritt.
     *
     * <p>Interpoliert jede ARGB-Komponente einzeln linear zwischen
     * {@link #startArgb} (frisch) und {@link #endArgb} (kurz vor Tod).</p>
     *
     * @return Farbe als {@code 0xAARRGGBB}.
     */
    public int currentArgb() {
        float t = lifeRatio();   // 1.0 = jung, 0.0 = sterbend
        // Invertiert: bei t=1 dominiert start, bei t=0 dominiert end
        float u = 1f - t;        // 0.0 = jung, 1.0 = sterbend  (blend-Faktor Richtung end)

        int sA = (startArgb >> 24) & 0xFF;
        int sR = (startArgb >> 16) & 0xFF;
        int sG = (startArgb >>  8) & 0xFF;
        int sB =  startArgb        & 0xFF;

        int eA = (endArgb >> 24) & 0xFF;
        int eR = (endArgb >> 16) & 0xFF;
        int eG = (endArgb >>  8) & 0xFF;
        int eB =  endArgb        & 0xFF;

        int a = (int)(sA + (eA - sA) * u);
        int r = (int)(sR + (eR - sR) * u);
        int g = (int)(sG + (eG - sG) * u);
        int b = (int)(sB + (eB - sB) * u);

        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    // ---------------------------------------------------------------- Object

    @Override
    public String toString() {
        return "Particle{pos=(" + x + "," + y + "," + z + ") life=" + life + "/" + maxLife
                + " active=" + active + "}";
    }
}
