package com.dan.fthreedviewer;

/** Wiederverwendbares Preset für {@link FThreeDViewer}. */
public final class FThreeDViewerStyler {

    public boolean showGround = true;
    public boolean autoRotate = false;
    public float distance = 5.5f;

    public FThreeDViewerStyler() {
    }

    public void apply(FThreeDViewer viewer) {
        viewer.setShowGround(showGround);
        viewer.setAutoRotate(autoRotate);
        viewer.setDistance(distance);
    }

    /** Kompakte Vorschau-Kachel (z. B. Listen-Thumbnail): Auto-Rotate, kein Boden. */
    public static FThreeDViewerStyler thumbnail() {
        FThreeDViewerStyler s = new FThreeDViewerStyler();
        s.showGround = false;
        s.autoRotate = true;
        s.distance = 4.5f;
        return s;
    }

    /** Ruhige Inspektor-Ansicht: Boden für Tiefenwahrnehmung, keine Auto-Rotation. */
    public static FThreeDViewerStyler inspector() {
        FThreeDViewerStyler s = new FThreeDViewerStyler();
        s.showGround = true;
        s.autoRotate = false;
        s.distance = 6f;
        return s;
    }
}
