package com.dan.fdal.spatial;

import oracle.jdbc.OracleConnection;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Struct;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO fuer F3D_GEOMETRY (Variante C: Hybrid Spatial + Custom Geometry Editor).
 * <p>
 * Rohpunkte werden als MDSYS.SDO_GEOMETRY (GTYPE 3005 = 3D MULTIPOINT)
 * abgelegt, das generierte Mesh (Dreiecke + Normalen) zusaetzlich als
 * serialisiertes {@link MeshData}-BLOB (schnelles Laden ohne erneute
 * Delaunay-Triangulation).
 * <p>
 * Folgt bewusst dem Hand-Rolled-JDBC-Muster von
 * {@code com.dan.fdal.color.ColorAdminDAO} (ConnectionProvider,
 * try-with-resources, eigene Unchecked Exception) statt dem generischen
 * {@code FAbstractRepository&lt;T,ID&gt;} - SDO_GEOMETRY/STRUCT-Handling passt
 * nicht sauber in dessen generisches {@code bindValues()}-Schema.
 * <p>
 * <b>Ungetestet gegen echtes Oracle 21c:</b> Die STRUCT/ARRAY-Konvertierung
 * (buildSdoGeometry/readVertices) basiert auf der Standard-OracleConnection-API
 * (ojdbc, kein zusaetzliches sdoapi.jar noetig), konnte in dieser Umgebung
 * aber nicht gegen eine echte DB verifiziert werden. Bitte
 * {@link GeometryDAOSmokeTest} zuerst gegen deine lokale Instanz laufen lassen,
 * bevor F3DEditor/Delaunay-Layer darauf aufbauen - siehe insbesondere den
 * Kommentar zu {@code toDoubleArray()} (Object[] vs. BigDecimal[] vs. double[]
 * ist treiberversionsabhaengig).
 */
public class GeometryDAO {

    private final ConnectionProvider connectionProvider;
    private final Integer srid;

    private static final int GTYPE_MULTIPOINT_3D = 3005;

    public GeometryDAO(ConnectionProvider connectionProvider) {
        this(connectionProvider, null);
    }

    /**
     * @param srid SDO_SRID fuer die gespeicherten Geometrien, oder {@code null}
     *             fuer ein lokales, nicht georeferenziertes Koordinatensystem
     *             (Standardfall fuer den Geometrie-Editor).
     */
    public GeometryDAO(ConnectionProvider connectionProvider, Integer srid) {
        if (connectionProvider == null) {
            throw new IllegalArgumentException("connectionProvider darf nicht null sein");
        }
        this.connectionProvider = connectionProvider;
        this.srid = srid;
    }

    // ------------------------------------------------------------------
    // CRUD
    // ------------------------------------------------------------------

    public Long create(GeometryDTO dto) {
        String sql = "INSERT INTO F3D_GEOMETRY (name, description, geometry, mesh_data) VALUES (?, ?, ?, ?)";
        try (Connection con = connectionProvider.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, new String[]{"gid"})) {
            ps.setString(1, dto.getName());
            ps.setString(2, dto.getDescription());
            ps.setObject(3, buildSdoGeometry(con, dto.getVertices()));
            ps.setBytes(4, serializeMesh(dto.getMesh(), dto.getName()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new GeometryDAOException("Fehler beim Anlegen der Geometrie name=" + dto.getName(), e);
        }
    }

    public GeometryDTO findById(long gid) {
        String sql = "SELECT gid, name, description, geometry, mesh_data, created_at, updated_at "
                + "FROM F3D_GEOMETRY WHERE gid = ?";
        try (Connection con = connectionProvider.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, gid);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return mapFullRow(rs);
            }
        } catch (SQLException e) {
            throw new GeometryDAOException("Fehler beim Lesen der Geometrie gid=" + gid, e);
        }
    }

    /**
     * Liefert alle Geometrien nur mit Metadaten (name, description, timestamps) -
     * ohne Vertices/Mesh zu laden. Fuer den Load-Dialog (Phase 4), damit dort
     * nicht jede Zeile komplett samt Mesh-BLOB gezogen wird.
     * {@code vertices} ist leer, {@code mesh} ist {@code null} in den Ergebnissen.
     */
    public List<GeometryDTO> listAllMeta() {
        String sql = "SELECT gid, name, description, created_at, updated_at FROM F3D_GEOMETRY ORDER BY name";
        List<GeometryDTO> out = new ArrayList<>();
        try (Connection con = connectionProvider.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(mapMetaRow(rs));
            }
        } catch (SQLException e) {
            throw new GeometryDAOException("Fehler beim Lesen aller Geometrien (Meta)", e);
        }
        return out;
    }

    public int update(GeometryDTO dto) {
        if (dto.getGid() == null) {
            throw new IllegalArgumentException("update: gid darf nicht null sein");
        }
        String sql = "UPDATE F3D_GEOMETRY SET name = ?, description = ?, geometry = ?, "
                + "mesh_data = ?, updated_at = SYSTIMESTAMP WHERE gid = ?";
        try (Connection con = connectionProvider.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, dto.getName());
            ps.setString(2, dto.getDescription());
            ps.setObject(3, buildSdoGeometry(con, dto.getVertices()));
            ps.setBytes(4, serializeMesh(dto.getMesh(), dto.getName()));
            ps.setLong(5, dto.getGid());
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new GeometryDAOException("Fehler beim Aktualisieren der Geometrie gid=" + dto.getGid(), e);
        }
    }

    public int deleteById(long gid) {
        String sql = "DELETE FROM F3D_GEOMETRY WHERE gid = ?";
        try (Connection con = connectionProvider.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, gid);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new GeometryDAOException("Fehler beim Loeschen der Geometrie gid=" + gid, e);
        }
    }

    public long count() {
        String sql = "SELECT COUNT(*) FROM F3D_GEOMETRY";
        try (Connection con = connectionProvider.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new GeometryDAOException("Fehler beim Zaehlen der Geometrien", e);
        }
    }

    // ------------------------------------------------------------------
    // Row-Mapping
    // ------------------------------------------------------------------

    private GeometryDTO mapFullRow(ResultSet rs) throws SQLException {
        long gid = rs.getLong("gid");
        String name = rs.getString("name");
        String description = rs.getString("description");

        Struct sdo = (Struct) rs.getObject("geometry");
        Point3D[] vertices = readVertices(sdo);

        byte[] meshBytes = rs.getBytes("mesh_data");
        MeshData mesh = deserializeMesh(meshBytes, gid);

        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");

        return new GeometryDTO(gid, name, description, vertices, mesh,
                created != null ? created.toLocalDateTime() : null,
                updated != null ? updated.toLocalDateTime() : null);
    }

    private GeometryDTO mapMetaRow(ResultSet rs) throws SQLException {
        long gid = rs.getLong("gid");
        String name = rs.getString("name");
        String description = rs.getString("description");
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        return new GeometryDTO(gid, name, description, new Point3D[0], null,
                created != null ? created.toLocalDateTime() : null,
                updated != null ? updated.toLocalDateTime() : null);
    }

    // ------------------------------------------------------------------
    // Mesh-Serialisierung
    // ------------------------------------------------------------------

    private byte[] serializeMesh(MeshData mesh, String context) {
        if (mesh == null) {
            return null;
        }
        try {
            return mesh.toBytes();
        } catch (IOException e) {
            throw new GeometryDAOException("Fehler beim Serialisieren der Mesh-Daten fuer " + context, e);
        }
    }

    private MeshData deserializeMesh(byte[] bytes, long gid) {
        try {
            return MeshData.fromBytes(bytes);
        } catch (IOException | ClassNotFoundException e) {
            throw new GeometryDAOException("Fehler beim Deserialisieren der Mesh-Daten gid=" + gid, e);
        }
    }

    // ------------------------------------------------------------------
    // SDO_GEOMETRY <-> Point3D[]
    // ------------------------------------------------------------------

    /**
     * Baut eine MDSYS.SDO_GEOMETRY (3D MULTIPOINT) aus den Editor-Punkten.
     * ELEM_INFO = (1, 1, n): Offset 1, ETYPE 1 (Point), INTERPRETATION n
     * (n einzelne Punkte, Standardkodierung fuer MULTIPOINT).
     */
    private Struct buildSdoGeometry(Connection con, Point3D[] vertices) throws SQLException {
        OracleConnection oraCon = con.unwrap(OracleConnection.class);

        int n = vertices.length;
        Object[] ordinateValues = new Object[n * 3];
        int idx = 0;
        for (Point3D p : vertices) {
            ordinateValues[idx++] = p.getX();
            ordinateValues[idx++] = p.getY();
            ordinateValues[idx++] = p.getZ();
        }

        Array ordinates = oraCon.createOracleArray("MDSYS.SDO_ORDINATE_ARRAY", ordinateValues);
        Array elemInfo = oraCon.createOracleArray("MDSYS.SDO_ELEM_INFO_ARRAY", new Object[]{1, 1, n});

        // SDO_GEOMETRY(GTYPE, SRID, SDO_POINT, SDO_ELEM_INFO, SDO_ORDINATES)
        Object[] attrs = new Object[]{GTYPE_MULTIPOINT_3D, srid, null, elemInfo, ordinates};
        return oraCon.createStruct("MDSYS.SDO_GEOMETRY", attrs);
    }

    /** Attribut-Reihenfolge von MDSYS.SDO_GEOMETRY: GTYPE, SRID, POINT, ELEM_INFO, ORDINATES. */
    private Point3D[] readVertices(Struct sdoGeometry) throws SQLException {
        if (sdoGeometry == null) {
            return new Point3D[0];
        }
        Object[] attrs = sdoGeometry.getAttributes();
        Array ordinatesArr = (Array) attrs[4];
        if (ordinatesArr == null) {
            return new Point3D[0];
        }
        double[] ordinates = toDoubleArray(ordinatesArr.getArray());
        int n = ordinates.length / 3;
        Point3D[] result = new Point3D[n];
        for (int i = 0; i < n; i++) {
            result[i] = new Point3D(ordinates[i * 3], ordinates[i * 3 + 1], ordinates[i * 3 + 2]);
        }
        return result;
    }

    /**
     * Defensive Konvertierung: je nach ojdbc-Version liefert
     * {@code java.sql.Array.getArray()} fuer SDO_ORDINATE_ARRAY entweder
     * {@code double[]}, {@code BigDecimal[]} oder generisches {@code Object[]}.
     * Bitte beim ersten Smoke-Test (GeometryDAOSmokeTest) verifizieren, welcher
     * Zweig tatsaechlich greift.
     */
    private static double[] toDoubleArray(Object rawArray) {
        if (rawArray instanceof double[]) {
            return (double[]) rawArray;
        }
        if (rawArray instanceof BigDecimal[]) {
            BigDecimal[] bd = (BigDecimal[]) rawArray;
            double[] out = new double[bd.length];
            for (int i = 0; i < bd.length; i++) {
                out[i] = bd[i] == null ? 0.0 : bd[i].doubleValue();
            }
            return out;
        }
        if (rawArray instanceof Object[]) {
            Object[] obj = (Object[]) rawArray;
            double[] out = new double[obj.length];
            for (int i = 0; i < obj.length; i++) {
                out[i] = obj[i] == null ? 0.0 : ((Number) obj[i]).doubleValue();
            }
            return out;
        }
        throw new IllegalStateException("Unerwarteter SDO_ORDINATES Array-Typ: " + rawArray.getClass());
    }
}
