package com.dan.fdal.spatial;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * Standalone Smoke-Test (kein JUnit): legt ein Tetraeder (4 Punkte) an,
 * speichert es, laedt es zurueck und prueft die Koordinaten per Round-Trip.
 * <p>
 * Bitte JDBC_URL/USER/PASSWORD unten anpassen und einmalig gegen deine lokale
 * Oracle-21c-Instanz laufen lassen, BEVOR F3DEditor/Delaunay darauf aufbaut -
 * insbesondere um {@code GeometryDAO.toDoubleArray()} zu verifizieren
 * (treiberabhaengiger Array-Rueckgabetyp bei SDO_ORDINATE_ARRAY).
 * <p>
 * Voraussetzung: {@code sql/f3d_geometry_ddl.sql} wurde bereits ausgefuehrt.
 */
public final class GeometryDAOSmokeTest {

    private static final String JDBC_URL = "jdbc:oracle:thin:@localhost:1521/PDBORCL";
    private static final String USER = "OGP";
    private static final String PASSWORD = "ogp";
    private static final double EPSILON = 1e-9;

    public static void main(String[] args) throws Exception {
        ConnectionProvider provider = () -> DriverManager.getConnection(JDBC_URL, USER, PASSWORD);
        GeometryDAO dao = new GeometryDAO(provider);

        System.out.println("== GeometryDAO Smoke-Test ==");

        // 1) Test-Verbindung
        try (Connection con = provider.getConnection()) {
            System.out.println("[OK] Verbindung hergestellt: " + con.getMetaData().getURL());
        }

        // 2) Tetraeder-Punkte (4 Ecken)
        Point3D[] tetraeder = new Point3D[]{
                new Point3D(0.0, 0.0, 0.0),
                new Point3D(1.0, 0.0, 0.0),
                new Point3D(0.5, 1.0, 0.0),
                new Point3D(0.5, 0.5, 1.0)
        };

        String testName = "SmokeTest_Tetraeder_" + System.currentTimeMillis();
        MeshData mesh = new MeshData(
                new int[][]{{0, 1, 2}, {0, 1, 3}, {1, 2, 3}, {0, 2, 3}},
                new Vector3D[]{
                        new Vector3D(0, 0, -1),
                        new Vector3D(0, 0, -1),
                        new Vector3D(0, 0, -1),
                        new Vector3D(0, 0, -1)
                }
        );
        GeometryDTO dto = GeometryDTO.newGeometry(testName, "Automatisch erzeugter Smoke-Test", tetraeder, mesh);

        // 3) create()
        Long gid = dao.create(dto);
        if (gid == null) {
            throw new IllegalStateException("[FEHLER] create() hat keine gid zurueckgegeben");
        }
        System.out.println("[OK] Angelegt mit gid=" + gid);

        // 4) findById() + Round-Trip-Vergleich
        GeometryDTO loaded = dao.findById(gid);
        if (loaded == null) {
            throw new IllegalStateException("[FEHLER] findById(" + gid + ") lieferte null");
        }
        System.out.println("[OK] Geladen: " + loaded);

        if (loaded.getVertexCount() != tetraeder.length) {
            throw new IllegalStateException("[FEHLER] Vertex-Anzahl weicht ab: erwartet="
                    + tetraeder.length + " erhalten=" + loaded.getVertexCount());
        }
        for (int i = 0; i < tetraeder.length; i++) {
            Point3D expected = tetraeder[i];
            Point3D actual = loaded.getVertices()[i];
            if (expected.distanceTo(actual) > EPSILON) {
                throw new IllegalStateException("[FEHLER] Vertex " + i + " weicht ab: erwartet="
                        + expected + " erhalten=" + actual);
            }
        }
        System.out.println("[OK] Alle " + tetraeder.length + " Vertices stimmen ueberein (SDO_GEOMETRY-Roundtrip)");

        if (loaded.getMesh() == null || loaded.getMesh().getTriangleCount() != mesh.getTriangleCount()) {
            throw new IllegalStateException("[FEHLER] Mesh-Roundtrip fehlgeschlagen: erwartet="
                    + mesh.getTriangleCount() + " Dreiecke, erhalten="
                    + (loaded.getMesh() == null ? "null" : loaded.getMesh().getTriangleCount()));
        }
        System.out.println("[OK] Mesh-BLOB-Roundtrip stimmt (" + loaded.getMesh().getTriangleCount() + " Dreiecke)");

        // 5) update()
        GeometryDTO updated = new GeometryDTO(gid, testName, "Geaenderte Beschreibung",
                loaded.getVertices(), loaded.getMesh(), loaded.getCreatedAt(), loaded.getUpdatedAt());
        int rows = dao.update(updated);
        System.out.println("[OK] update() betroffene Zeilen=" + rows);

        // 6) listAllMeta()
        long total = dao.count();
        System.out.println("[OK] count() gesamt=" + total);

        // 7) Aufraeumen
        int deleted = dao.deleteById(gid);
        System.out.println("[OK] deleteById() betroffene Zeilen=" + deleted);

        System.out.println("== Smoke-Test erfolgreich ==");
    }

    private GeometryDAOSmokeTest() {
    }
}
