package com.dan.fkompass;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.beans.PropertyChangeListener;
import java.util.Locale;

import javax.swing.JPanel;
import javax.swing.Timer;

import com.dan.ficons.FIconPaint;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

/**
 * FKompass — freistehendes Kompass-Panel im ReagenzglasBar-/Laboratory-Dark-Look.
 *
 * <p>Zeigt eine Kompass-Rose mit Nadel sowie optional die aktuelle Position
 * (Dezimalgrad, DMS oder vereinfachtes UTM). Kann als reine Nadel-Anzeige
 * ("northUp = true", Rose fix, Nadel dreht) oder als "Track-Up"-Rose
 * ("northUp = false", Rose dreht mit der Kamera, Nadel zeigt fix nach oben)
 * betrieben werden — z. B. gekoppelt an die Rotation einer {@code FGeoChart}
 * über {@code cameraHeading}.</p>
 *
 * <p>Datenquelle ist ausschließlich das {@link FKompassModel}. Für den
 * Standardfall installiert der no-arg-Konstruktor ein {@link DefaultFKompassModel},
 * dessen Werte über die Komfort-Methoden {@link #setHeading(double)} usw.
 * direkt an der Komponente gesetzt werden können.</p>
 */
public class FKompass extends JPanel {

    private static final int PAD = 14;
    private static final int TEXT_BLOCK_HEIGHT = 34;
    private static final double EASE_SPEED = 0.15;
    private static final double SETTLE_THRESHOLD = 0.05;

    private FKompassModel model;
    private boolean northUp = true;
    private boolean showRose = true;
    private boolean showCoordinates = true;
    private FKompassCoordFormat coordinateFormat = FKompassCoordFormat.DECIMAL;
    private FKompassRoseDetail roseDetail = FKompassRoseDetail.INTERCARDINAL;
    private int diameter = 160;
    private Color needleNorthColor = FIconPaint.WINE_RED;
    private Color needleSouthColor = new Color(0xEA, 0xFB, 0xFF);
    private Color roseColor; // null => FTheme.getText()
    private boolean animated = true;

    private double targetNeedleAngle;
    private double targetRoseAngle;
    private double displayNeedleAngle;
    private double displayRoseAngle;

    private final Timer timer;
    private FTheme.ThemeListener themeListener;

    private final PropertyChangeListener modelListener = evt -> {
        String name = evt.getPropertyName();
        if ("heading".equals(name) || "cameraHeading".equals(name)) {
            recomputeTargets();
        } else {
            repaint();
        }
    };

    public FKompass() {
        setOpaque(false);
        this.model = new DefaultFKompassModel();
        this.model.addPropertyChangeListener(modelListener);
        this.timer = new Timer(16, e -> tick());
        updatePreferredSize();
        recomputeTargets();
    }

    // ------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------

    public FKompassModel getModel() {
        return model;
    }

    public void setModel(FKompassModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        this.model.addPropertyChangeListener(modelListener);
        recomputeTargets();
        repaint();
    }

    /** Komfort-Setter — funktioniert nur, wenn aktuell ein {@link DefaultFKompassModel} installiert ist. */
    public void setHeading(double heading) {
        requireDefaultModel().setHeading(heading);
    }

    public double getHeading() {
        return model.getHeading();
    }

    public void setCameraHeading(double cameraHeading) {
        requireDefaultModel().setCameraHeading(cameraHeading);
    }

    public double getCameraHeading() {
        return model.getCameraHeading();
    }

    public void setLatitude(double latitude) {
        requireDefaultModel().setLatitude(latitude);
    }

    public double getLatitude() {
        return model.getLatitude();
    }

    public void setLongitude(double longitude) {
        requireDefaultModel().setLongitude(longitude);
    }

    public double getLongitude() {
        return model.getLongitude();
    }

    public void setPosition(double lat, double lon) {
        requireDefaultModel().setPosition(lat, lon);
    }

    private DefaultFKompassModel requireDefaultModel() {
        if (!(model instanceof DefaultFKompassModel)) {
            throw new IllegalStateException(
                    "Komfort-Setter benoetigen ein DefaultFKompassModel; "
                            + "bei eigenem FKompassModel bitte direkt am Model setzen.");
        }
        return (DefaultFKompassModel) model;
    }

    // ------------------------------------------------------------------
    // Bean-Properties
    // ------------------------------------------------------------------

    public boolean isNorthUp() {
        return northUp;
    }

    public void setNorthUp(boolean northUp) {
        this.northUp = northUp;
        recomputeTargets();
    }

    public boolean isShowRose() {
        return showRose;
    }

    public void setShowRose(boolean showRose) {
        this.showRose = showRose;
        repaint();
    }

    public boolean isShowCoordinates() {
        return showCoordinates;
    }

    public void setShowCoordinates(boolean showCoordinates) {
        this.showCoordinates = showCoordinates;
        updatePreferredSize();
        repaint();
    }

    public FKompassCoordFormat getCoordinateFormat() {
        return coordinateFormat;
    }

    public void setCoordinateFormat(FKompassCoordFormat coordinateFormat) {
        this.coordinateFormat = coordinateFormat;
        repaint();
    }

    public FKompassRoseDetail getRoseDetail() {
        return roseDetail;
    }

    public void setRoseDetail(FKompassRoseDetail roseDetail) {
        this.roseDetail = roseDetail;
        repaint();
    }

    public int getDiameter() {
        return diameter;
    }

    public void setDiameter(int diameter) {
        this.diameter = Math.max(24, diameter);
        updatePreferredSize();
        repaint();
    }

    public Color getNeedleNorthColor() {
        return needleNorthColor;
    }

    public void setNeedleNorthColor(Color needleNorthColor) {
        this.needleNorthColor = needleNorthColor;
        repaint();
    }

    public Color getNeedleSouthColor() {
        return needleSouthColor;
    }

    public void setNeedleSouthColor(Color needleSouthColor) {
        this.needleSouthColor = needleSouthColor;
        repaint();
    }

    public Color getRoseColor() {
        return roseColor;
    }

    public void setRoseColor(Color roseColor) {
        this.roseColor = roseColor;
        repaint();
    }

    public boolean isAnimated() {
        return animated;
    }

    public void setAnimated(boolean animated) {
        this.animated = animated;
        recomputeTargets();
    }

    // ------------------------------------------------------------------
    // Theme-Bindung
    // ------------------------------------------------------------------

    @Override
    public void addNotify() {
        super.addNotify();
        themeListener = theme -> repaint();
        FTheme.getInstance().addThemeListener(themeListener);
    }

    @Override
    public void removeNotify() {
        if (themeListener != null) {
            FTheme.getInstance().removeThemeListener(themeListener);
            themeListener = null;
        }
        super.removeNotify();
    }

    private static FTheme theme() {
        return FTheme.getInstance();
    }

    // ------------------------------------------------------------------
    // Größe
    // ------------------------------------------------------------------

    private void updatePreferredSize() {
        int w = diameter + PAD * 2;
        int h = diameter + PAD * 2 + (showCoordinates ? TEXT_BLOCK_HEIGHT : 0);
        setPreferredSize(new Dimension(w, h));
        revalidate();
    }

    // ------------------------------------------------------------------
    // Animation
    // ------------------------------------------------------------------

    /**
     * Berechnet die Ziel-Rotation von Nadel und Rose aus Model + northUp.
     *
     * <p>{@code northUp = true}: Rose bleibt fix (Norden oben), die Nadel dreht
     * sich um den Kurs relativ zur aktuellen Kamerarotation.<br>
     * {@code northUp = false}: Rose dreht mit der Kamera ("Track-Up"), die
     * Nadel zeigt konstant nach oben (12 Uhr = Blickrichtung).</p>
     */
    private void recomputeTargets() {
        double heading = model.getHeading();
        double camera = model.getCameraHeading();
        if (northUp) {
            targetNeedleAngle = heading - camera;
            targetRoseAngle = 0.0;
        } else {
            targetNeedleAngle = 0.0;
            targetRoseAngle = -camera;
        }
        if (!animated) {
            displayNeedleAngle = targetNeedleAngle;
            displayRoseAngle = targetRoseAngle;
            repaint();
        } else {
            ensureRunning();
        }
    }

    private void ensureRunning() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    private void tick() {
        boolean moving = false;

        double dNeedle = shortestDelta(displayNeedleAngle, targetNeedleAngle);
        if (Math.abs(dNeedle) > SETTLE_THRESHOLD) {
            displayNeedleAngle += dNeedle * EASE_SPEED;
            moving = true;
        } else if (displayNeedleAngle != targetNeedleAngle) {
            displayNeedleAngle = targetNeedleAngle;
        }

        double dRose = shortestDelta(displayRoseAngle, targetRoseAngle);
        if (Math.abs(dRose) > SETTLE_THRESHOLD) {
            displayRoseAngle += dRose * EASE_SPEED;
            moving = true;
        } else if (displayRoseAngle != targetRoseAngle) {
            displayRoseAngle = targetRoseAngle;
        }

        repaint();
        if (!moving) {
            timer.stop();
        }
    }

    private static double shortestDelta(double from, double to) {
        double diff = (to - from) % 360.0;
        if (diff > 180.0) {
            diff -= 360.0;
        }
        if (diff < -180.0) {
            diff += 360.0;
        }
        return diff;
    }

    // ------------------------------------------------------------------
    // Painting
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            FIconPaint.hints(g2);

            int w = getWidth();
            int availH = getHeight() - (showCoordinates ? TEXT_BLOCK_HEIGHT : 0);
            int ringD = Math.min(diameter, Math.min(w, availH) - PAD * 2);
            ringD = Math.max(24, ringD);

            int cx = w / 2;
            int cy = PAD + ringD / 2;
            int r = ringD / 2;

            drawShadow(g2, cx, cy, r);
            drawGlassBody(g2, cx, cy, r);
            if (showRose) {
                drawRose(g2, cx, cy, r);
            }
            drawRim(g2, cx, cy, r);
            drawShine(g2, cx, cy, r);
            drawNeedle(g2, cx, cy, r);
            drawCenterCap(g2, cx, cy, r);

            if (showCoordinates) {
                drawCoordinates(g2, cx, cy + r + 6, w);
            }
        } finally {
            g2.dispose();
        }
    }

    private void drawShadow(Graphics2D g2, int cx, int cy, int r) {
        Color base = theme().getShadow();
        for (int i = 4; i >= 1; i--) {
            int a = Math.min(255, 14 * i);
            g2.setColor(FColors.withAlpha(base, a));
            g2.fillOval(cx - r + i, cy - r + i + 2, r * 2, r * 2);
        }
    }

    private void drawGlassBody(Graphics2D g2, int cx, int cy, int r) {
        FTheme t = theme();
        Color body = FColors.withAlpha(t.getGlassBody(), t.getGlassFillAlpha() / 255f);
        g2.setColor(body);
        g2.fillOval(cx - r, cy - r, r * 2, r * 2);
    }

    private void drawRose(Graphics2D g2, int cx, int cy, int r) {
        FTheme t = theme();
        Color majorC = roseColor != null ? roseColor : t.getText();
        Color minorC = FColors.withAlpha(t.getTextMuted(), 180);

        Graphics2D g = (Graphics2D) g2.create();
        g.translate(cx, cy);
        g.rotate(Math.toRadians(displayRoseAngle));

        int points = roseDetail.getPoints();
        for (int i = 0; i < points; i++) {
            double angleDeg = i * (360.0 / points);
            double rad = Math.toRadians(angleDeg);
            boolean major = Math.abs(angleDeg % 90.0) < 0.001;
            boolean mid = !major && Math.abs(angleDeg % 45.0) < 0.001;
            float tickLen = major ? r * 0.16f : (mid ? r * 0.11f : r * 0.07f);

            float x1 = (float) (Math.sin(rad) * (r - 4));
            float y1 = (float) (-Math.cos(rad) * (r - 4));
            float x2 = (float) (Math.sin(rad) * (r - 4 - tickLen));
            float y2 = (float) (-Math.cos(rad) * (r - 4 - tickLen));

            g.setColor(major ? majorC : minorC);
            g.setStroke(new BasicStroke(major ? 2.0f : 1.2f));
            g.draw(new Line2D.Float(x1, y1, x2, y2));
        }

        g.setFont(t.getFont(FFontRole.CAPTION));
        drawCardinalLabel(g, "N", 0, r, needleNorthColor != null ? needleNorthColor : majorC);
        drawCardinalLabel(g, "O", 90, r, majorC);
        drawCardinalLabel(g, "S", 180, r, majorC);
        drawCardinalLabel(g, "W", 270, r, majorC);

        g.dispose();
    }

    /** Zeichnet ein Himmelsrichtungs-Label an Position angleDeg, gegenrotiert damit es aufrecht steht. */
    private void drawCardinalLabel(Graphics2D roseG, String label, double angleDeg, int r, Color c) {
        double rad = Math.toRadians(angleDeg);
        float lx = (float) (Math.sin(rad) * (r * 0.68));
        float ly = (float) (-Math.cos(rad) * (r * 0.68));

        Graphics2D g = (Graphics2D) roseG.create();
        g.translate(lx, ly);
        g.rotate(-Math.toRadians(displayRoseAngle));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(label);
        g.setColor(c);
        g.drawString(label, -tw / 2f, fm.getAscent() / 2f - 1);
        g.dispose();
    }

    private void drawRim(Graphics2D g2, int cx, int cy, int r) {
        Ellipse2D.Float ring = new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2);
        float stroke = theme().getGeometryConfig().rimStrokeWidth;
        Graphics2D g = (Graphics2D) g2.create();
        g.setColor(theme().getGlassRim());
        FIconPaint.rim(g, ring, stroke);
        g.dispose();
    }

    private void drawShine(Graphics2D g2, int cx, int cy, int r) {
        Graphics2D g = (Graphics2D) g2.create();
        g.setClip(new Ellipse2D.Float(cx - r, cy - r, r * 2, r * 2));
        FIconPaint.shine(g, cx - r, cy - r, r * 1.3f, r * 1.3f);
        g.dispose();
    }

    private void drawNeedle(Graphics2D g2, int cx, int cy, int r) {
        float len = r * 0.74f;
        float w = r * 0.15f;

        // Schatten
        Graphics2D shadowG = (Graphics2D) g2.create();
        shadowG.translate(cx + 1.5, cy + 2.5);
        shadowG.rotate(Math.toRadians(displayNeedleAngle));
        Color shadowC = FColors.withAlpha(Color.BLACK, 70);
        paintNeedleHalves(shadowG, len, w, shadowC, shadowC);
        shadowG.dispose();

        // Nadel
        Graphics2D g = (Graphics2D) g2.create();
        g.translate(cx, cy);
        g.rotate(Math.toRadians(displayNeedleAngle));
        paintNeedleHalves(g, len, w, needleNorthColor, needleSouthColor);
        g.dispose();
    }

    private void paintNeedleHalves(Graphics2D g, float len, float w, Color north, Color south) {
        Path2D.Float top = new Path2D.Float();
        top.moveTo(0, -len);
        top.lineTo(w, 0);
        top.lineTo(-w, 0);
        top.closePath();
        g.setPaint(north);
        g.fill(top);

        Path2D.Float bottom = new Path2D.Float();
        bottom.moveTo(0, len * 0.55f);
        bottom.lineTo(w * 0.8f, 0);
        bottom.lineTo(-w * 0.8f, 0);
        bottom.closePath();
        g.setPaint(south);
        g.fill(bottom);

        g.setColor(FColors.withAlpha(Color.BLACK, 60));
        g.setStroke(new BasicStroke(0.8f));
        g.draw(top);
        g.draw(bottom);
    }

    private void drawCenterCap(Graphics2D g2, int cx, int cy, int r) {
        float capR = Math.max(3f, r * 0.09f);
        Ellipse2D.Float cap = new Ellipse2D.Float(cx - capR, cy - capR, capR * 2, capR * 2);
        Graphics2D g = (Graphics2D) g2.create();
        g.setPaint(FIconPaint.liquid(cx - capR, cy - capR, capR * 2, capR * 2));
        g.fill(cap);
        FIconPaint.rim(g, cap, 1.0f);
        g.dispose();
    }

    private void drawCoordinates(Graphics2D g2, int cx, int topY, int w) {
        FTheme t = theme();
        Graphics2D g = (Graphics2D) g2.create();
        g.setFont(t.getFont(FFontRole.CAPTION));
        g.setColor(t.getTextMuted());
        String[] lines = buildCoordinateLines();
        FontMetrics fm = g.getFontMetrics();
        int lineH = fm.getHeight();
        int y = topY + fm.getAscent();
        for (String line : lines) {
            int tw = fm.stringWidth(line);
            g.drawString(line, cx - tw / 2, y);
            y += lineH;
        }
        g.dispose();
    }

    // ------------------------------------------------------------------
    // Koordinaten-Formatierung
    // ------------------------------------------------------------------

    private String[] buildCoordinateLines() {
        double lat = model.getLatitude();
        double lon = model.getLongitude();
        switch (coordinateFormat) {
            case DMS:
                return new String[] { formatDms(lat, true), formatDms(lon, false) };
            case UTM: {
                double[] utm = toUtm(lat, lon);
                int zone = (int) utm[0];
                String hemi = lat >= 0 ? "N" : "S";
                return new String[] {
                        String.format(Locale.US, "Zone %d%s", zone, hemi),
                        String.format(Locale.US, "E %.0f  N %.0f", utm[1], utm[2])
                };
            }
            case DECIMAL:
            default:
                return new String[] {
                        String.format(Locale.US, "%.3f\u00B0 %s", Math.abs(lat), lat >= 0 ? "N" : "S"),
                        String.format(Locale.US, "%.3f\u00B0 %s", Math.abs(lon), lon >= 0 ? "O" : "W")
                };
        }
    }

    private static String formatDms(double value, boolean isLat) {
        String hemi = isLat ? (value >= 0 ? "N" : "S") : (value >= 0 ? "O" : "W");
        double abs = Math.abs(value);
        int deg = (int) abs;
        double minFull = (abs - deg) * 60.0;
        int min = (int) minFull;
        double sec = (minFull - min) * 60.0;
        return String.format(Locale.US, "%d\u00B0%02d'%05.2f\"%s", deg, min, sec, hemi);
    }

    /**
     * Vereinfachte UTM-Projektion (WGS84, Transverse-Mercator-Reihenentwicklung).
     * Für Kompass-Anzeigezwecke ausreichend genau; keine MGRS-Bandbuchstaben,
     * nur Zone + Hemisphäre (N/S).
     *
     * @return {@code [zone, easting, northing]}
     */
    private static double[] toUtm(double lat, double lon) {
        final double a = 6378137.0;              // WGS84 große Halbachse
        final double f = 1.0 / 298.257223563;     // WGS84 Abplattung
        final double k0 = 0.9996;
        final double e2 = f * (2 - f);
        final double ep2 = e2 / (1 - e2);

        int zone = (int) Math.floor((lon + 180.0) / 6.0) + 1;
        double lonOrigin = Math.toRadians((zone - 1) * 6 - 180 + 3);
        double latRad = Math.toRadians(lat);
        double lonRad = Math.toRadians(lon);

        double sinLat = Math.sin(latRad);
        double N = a / Math.sqrt(1 - e2 * sinLat * sinLat);
        double T = Math.tan(latRad) * Math.tan(latRad);
        double C = ep2 * Math.cos(latRad) * Math.cos(latRad);
        double A = Math.cos(latRad) * (lonRad - lonOrigin);

        double M = a * (
                (1 - e2 / 4 - 3 * e2 * e2 / 64 - 5 * e2 * e2 * e2 / 256) * latRad
                        - (3 * e2 / 8 + 3 * e2 * e2 / 32 + 45 * e2 * e2 * e2 / 1024) * Math.sin(2 * latRad)
                        + (15 * e2 * e2 / 256 + 45 * e2 * e2 * e2 / 1024) * Math.sin(4 * latRad)
                        - (35 * e2 * e2 * e2 / 3072) * Math.sin(6 * latRad));

        double easting = k0 * N * (A + (1 - T + C) * Math.pow(A, 3) / 6
                + (5 - 18 * T + T * T + 72 * C - 58 * ep2) * Math.pow(A, 5) / 120) + 500000.0;

        double northing = k0 * (M + N * Math.tan(latRad) * (
                A * A / 2 + (5 - T + 9 * C + 4 * C * C) * Math.pow(A, 4) / 24
                        + (61 - 58 * T + T * T + 600 * C - 330 * ep2) * Math.pow(A, 6) / 720));

        if (lat < 0) {
            northing += 10000000.0;
        }
        return new double[] { zone, easting, northing };
    }
}
