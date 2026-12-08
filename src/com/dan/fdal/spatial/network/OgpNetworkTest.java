package com.dan.fdal.spatial.ogp;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Standalone-Testlauf für OgpNetworkStreamingDAL.
 *
 * Voraussetzung: ojdbc-Treiber (z.B. ojdbc11.jar oder ojdbc8.jar für Java 8)
 * im Classpath.
 *
 * NETWORK_ID = 2 → das reale Netz (2462 Nodes, 3140 Edges,
 * Timmendorfer-Strand-Region)
 */
public class OgpNetworkTest {

    public static void main(String[] args) {
        final String url  = "jdbc:oracle:thin:@//localhost:1521/PDBORCL";
        final String user = "OGP";
        final String pw   = "ogp";

        final long networkId = 2;
        // BBox aus der Koordinaten-Check-Abfrage (deckt das ganze Netz ab)
        final double minX = 10.74, minY = 53.94, maxX = 10.85, maxY = 54.12;

        long t0 = System.currentTimeMillis();

        try (Connection conn = DriverManager.getConnection(url, user, pw)) {
            System.out.println("Verbindung hergestellt: " + conn.getMetaData().getURL());

            NetworkObjectPool pool = new NetworkObjectPool(5000);
            OgpNetworkStreamingDAL dal = new OgpNetworkStreamingDAL(conn, pool);

            long tLoadStart = System.currentTimeMillis();
            OgpNetworkStreamingDAL.OgpSubgraph subgraph =
                dal.loadSubgraphByBBox(networkId, minX, minY, maxX, maxY, 500);
            long tLoadEnd = System.currentTimeMillis();

            System.out.println("Nodes geladen: " + subgraph.nodes.size());
            System.out.println("Edges geladen: " + subgraph.edges.size());
            System.out.println("Ladezeit:      " + (tLoadEnd - tLoadStart) + " ms");
            System.out.println("Pool-Größe:    " + pool.nodeCount() + " Nodes, "
                                + pool.edgeCount() + " Edges");

            // Stichprobe: erste 3 Edges inkl. lazy geparster Geometrie
            System.out.println("\n--- Stichprobe (erste 3 Edges) ---");
            int shown = 0;
            for (OgpEdge edge : subgraph.edges) {
                double[][] coords = (double[][]) edge.getShapeGeometry(); // Lazy-Parse hier
                System.out.printf("Edge %d (%s): %d Stützpunkte, %.1f m, %d km/h%n",
                    edge.edgeId, edge.streetName, coords.length,
                    edge.lengthMeters, edge.speedLimitKmh);
                if (++shown >= 3) break;
            }

            // Zweiter Durchlauf derselben BBox — sollte durch den Pool
            // spürbar schneller sein (Objekte werden wiederverwendet)
            long tRepeatStart = System.currentTimeMillis();
            dal.loadSubgraphByBBox(networkId, minX, minY, maxX, maxY, 500);
            long tRepeatEnd = System.currentTimeMillis();
            System.out.println("\nZweiter Durchlauf (Pool-Hit): "
                                + (tRepeatEnd - tRepeatStart) + " ms");

        } catch (SQLException e) {
            System.err.println("DB-Fehler: " + e.getMessage());
            e.printStackTrace();
        }

        System.out.println("\nGesamtlaufzeit: " + (System.currentTimeMillis() - t0) + " ms");
    }
}
