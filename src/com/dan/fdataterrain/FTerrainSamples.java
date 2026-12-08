package com.dan.fdataterrain;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * Lädt mitgelieferte Beispiel-Höhenfelder aus dem JAR und stellt sie als
 * {@link FTerrainModel} bereit.
 *
 * <p>Der Datensatz {@link #mittelgebirge()} stammt aus Blender: dort wurde über
 * {@code mathutils.noise} ein Relief aus Grundmassiv, rollendem Mittelrelief und gedämpften
 * Kammlinien erzeugt, anschließend das Talnetz eingeschnitten und zweifach geglättet — die
 * runden, verwitterten Formen eines deutschen Mittelgebirges statt alpiner Grate. Das
 * Ergebnis wurde als Höhenraster in Meter über NN exportiert.</p>
 *
 * <p><b>Dateiformat</b> ({@code .terrain}, ASCII, zeilenweise):</p>
 * <pre>
 * FTERRAIN 1          &lt;- Kopfzeile mit Formatversion
 * # freier Kommentar
 * rows=96
 * cols=128
 * unit=m
 * cellsize=250        &lt;- Kantenlänge einer Zelle in "unit", optional
 * snowline=950        &lt;- rein informativ, optional
 * data
 * 696.5 731.9 ...     &lt;- "rows" Zeilen mit je "cols" Werten, NaN erlaubt
 * </pre>
 *
 * <p>Unbekannte Schlüssel werden übersprungen, damit spätere Felder ältere Leser nicht
 * brechen.</p>
 */
public final class FTerrainSamples {

    /** Pfad der mitgelieferten Mittelgebirgs-Ressource im Klassenpfad. */
    public static final String MITTELGEBIRGE_RESOURCE =
            "/com/dan/fdataterrain/mittelgebirge.terrain";

    private FTerrainSamples() {
    }

    /**
     * Das in Blender erzeugte Mittelgebirge (96 × 128 Zellen, 250 m Raster, 178–1121 m).
     *
     * <p>Passt zu {@link FTerrainPalette#MITTELGEBIRGE}, deren Schneegrenze genau auf die
     * 950-m-Linie dieses Datensatzes fällt. Zeilen- und Spaltenlabels sind Entfernungen in
     * Kilometern, damit der Tooltip etwas Ortsbezogenes zeigt statt bloßer Indizes.</p>
     *
     * <p>Fehlt die Ressource (etwa weil das JAR ohne Ressourcen gepackt wurde), liefert die
     * Methode ein prozedurales Ersatzgelände mit demselben Höhenbereich, statt {@code null}
     * oder eine Exception zurückzugeben — eine Demo soll nicht an einer fehlenden Datei
     * scheitern.</p>
     */
    public static DefaultFTerrainModel mittelgebirge() {
        DefaultFTerrainModel m = loadResource(MITTELGEBIRGE_RESOURCE);
        if (m != null) {
            return m;
        }
        return fallbackLandscape(96, 128, 178.0, 1121.0);
    }

    /**
     * Lädt ein Höhenfeld aus dem Klassenpfad.
     *
     * @return das Model oder {@code null}, wenn die Ressource fehlt oder unlesbar ist
     */
    public static DefaultFTerrainModel loadResource(String resourcePath) {
        InputStream in = FTerrainSamples.class.getResourceAsStream(resourcePath);
        if (in == null) {
            return null;
        }
        try {
            return load(in);
        } catch (IOException ex) {
            return null;
        } catch (RuntimeException ex) {
            return null; // beschädigte Datei soll die Anwendung nicht mitreißen
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
                // beim Lesen einer Ressource nicht relevant
            }
        }
    }

    /**
     * Liest ein Höhenfeld im {@code .terrain}-Format. Der Strom wird <b>nicht</b> geschlossen.
     *
     * @throws IOException            bei Lesefehlern
     * @throws IllegalArgumentException bei fehlendem Kopf oder unvollständigen Daten
     */
    public static DefaultFTerrainModel load(InputStream in) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, "US-ASCII"));

        int rows = -1;
        int cols = -1;
        double cellSize = Double.NaN;
        String unit = "";
        boolean headerSeen = false;
        boolean dataReached = false;

        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.length() == 0 || line.charAt(0) == '#') {
                continue;
            }
            if (!headerSeen) {
                if (!line.startsWith("FTERRAIN")) {
                    throw new IllegalArgumentException("Kein FTERRAIN-Höhenfeld: " + line);
                }
                headerSeen = true;
                continue;
            }
            if ("data".equals(line)) {
                dataReached = true;
                break;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                continue; // unbekannte Zeile im Kopf: überspringen statt scheitern
            }
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            if ("rows".equals(key)) {
                rows = Integer.parseInt(value);
            } else if ("cols".equals(key)) {
                cols = Integer.parseInt(value);
            } else if ("cellsize".equals(key)) {
                cellSize = Double.parseDouble(value);
            } else if ("unit".equals(key)) {
                unit = value;
            }
            // alles Übrige (z. B. snowline) ist für den Leser nicht bindend
        }

        if (!dataReached || rows < 2 || cols < 2) {
            throw new IllegalArgumentException(
                    "Unvollständiger Kopf (rows=" + rows + ", cols=" + cols + ", data=" + dataReached + ")");
        }

        double[][] values = new double[rows][cols];
        for (int r = 0; r < rows; r++) {
            String row = reader.readLine();
            while (row != null && (row.trim().length() == 0 || row.trim().charAt(0) == '#')) {
                row = reader.readLine();
            }
            if (row == null) {
                throw new IllegalArgumentException("Datenzeile " + r + " fehlt");
            }
            String[] parts = split(row.trim());
            if (parts.length < cols) {
                throw new IllegalArgumentException(
                        "Zeile " + r + " hat " + parts.length + " statt " + cols + " Werten");
            }
            for (int c = 0; c < cols; c++) {
                values[r][c] = "NaN".equals(parts[c]) ? Double.NaN : Double.parseDouble(parts[c]);
            }
        }

        DefaultFTerrainModel model = new DefaultFTerrainModel(values);
        applyDistanceLabels(model, rows, cols, cellSize, unit);
        return model;
    }

    /**
     * Beschriftet Zeilen und Spalten mit Entfernungen ab der Nordwestecke, wenn die Datei
     * eine Zellgröße angibt — sonst mit schlichten Indizes.
     */
    private static void applyDistanceLabels(DefaultFTerrainModel model, int rows, int cols,
                                            double cellSize, String unit) {
        String[] rowLabels = new String[rows];
        String[] colLabels = new String[cols];
        boolean metric = !Double.isNaN(cellSize) && cellSize > 0 && "m".equals(unit);
        DecimalFormat km = new DecimalFormat("0.0");
        for (int r = 0; r < rows; r++) {
            rowLabels[r] = metric
                    ? (km.format(r * cellSize / 1000.0) + " km S")
                    : ("Zeile " + (r + 1));
        }
        for (int c = 0; c < cols; c++) {
            colLabels[c] = metric
                    ? (km.format(c * cellSize / 1000.0) + " km O")
                    : ("Spalte " + (c + 1));
        }
        model.setRowLabels(rowLabels);
        model.setColumnLabels(colLabels);
    }

    /** {@code String.split("\\s+")} ohne Regex-Kosten — die Datei hat über 12000 Werte. */
    private static String[] split(String s) {
        List<String> out = new ArrayList<String>(160);
        int i = 0;
        int n = s.length();
        while (i < n) {
            while (i < n && s.charAt(i) <= ' ') {
                i++;
            }
            int start = i;
            while (i < n && s.charAt(i) > ' ') {
                i++;
            }
            if (i > start) {
                out.add(s.substring(start, i));
            }
        }
        return out.toArray(new String[out.size()]);
    }

    /**
     * Prozedurales Ersatzgelände im gewünschten Höhenbereich — nur relevant, wenn die
     * Ressource fehlt.
     */
    private static DefaultFTerrainModel fallbackLandscape(int rows, int cols,
                                                          double minM, double maxM) {
        DefaultFTerrainModel base = DefaultFTerrainModel.sampleLandscape(rows, cols, 4711L);
        double lo = base.getValueMin();
        double span = Math.max(1e-9, base.getValueMax() - lo);
        double[][] v = new double[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                double t = (base.getValueAt(r, c) - lo) / span;
                v[r][c] = minM + Math.pow(t, 1.42) * (maxM - minM);
            }
        }
        DefaultFTerrainModel m = new DefaultFTerrainModel(v);
        applyDistanceLabels(m, rows, cols, 250.0, "m");
        return m;
    }
}
