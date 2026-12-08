package com.dan.fprogressring;

/**
 * Vorkonfiguriertes Aussehens-Preset fuer {@link FProgressRing} (Styler-Muster).
 * Setzt nur Groesse/Stroke/Glow/Label-Properties, mutiert kein Model.
 */
public enum FProgressRingPreset {

    /** Klein, kein Glow, Prozent – z. B. eingebettet in Tabellenzeilen. */
    SUBTLE(64, 6f, false, 0.4f, FProgressRingLabelFormatter.percent()),

    /** Klassischer Standard-Look. */
    STANDARD(96, 10f, true, 0.55f, FProgressRingLabelFormatter.percent()),

    /** Gross, glühend, zeigt absoluten Wert – fuer Dashboards/Modal-Dialoge. */
    PROMINENT(140, 14f, true, 0.8f, FProgressRingLabelFormatter.value());

    public final int diameter;
    public final float ringStroke;
    public final boolean glowEnabled;
    public final float glowIntensity;
    public final FProgressRingLabelFormatter labelFormatter;

    FProgressRingPreset(int diameter, float ringStroke, boolean glowEnabled,
                         float glowIntensity, FProgressRingLabelFormatter labelFormatter) {
        this.diameter = diameter;
        this.ringStroke = ringStroke;
        this.glowEnabled = glowEnabled;
        this.glowIntensity = glowIntensity;
        this.labelFormatter = labelFormatter;
    }

    public void apply(FProgressRing ring) {
        ring.setDiameter(diameter);
        ring.setRingStroke(ringStroke);
        ring.setGlowEnabled(glowEnabled);
        ring.setGlowIntensity(glowIntensity);
        ring.setLabelFormatter(labelFormatter);
    }

    public FProgressRing build(FProgressRingVariant variant) {
        FProgressRing ring = new FProgressRing(variant);
        apply(ring);
        return ring;
    }
}
