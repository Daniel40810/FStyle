package com.dan.fbeaconcoast.dal;

import com.dan.fdal.FAbstractRepository;
import com.dan.fdal.FColumn;
import com.dan.fdal.FParams;
import com.dan.fdal.FSql;
import com.dan.fdal.FSqlDialect;
import com.dan.fbeaconcoast.DefaultFBeaconCoastModel;
import com.dan.fbeaconcoast.FBeacon;
import com.dan.fbeaconcoast.FBeaconRhythm;
import com.dan.fbeaconcoast.FBeaconStatus;

import java.awt.Color;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * <b>FBeaconRepository</b> &mdash; liest und schreibt {@link FBeacon}-Datens&auml;tze aus
 * der Tabelle {@code DEMO.F_BEACON}.
 *
 * <p>Baut auf {@link FAbstractRepository} auf: CRUD-SQL entsteht aus Tabellenname
 * und Spaltenliste, hier bleiben nur Zeilen-Mapping und Wert-Extraktion. Der
 * Prim&auml;rschl&uuml;ssel ist als {@code generatedPk} markiert und damit aus INSERTs
 * ausgeschlossen &mdash; ihn setzt der Trigger aus der Sequenz.</p>
 *
 * <p><b>Zur Peilung:</b> {@code BEARING} darf leer bleiben. Ein Dienst hat keine
 * Himmelsrichtung; wo er in der Bucht steht, ist eine Darstellungsentscheidung.
 * {@link #loadModel(String, float)} erkennt das und verteilt die S&auml;tze selbst
 * auf dem Bogen &mdash; in der Reihenfolge der Abfrage, damit dieselbe Abfrage
 * immer dieselbe K&uuml;ste ergibt.</p>
 *
 * @author com.dan
 */
public class FBeaconRepository extends FAbstractRepository<FBeacon, Long> {

    /** Voller Tabellenname inklusive Schema. */
    public static final String TABLE = "DEMO.F_BEACON";

    public FBeaconRepository(FSql exec) {
        this(exec, FSqlDialect.ORACLE);
    }

    public FBeaconRepository(FSql exec, FSqlDialect dialect) {
        super(exec, dialect, TABLE,
                FColumn.generatedPk("ID"),
                FColumn.of("LABEL"),
                FColumn.of("CATEGORY"),
                FColumn.of("LOAD_PCT"),
                FColumn.of("THROUGHPUT"),
                FColumn.of("RHYTHM"),
                FColumn.of("STATUS"),
                FColumn.of("BEARING"),
                FColumn.of("COLOR_HEX"),
                FColumn.of("INFO"));
    }

    // ------------------------------------------------------------ Mapping

    @Override
    protected FBeacon mapRow(ResultSet rs) throws SQLException {
        FBeacon b = new FBeacon();
        b.setLabel(rs.getString("LABEL"));
        b.setCategory(rs.getString("CATEGORY"));
        b.setLoadPercent(rs.getFloat("LOAD_PCT"));
        b.setThroughput(rs.getDouble("THROUGHPUT"));
        b.setRhythm(FBeaconRhythm.parse(rs.getString("RHYTHM")));
        b.setStatus(FBeaconStatus.parse(rs.getString("STATUS")));
        b.setInfo(rs.getString("INFO"));

        float bearing = rs.getFloat("BEARING");
        if (!rs.wasNull()) {
            b.setBearing(bearing);
        }

        String hex = rs.getString("COLOR_HEX");
        if (hex != null && hex.trim().length() >= 6) {
            try {
                b.setColor(Color.decode(hex.trim().startsWith("#") ? hex.trim() : "#" + hex.trim()));
            } catch (NumberFormatException ignored) {
                // Ungueltige Farbe in den Daten darf die Darstellung nicht kippen.
            }
        }
        // Formsaat aus der ID, nicht aus dem Label: Eine Umbenennung soll den
        // Turm nicht neu wuerfeln - Wiedererkennung ist hier der ganze Punkt.
        long id = rs.getLong("ID");
        if (!rs.wasNull()) {
            b.setSeed(id * 2654435761L);
        }
        b.setUserObject(Long.valueOf(id));
        return b;
    }

    @Override
    protected Object value(FBeacon b, String column) {
        if ("LABEL".equals(column))      { return b.getLabel(); }
        if ("CATEGORY".equals(column))   { return b.getCategory(); }
        if ("LOAD_PCT".equals(column))   { return Float.valueOf(b.getLoadPercent()); }
        if ("THROUGHPUT".equals(column)) { return Double.valueOf(b.getThroughput()); }
        if ("RHYTHM".equals(column))     { return b.getRhythm().name(); }
        if ("STATUS".equals(column))     { return b.getStatus().name(); }
        if ("BEARING".equals(column))    { return b.hasBearing() ? Float.valueOf(b.getBearing()) : null; }
        if ("COLOR_HEX".equals(column))  { return hexOf(b.getColor()); }
        if ("INFO".equals(column))       { return b.getInfo(); }
        if ("ID".equals(column)) {
            Object u = b.getUserObject();
            return (u instanceof Long) ? u : null;
        }
        return null;
    }

    // ------------------------------------------------------------ Abfragen

    /** Alle Feuer einer Kategorie, absteigend nach Durchsatz. */
    public List<FBeacon> findByCategory(final String category) {
        return query("WHERE CATEGORY = ? ORDER BY THROUGHPUT DESC", new FParams() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                ps.setString(1, category);
            }
        });
    }

    /**
     * Die Feuer im Engpass: hohe Auslastung bei vergleichsweise geringem
     * Durchsatz.
     *
     * <p>Genau der Fall, den die Darstellung sichtbar macht &mdash; ein schnell
     * kreisendes Feuer mit kurzem Strahl. Die Abfrage liefert dieselbe Menge,
     * nur eben als Liste.</p>
     *
     * @param minLoadPercent Mindestauslastung in Prozent
     */
    public List<FBeacon> findBottlenecks(final float minLoadPercent) {
        return query("WHERE LOAD_PCT >= ? AND STATUS <> 'OUTAGE'"
                        + " ORDER BY LOAD_PCT DESC, THROUGHPUT ASC",
                new FParams() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setFloat(1, minLoadPercent);
                    }
                });
    }

    /** Alle erloschenen Feuer. */
    public List<FBeacon> findOutages() {
        return query("WHERE STATUS = 'OUTAGE' ORDER BY LABEL", FParams.NONE);
    }

    /**
     * L&auml;dt ein fertiges Model und legt bei fehlenden Peilungen ein Layout auf
     * den Bogen.
     *
     * @param unit       Einheit des Durchsatzes f&uuml;r Tooltips, darf {@code null} sein
     * @param arcDegrees &Ouml;ffnungswinkel der Bucht f&uuml;r das Layout
     */
    public DefaultFBeaconCoastModel loadModel(String unit, float arcDegrees) {
        List<FBeacon> all = query("ORDER BY CATEGORY NULLS LAST, LABEL", FParams.NONE);
        DefaultFBeaconCoastModel m = new DefaultFBeaconCoastModel(all);
        m.setThroughputUnit(unit);
        // layoutBay laesst vorhandene Peilungen unangetastet und fuellt nur die
        // Luecken - gemischte Datensaetze funktionieren damit ohne Sonderfall.
        m.layoutBay(arcDegrees, 20260813L);
        return m;
    }

    private static String hexOf(Color c) {
        if (c == null) {
            return null;
        }
        return String.format("#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }
}
