package com.dan.fsonarscope;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ein einzelner Sonar-Kontakt in Polarkoordinaten relativ zur Scope-Mitte.
 *
 * <p>Peilung ({@link #getBearingDeg()}) wird nautisch gezaehlt: 0 = Norden (oben),
 * 90 = Osten (rechts). Die Entfernung ({@link #getRange()}) ist auf die Reichweite des
 * Modells normiert (0 = Mitte, 1 = Aussenrand).</p>
 */
public class FSonarContact {

    private String label = "Kontakt";
    private FSonarContactType type = FSonarContactType.ANOMALY;
    private double bearingDeg;
    private double range;
    private double depthMeters;
    private double strength = 1.0;
    private final List<String> details = new ArrayList<String>();

    public FSonarContact() {
    }

    public FSonarContact(String label, FSonarContactType type,
                         double bearingDeg, double range, double depthMeters) {
        this.label = label;
        this.type = type != null ? type : FSonarContactType.ANOMALY;
        setBearingDeg(bearingDeg);
        setRange(range);
        this.depthMeters = depthMeters;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public FSonarContactType getType() {
        return type;
    }

    public void setType(FSonarContactType type) {
        this.type = type != null ? type : FSonarContactType.ANOMALY;
    }

    /** Peilung in Grad, 0 = Nord (oben), im Uhrzeigersinn. */
    public double getBearingDeg() {
        return bearingDeg;
    }

    public void setBearingDeg(double bearingDeg) {
        double b = bearingDeg % 360.0;
        if (b < 0) {
            b += 360.0;
        }
        this.bearingDeg = b;
    }

    /** Normierte Entfernung 0..1 (1 = Aussenrand des Scopes). */
    public double getRange() {
        return range;
    }

    public void setRange(double range) {
        this.range = range < 0 ? 0 : (range > 1 ? 1 : range);
    }

    /** Tiefe des Kontakts in Metern (positiv nach unten). */
    public double getDepthMeters() {
        return depthMeters;
    }

    public void setDepthMeters(double depthMeters) {
        this.depthMeters = depthMeters;
    }

    /** Echostaerke 0..1 — skaliert Helligkeit und Glow des Blips. */
    public double getStrength() {
        return strength;
    }

    public void setStrength(double strength) {
        this.strength = strength < 0 ? 0 : (strength > 1 ? 1 : strength);
    }

    /** Zusatzzeilen fuer die Detailkarte (z. B. "Kurs 271", "Fahrt 12 kn"). */
    public List<String> getDetails() {
        return Collections.unmodifiableList(details);
    }

    public void addDetail(String line) {
        if (line != null) {
            details.add(line);
        }
    }

    public void clearDetails() {
        details.clear();
    }

    @Override
    public String toString() {
        return label + " (" + type.displayName + ")";
    }
}
