package com.dan.fharborbasin;

/**
 * Ein Schiff im Hafenbecken — die Datenzeile des Dashboards.
 *
 * <p>Visuelle Abbildung der Kennzahlen:</p>
 * <ul>
 *   <li>{@link #getVolume() volume} → Schiffsgröße (Länge und Breite des Rumpfs)</li>
 *   <li>{@link #getUtilization() utilization} → Tiefgang (wie tief der Rumpf im Wasser liegt)</li>
 *   <li>{@link #getCategory() category} → Rumpffarbe</li>
 *   <li>{@link #getState() state} → Bewegung (Ein-/Ausfahrt) bzw. Kran-Aktivität</li>
 * </ul>
 *
 * <p>{@link #getVoyageProgress() voyageProgress} ist reiner Animationszustand (0..1 entlang der
 * Fahrrinne) und wird von {@link DefaultFHarborBasinModel#tick(float)} fortgeschrieben.</p>
 */
public class FShip {

    private String id;
    private String name;
    private FShipCategory category;
    private double volume;
    private double utilization;
    private FShipState state;
    private String berthId;

    private float voyageProgress;
    private double throughput;
    private String detail;

    /** No-arg Konstruktor für JavaBean-/Palette-Nutzung. */
    public FShip() {
        this("S0", "Schiff", FShipCategory.BULK, 0.5, 0.5);
    }

    public FShip(String id, String name, FShipCategory category, double volume, double utilization) {
        this.id = id;
        this.name = name;
        this.category = category == null ? FShipCategory.BULK : category;
        this.volume = clamp01(volume);
        this.utilization = clamp01(utilization);
        this.state = FShipState.BERTHED;
        this.voyageProgress = 1f;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public FShipCategory getCategory() {
        return category;
    }

    public void setCategory(FShipCategory category) {
        this.category = category == null ? FShipCategory.BULK : category;
    }

    /** Datenmenge, normiert 0..1 — steuert die Schiffsgröße. */
    public double getVolume() {
        return volume;
    }

    public void setVolume(double volume) {
        this.volume = clamp01(volume);
    }

    /** Auslastung, normiert 0..1 — steuert den Tiefgang. */
    public double getUtilization() {
        return utilization;
    }

    public void setUtilization(double utilization) {
        this.utilization = clamp01(utilization);
    }

    public FShipState getState() {
        return state;
    }

    public void setState(FShipState state) {
        this.state = state == null ? FShipState.BERTHED : state;
    }

    /** Id des belegten {@link FBerth}, oder {@code null} wenn kein Liegeplatz zugewiesen ist. */
    public String getBerthId() {
        return berthId;
    }

    public void setBerthId(String berthId) {
        this.berthId = berthId;
    }

    /**
     * Animationsfortschritt 0..1 entlang der Fahrrinne: 0 = Hafeneinfahrt, 1 = am Liegeplatz.
     * Wird bei {@link FShipState#DEPARTING} rückwärts gefahren.
     */
    public float getVoyageProgress() {
        return voyageProgress;
    }

    public void setVoyageProgress(float voyageProgress) {
        this.voyageProgress = (float) clamp01(voyageProgress);
    }

    /** Freie Kennzahl für den Tooltip (z. B. Durchsatz in Einheiten/Stunde). */
    public double getThroughput() {
        return throughput;
    }

    public void setThroughput(double throughput) {
        this.throughput = throughput;
    }

    /** Freier Zusatztext für den Tooltip (z. B. Pipeline-Name). */
    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    private static double clamp01(double v) {
        if (v < 0) {
            return 0;
        }
        if (v > 1) {
            return 1;
        }
        return v;
    }

    @Override
    public String toString() {
        return name;
    }
}
