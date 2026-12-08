package com.dan.fdal.spatial.ogp;

import java.io.Serializable;
import java.util.concurrent.ConcurrentHashMap;

// ============================================================================
// OgpEdge — repräsentiert eine Zeile aus MV_NETWORK_EDGES_SPATIAL
// Geometrie bleibt als WKT-String, bis getShapeGeometry() aufgerufen wird.
// ============================================================================
final class OgpEdge implements Serializable {
    private static final long serialVersionUID = 1L;

    final long edgeId;
    final long networkId;
    final long fromNodeId;
    final long toNodeId;
    final String streetName;
    final double lengthMeters;
    final int speedLimitKmh;
    final int lanes;
    final boolean oneWay;
    private final String wkt;
    private final int srid;
    private transient Object parsedLine; // z.B. java.awt.geom.Path2D oder JTS LineString

    OgpEdge(long edgeId, long networkId, long fromNodeId, long toNodeId,
            String streetName, double lengthMeters, int speedLimitKmh,
            int lanes, boolean oneWay, String wkt, int srid) {
        this.edgeId = edgeId;
        this.networkId = networkId;
        this.fromNodeId = fromNodeId;
        this.toNodeId = toNodeId;
        this.streetName = streetName;
        this.lengthMeters = lengthMeters;
        this.speedLimitKmh = speedLimitKmh;
        this.lanes = lanes;
        this.oneWay = oneWay;
        this.wkt = wkt;
        this.srid = srid;
    }

    public String getWKT() { return wkt; }
    public int getSRID() { return srid; }

    /** Lazy: WKT wird erst hier zu einer zeichenbaren/geometrischen Form geparsed. */
    public Object getShapeGeometry() {
        if (parsedLine == null) {
            parsedLine = WktLiteParser.parseLineString(wkt);
        }
        return parsedLine;
    }
}

// ============================================================================
// OgpNode — repräsentiert eine Zeile aus MV_NETWORK_NODES_SPATIAL
// X/Y liegen bereits entpackt vor (kein Parsing nötig für Punkt-Koordinaten) —
// Lazy gilt hier nur für die volle WKT-Form, falls z.B. Symbol-Rendering
// mehr als nur X/Y braucht.
// ============================================================================
final class OgpNode implements Serializable {
    private static final long serialVersionUID = 1L;

    final long nodeId;
    final long networkId;
    final String nodeName;
    final String nodeType;
    final int capacity;
    private final String wkt;
    private final int srid;
    final double x;
    final double y;

    OgpNode(long nodeId, long networkId, String nodeName, String nodeType,
            int capacity, String wkt, int srid, double x, double y) {
        this.nodeId = nodeId;
        this.networkId = networkId;
        this.nodeName = nodeName;
        this.nodeType = nodeType;
        this.capacity = capacity;
        this.wkt = wkt;
        this.srid = srid;
        this.x = x;
        this.y = y;
    }

    public String getWKT() { return wkt; }
    public int getSRID() { return srid; }
}

// ============================================================================
// NetworkObjectPool — vermeidet doppelte Objekt-Allokation, wenn derselbe
// Node/Edge in mehreren BBox-Abfragen oder Dijkstra-Iterationen auftaucht.
// Einfache Größenbegrenzung; bei Bedarf durch echtes LRU (LinkedHashMap)
// ersetzen.
// ============================================================================
public final class NetworkObjectPool {
    private final ConcurrentHashMap<Long, OgpEdge> edgeCache;
    private final ConcurrentHashMap<Long, OgpNode> nodeCache;
    private final int maxSize;

    public NetworkObjectPool(int maxSize) {
        this.maxSize = maxSize;
        this.edgeCache = new ConcurrentHashMap<>();
        this.nodeCache = new ConcurrentHashMap<>();
    }

    OgpEdge getEdge(long id) { return edgeCache.get(id); }
    OgpNode getNode(long id) { return nodeCache.get(id); }

    void putEdge(long id, OgpEdge e) {
        if (edgeCache.size() >= maxSize) edgeCache.clear(); // simple Eviction
        edgeCache.put(id, e);
    }

    void putNode(long id, OgpNode n) {
        if (nodeCache.size() >= maxSize) nodeCache.clear();
        nodeCache.put(id, n);
    }

    public void clear() {
        edgeCache.clear();
        nodeCache.clear();
    }

    public int edgeCount() { return edgeCache.size(); }
    public int nodeCount() { return nodeCache.size(); }
}

// ============================================================================
// WktLiteParser — minimaler WKT-Parser nur für LINESTRING (keine externe
// Abhängigkeit nötig). Für komplexere Fälle (MULTILINESTRING, CURVES) ggf.
// auf JTS (org.locationtech.jts) umstellen.
// ============================================================================
final class WktLiteParser {
    private WktLiteParser() {}

    /** Parsed "LINESTRING (x1 y1, x2 y2, ...)" zu einem double[][] Array. */
    static double[][] parseLineString(String wkt) {
        if (wkt == null) return new double[0][];
        int start = wkt.indexOf('(');
        int end = wkt.lastIndexOf(')');
        if (start < 0 || end < 0) return new double[0][];

        String[] pairs = wkt.substring(start + 1, end).split(",");
        double[][] coords = new double[pairs.length][2];
        for (int i = 0; i < pairs.length; i++) {
            String[] xy = pairs[i].trim().split("\\s+");
            coords[i][0] = Double.parseDouble(xy[0]);
            coords[i][1] = Double.parseDouble(xy[1]);
        }
        return coords;
    }
}
