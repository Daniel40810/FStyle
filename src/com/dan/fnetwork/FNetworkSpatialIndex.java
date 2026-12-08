package com.dan.fnetwork;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Statischer Grid-Bucket-Spatial-Index fuer {@link FNetworkNode}-Positionen
 * (Welt-Koordinaten, lon/lat).
 *
 * <p>Wird einmal pro Model-Datenaenderung neu aufgebaut (nicht pro Frame!)
 * und ermoeglicht {@link FNetworkGraph} eine Viewport-Abfrage in
 * O(ueberlappte Zellen) statt O(alle Knoten) &mdash; Grundlage fuer Viewport-
 * Culling bei grossen Netzen.</p>
 *
 * <p>Paketprivat: kein Palette-Bean, reine interne Performance-Struktur.</p>
 */
final class FNetworkSpatialIndex {

    private final Map<Long, List<FNetworkNode>> cells = new HashMap<Long, List<FNetworkNode>>();
    private final double minLon;
    private final double minLat;
    private final double cellW;
    private final double cellH;
    private final int divisions;

    /**
     * Baut den Index aus der aktuellen Knotenliste. Die Zellgroesse ergibt
     * sich aus der Bounding-Box aller Knoten geteilt durch {@code divisions}
     * je Achse.
     */
    FNetworkSpatialIndex(List<FNetworkNode> nodes, int divisions) {
        this.divisions = Math.max(1, divisions);

        double loLon = Double.POSITIVE_INFINITY;
        double hiLon = Double.NEGATIVE_INFINITY;
        double loLat = Double.POSITIVE_INFINITY;
        double hiLat = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < nodes.size(); i++) {
            FNetworkNode n = nodes.get(i);
            loLon = Math.min(loLon, n.getLon());
            hiLon = Math.max(hiLon, n.getLon());
            loLat = Math.min(loLat, n.getLat());
            hiLat = Math.max(hiLat, n.getLat());
        }
        if (nodes.isEmpty()) {
            loLon = 0; hiLon = 1; loLat = 0; hiLat = 1;
        }

        // Mindestspanne verhindert Division durch 0, wenn alle Knoten auf
        // derselben Koordinate liegen (z. B. noch unpositioniertes Layout).
        double spanLon = Math.max(1e-9, hiLon - loLon);
        double spanLat = Math.max(1e-9, hiLat - loLat);

        this.minLon = loLon;
        this.minLat = loLat;
        this.cellW = spanLon / this.divisions;
        this.cellH = spanLat / this.divisions;

        for (int i = 0; i < nodes.size(); i++) {
            FNetworkNode n = nodes.get(i);
            long key = keyOf(cellIndexX(n.getLon()), cellIndexY(n.getLat()));
            List<FNetworkNode> bucket = cells.get(key);
            if (bucket == null) {
                bucket = new ArrayList<FNetworkNode>();
                cells.put(key, bucket);
            }
            bucket.add(n);
        }
    }

    /**
     * Liefert alle Knoten, deren Zelle das Rechteck
     * {@code [minLon..maxLon] x [minLat..maxLat]} ueberlappt.
     * Kandidatenmenge (keine Punkt-genaue Filterung noetig, da der Aufrufer
     * ohnehin einen grosszuegigen Rand mitgibt und die Positionen exakt sind).
     */
    List<FNetworkNode> query(double qMinLon, double qMinLat, double qMaxLon, double qMaxLat) {
        int ix0 = cellIndexX(qMinLon);
        int ix1 = cellIndexX(qMaxLon);
        int iy0 = cellIndexY(qMinLat);
        int iy1 = cellIndexY(qMaxLat);
        List<FNetworkNode> out = new ArrayList<FNetworkNode>();
        for (int ix = ix0; ix <= ix1; ix++) {
            for (int iy = iy0; iy <= iy1; iy++) {
                List<FNetworkNode> bucket = cells.get(keyOf(ix, iy));
                if (bucket != null) {
                    out.addAll(bucket);
                }
            }
        }
        return out;
    }

    private int cellIndexX(double lon) {
        int ix = (int) Math.floor((lon - minLon) / cellW);
        return Math.max(0, Math.min(divisions - 1, ix));
    }

    private int cellIndexY(double lat) {
        int iy = (int) Math.floor((lat - minLat) / cellH);
        return Math.max(0, Math.min(divisions - 1, iy));
    }

    private static long keyOf(int ix, int iy) {
        return (((long) ix) << 32) ^ (iy & 0xffffffffL);
    }
}
