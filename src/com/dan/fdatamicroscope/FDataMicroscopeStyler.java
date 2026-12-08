package com.dan.fdatamicroscope;

import java.awt.Color;

/**
 * Wiederverwendbares Aussehens-Preset fuer {@link FDataMicroscope}.
 *
 * <p>Setzt nur Properties — keine Model-Mutation, keine Timer. Die Presets
 * bilden typische Mikroskop-Arbeitsmodi nach: {@link #overview()} zum Suchen,
 * {@link #highPower()} fuer die Detailbetrachtung mit flacher Schaerfentiefe,
 * {@link #darkfield()} fuer den kontraststarken Dunkelfeld-Look und
 * {@link #thumbnail()} fuer ruhige Vorschaukacheln.</p>
 *
 * @author com.dan
 */
public final class FDataMicroscopeStyler {

    // --- Optik ---------------------------------------------------------
    public float magnification = 1.6f;
    public float focusPlane = 0f;
    public float depthOfField = 0.45f;
    public float lensDistortion = 0.22f;
    public float chromaticAberration = 0.35f;
    public float vignette = 0.62f;

    // --- Beleuchtung ---------------------------------------------------
    public float ambientIntensity = 0.34f;
    public float keyLightIntensity = 1.30f;
    public float fillLightIntensity = 0.60f;

    // --- Zellen --------------------------------------------------------
    public float minCellRadius = 0.013f;
    public float maxCellRadius = 0.055f;
    public int cellDetail = 14;
    public boolean showShadows = true;
    public int divisionAnimationMs = 780;

    // --- Schale und HUD ------------------------------------------------
    public boolean showGrid = true;
    public boolean showSpeckles = true;
    public boolean showReticle = true;
    public boolean showScaleBar = true;
    public boolean showFocusIndicator = true;

    // --- Interaktion ---------------------------------------------------
    public boolean interactive = true;
    public boolean showTooltip = true;
    public boolean animated = true;

    // --- Qualitaet -----------------------------------------------------
    public float renderScale = 1f;

    /** Farben; {@code null} bedeutet "aus dem Theme ableiten". */
    public Color dishColor;
    public Color mediumColor;
    public Color rimColor;
    public Color gridColor;

    /** Kategoriepalette; {@code null} = Standardpalette der Komponente. */
    public Color[] categoryPalette;

    public FDataMicroscopeStyler() {
    }

    public void apply(FDataMicroscope scope) {
        if (scope == null) {
            return;
        }
        scope.setMagnification(magnification);
        scope.setFocusPlane(focusPlane);
        scope.setDepthOfField(depthOfField);
        scope.setLensDistortion(lensDistortion);
        scope.setChromaticAberration(chromaticAberration);
        scope.setVignette(vignette);

        scope.setAmbientIntensity(ambientIntensity);
        scope.setKeyLightIntensity(keyLightIntensity);
        scope.setFillLightIntensity(fillLightIntensity);

        scope.setMinCellRadius(minCellRadius);
        scope.setMaxCellRadius(maxCellRadius);
        scope.setCellDetail(cellDetail);
        scope.setShowShadows(showShadows);
        scope.setDivisionAnimationMs(divisionAnimationMs);

        scope.setShowGrid(showGrid);
        scope.setShowSpeckles(showSpeckles);
        scope.setShowReticle(showReticle);
        scope.setShowScaleBar(showScaleBar);
        scope.setShowFocusIndicator(showFocusIndicator);

        scope.setInteractive(interactive);
        scope.setShowTooltip(showTooltip);
        scope.setAnimated(animated);
        scope.setRenderScale(renderScale);

        scope.setDishColor(dishColor);
        scope.setMediumColor(mediumColor);
        scope.setRimColor(rimColor);
        scope.setGridColor(gridColor);
        if (categoryPalette != null) {
            scope.setCategoryPalette(categoryPalette);
        }
    }

    /** Uebersicht: kleine Vergroesserung, tiefe Schaerfentiefe, alles scharf. */
    public static FDataMicroscopeStyler overview() {
        FDataMicroscopeStyler s = new FDataMicroscopeStyler();
        s.magnification = 1.15f;
        s.depthOfField = 0.85f;
        s.lensDistortion = 0.14f;
        s.chromaticAberration = 0.2f;
        return s;
    }

    /** Starke Vergroesserung: flache Schaerfentiefe, deutliche Randverzerrung. */
    public static FDataMicroscopeStyler highPower() {
        FDataMicroscopeStyler s = new FDataMicroscopeStyler();
        s.magnification = 3.4f;
        s.depthOfField = 0.20f;
        s.lensDistortion = 0.30f;
        s.chromaticAberration = 0.55f;
        s.keyLightIntensity = 1.55f;
        return s;
    }

    /** Dunkelfeld: fast schwarzer Grund, harte Glanzpunkte, kein Gitter. */
    public static FDataMicroscopeStyler darkfield() {
        FDataMicroscopeStyler s = new FDataMicroscopeStyler();
        s.magnification = 2.2f;
        s.depthOfField = 0.30f;
        s.ambientIntensity = 0.12f;
        s.keyLightIntensity = 1.9f;
        s.fillLightIntensity = 0.9f;
        s.vignette = 1f;
        s.showGrid = false;
        s.showSpeckles = false;
        s.dishColor = new Color(0x05, 0x08, 0x0B);
        s.mediumColor = new Color(0x06, 0x12, 0x14);
        return s;
    }

    /** Vorschaukachel: ruhig, ohne HUD, geringere Renderaufloesung. */
    public static FDataMicroscopeStyler thumbnail() {
        FDataMicroscopeStyler s = new FDataMicroscopeStyler();
        s.magnification = 1f;
        s.depthOfField = 1f;
        s.showReticle = false;
        s.showScaleBar = false;
        s.showFocusIndicator = false;
        s.showGrid = false;
        s.showShadows = false;
        s.interactive = false;
        s.showTooltip = false;
        s.cellDetail = 10;
        s.renderScale = 0.7f;
        return s;
    }
}
