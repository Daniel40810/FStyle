package com.dan.fprismchart;

/**
 * Querschnitt des Glaskörpers in der Mitte des {@link FPrismChart}.
 *
 * <p>{@link #TRIANGULAR} ist das klassische Dispersionsprisma. Die übrigen Formen sind
 * rein gestalterisch; die Strahlgeometrie bleibt identisch.</p>
 *
 * @author com.dan
 */
public enum FPrismShape {

    TRIANGULAR(3),
    SQUARE(4),
    PENTAGONAL(5),
    HEXAGONAL(6),
    OCTAGONAL(8);

    private final int sides;

    FPrismShape(int sides) {
        this.sides = sides;
    }

    public int getSides() {
        return sides;
    }
}
