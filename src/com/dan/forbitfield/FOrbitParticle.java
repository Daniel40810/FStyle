package com.dan.forbitfield;

/**
 * Interne, veraenderliche Partikel-Datenklasse fuer {@link FOrbitField}.
 *
 * <p>Wird fuer drei Zwecke wiederverwendet und ueber {@link Kind} unterschieden:</p>
 * <ul>
 *   <li>{@link Kind#STAR} &ndash; ruhig flimmernde Hintergrundsterne.</li>
 *   <li>{@link Kind#DEBRIS} &ndash; Zerstaeubungs-Partikel beim Loeschen von
 *       Zeichen (Backspace / Delete).</li>
 *   <li>{@link Kind#TRAIL} &ndash; Kometenspur des Planet-Cursors.</li>
 * </ul>
 *
 * <p>Package-private &ndash; interner Implementierungs-Baustein.</p>
 *
 * @author com.dan
 */
final class FOrbitParticle {

    /** Rolle des Partikels in der Animation. */
    enum Kind { STAR, DEBRIS, TRAIL }

    Kind kind;

    /** Position in Pixeln. */
    float x, y;

    /** Geschwindigkeit in Pixeln pro Frame (nur DEBRIS/TRAIL). */
    float vx, vy;

    /** Aktueller Radius/Groesse. */
    float radius;

    /** Alpha 0..1. */
    float alpha;

    /** Lebensdauer 0..1 (1 = frisch, 0 = tot). Nur DEBRIS/TRAIL. */
    float life = 1f;

    /** Phasenversatz fuer Flimmern (Sterne). */
    float phase;

    /** Flimmer-Frequenz (Sterne). */
    float twinkleSpeed;

    /** Basis-Alpha fuer Sterne (das flimmert dann darum). */
    float baseAlpha;
}
