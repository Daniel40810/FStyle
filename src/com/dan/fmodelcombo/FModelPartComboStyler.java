package com.dan.fmodelcombo;

import java.awt.Color;

/**
 * FModelPartComboStyler &mdash; wiederverwendbares Aussehens-Preset fuer
 * {@link FModelPartComboBox}: Hervorhebungsfarben und Start-Kamerawinkel in einem Aufruf setzen.
 *
 * @author com.dan
 */
public final class FModelPartComboStyler {

    public Color selectedEmissionColor = new Color(0x00, 0xB5, 0xAD);
    public float selectedEmissionStrength = 0.55f;
    public Color hoverEmissionColor = new Color(0x00, 0xB5, 0xAD);
    public float hoverEmissionStrength = 0.22f;
    public float initialYawDeg = 28f;
    public float initialPitchDeg = 18f;

    public FModelPartComboStyler() {
    }

    public void apply(FModelPartComboBox box) {
        box.setSelectedEmissionColor(selectedEmissionColor);
        box.setSelectedEmissionStrength(selectedEmissionStrength);
        box.setHoverEmissionColor(hoverEmissionColor);
        box.setHoverEmissionStrength(hoverEmissionStrength);
        box.setCameraYaw(initialYawDeg);
        box.setCameraPitch(initialPitchDeg);
    }
}
