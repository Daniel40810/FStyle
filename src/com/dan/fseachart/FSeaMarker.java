package com.dan.fseachart;

/**
 * Ein Datenpunkt (Messstation, Schiffsposition, Hafen, Gefahrenstelle), der als
 * Pin auf das beleuchtete Relief gesetzt wird. Die Position wird in
 * <b>normierten Rasterkoordinaten</b> {@code u,v ∈ [0,1]} angegeben:
 * {@code u} entlang der Ost-West-Achse (X), {@code v} entlang der Nord-Süd-Achse (Z).
 * So bleibt der Marker unabhängig von der Weltausdehnung des Modells korrekt verankert;
 * seine Höhe wird zur Renderzeit aus dem Höhenraster abgetastet.
 * <p>
 * Unveränderliches, JavaBean-taugliches Datenobjekt (Java 8, keine Records).
 *
 * @author com.dan
 */
public final class FSeaMarker {

    private final String label;
    private final float u;
    private final float v;
    private final FPinType type;
    private final float headingDeg;

    /**
     * @param label      Anzeigename (z. B. "Pegel Büsum", "MS Nordstern")
     * @param u          Ost-West-Rasterkoordinate 0..1
     * @param v          Nord-Süd-Rasterkoordinate 0..1
     * @param type       Art des Datenpunkts (bestimmt Farbe/Glyph)
     * @param headingDeg Kurs in Grad (nur für {@link FPinType#VESSEL} relevant, sonst 0)
     */
    public FSeaMarker(String label, float u, float v, FPinType type, float headingDeg) {
        this.label = label;
        this.u = clamp01(u);
        this.v = clamp01(v);
        this.type = type == null ? FPinType.STATION : type;
        this.headingDeg = headingDeg;
    }

    public FSeaMarker(String label, float u, float v, FPinType type) {
        this(label, u, v, type, 0f);
    }

    public String getLabel() {
        return label;
    }

    public float getU() {
        return u;
    }

    public float getV() {
        return v;
    }

    public FPinType getType() {
        return type;
    }

    public float getHeadingDeg() {
        return headingDeg;
    }

    private static float clamp01(float x) {
        if (x < 0f) {
            return 0f;
        }
        if (x > 1f) {
            return 1f;
        }
        return x;
    }

    @Override
    public String toString() {
        return "FSeaMarker{" + label + " (" + u + "," + v + ") " + type + "}";
    }
}
