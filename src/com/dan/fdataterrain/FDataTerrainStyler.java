package com.dan.fdataterrain;

import java.awt.Color;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FDataTerrain}.
 *
 * <p>Setzt in einem Aufruf Palette, Farbmodus, Überhöhung, Beleuchtung und Gitter — die
 * Komponente selbst bleibt frei von Preset-Wissen. Der Styler mutiert keine Models und
 * startet keine Timer; er ruft ausschließlich Setter der Komponente.</p>
 *
 * <pre>
 * FDataTerrainStyler.correlation().apply(terrain);
 * </pre>
 */
public class FDataTerrainStyler {

    public FTerrainPalette palette = FTerrainPalette.WINE_TEAL;
    public FTerrainColorMode colorMode = FTerrainColorMode.HEIGHT;
    public FTerrainQuality quality = FTerrainQuality.BALANCED;

    public float heightScale = 1.35f;
    public float ambientIntensity = 0.34f;
    public float specularStrength = 0.35f;
    public float shininess = 42f;
    public float rimIntensity = 0.18f;

    public boolean showBase = true;
    public boolean showGround = false;
    public boolean showGrid = false;
    public boolean showLegend = true;
    public boolean showTooltip = true;

    public Color gridColor = new Color(0x0A, 0x0F, 0x14);
    public float gridWidth = 0.055f;
    public String valuePattern = "0.###";

    public FDataTerrainStyler() {
    }

    public void apply(FDataTerrain terrain) {
        if (terrain == null) {
            return;
        }
        terrain.setPalette(palette);
        terrain.setColorMode(colorMode);
        terrain.setQuality(quality);
        terrain.setHeightScale(heightScale);
        terrain.setAmbientIntensity(ambientIntensity);
        terrain.setSpecularStrength(specularStrength);
        terrain.setShininess(shininess);
        terrain.setRimIntensity(rimIntensity);
        terrain.setShowBase(showBase);
        terrain.setShowGround(showGround);
        terrain.setShowGrid(showGrid);
        terrain.setShowLegend(showLegend);
        terrain.setShowTooltip(showTooltip);
        terrain.setGridColor(gridColor);
        terrain.setGridWidth(gridWidth);
        terrain.setValuePattern(valuePattern);
    }

    // ---- Presets --------------------------------------------------------

    /** Hausfarben, weiche Landschaft, ohne Gitter — der Standard-Look. */
    public static FDataTerrainStyler standard() {
        return new FDataTerrainStyler();
    }

    /**
     * Korrelationsmatrix: divergierende Rampe, flachere Überhöhung, sichtbares Zellgitter.
     * Der Wertebereich sollte im Model symmetrisch gesetzt werden
     * ({@code setValueRange(-1, 1)}), damit die neutrale Mitte auf 0 fällt.
     */
    public static FDataTerrainStyler correlation() {
        FDataTerrainStyler s = new FDataTerrainStyler();
        s.palette = FTerrainPalette.DIVERGING;
        s.heightScale = 0.95f;
        s.showGrid = true;
        s.valuePattern = "0.00";
        return s;
    }

    /** Heatmap-Charakter: heiße Rampe, starke Überhöhung, matte Oberfläche. */
    public static FDataTerrainStyler heatmap() {
        FDataTerrainStyler s = new FDataTerrainStyler();
        s.palette = FTerrainPalette.HEAT;
        s.heightScale = 1.7f;
        s.specularStrength = 0.18f;
        s.shininess = 18f;
        return s;
    }

    /** Kartographischer Look mit Boden und Schatten, für Präsentationsbilder. */
    public static FDataTerrainStyler cartographic() {
        FDataTerrainStyler s = new FDataTerrainStyler();
        s.palette = FTerrainPalette.TERRAIN;
        s.quality = FTerrainQuality.HIGH;
        s.showGround = true;
        s.heightScale = 1.5f;
        s.rimIntensity = 0.08f;
        return s;
    }

    /** Struktur statt Werte: Steigungsfärbung, kräftiger Glanz, kein Gitter. */
    public static FDataTerrainStyler structure() {
        FDataTerrainStyler s = new FDataTerrainStyler();
        s.palette = FTerrainPalette.ICE;
        s.colorMode = FTerrainColorMode.SLOPE;
        s.specularStrength = 0.6f;
        s.shininess = 80f;
        return s;
    }

    /**
     * Passend zu {@link FTerrainSamples#mittelgebirge()}: Geländepalette mit Schneegrenze,
     * moderate Überhöhung (echte Höhen brauchen keine Dramatisierung) und matte Oberfläche.
     *
     * <p>Bewusst <b>ohne</b> Bodenebene: die ist mehr als doppelt so groß wie das Gelände und
     * zieht als dunkle Fläche allen Blick auf sich, während der Sockel die Landschaft schon
     * ausreichend erdet. Auch ohne Gitter — bei 96 × 128 Zellen würde es die Hänge
     * zukleistern.</p>
     *
     * <p>Der Datensatz liefert echte Meter über NN; {@code valuePattern} formatiert sie
     * entsprechend, statt dimensionslose Zahlen anzuzeigen.</p>
     */
    public static FDataTerrainStyler mittelgebirge() {
        FDataTerrainStyler s = new FDataTerrainStyler();
        s.palette = FTerrainPalette.MITTELGEBIRGE;
        s.heightScale = 1.15f;
        s.specularStrength = 0.10f;
        s.shininess = 12f;
        s.rimIntensity = 0.06f;
        s.ambientIntensity = 0.42f;
        s.showGround = false;
        s.showGrid = false;
        s.valuePattern = "0 'm ü. NN'";
        return s;
    }

    /** Schnellste Stufe für große Matrizen oder schwache Rechner. */
    public static FDataTerrainStyler performance() {
        FDataTerrainStyler s = new FDataTerrainStyler();
        s.quality = FTerrainQuality.DRAFT;
        s.rimIntensity = 0f;
        s.showLegend = false;
        return s;
    }
}
