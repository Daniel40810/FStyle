package com.dan.fglobechart;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lädt und cached die eingebetteten Küstenlinien-Polygone aus
 * {@code world_coast.dat} (liegt neben dieser Klasse im Paket).
 *
 * <p>Die Datei enthält je Nutzzeile ein geschlossenes Landpolygon als
 * delta-kodierte Ganzzahlen in Hundertstel-Grad:
 * {@code lon0 lat0 dlon1 dlat1 dlon2 dlat2 ...}. Polygone sind bereits an der
 * Datumsgrenze getrennt, sie können also ohne Sonderbehandlung äquirektangular
 * gezeichnet werden.</p>
 *
 * <p>Datenquelle: GSHHG (Wessel &amp; Smith), Stufe "crude", zusätzlich per
 * Douglas-Peucker auf 0.3° vereinfacht. Enthält Level 1 (Kontinente und Inseln
 * ab 8000 km²) sowie Level 5 (Antarktis).</p>
 *
 * <p>Das Laden erfolgt einmalig und lazy; schlägt es fehl, liefert
 * {@link #polygons()} eine leere Liste und der Globus wird ohne Landmassen
 * gezeichnet (kein Absturz im GUI-Builder).</p>
 *
 * @author com.dan
 */
public final class FCoastlineData {

    /** Name der Ressource, paket-relativ zu dieser Klasse. */
    public static final String RESOURCE = "world_coast.dat";

    private static List<double[]> cache;
    private static String loadError;

    private FCoastlineData() { }

    /**
     * Alle Landpolygone. Jedes Element ist ein flaches Array
     * {@code [lon0, lat0, lon1, lat1, ...]} in Grad, absteigend nach
     * Punktanzahl sortiert (große Landmassen zuerst).
     *
     * @return unveränderliche Liste, nie {@code null}
     */
    public static synchronized List<double[]> polygons() {
        if (cache == null) {
            cache = Collections.unmodifiableList(load());
        }
        return cache;
    }

    /** Fehlermeldung des letzten Ladeversuchs oder {@code null}, wenn alles glatt lief. */
    public static synchronized String getLoadError() {
        polygons();
        return loadError;
    }

    /** Verwirft den Cache — nur für Tests / Hot-Reload gedacht. */
    public static synchronized void invalidate() {
        cache = null;
        loadError = null;
    }

    // ---------------------------------------------------------------- intern

    private static List<double[]> load() {
        List<double[]> out = new ArrayList<double[]>();
        InputStream in = FCoastlineData.class.getResourceAsStream(RESOURCE);
        if (in == null) {
            loadError = "Ressource nicht gefunden: " + RESOURCE;
            return out;
        }
        BufferedReader r = null;
        try {
            r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                double[] poly = parseLine(line);
                if (poly != null) {
                    out.add(poly);
                }
            }
            loadError = null;
        } catch (IOException ex) {
            loadError = ex.getMessage();
        } catch (RuntimeException ex) {
            loadError = String.valueOf(ex.getMessage());
        } finally {
            close(r, in);
        }
        return out;
    }

    private static double[] parseLine(String line) {
        String[] tok = line.split("\\s+");
        if (tok.length < 8 || (tok.length & 1) == 1) {
            return null; // braucht mindestens 4 Punkte und eine gerade Anzahl Werte
        }
        int n = tok.length / 2;
        double[] poly = new double[tok.length];
        int lon = 0;
        int lat = 0;
        for (int i = 0; i < n; i++) {
            int a = Integer.parseInt(tok[i * 2]);
            int b = Integer.parseInt(tok[i * 2 + 1]);
            if (i == 0) {
                lon = a;
                lat = b;
            } else {
                lon += a;
                lat += b;
            }
            poly[i * 2] = lon / 100.0;
            poly[i * 2 + 1] = lat / 100.0;
        }
        return poly;
    }

    private static void close(BufferedReader r, InputStream in) {
        try {
            if (r != null) {
                r.close();
            } else {
                in.close();
            }
        } catch (IOException ignore) {
            // bewusst geschluckt — Ressourcen-Close darf das Laden nicht scheitern lassen
        }
    }
}
