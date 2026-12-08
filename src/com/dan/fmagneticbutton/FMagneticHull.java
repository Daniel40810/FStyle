package com.dan.fmagneticbutton;

import java.awt.geom.FlatteningPathIterator;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Die verformbare Flüssighülle eines {@link FMagneticButton}.
 *
 * <p>Die Kontur besteht aus {@code count} Kontrollpunkten, die äquidistant auf
 * einem Rundrechteck sitzen. Jeder Punkt ist ein kleines Feder-Masse-System mit
 * drei Kräften:</p>
 *
 * <ol>
 *   <li><b>Rückstellfeder</b> zur Ruhelage ({@link #stiffness}) &mdash; die
 *       Kapsel will immer wieder ihre Form annehmen.</li>
 *   <li><b>Nachbarkopplung</b> ({@link #tension}) &mdash; ein diskreter
 *       Laplace-Operator über die Auslenkungen der Nachbarn. Das ist die
 *       Oberflächenspannung: eine lokale Delle läuft als Welle um die Kontur
 *       herum, statt als Knick stehenzubleiben. Ohne diesen Term sieht jede
 *       Verformung eckig und tot aus.</li>
 *   <li><b>Externes Feld</b> ({@link #applyMagnet}, {@link #impulse}) &mdash;
 *       Cursor-Magnetismus und Klick-Stöße.</li>
 * </ol>
 *
 * <p>Das Magnetfeld wirkt entlang der <b>Außennormalen</b>: Punkte, deren
 * Normale zum Cursor zeigt, wölben sich heraus, abgewandte Punkte ziehen sich
 * zurück. Dadurch neigt sich die ganze Kapsel zum Cursor, statt bloß zu
 * wachsen.</p>
 *
 * <p>Die gezeichnete Kontur entsteht als geschlossener Catmull-Rom-Spline, in
 * kubische Bézier-Segmente überführt ({@link #buildPath(double)}) &mdash; C¹-stetig
 * und ohne sichtbare Stützstellen.</p>
 *
 * <p>Zusätzlich verwaltet die Hülle die abgelösten {@linkplain Drop Tropfen}
 * samt Metaball-Brücke ({@link #metaball}), damit ein zurückfallender Tropfen
 * sichtbar mit dem Körper <i>verschmilzt</i> statt ihn nur zu überlappen.</p>
 *
 * <p>Reine Geometrie/Physik &mdash; kein Swing, kein {@code Graphics2D}.
 * Nicht threadsicher, für den EDT gedacht.</p>
 *
 * @author com.dan
 */
public class FMagneticHull {

    // ============================================================== Tropfen

    /** Ein abgelöster Tropfen auf dem Rückweg zum Körper. */
    public static final class Drop {
        public double x, y, vx, vy;
        public double radius;
        /** 0..1 &mdash; wird beim Verschmelzen heruntergefahren. */
        public double life = 1.0;
        /** Index des Hüllenpunkts, an dem der Tropfen entstand. */
        public int originIndex;
        /** {@code true}, sobald der Tropfen den Körper berührt hat. */
        public boolean merging;
    }

    // ============================================================== Zustand

    private int count;
    private double[] restX = new double[0], restY = new double[0];
    private double[] nrmX  = new double[0], nrmY  = new double[0];
    private double[] ofsX  = new double[0], ofsY  = new double[0];
    private double[] velX  = new double[0], velY  = new double[0];
    private double[] accX  = new double[0], accY  = new double[0];

    private double centerX, centerY;
    private double baseW, baseH;

    /** Rückstellkraft zur Ruhelage (0.02&ndash;0.6). */
    public double stiffness = 0.16;
    /** Geschwindigkeitsdämpfung pro Frame (0.5&ndash;0.98). */
    public double damping = 0.80;
    /** Oberflächenspannung: Kopplung an die Nachbarn (0&ndash;0.9). */
    public double tension = 0.30;
    /** Maximale Auslenkung eines Punkts in Pixeln. */
    public double maxDeform = 22.0;

    private final List<Drop> drops = new ArrayList<Drop>();
    private int maxDrops = 4;

    // ============================================================== Aufbau

    public FMagneticHull() {
        setCount(32);
    }

    /** Setzt die Anzahl der Kontrollpunkte (8&ndash;96) und verwirft die Auslenkung. */
    public void setCount(int n) {
        int c = Math.max(8, Math.min(96, n));
        if (c == count && restX.length == c) return;
        count = c;
        restX = new double[c]; restY = new double[c];
        nrmX  = new double[c]; nrmY  = new double[c];
        ofsX  = new double[c]; ofsY  = new double[c];
        velX  = new double[c]; velY  = new double[c];
        accX  = new double[c]; accY  = new double[c];
    }

    public int getCount() {
        return count;
    }

    /**
     * Legt die Ruhelage aus einem Rundrechteck fest: {@code count} äquidistante
     * Punkte auf der Kontur, jeweils mit nach außen zeigender Normale.
     */
    public void buildRest(double x, double y, double w, double h, double arc) {
        centerX = x + w * 0.5;
        centerY = y + h * 0.5;
        baseW = w;
        baseH = h;

        double a = Math.max(0, Math.min(arc, Math.min(w, h)));
        RoundRectangle2D.Double rr = new RoundRectangle2D.Double(x, y, w, h, a, a);

        // Kontur als Polylinie abtasten
        List<double[]> poly = new ArrayList<double[]>();
        PathIterator pi = new FlatteningPathIterator(rr.getPathIterator(null), 0.20);
        double[] seg = new double[6];
        while (!pi.isDone()) {
            int t = pi.currentSegment(seg);
            if (t == PathIterator.SEG_MOVETO || t == PathIterator.SEG_LINETO) {
                poly.add(new double[] { seg[0], seg[1] });
            }
            pi.next();
        }
        int n = poly.size();
        if (n < 3) {   // Entartete Geometrie: Kreis als Notlage
            for (int i = 0; i < count; i++) {
                double ang = i * 2 * Math.PI / count;
                restX[i] = centerX + w * 0.5 * Math.cos(ang);
                restY[i] = centerY + h * 0.5 * Math.sin(ang);
            }
            computeNormals();
            return;
        }

        // kumulierte Bogenlänge
        double[] cum = new double[n + 1];
        for (int i = 0; i < n; i++) {
            double[] p = poly.get(i);
            double[] q = poly.get((i + 1) % n);
            cum[i + 1] = cum[i] + Math.hypot(q[0] - p[0], q[1] - p[1]);
        }
        double total = cum[n];
        if (total <= 0) total = 1;

        int seek = 0;
        for (int i = 0; i < count; i++) {
            double target = total * i / count;
            while (seek < n - 1 && cum[seek + 1] < target) seek++;
            double segLen = cum[seek + 1] - cum[seek];
            double f = segLen <= 0 ? 0 : (target - cum[seek]) / segLen;
            double[] p = poly.get(seek);
            double[] q = poly.get((seek + 1) % n);
            restX[i] = p[0] + (q[0] - p[0]) * f;
            restY[i] = p[1] + (q[1] - p[1]) * f;
        }
        computeNormals();
    }

    /** Normale aus der Sehne der Nachbarpunkte, nach außen orientiert. */
    private void computeNormals() {
        for (int i = 0; i < count; i++) {
            int prev = (i - 1 + count) % count;
            int next = (i + 1) % count;
            double tx = restX[next] - restX[prev];
            double ty = restY[next] - restY[prev];
            double len = Math.hypot(tx, ty);
            if (len < 1e-9) { nrmX[i] = 1; nrmY[i] = 0; continue; }
            double nx = ty / len;
            double ny = -tx / len;
            // nach außen drehen
            if (nx * (restX[i] - centerX) + ny * (restY[i] - centerY) < 0) {
                nx = -nx; ny = -ny;
            }
            nrmX[i] = nx;
            nrmY[i] = ny;
        }
    }

    // ============================================================== Simulation

    /**
     * Ein Integrationsschritt.
     *
     * @return {@code true}, solange noch nennenswerte Bewegung stattfindet
     */
    public boolean step() {
        // 1 · Beschleunigungen vollständig sammeln (nicht in-place, sonst
        //     pflanzt sich die Welle nur in eine Richtung fort)
        for (int i = 0; i < count; i++) {
            int prev = (i - 1 + count) % count;
            int next = (i + 1) % count;
            double lapX = (ofsX[prev] + ofsX[next]) * 0.5 - ofsX[i];
            double lapY = (ofsY[prev] + ofsY[next]) * 0.5 - ofsY[i];
            accX[i] = -stiffness * ofsX[i] + tension * lapX;
            accY[i] = -stiffness * ofsY[i] + tension * lapY;
        }

        // 2 · integrieren
        double moved = 0.0;
        for (int i = 0; i < count; i++) {
            velX[i] = (velX[i] + accX[i]) * damping;
            velY[i] = (velY[i] + accY[i]) * damping;
            ofsX[i] += velX[i];
            ofsY[i] += velY[i];

            double d = Math.hypot(ofsX[i], ofsY[i]);
            if (d > maxDeform && d > 0) {
                double s = maxDeform / d;
                ofsX[i] *= s;
                ofsY[i] *= s;
            }
            moved += Math.abs(velX[i]) + Math.abs(velY[i]);
        }

        boolean dropsAlive = stepDrops();
        return moved > 0.02 * count || dropsAlive;
    }

    /**
     * Magnetisches Cursor-Feld.
     *
     * @param mx,my    Cursorposition
     * @param strength Feldstärke (typ. 0.3&ndash;1.5)
     * @param radius   Reichweite in Pixeln (weiche Glocke, kein harter Schnitt)
     * @param sign     {@code +1} anziehend, {@code -1} abstoßend, {@code 0} aus
     */
    public void applyMagnet(double mx, double my, double strength,
                            double radius, double sign) {
        if (sign == 0.0 || strength <= 0.0) return;
        double r2 = Math.max(1.0, radius * radius);

        for (int i = 0; i < count; i++) {
            double px = restX[i] + ofsX[i];
            double py = restY[i] + ofsY[i];
            double dx = mx - px;
            double dy = my - py;
            double d  = Math.hypot(dx, dy);
            if (d < 1e-6) continue;

            // weiche Glocke: 1 in der Nähe, ~0 in der Ferne, ohne Sprungstelle
            double w = r2 / (r2 + d * d);
            double dot = (dx / d) * nrmX[i] + (dy / d) * nrmY[i];

            double amt = strength * w * dot * sign;
            velX[i] += nrmX[i] * amt;
            velY[i] += nrmY[i] * amt;
        }
    }

    /** Radialer Stoß, z.&nbsp;B. beim Klick oder beim Aufprall eines Tropfens. */
    public void impulse(double px, double py, double power, double radius) {
        double r2 = Math.max(1.0, radius * radius);
        for (int i = 0; i < count; i++) {
            double x = restX[i] + ofsX[i];
            double y = restY[i] + ofsY[i];
            double dx = x - px;
            double dy = y - py;
            double d = Math.hypot(dx, dy);
            if (d < 1e-6) continue;
            double w = r2 / (r2 + d * d);
            double amt = power * w;
            velX[i] += (dx / d) * amt;
            velY[i] += (dy / d) * amt;
        }
    }

    /** Zieht Auslenkung und Geschwindigkeit gegen null (z.&nbsp;B. bei disabled). */
    public void relax(double factor) {
        double f = 1.0 - Math.max(0.0, Math.min(1.0, factor));
        for (int i = 0; i < count; i++) {
            ofsX[i] *= f; ofsY[i] *= f;
            velX[i] *= f; velY[i] *= f;
        }
    }

    /** Setzt die Hülle hart in die Ruhelage zurück. */
    public void reset() {
        for (int i = 0; i < count; i++) {
            ofsX[i] = ofsY[i] = velX[i] = velY[i] = 0;
        }
        drops.clear();
    }

    // ============================================================== Tropfen

    public List<Drop> getDrops() {
        return drops;
    }

    public int getDropCount() {
        return drops.size();
    }

    public int getMaxDrops() {
        return maxDrops;
    }

    public void setMaxDrops(int v) {
        maxDrops = Math.max(0, v);
        while (drops.size() > maxDrops) drops.remove(drops.size() - 1);
    }

    /**
     * Löst am Hüllenpunkt {@code index} einen Tropfen ab &mdash; er startet
     * entlang der Außennormalen und nimmt einen Teil der Punktgeschwindigkeit mit.
     *
     * @return der erzeugte Tropfen oder {@code null}, wenn das Limit erreicht ist
     */
    public Drop spawnDrop(int index, double radius, double speed) {
        if (drops.size() >= maxDrops || count == 0) return null;
        int i = ((index % count) + count) % count;
        Drop d = new Drop();
        d.originIndex = i;
        d.radius = Math.max(1.5, radius);
        d.x = restX[i] + ofsX[i] + nrmX[i] * d.radius * 0.6;
        d.y = restY[i] + ofsY[i] + nrmY[i] * d.radius * 0.6;
        d.vx = nrmX[i] * speed + velX[i] * 0.6;
        d.vy = nrmY[i] * speed + velY[i] * 0.6;
        drops.add(d);

        // Rückstoß in die Hülle: die Kapsel gibt sichtbar Masse ab
        velX[i] -= nrmX[i] * speed * 0.35;
        velY[i] -= nrmY[i] * speed * 0.35;
        return d;
    }

    /** Anziehung des Tropfens zurück zum Körper. */
    public double dropReturnPull = 0.28;
    /** Schwerkraft auf Tropfen (px/Frame²). */
    public double dropGravity = 0.16;
    /** Luftwiderstand der Tropfen. */
    public double dropDrag = 0.96;

    private boolean stepDrops() {
        if (drops.isEmpty()) return false;

        for (Iterator<Drop> it = drops.iterator(); it.hasNext(); ) {
            Drop d = it.next();

            if (d.merging) {
                // Verschmelzen: schrumpfen und in den Körper laufen lassen
                d.life -= 0.10;
                d.x += (centerX - d.x) * 0.22;
                d.y += (centerY - d.y) * 0.22;
                if (d.life <= 0.0) it.remove();
                continue;
            }

            double dx = centerX - d.x;
            double dy = centerY - d.y;
            double len = Math.max(1e-6, Math.hypot(dx, dy));
            d.vx += dx / len * dropReturnPull;
            d.vy += dy / len * dropReturnPull + dropGravity;
            d.vx *= dropDrag;
            d.vy *= dropDrag;
            d.x += d.vx;
            d.y += d.vy;

            // Berührt der Tropfen die Hülle?
            int near = nearestIndex(d.x, d.y);
            double hx = restX[near] + ofsX[near];
            double hy = restY[near] + ofsY[near];
            double dist = Math.hypot(d.x - hx, d.y - hy);
            boolean inside = isInside(d.x, d.y);

            if (inside || dist < d.radius * 0.75) {
                d.merging = true;
                // Aufprall: die Hülle beult an der Kontaktstelle aus
                impulse(hx, hy, -d.radius * 0.55, Math.max(8.0, d.radius * 3.0));
            }
        }
        return !drops.isEmpty();
    }

    /** Grober Innen-Test über die Ruhegeometrie (reicht für die Merge-Erkennung). */
    private boolean isInside(double x, double y) {
        double dx = (x - centerX) / Math.max(1.0, baseW * 0.5);
        double dy = (y - centerY) / Math.max(1.0, baseH * 0.5);
        return dx * dx + dy * dy < 1.0;
    }

    // ============================================================== Abfragen

    public double pointX(int i) { return restX[i] + ofsX[i]; }
    public double pointY(int i) { return restY[i] + ofsY[i]; }
    public double normalX(int i) { return nrmX[i]; }
    public double normalY(int i) { return nrmY[i]; }
    public double getCenterX() { return centerX; }
    public double getCenterY() { return centerY; }

    /** Index des Kontrollpunkts, der {@code (x,y)} am nächsten liegt. */
    public int nearestIndex(double x, double y) {
        int best = 0;
        double bd = Double.MAX_VALUE;
        for (int i = 0; i < count; i++) {
            double dx = pointX(i) - x;
            double dy = pointY(i) - y;
            double d = dx * dx + dy * dy;
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    /** Größte aktuelle Auslenkung in Pixeln (für Bedarfs-Repaint/Timer-Stopp). */
    public double maxDisplacement() {
        double m = 0;
        for (int i = 0; i < count; i++) {
            m = Math.max(m, Math.hypot(ofsX[i], ofsY[i]));
        }
        return m;
    }

    /** Lokaler "Körperradius" nahe {@code index} &mdash; Basis der Metaball-Brücke. */
    public double localRadius(int index) {
        return Math.max(4.0, Math.min(baseW, baseH) * 0.5);
    }

    // ============================================================== Kontur

    /**
     * Baut die geschlossene Kontur als Catmull-Rom-Spline in Bézier-Form.
     *
     * @param smooth Straffung der Tangenten (1.0 = klassisches Catmull-Rom,
     *               kleiner = kantiger, größer = ausladender)
     */
    public Path2D.Double buildPath(double smooth) {
        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        if (count < 3) return p;

        double k = smooth / 6.0;
        p.moveTo(pointX(0), pointY(0));
        for (int i = 0; i < count; i++) {
            int i0 = (i - 1 + count) % count;
            int i1 = i;
            int i2 = (i + 1) % count;
            int i3 = (i + 2) % count;

            double c1x = pointX(i1) + (pointX(i2) - pointX(i0)) * k;
            double c1y = pointY(i1) + (pointY(i2) - pointY(i0)) * k;
            double c2x = pointX(i2) - (pointX(i3) - pointX(i1)) * k;
            double c2y = pointY(i2) - (pointY(i3) - pointY(i1)) * k;

            p.curveTo(c1x, c1y, c2x, c2y, pointX(i2), pointY(i2));
        }
        p.closePath();
        return p;
    }

    // ============================================================== Metaball

    /**
     * Verbindungsstück zwischen zwei Kreisen &mdash; die klassische
     * Metaball-Brücke aus zwei Bézier-Bögen.
     *
     * <p>Gefüllt zusammen mit beiden Kreisen entsteht die typische
     * Sanduhr-Silhouette: die Formen wirken, als flösse Material zwischen
     * ihnen. Je näher die Kreise, desto dicker die Brücke; ab
     * {@code maxDistance} entsteht keine mehr.</p>
     *
     * @param v          Bauchigkeit 0..1 (0.5 ist ein guter Standard)
     * @param handleRate Länge der Bézier-Griffe (typ. 2.0&ndash;2.8)
     * @return die Brücke oder {@code null}, wenn keine sinnvoll ist
     */
    public static Path2D.Double metaball(double x1, double y1, double r1,
                                         double x2, double y2, double r2,
                                         double v, double handleRate,
                                         double maxDistance) {
        if (r1 <= 0 || r2 <= 0) return null;
        double dx = x2 - x1, dy = y2 - y1;
        double d = Math.hypot(dx, dy);
        if (d > maxDistance || d <= Math.abs(r1 - r2) || d < 1e-6) return null;

        double u1, u2;
        if (d < r1 + r2) {
            u1 = Math.acos(clamp((r1 * r1 + d * d - r2 * r2) / (2 * r1 * d)));
            u2 = Math.acos(clamp((r2 * r2 + d * d - r1 * r1) / (2 * r2 * d)));
        } else {
            u1 = 0; u2 = 0;
        }

        double angle  = Math.atan2(dy, dx);
        double maxSpread = Math.acos(clamp((r1 - r2) / d));

        double a1a = angle + u1 + (maxSpread - u1) * v;
        double a1b = angle - u1 - (maxSpread - u1) * v;
        double a2a = angle + Math.PI - u2 - (Math.PI - u2 - maxSpread) * v;
        double a2b = angle - Math.PI + u2 + (Math.PI - u2 - maxSpread) * v;

        double p1ax = x1 + Math.cos(a1a) * r1, p1ay = y1 + Math.sin(a1a) * r1;
        double p1bx = x1 + Math.cos(a1b) * r1, p1by = y1 + Math.sin(a1b) * r1;
        double p2ax = x2 + Math.cos(a2a) * r2, p2ay = y2 + Math.sin(a2a) * r2;
        double p2bx = x2 + Math.cos(a2b) * r2, p2by = y2 + Math.sin(a2b) * r2;

        double totalR = r1 + r2;
        double d2 = Math.min(v * handleRate,
                Math.hypot(p1ax - p2ax, p1ay - p2ay) / totalR);
        d2 *= Math.min(1.0, d * 2.0 / totalR);

        double h1 = r1 * d2;
        double h2 = r2 * d2;
        double pi2 = Math.PI / 2;

        Path2D.Double p = new Path2D.Double(Path2D.WIND_NON_ZERO);
        p.moveTo(p1ax, p1ay);
        p.curveTo(p1ax + Math.cos(a1a - pi2) * h1, p1ay + Math.sin(a1a - pi2) * h1,
                  p2ax + Math.cos(a2a + pi2) * h2, p2ay + Math.sin(a2a + pi2) * h2,
                  p2ax, p2ay);
        p.lineTo(p2bx, p2by);
        p.curveTo(p2bx + Math.cos(a2b - pi2) * h2, p2by + Math.sin(a2b - pi2) * h2,
                  p1bx + Math.cos(a1b + pi2) * h1, p1by + Math.sin(a1b + pi2) * h1,
                  p1bx, p1by);
        p.closePath();
        return p;
    }

    private static double clamp(double v) {
        return v < -1.0 ? -1.0 : (v > 1.0 ? 1.0 : v);
    }
}
