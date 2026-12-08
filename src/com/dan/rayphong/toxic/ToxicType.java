package com.dan.rayphong.toxic;

import java.awt.Color;

/**
 * <b>ToxicType</b> — Formationstyp-Enum f&uuml;r den prozeduralen
 * Giftsumpf-Generator.
 *
 * <p>Der Giftsumpf ist thematisch ein Geschwister von {@link
 * com.dan.rayphong.swamp.SwampType} (organisches Material, kein {@link
 * com.dan.rayphong.TerrainFactory#faceted} bei den weichen Formen), setzt
 * aber ein eigenes Signature-Merkmal obendrauf, das kein anderes RayPhong-Biom
 * hat: <b>pulsierendes, additives Leuchten</b>. {@link ToxicShader} rechnet
 * dazu &uuml;ber der normalen Phong-Beleuchtung einen zeitabh&auml;ngigen
 * Gl&uuml;h-Term (&auml;hnlich Adern/Pusteln), der nicht multiplikativ von
 * Lichtquellen abh&auml;ngt, sondern additiv aufaddiert wird — die Formationen
 * leuchten also auch im Schatten schwach nach, wie Biolumineszenz. Gesteuert
 * &uuml;ber {@link #glowIntensity} und {@link #pulseSpeed}.</p>
 *
 * <h3>Typen</h3>
 * <ul>
 *   <li><b>GIANT_TOXIC_MUSHROOM</b> — riesiger Giftpilz, breiter &uuml;berh&auml;ngender Hut</li>
 *   <li><b>SPORE_STALK</b> — d&uuml;nner Stiel mit gl&uuml;hendem Sporenkopf</li>
 *   <li><b>GAS_VENT_ROCK</b> — zerkl&uuml;fteter Fels, aus Rissen entweicht Giftgas</li>
 *   <li><b>BLOATED_CARCASS</b> — aufgeblähter, verwesender Tierkadaver</li>
 *   <li><b>THORNVINE_KNOT</b> — verknoteter Giftdornenranken-Klumpen</li>
 *   <li><b>OOZE_BOULDER</b> — Felsblock, &uuml;berzogen von tropfendem Gift-Schleim</li>
 * </ul>
 *
 * @author com.dan
 */
public enum ToxicType {

    /**
     * Riesiger Giftpilz — schlanker Stiel, breiter &uuml;berh&auml;ngender Hut.
     */
    GIANT_TOXIC_MUSHROOM(
            6.5f, 1.0f, 0.50f, 0.24f,
            ToxicShape.MUSHROOM_CAP, 4, 4,
            new Color(0x5C, 0x3C, 0x74),   // Haut: giftiges Violett-Braun
            new Color(0x9C, 0xF0, 0x5C),   // Leuchten: giftgr&uuml;ne Lamellen
            new Color(0x1A, 0x22, 0x14),   // Schleim: dunkles Schwarzgr&uuml;n
            0.50f, 0.40f, 0.12f,
            0.65f, 0.9f,
            0.16f, 0.62f, 0.20f, 18f),

    /**
     * Sporenstiel — d&uuml;nn, mit gl&uuml;hendem, bulb&ouml;sem Sporenkopf.
     */
    SPORE_STALK(
            4.2f, 0.55f, 0.30f, 0.20f,
            ToxicShape.BULB_STALK, 3, 4,
            new Color(0x7C, 0x8C, 0x40),   // Haut: kr&auml;nkliches Gelbgr&uuml;n
            new Color(0xB4, 0xFC, 0x40),   // Leuchten: giftiges S&auml;uregr&uuml;n
            new Color(0x18, 0x20, 0x10),   // Schleim: fast schwarz
            0.35f, 0.25f, 0.08f,
            0.80f, 1.4f,
            0.18f, 0.64f, 0.14f, 12f),

    /**
     * Gasfels — zerkl&uuml;ftet, aus feinen Rissen entweicht leuchtendes Giftgas.
     */
    GAS_VENT_ROCK(
            5.0f, 1.8f, 0.55f, 0.50f,
            ToxicShape.CRAGGY_VENT, 5, 5,
            new Color(0x5C, 0x60, 0x50),   // Haut: korrodiertes Graugr&uuml;n
            new Color(0xD4, 0xE8, 0x50),   // Leuchten: gelbliches Gasglimmen
            new Color(0x14, 0x14, 0x10),   // Schleim: Teerschwarz
            0.15f, 0.50f, 0.25f,
            0.50f, 2.2f,
            0.20f, 0.60f, 0.18f, 16f),

    /**
     * Aufgebl&auml;hter Kadaver — verwesend, gasgebl&auml;ht, tief im Schlamm.
     */
    BLOATED_CARCASS(
            3.0f, 2.4f, 0.35f, 0.28f,
            ToxicShape.BLOATED_MASS, 4, 5,
            new Color(0x6C, 0x60, 0x4C),   // Haut: verwesendes Graubraun
            new Color(0xA0, 0xC8, 0x64),   // Leuchten: fahles Verwesungsgr&uuml;n
            new Color(0x1C, 0x18, 0x10),   // Schleim: dunkler Sumpf
            0.60f, 0.35f, 0.30f,
            0.35f, 0.6f,
            0.17f, 0.58f, 0.10f, 8f),

    /**
     * Dornenrankenknoten — dicht verknotet, giftige Dornenspitzen leuchten schwach.
     */
    THORNVINE_KNOT(
            4.8f, 1.0f, 0.25f, 0.55f,
            ToxicShape.THORN_TANGLE, 4, 6,
            new Color(0x38, 0x30, 0x20),   // Haut: dunkle Dornenrinde
            new Color(0xC8, 0x40, 0x9C),   // Leuchten: giftiges Magenta
            new Color(0x16, 0x14, 0x0E),   // Schleim: schwarzbraun
            0.20f, 0.20f, 0.06f,
            0.45f, 1.1f,
            0.15f, 0.60f, 0.22f, 26f),

    /**
     * Schleimfelsblock — glatt, komplett &uuml;berzogen von tropfendem Giftschleim.
     */
    OOZE_BOULDER(
            2.4f, 2.0f, 0.70f, 0.18f,
            ToxicShape.OOZE_MOUND, 3, 3,
            new Color(0x54, 0x5C, 0x48),   // Haut: schleimiges Steingr&uuml;n
            new Color(0x54, 0xE8, 0xC8),   // Leuchten: unheimliches T&uuml;rkis
            new Color(0x10, 0x1C, 0x18),   // Schleim: tiefes Schwarzgr&uuml;n
            0.10f, 0.80f, 0.55f,
            0.55f, 0.8f,
            0.20f, 0.55f, 0.30f, 40f);

    // ---------------------------------------------------------------- Felder

    /** Formationsh&ouml;he in Welt-Einheiten. */
    public final float height;

    /** Basisradius. */
    public final float baseRadius;

    /** Gipfelradius-Fraktion (bei Formen ohne eigenes Kopfprofil). */
    public final float tipFraction;

    /** Rauheit der Oberfl&auml;chen-Verformung. */
    public final float roughness;

    /** Profilform. */
    public final ToxicShape shape;

    /** Grob-Rausch-Oktaven (Gesamtform). */
    public final int octaves;

    /** Fein-Rausch-Oktaven (Detailtextur, siehe {@link ToxicMesh}). */
    public final int detailOctaves;

    /** Grundfarbe von Haut/Fels/Rinde. */
    public final Color skinColor;

    /** Leuchtfarbe der Pusteln/Adern/Risse (additiver Gl&uuml;h-Term). */
    public final Color glowColor;

    /** Farbe des tropfenden Giftschleims am Fu&szlig;. */
    public final Color oozeColor;

    /**
     * Pustel-/Blasenbedeckung (0–1). Steuert Fl&auml;chenanteil der
     * klumpigen Blob-Textur im {@link ToxicShader}.
     */
    public final float pustuleCoverage;

    /** N&auml;sse (0–1). Erh&ouml;ht Specular-Glanz in der Schleimzone. */
    public final float wetness;

    /** Anteil der H&ouml;he, der als Schleimfarbe erscheint (0–1, von unten). */
    public final float oozeFraction;

    /**
     * St&auml;rke des pulsierenden, additiven Leuchtens (0–1). Bei 0 ist die
     * Formation komplett dunkel (kein Biolumineszenz-Effekt).
     */
    public final float glowIntensity;

    /** Pulsfrequenz-Multiplikator f&uuml;r das Leuchten (siehe {@link ToxicShader}). */
    public final float pulseSpeed;

    // ---- Phong-Koeffizienten ----
    public final float ambientK;
    public final float diffuseK;
    public final float specularK;
    public final float shininess;

    // ---------------------------------------------------------------- Hilfs-Enum

    /**
     * Profilform der Giftsumpf-Formation.
     * <ul>
     *   <li>{@code MUSHROOM_CAP} — schlanker Stiel, breiter &uuml;berh&auml;ngender Hut</li>
     *   <li>{@code BULB_STALK} — d&uuml;nn, mit bulb&ouml;sem Kopf nahe der Spitze</li>
     *   <li>{@code CRAGGY_VENT} — zerkl&uuml;ftet, faceted (Gasrisse)</li>
     *   <li>{@code BLOATED_MASS} — breit, niedrig, unregelm&auml;&szlig;ig gew&ouml;lbt</li>
     *   <li>{@code THORN_TANGLE} — schlank mit scharfer, hochfrequenter Dornentextur</li>
     *   <li>{@code OOZE_MOUND} — runde Kuppel mit ausladendem Schleimsaum am Fu&szlig;</li>
     * </ul>
     */
    public enum ToxicShape { MUSHROOM_CAP, BULB_STALK, CRAGGY_VENT, BLOATED_MASS, THORN_TANGLE, OOZE_MOUND }

    // ---------------------------------------------------------------- Konstruktor

    ToxicType(float height, float baseRadius, float tipFraction, float roughness,
              ToxicShape shape, int octaves, int detailOctaves,
              Color skinColor, Color glowColor, Color oozeColor,
              float pustuleCoverage, float wetness, float oozeFraction,
              float glowIntensity, float pulseSpeed,
              float ambientK, float diffuseK, float specularK, float shininess) {
        this.height          = height;
        this.baseRadius      = baseRadius;
        this.tipFraction     = tipFraction;
        this.roughness       = roughness;
        this.shape           = shape;
        this.octaves         = octaves;
        this.detailOctaves   = detailOctaves;
        this.skinColor       = skinColor;
        this.glowColor       = glowColor;
        this.oozeColor       = oozeColor;
        this.pustuleCoverage = pustuleCoverage;
        this.wetness         = wetness;
        this.oozeFraction    = oozeFraction;
        this.glowIntensity   = glowIntensity;
        this.pulseSpeed      = pulseSpeed;
        this.ambientK        = ambientK;
        this.diffuseK        = diffuseK;
        this.specularK       = specularK;
        this.shininess       = shininess;
    }
}
