package com.dan.fcentrifuge;

/**
 * Bauart des Rotors &mdash; sie bestimmt, wie die Röhrchen im Lauf stehen.
 *
 * <p>Beim {@link #SWING_OUT Ausschwingrotor} hängen die Becher im Stillstand
 * senkrecht und richten sich mit steigender Drehzahl nach außen aus, bis die
 * Fliehkraft die Schwerkraft weit übertrifft. Der Winkel folgt dabei keiner
 * Kosmetik, sondern dem Kräfteparallelogramm:
 * tan&nbsp;&theta;&nbsp;=&nbsp;&omega;²r/g. Der {@link #FIXED_ANGLE
 * Festwinkelrotor} hält seine Röhrchen dagegen starr auf typischen 45°, der
 * {@link #VERTICAL Vertikalrotor} parallel zur Achse.</p>
 *
 * @author com.dan
 */
public enum FRotorType {

    /** Ausschwingrotor &mdash; Becher richten sich mit der Drehzahl auf. */
    SWING_OUT("Ausschwingrotor", -1),

    /** Festwinkelrotor &mdash; starre 45°, kürzere Wege, schnellere Trennung. */
    FIXED_ANGLE("Festwinkelrotor", 45),

    /** Vertikalrotor &mdash; Röhrchen parallel zur Achse, kürzester Sedimentweg. */
    VERTICAL("Vertikalrotor", 0);

    private final String displayName;
    private final int    fixedDegrees;

    FRotorType(String displayName, int fixedDegrees) {
        this.displayName  = displayName;
        this.fixedDegrees = fixedDegrees;
    }

    /** {@code true}, wenn der Winkel von der Drehzahl abhängt. */
    public boolean isSwinging() { return fixedDegrees < 0; }

    /** Fester Winkel in Grad, oder {@code -1} beim Ausschwingrotor. */
    public int getFixedDegrees() { return fixedDegrees; }

    /**
     * Auslenkung des Bechers in Grad: 0° = längs der Achse (hängend),
     * 90° = waagerecht nach außen.
     *
     * @param omega    Winkelgeschwindigkeit in rad/s
     * @param radiusM  Radius des Bechers in Metern
     */
    public double angleDegrees(double omega, double radiusM) {
        if (!isSwinging()) return fixedDegrees;
        double g = 9.80665;
        double a = omega * omega * Math.max(0.001, radiusM);
        return Math.toDegrees(Math.atan2(a, g));
    }

    /**
     * Wie stark die Bauart den Sedimentationsweg verkürzt &mdash; ein
     * Festwinkelrotor trennt bei gleicher Drehzahl schneller als ein
     * Ausschwingrotor.
     */
    public double pathFactor() {
        switch (this) {
            case FIXED_ANGLE: return 1.35;
            case VERTICAL:    return 1.80;
            default:          return 1.00;
        }
    }

    public String getDisplayName() { return displayName; }

    @Override
    public String toString() { return displayName; }
}
