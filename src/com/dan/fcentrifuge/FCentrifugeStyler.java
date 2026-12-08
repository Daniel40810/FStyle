package com.dan.fcentrifuge;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs- und Betriebs-Preset für die
 * {@link FCentrifuge}.
 *
 * <p>Die Presets bilden verschiedene Geräteklassen ab: eine Blutbank-Zentrifuge
 * läuft langsam und lange, eine Tischzentrifuge kurz und schnell, eine
 * Ultrazentrifuge dreht so hoch, dass der Rotor nur noch als Schliere zu sehen
 * ist.</p>
 *
 * <pre>{@code
 * FCentrifugeStyler.microfuge().apply(centrifuge);
 * }</pre>
 *
 * @author com.dan
 */
public class FCentrifugeStyler {

    // ---- Farben ------------------------------------------------------------

    public Color chamberColor   = new Color(0x0B, 0x10, 0x18);
    public Color rotorColor     = new Color(0x1B, 0x25, 0x30);
    public Color hubColor       = new Color(0x2C, 0x38, 0x46);
    public Color tubeRimColor   = new Color(140, 200, 255, 130);
    public Color lidColor       = new Color(0x9E, 0xD8, 0xFF, 30);
    public Color selectionColor = new Color(0x00, 0xE0, 0xD4);
    public Color warningColor   = new Color(0xFF, 0x6E, 0x8E);

    // ---- Aufbau ------------------------------------------------------------

    public FRotorType         rotorType = FRotorType.SWING_OUT;
    public FCentrifugePalette palette   = FCentrifugePalette.F_STYLE;

    public double hubRatio        = 0.17;
    public double tubeStartRatio  = 0.30;
    public double tubeLengthRatio = 0.52;
    public double tubeWidthRatio  = 0.115;
    public int    inspectorWidth  = 138;

    // ---- Betrieb -----------------------------------------------------------

    public double targetRpm      = 3200;
    public double accelRate      = 55;
    public double brakeRate      = 42;
    public double separationRate = 0.0055;
    public double runDuration    = 6.0;
    public double spinScale      = 0.00042;
    public double imbalanceLimit = 0.12;
    public double wobbleAmount   = 3.2;
    public int    blurGhosts     = 6;
    public double blurSpread     = 0.10;

    // ---- Ebenen ------------------------------------------------------------

    public boolean motionBlur       = true;
    public boolean lidVisible       = true;
    public boolean chamberVisible   = true;
    public boolean inspectorVisible = true;
    public boolean readoutVisible   = true;
    public boolean labelsVisible    = true;
    public boolean glassEffects     = true;
    public boolean safetyLock       = true;

    public FCentrifugeStyler() { }

    /** Überträgt das Preset auf eine Instanz. */
    public void apply(FCentrifuge c) {
        if (c == null) return;

        c.setChamberColor(chamberColor);
        c.setRotorColor(rotorColor);
        c.setHubColor(hubColor);
        c.setTubeRimColor(tubeRimColor);
        c.setLidColor(lidColor);
        c.setSelectionColor(selectionColor);
        c.setWarningColor(warningColor);

        c.setRotorType(rotorType);
        c.setPalette(palette);

        c.setHubRatio(hubRatio);
        c.setTubeStartRatio(tubeStartRatio);
        c.setTubeLengthRatio(tubeLengthRatio);
        c.setTubeWidthRatio(tubeWidthRatio);
        c.setInspectorWidth(inspectorWidth);

        c.setTargetRpm(targetRpm);
        c.setAccelRate(accelRate);
        c.setBrakeRate(brakeRate);
        c.setSeparationRate(separationRate);
        c.setRunDuration(runDuration);
        c.setSpinScale(spinScale);
        c.setImbalanceLimit(imbalanceLimit);
        c.setWobbleAmount(wobbleAmount);
        c.setBlurGhosts(blurGhosts);
        c.setBlurSpread(blurSpread);

        c.setMotionBlur(motionBlur);
        c.setLidVisible(lidVisible);
        c.setChamberVisible(chamberVisible);
        c.setInspectorVisible(inspectorVisible);
        c.setReadoutVisible(readoutVisible);
        c.setLabelsVisible(labelsVisible);
        c.setGlassEffects(glassEffects);
        c.setSafetyLock(safetyLock);
    }

    // ---- Presets -----------------------------------------------------------

    /** Grundeinstellung: Ausschwingrotor in Hausfarben. */
    public static FCentrifugeStyler fStyle() {
        return new FCentrifugeStyler();
    }

    /**
     * Blutbank &mdash; langsamer, langer Lauf im Ausschwingrotor, damit sich
     * Plasma, Buffy Coat und Erythrozyten sauber absetzen.
     */
    public static FCentrifugeStyler bloodBank() {
        FCentrifugeStyler s = new FCentrifugeStyler();
        s.palette = FCentrifugePalette.BLOOD;
        s.rotorType = FRotorType.SWING_OUT;
        s.targetRpm = 2800;
        s.accelRate = 32;
        s.brakeRate = 22;
        s.runDuration = 9.0;
        s.separationRate = 0.0060;
        s.chamberColor = new Color(0x10, 0x0C, 0x10);
        s.tubeWidthRatio = 0.125;
        return s;
    }

    /** Tischzentrifuge &mdash; kurzer, harter Spin im Festwinkelrotor. */
    public static FCentrifugeStyler microfuge() {
        FCentrifugeStyler s = new FCentrifugeStyler();
        s.palette = FCentrifugePalette.DENSITY;
        s.rotorType = FRotorType.FIXED_ANGLE;
        s.targetRpm = 13000;
        s.accelRate = 240;
        s.brakeRate = 200;
        s.runDuration = 3.5;
        s.separationRate = 0.0090;
        s.spinScale = 0.00016;
        s.blurGhosts = 8;
        s.tubeLengthRatio = 0.44;
        s.tubeWidthRatio = 0.10;
        return s;
    }

    /** Ultrazentrifuge &mdash; extreme Drehzahl, Rotor nur noch als Schliere. */
    public static FCentrifugeStyler ultracentrifuge() {
        FCentrifugeStyler s = new FCentrifugeStyler();
        s.palette = FCentrifugePalette.DENSITY;
        s.rotorType = FRotorType.VERTICAL;
        s.targetRpm = 60000;
        s.accelRate = 900;
        s.brakeRate = 700;
        s.runDuration = 5.0;
        s.separationRate = 0.0120;
        s.spinScale = 0.00004;
        s.blurGhosts = 12;
        s.blurSpread = 0.16;
        s.chamberColor = new Color(0x08, 0x0C, 0x14);
        s.imbalanceLimit = 0.05;      // hier ist Unwucht wirklich gefährlich
        return s;
    }

    /** Auswertung &mdash; ohne Deckel und Unschärfe, Röhrchen gut lesbar. */
    public static FCentrifugeStyler analytic() {
        FCentrifugeStyler s = new FCentrifugeStyler();
        s.palette = FCentrifugePalette.MONO;
        s.lidVisible = false;
        s.motionBlur = false;
        s.glassEffects = false;
        s.targetRpm = 2000;
        s.accelRate = 90;
        s.brakeRate = 90;
        s.runDuration = 3.0;
        s.tubeWidthRatio = 0.135;
        s.inspectorWidth = 168;
        return s;
    }

    /** Schauversuch &mdash; große Röhrchen, gemächlicher Lauf, viel Glas. */
    public static FCentrifugeStyler showpiece() {
        FCentrifugeStyler s = new FCentrifugeStyler();
        s.palette = FCentrifugePalette.F_STYLE;
        s.rotorType = FRotorType.SWING_OUT;
        s.targetRpm = 1600;
        s.accelRate = 18;
        s.brakeRate = 14;
        s.runDuration = 12.0;
        s.separationRate = 0.0075;
        s.spinScale = 0.00090;
        s.tubeLengthRatio = 0.56;
        s.tubeWidthRatio = 0.14;
        s.hubRatio = 0.19;
        return s;
    }
}
