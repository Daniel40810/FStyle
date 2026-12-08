package com.dan.fdal.spatial.ogp;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Streaming/Lazy-Loading DAL für OGP.NETWORK_EDGES / OGP.NETWORK_NODES.
 *
 * Voraussetzung:
 *  - 01_ogp_network_spatial_ddl.sql (Spatial Indexes, FROM/TO_NODE_ID Indexes)
 *  - 06_option_b_base_table_columns.sql (GEOM_WKT/MINX.../X,Y Spalten + Trigger)
 *
 * Design (Option B — Spalten direkt in den Basistabellen, kein MV):
 *  - Liest direkt aus NETWORK_EDGES/NETWORK_NODES (GEOM_WKT statt SDO_GEOMETRY)
 *  - Nutzt Server-Side Cursor Fetching (setFetchSize) statt FETCH ALL
 *  - Geometrie bleibt als WKT-String bis zum tatsächlichen Zugriff (lazy)
 *  - NodePool/EdgePool vermeiden doppelte Objekt-Allokation bei wiederholten
 *    Traversal-Zugriffen (z.B. Dijkstra über dieselben Knoten)
 *  - GEOM_WKT/MINX.../X,Y werden von TRG_NETWORK_EDGES_GEOM bzw.
 *    TRG_NETWORK_NODES_GEOM automatisch bei jedem INSERT/UPDATE gepflegt
 */
public class OgpNetworkStreamingDAL {

    // ------------------------------------------------------------------
    // Connection Setup
    // ------------------------------------------------------------------
    // JDBC-URL für lokale Oracle 21c, Service Name PDBORCL:
    //   jdbc:oracle:thin:@//localhost:1521/PDBORCL
    // Nutzer/Schema: OGP  (Passwort nicht im Code hinterlegen, siehe unten)
    //
    // Empfehlung: Zugangsdaten NICHT hardcoden, sondern aus einer externen
    // Properties-Datei / Umgebungsvariable laden, z.B.:
    //
    //   private static Connection openConnection() throws SQLException {
    //       Properties props = new Properties();
    //       props.put("user", System.getenv("OGP_DB_USER"));
    //       props.put("password", System.getenv("OGP_DB_PASSWORD"));
    //       return DriverManager.getConnection(
    //           "jdbc:oracle:thin:@//localhost:1521/PDBORCL", props);
    //   }
    // ------------------------------------------------------------------

    private final Connection conn;
    private final NetworkObjectPool pool;

    public OgpNetworkStreamingDAL(Connection conn, NetworkObjectPool pool) {
        this.conn = conn;
        this.pool = pool;
    }

    // ==================================================================
    // EDGES — Streaming per Bounding Box (+ optional NETWORK_ID Filter)
    // ==================================================================
    public void streamEdgesByBBox(
            long networkId,
            double minX, double minY, double maxX, double maxY,
            int fetchSize,
            Consumer<OgpEdge> onEdge
    ) throws SQLException {

        final String sql =
            "SELECT EDGE_ID, NETWORK_ID, FROM_NODE_ID, TO_NODE_ID, STREET_NAME, " +
            "       LENGTH_METERS, SPEED_LIMIT_KMH, LANES, ONE_WAY, GEOM_WKT, GEOM_SRID " +
            "FROM OGP.NETWORK_EDGES " +
            "WHERE NETWORK_ID = ? " +
            "  AND MINX >= ? AND MAXX <= ? AND MINY >= ? AND MAXY <= ? " +
            "ORDER BY EDGE_ID";

        try (PreparedStatement ps = conn.prepareStatement(
                sql, ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY)) {

            ps.setFetchSize(fetchSize);          // Server-Side Cursor Batching
            ps.setLong(1, networkId);
            ps.setDouble(2, minX);
            ps.setDouble(3, maxX);
            ps.setDouble(4, minY);
            ps.setDouble(5, maxY);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long edgeId = rs.getLong("EDGE_ID");

                    // Pool-Hit? Dann kein neues Objekt bauen.
                    OgpEdge edge = pool.getEdge(edgeId);
                    if (edge == null) {
                        edge = new OgpEdge(
                            edgeId,
                            rs.getLong("NETWORK_ID"),
                            rs.getLong("FROM_NODE_ID"),
                            rs.getLong("TO_NODE_ID"),
                            rs.getString("STREET_NAME"),
                            rs.getDouble("LENGTH_METERS"),
                            rs.getInt("SPEED_LIMIT_KMH"),
                            rs.getInt("LANES"),
                            "Y".equals(rs.getString("ONE_WAY")),
                            rs.getString("GEOM_WKT"),   // lazy — nicht geparsed
                            rs.getInt("GEOM_SRID")
                        );
                        pool.putEdge(edgeId, edge);
                    }
                    onEdge.accept(edge);
                }
            }
        }
    }

    // ==================================================================
    // NODES — Streaming per Bounding Box (+ optional NETWORK_ID Filter)
    // ==================================================================
    public void streamNodesByBBox(
            long networkId,
            double minX, double minY, double maxX, double maxY,
            int fetchSize,
            Consumer<OgpNode> onNode
    ) throws SQLException {

        final String sql =
            "SELECT NODE_ID, NETWORK_ID, NODE_NAME, NODE_TYPE, CAPACITY, " +
            "       GEOM_WKT, GEOM_SRID, X, Y " +
            "FROM OGP.NETWORK_NODES " +
            "WHERE NETWORK_ID = ? " +
            "  AND X >= ? AND X <= ? AND Y >= ? AND Y <= ? " +
            "ORDER BY NODE_ID";

        try (PreparedStatement ps = conn.prepareStatement(
                sql, ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY)) {

            ps.setFetchSize(fetchSize);
            ps.setLong(1, networkId);
            ps.setDouble(2, minX);
            ps.setDouble(3, maxX);
            ps.setDouble(4, minY);
            ps.setDouble(5, maxY);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long nodeId = rs.getLong("NODE_ID");

                    OgpNode node = pool.getNode(nodeId);
                    if (node == null) {
                        node = new OgpNode(
                            nodeId,
                            rs.getLong("NETWORK_ID"),
                            rs.getString("NODE_NAME"),
                            rs.getString("NODE_TYPE"),
                            rs.getInt("CAPACITY"),
                            rs.getString("GEOM_WKT"),
                            rs.getInt("GEOM_SRID"),
                            rs.getDouble("X"),
                            rs.getDouble("Y")
                        );
                        pool.putNode(nodeId, node);
                    }
                    onNode.accept(node);
                }
            }
        }
    }

    // ==================================================================
    // Für Dijkstra: kompletten Subgraphen zu einer BBox in einem Rutsch
    // laden (Nodes zuerst, dann Edges — vermeidet zwei separate UI-Refreshes)
    // ==================================================================
    public OgpSubgraph loadSubgraphByBBox(
            long networkId, double minX, double minY, double maxX, double maxY, int fetchSize
    ) throws SQLException {
        List<OgpNode> nodes = new ArrayList<>();
        List<OgpEdge> edges = new ArrayList<>();
        streamNodesByBBox(networkId, minX, minY, maxX, maxY, fetchSize, nodes::add);
        streamEdgesByBBox(networkId, minX, minY, maxX, maxY, fetchSize, edges::add);
        return new OgpSubgraph(nodes, edges);
    }

    // Kein separater Refresh-Call mehr nötig — TRG_NETWORK_EDGES_GEOM und
    // TRG_NETWORK_NODES_GEOM (aus 06_option_b_base_table_columns.sql) halten
    // GEOM_WKT/MINX.../X,Y bei jedem INSERT/UPDATE automatisch aktuell.

    // ==================================================================
    // Datencontainer
    // ==================================================================
    public static final class OgpSubgraph {
        public final List<OgpNode> nodes;
        public final List<OgpEdge> edges;
        public OgpSubgraph(List<OgpNode> nodes, List<OgpEdge> edges) {
            this.nodes = nodes;
            this.edges = edges;
        }
    }
}
