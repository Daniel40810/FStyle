package com.dan.fsonarscope;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Mutable Standard-Implementierung von {@link FSonarScopeModel}. Haelt ein Tiefenraster
 * und die Kontaktliste und meldet Aenderungen ueber {@link PropertyChangeSupport}
 * (Properties {@code "depths"}, {@code "contacts"}, {@code "rangeMeters"}).
 *
 * <p>{@link #generateSeabed(int, double, long)} erzeugt ein plausibles, fraktales
 * Bathymetrie-Feld ohne externe Daten — ideal fuer Demos und Palette-Vorschau.</p>
 */
public class DefaultFSonarScopeModel implements FSonarScopeModel {

    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private double[][] depths;
    private double rangeMeters = 1200.0;
    private final List<FSonarContact> contacts = new ArrayList<FSonarContact>();

    /** Leeres 2x2-Raster — GUI-Builder-tauglicher no-arg Konstruktor. */
    public DefaultFSonarScopeModel() {
        this.depths = new double[2][2];
    }

    public DefaultFSonarScopeModel(double[][] depths) {
        setDepths(depths);
    }

    @Override
    public int getRowCount() {
        return depths.length;
    }

    @Override
    public int getColumnCount() {
        return depths.length == 0 ? 0 : depths[0].length;
    }

    @Override
    public double getDepth(int row, int col) {
        return depths[row][col];
    }

    public double[][] getDepths() {
        return depths;
    }

    /** Setzt das Tiefenraster (Kopie wird nicht angelegt — Aufrufer haelt keine Referenz mehr). */
    public final void setDepths(double[][] depths) {
        if (depths == null || depths.length < 2 || depths[0].length < 2) {
            throw new IllegalArgumentException("Tiefenraster muss mindestens 2x2 sein");
        }
        double[][] old = this.depths;
        this.depths = depths;
        pcs.firePropertyChange("depths", old, depths);
    }

    @Override
    public double getRangeMeters() {
        return rangeMeters;
    }

    public void setRangeMeters(double rangeMeters) {
        double old = this.rangeMeters;
        this.rangeMeters = rangeMeters <= 0 ? 1 : rangeMeters;
        pcs.firePropertyChange("rangeMeters", old, this.rangeMeters);
    }

    @Override
    public int getContactCount() {
        return contacts.size();
    }

    @Override
    public FSonarContact getContact(int index) {
        return contacts.get(index);
    }

    public void addContact(FSonarContact c) {
        if (c == null) {
            return;
        }
        contacts.add(c);
        pcs.firePropertyChange("contacts", null, c);
    }

    public void removeContact(FSonarContact c) {
        if (contacts.remove(c)) {
            pcs.firePropertyChange("contacts", c, null);
        }
    }

    public void clearContacts() {
        if (!contacts.isEmpty()) {
            contacts.clear();
            pcs.firePropertyChange("contacts", null, null);
        }
    }

    @Override
    public void addPropertyChangeListener(PropertyChangeListener l) {
        pcs.addPropertyChangeListener(l);
    }

    @Override
    public void removePropertyChangeListener(PropertyChangeListener l) {
        pcs.removePropertyChangeListener(l);
    }

    // ------------------------------------------------------------------
    // Prozeduraler Meeresboden
    // ------------------------------------------------------------------

    /**
     * Erzeugt ein Modell mit fraktalem Meeresboden: mehrere Oktaven Value-Noise plus eine
     * zur Mitte hin abfallende Rinne, damit Relief und Tiefenlinien interessant aussehen.
     *
     * @param resolution Rasterkantenlaenge (z. B. 129)
     * @param maxDepth   groesste Tiefe in Metern
     * @param seed       Zufallsbasis — gleicher Seed liefert gleichen Boden
     */
    public static DefaultFSonarScopeModel generateSeabed(int resolution, double maxDepth, long seed) {
        int n = Math.max(8, resolution);
        Random rnd = new Random(seed);

        // Basis-Gitter fuer 4 Oktaven Value-Noise
        int[] octaveSizes = {4, 8, 17, 33};
        float[] weights = {0.52f, 0.26f, 0.14f, 0.08f};
        double[][][] grids = new double[octaveSizes.length][][];
        for (int o = 0; o < octaveSizes.length; o++) {
            int s = octaveSizes[o];
            double[][] g = new double[s][s];
            for (int y = 0; y < s; y++) {
                for (int x = 0; x < s; x++) {
                    g[y][x] = rnd.nextDouble();
                }
            }
            grids[o] = g;
        }

        double[][] depths = new double[n][n];
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;

        for (int r = 0; r < n; r++) {
            double v = r / (double) (n - 1);
            for (int c = 0; c < n; c++) {
                double u = c / (double) (n - 1);

                double h = 0;
                for (int o = 0; o < grids.length; o++) {
                    h += weights[o] * sampleBilinear(grids[o], u, v);
                }

                // Rinne quer durchs Bild + Becken zur Mitte
                double dx = u - 0.5;
                double dy = v - 0.5;
                double rad = Math.sqrt(dx * dx + dy * dy) * 2.0;
                double basin = 1.0 - 0.55 * rad * rad;
                double channel = 0.22 * Math.exp(-Math.pow((v - 0.62 + 0.12 * Math.sin(u * 6.0)) * 7.0, 2));

                double d = h * 0.75 + basin * 0.35 + channel;
                depths[r][c] = d;
                if (d < min) min = d;
                if (d > max) max = d;
            }
        }

        double span = Math.max(1e-6, max - min);
        double shallow = maxDepth * 0.18;
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                double t = (depths[r][c] - min) / span;
                depths[r][c] = shallow + t * (maxDepth - shallow);
            }
        }

        DefaultFSonarScopeModel model = new DefaultFSonarScopeModel(depths);
        model.setRangeMeters(1200);
        return model;
    }

    /** Fuegt zufaellige, aber plausible Kontakte hinzu (Tiefe wird aus dem Raster gelesen). */
    public void generateContacts(int count, long seed) {
        Random rnd = new Random(seed);
        FSonarContactType[] types = FSonarContactType.values();
        for (int i = 0; i < count; i++) {
            double bearing = rnd.nextDouble() * 360.0;
            double range = 0.18 + rnd.nextDouble() * 0.76;
            FSonarContactType type = types[rnd.nextInt(types.length)];

            double rad = Math.toRadians(bearing);
            double u = 0.5 + 0.5 * range * Math.sin(rad);
            double v = 0.5 - 0.5 * range * Math.cos(rad);
            double depth = sampleBilinear(depths, u, v);

            FSonarContact c = new FSonarContact(
                    String.format("K-%03d", i + 1), type, bearing, range, depth);
            c.setStrength(0.45 + rnd.nextDouble() * 0.55);
            c.addDetail("Peilung " + String.format("%03.0f", bearing) + " Grad");
            c.addDetail("Entfernung " + Math.round(range * rangeMeters) + " m");
            c.addDetail("Tiefe " + Math.round(depth) + " m");
            c.addDetail("Guete " + Math.round(c.getStrength() * 100) + " %");
            addContact(c);
        }
    }

    /** Bilineare Abtastung eines Rasters ueber normierte Koordinaten u,v in [0,1]. */
    static double sampleBilinear(double[][] grid, double u, double v) {
        int rows = grid.length;
        int cols = grid[0].length;
        double fx = clamp01(u) * (cols - 1);
        double fy = clamp01(v) * (rows - 1);
        int x0 = (int) Math.floor(fx);
        int y0 = (int) Math.floor(fy);
        int x1 = Math.min(x0 + 1, cols - 1);
        int y1 = Math.min(y0 + 1, rows - 1);
        double tx = fx - x0;
        double ty = fy - y0;
        // Smoothstep fuer weiche Uebergaenge zwischen den Stuetzstellen
        tx = tx * tx * (3 - 2 * tx);
        ty = ty * ty * (3 - 2 * ty);
        double a = grid[y0][x0] + (grid[y0][x1] - grid[y0][x0]) * tx;
        double b = grid[y1][x0] + (grid[y1][x1] - grid[y1][x0]) * tx;
        return a + (b - a) * ty;
    }

    private static double clamp01(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }
}
