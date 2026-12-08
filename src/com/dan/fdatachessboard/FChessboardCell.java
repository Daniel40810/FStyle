package com.dan.fdatachessboard;

import java.io.Serializable;

/**
 * Ein Datenpunkt der Schachbrett-Matrix: die Figur auf genau einem Feld.
 *
 * <p>Kodierung: {@link #getRow() Zeile} und {@link #getColumn() Spalte} sind die beiden
 * Matrixdimensionen, {@link #getValue() value} steuert die Figurenhöhe,
 * {@link #getMaterial() material} ist die dritte, kategoriale Dimension und
 * {@link #getShape() shape} die optionale Formkodierung (fällt auf die Standardform der
 * Komponente zurück, wenn {@code null}).</p>
 *
 * @author com.dan
 */
public class FChessboardCell implements Serializable {

    private static final long serialVersionUID = 1L;

    private int row;
    private int column;
    private double value;
    private String label;
    private FPieceMaterial material = FPieceMaterial.MATTE;
    private FPieceShape shape;

    /** JavaBean-Konstruktor. */
    public FChessboardCell() {
    }

    public FChessboardCell(int row, int column, double value) {
        this(row, column, value, null, FPieceMaterial.MATTE, null);
    }

    public FChessboardCell(int row, int column, double value, FPieceMaterial material) {
        this(row, column, value, null, material, null);
    }

    public FChessboardCell(int row, int column, double value, String label,
                           FPieceMaterial material, FPieceShape shape) {
        this.row = row;
        this.column = column;
        this.value = value;
        this.label = label;
        this.material = material == null ? FPieceMaterial.MATTE : material;
        this.shape = shape;
    }

    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public int getColumn() {
        return column;
    }

    public void setColumn(int column) {
        this.column = column;
    }

    /** Datenwert — bestimmt die Figurenhöhe und (je nach Skala) die Farbe. */
    public double getValue() {
        return value;
    }

    public void setValue(double value) {
        this.value = value;
    }

    /** Freitext für den Tooltip; {@code null} = Komponente formatiert selbst aus Zeile/Spalte/Wert. */
    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    /** Dritte Datendimension; nie {@code null}. */
    public FPieceMaterial getMaterial() {
        return material;
    }

    public void setMaterial(FPieceMaterial material) {
        this.material = material == null ? FPieceMaterial.MATTE : material;
    }

    /** Optionale Formkodierung; {@code null} = Standardform der Komponente verwenden. */
    public FPieceShape getShape() {
        return shape;
    }

    public void setShape(FPieceShape shape) {
        this.shape = shape;
    }

    @Override
    public String toString() {
        return "FChessboardCell[" + row + "," + column + " = " + value + ", " + material + "]";
    }
}
