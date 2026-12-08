package com.dan.freactionchamber;

/**
 * Renderqualität der {@link FReactionChamber}. Bündelt die drei Stellschrauben, die zusammen
 * über Bildqualität und CPU-Last entscheiden — der Software-Rasterizer skaliert quadratisch mit
 * der Auflösung, deshalb ist {@code renderScale} der wirksamste Hebel.
 *
 * <p>Als Enum-Property bietet NetBeans im Property-Sheet automatisch ein Dropdown an.</p>
 *
 * <p>Java 8 kompatibel.</p>
 */
public enum FChamberQuality {

    /** Für GUI-Builder-Vorschau und schwache Hardware: halbe Auflösung, keine Schatten. */
    DRAFT(0.55f, 14, 4, false, 256),
    /** Standard: gute Rundung, weiche Schatten, volle Auflösung bis 900 px Breite. */
    BALANCED(1.0f, 24, 7, true, 512),
    /** Für Screenshots/Präsentationen: feine Tesselierung und große Shadow-Map. */
    HIGH(1.0f, 40, 12, true, 1024);

    private final float renderScale;
    private final int radialSegments;
    private final int capSegments;
    private final boolean shadows;
    private final int shadowMapSize;

    FChamberQuality(float renderScale, int radialSegments, int capSegments,
                     boolean shadows, int shadowMapSize) {
        this.renderScale = renderScale;
        this.radialSegments = radialSegments;
        this.capSegments = capSegments;
        this.shadows = shadows;
        this.shadowMapSize = shadowMapSize;
    }

    public float getRenderScale() {
        return renderScale;
    }

    public int getRadialSegments() {
        return radialSegments;
    }

    public int getCapSegments() {
        return capSegments;
    }

    public boolean isShadows() {
        return shadows;
    }

    public int getShadowMapSize() {
        return shadowMapSize;
    }
}
