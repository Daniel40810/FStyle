package com.dan.ficebergchart.dal;

import com.dan.fdal.FAbstractRepository;
import com.dan.fdal.FColumn;
import com.dan.fdal.FParams;
import com.dan.fdal.FSql;
import com.dan.fdal.FSqlDialect;
import com.dan.ficebergchart.DefaultFIcebergChartModel;
import com.dan.ficebergchart.FIceberg;
import com.dan.ficebergchart.FIcebergStatus;

import java.awt.Color;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * <b>FIcebergRepository</b> &mdash; liest und schreibt {@link FIceberg}-Datens&auml;tze
 * aus der Tabelle {@code DEMO.F_ICEBERG}.
 *
 * <p>Baut auf {@link FAbstractRepository} auf: CRUD-SQL entsteht aus Tabellenname
 * und Spaltenliste, hier bleiben nur das Zeilen-Mapping und die
 * Wert-Extraktion. Der Prim&auml;rschl&uuml;ssel ist als {@code generatedPk} markiert und
 * damit aus INSERTs ausgeschlossen &mdash; ihn setzt der Trigger aus der Sequenz.</p>
 *
 * <p><b>Zur Position:</b> {@code POS_X} und {@code POS_Z} d&uuml;rfen leer bleiben.
 * Ein Gesch&auml;ftsposten hat in aller Regel keine Koordinate; die Anordnung auf der
 * Wasserfl&auml;che ist eine Darstellungsentscheidung und geh&ouml;rt nicht in die
 * Fachdaten. {@link #loadModel(String)} erkennt das und legt in diesem Fall
 * selbst ein Layout &uuml;ber die geladenen S&auml;tze.</p>
 *
 * @author com.dan
 */
public class FIcebergRepository extends FAbstractRepository<FIceberg, Long> {

    /** Voller Tabellenname inklusive Schema. */
    public static final String TABLE = "DEMO.F_ICEBERG";

    public FIcebergRepository(FSql exec) {
        this(exec, FSqlDialect.ORACLE);
    }

    public FIcebergRepository(FSql exec, FSqlDialect dialect) {
        super(exec, dialect, TABLE,
                FColumn.generatedPk("ID"),
                FColumn.of("LABEL"),
                FColumn.of("CATEGORY"),
                FColumn.of("VISIBLE_VAL"),
                FColumn.of("HIDDEN_VAL"),
                FColumn.of("POS_X"),
                FColumn.of("POS_Z"),
                FColumn.of("STATUS"),
                FColumn.of("COLOR_HEX"),
                FColumn.of("INFO"));
    }

    // ------------------------------------------------------------ Mapping

    @Override
    protected FIceberg mapRow(ResultSet rs) throws SQLException {
        FIceberg b = new FIceberg();
        b.setLabel(rs.getString("LABEL"));
        b.setCategory(rs.getString("CATEGORY"));
        b.setVisibleValue(rs.getDouble("VISIBLE_VAL"));
        b.setHiddenValue(rs.getDouble("HIDDEN_VAL"));

        float x = rs.getFloat("POS_X");
        boolean xNull = rs.wasNull();
        float z = rs.getFloat("POS_Z");
        boolean zNull = rs.wasNull();
        if (!xNull && !zNull) {
            b.setX(x);
            b.setZ(z);
        }

        b.setStatus(FIcebergStatus.parse(rs.getString("STATUS")));
        b.setInfo(rs.getString("INFO"));

        String hex = rs.getString("COLOR_HEX");
        if (hex != null && hex.trim().length() >= 6) {
            try {
                b.setColor(Color.decode(hex.trim().startsWith("#") ? hex.trim() : "#" + hex.trim()));
            } catch (NumberFormatException ignored) {
                // Ungueltige Farbe in den Daten darf die Darstellung nicht kippen -
                // die Komponente leitet dann selbst eine ab.
            }
        }
        // Stabile Silhouette ueber Sitzungen hinweg: aus der ID, nicht aus dem Label,
        // damit eine Umbenennung die Form nicht veraendert.
        long id = rs.getLong("ID");
        if (!rs.wasNull()) {
            b.setSeed(id * 2654435761L);
        }
        b.setUserObject(Long.valueOf(id));
        return b;
    }

    @Override
    protected Object value(FIceberg b, String column) {
        if ("LABEL".equals(column))       { return b.getLabel(); }
        if ("CATEGORY".equals(column))    { return b.getCategory(); }
        if ("VISIBLE_VAL".equals(column)) { return Double.valueOf(b.getVisibleValue()); }
        if ("HIDDEN_VAL".equals(column))  { return Double.valueOf(b.getHiddenValue()); }
        if ("POS_X".equals(column))       { return Float.valueOf(b.getX()); }
        if ("POS_Z".equals(column))       { return Float.valueOf(b.getZ()); }
        if ("STATUS".equals(column))      { return b.getStatus().name(); }
        if ("COLOR_HEX".equals(column))   { return hexOf(b.getColor()); }
        if ("INFO".equals(column))        { return b.getInfo(); }
        if ("ID".equals(column)) {
            Object u = b.getUserObject();
            return (u instanceof Long) ? u : null;
        }
        return null;
    }

    // ------------------------------------------------------------ Abfragen

    /** Alle S&auml;tze einer Kategorie, absteigend nach Gesamtmenge. */
    public List<FIceberg> findByCategory(final String category) {
        return query("WHERE CATEGORY = ? ORDER BY VISIBLE_VAL + HIDDEN_VAL DESC",
                new FParams() {
                    @Override
                    public void bind(java.sql.PreparedStatement ps) throws SQLException {
                        ps.setString(1, category);
                    }
                });
    }

    /**
     * Die S&auml;tze mit dem gr&ouml;&szlig;ten verborgenen Anteil &mdash; die eigentliche Frage,
     * die diese Darstellung stellt.
     *
     * @param minRatio Mindestanteil des Verborgenen an der Gesamtmenge, 0..1
     */
    public List<FIceberg> findMostlyHidden(final double minRatio) {
        return query("WHERE VISIBLE_VAL + HIDDEN_VAL > 0"
                        + " AND HIDDEN_VAL / (VISIBLE_VAL + HIDDEN_VAL) >= ?"
                        + " ORDER BY HIDDEN_VAL DESC",
                new FParams() {
                    @Override
                    public void bind(java.sql.PreparedStatement ps) throws SQLException {
                        ps.setDouble(1, minRatio);
                    }
                });
    }

    /**
     * L&auml;dt ein fertiges Model.
     *
     * <p>Enthalten die Daten keine Koordinaten, wird ein Streulayout gelegt &mdash;
     * mit festem Seed, damit dieselbe Abfrage immer dieselbe Anordnung ergibt und
     * ein Betrachter seine Posten wiederfindet.</p>
     *
     * @param valueUnit Einheit f&uuml;r Tooltips, darf {@code null} sein
     */
    public DefaultFIcebergChartModel loadModel(String valueUnit) {
        List<FIceberg> all = query("ORDER BY VISIBLE_VAL + HIDDEN_VAL DESC", FParams.NONE);
        DefaultFIcebergChartModel m = new DefaultFIcebergChartModel(all);
        m.setValueUnit(valueUnit);

        boolean anyPlaced = false;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getX() != 0f || all.get(i).getZ() != 0f) {
                anyPlaced = true;
                break;
            }
        }
        if (!anyPlaced) {
            m.layoutScatter(4.6f, 20260813L);
        }
        return m;
    }

    private static String hexOf(Color c) {
        if (c == null) {
            return null;
        }
        return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }
}
