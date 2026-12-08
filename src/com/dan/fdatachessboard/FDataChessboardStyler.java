package com.dan.fdatachessboard;

/**
 * Wiederverwendbares Erscheinungs-Preset für {@link FDataChessboard}. Der Styler setzt
 * ausschließlich Properties der Komponente — er fasst weder das Model an noch startet er Timer.
 *
 * <p>Als JavaBean nutzbar: no-arg Konstruktor, öffentliche Felder, die vor
 * {@link #apply(FDataChessboard)} beliebig angepasst werden können.</p>
 *
 * @author com.dan
 */
public final class FDataChessboardStyler {

    public FBoardColorScale colorScale = FBoardColorScale.SEQUENTIAL;
    public FBoardHeightMode heightMode = FBoardHeightMode.VALUE;
    public FPieceShape defaultShape = FPieceShape.PAWN;
    public float minPieceHeight = 0.22f;
    public float maxPieceHeight = 1.70f;
    public float pieceRadiusScale = 0.46f;
    public float ambientIntensity = 0.34f;
    public boolean showShadows = true;
    public int shadowMapSize = 768;
    public int pieceQuality = 20;
    public boolean showLabels = true;
    public boolean showLegend = true;
    public boolean showTooltip = true;
    public boolean autoRotate = false;
    public boolean animated = true;
    public float pitch = 0.62f;
    public float distance = 12f;

    public FDataChessboardStyler() {
    }

    public void apply(FDataChessboard board) {
        board.beginUpdate();
        try {
            applyProperties(board);
        } finally {
            board.endUpdate();
        }
    }

    private void applyProperties(FDataChessboard board) {
        board.setColorScale(colorScale);
        board.setHeightMode(heightMode);
        board.setDefaultShape(defaultShape);
        board.setMinPieceHeight(minPieceHeight);
        board.setMaxPieceHeight(maxPieceHeight);
        board.setPieceRadiusScale(pieceRadiusScale);
        board.setAmbientIntensity(ambientIntensity);
        board.setShowShadows(showShadows);
        board.setShadowMapSize(shadowMapSize);
        board.setPieceQuality(pieceQuality);
        board.setShowLabels(showLabels);
        board.setShowLegend(showLegend);
        board.setShowTooltip(showTooltip);
        board.setAnimated(animated);
        board.setAutoRotate(autoRotate);
        board.setPitch(pitch);
        board.setDistance(distance);
    }

    /**
     * Korrelationsmatrix: divergierende Skala um Null, flache Kamera und niedrige Figuren —
     * so bleiben Vorzeichen und Betrag gleichzeitig ablesbar.
     */
    public static FDataChessboardStyler correlation() {
        FDataChessboardStyler s = new FDataChessboardStyler();
        s.colorScale = FBoardColorScale.DIVERGING;
        s.heightMode = FBoardHeightMode.MAGNITUDE;
        s.defaultShape = FPieceShape.TOWER;
        s.minPieceHeight = 0.10f;
        s.maxPieceHeight = 1.25f;
        s.pitch = 0.52f;
        return s;
    }

    /** Klassische Heatmap-Lesart: sequenzielle Rampe, kräftige Höhenspreizung, Vogelperspektive. */
    public static FDataChessboardStyler heatmap() {
        FDataChessboardStyler s = new FDataChessboardStyler();
        s.colorScale = FBoardColorScale.SEQUENTIAL;
        s.defaultShape = FPieceShape.PAWN;
        s.maxPieceHeight = 2.0f;
        s.pitch = 0.85f;
        return s;
    }

    /**
     * Präsentationsmodus: hohe Renderqualität, große Shadow Map, langsame Auto-Rotation.
     * Bewusst teurer als die interaktiven Presets.
     */
    public static FDataChessboardStyler presentation() {
        FDataChessboardStyler s = new FDataChessboardStyler();
        s.defaultShape = FPieceShape.QUEEN;
        s.pieceQuality = 34;
        s.shadowMapSize = 1280;
        s.ambientIntensity = 0.28f;
        s.autoRotate = true;
        s.pitch = 0.45f;
        return s;
    }

    /**
     * Kompakte Vorschaukachel: keine Beschriftung, keine Legende, günstigste Geometrie und
     * keine Schatten — für Listen und Dashboards mit vielen kleinen Brettern.
     */
    public static FDataChessboardStyler thumbnail() {
        FDataChessboardStyler s = new FDataChessboardStyler();
        s.showLabels = false;
        s.showLegend = false;
        s.showTooltip = false;
        s.showShadows = false;
        s.pieceQuality = 10;
        s.defaultShape = FPieceShape.TOWER;
        s.pitch = 0.70f;
        s.distance = 10f;
        return s;
    }
}
