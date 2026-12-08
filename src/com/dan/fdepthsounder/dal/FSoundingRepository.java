package com.dan.fdepthsounder.dal;

import com.dan.fdal.FAbstractRepository;
import com.dan.fdal.FColumn;
import com.dan.fdal.FParams;
import com.dan.fdal.FSql;
import com.dan.fdal.FSqlDialect;
import com.dan.fdepthsounder.DefaultFDepthSounderModel;
import com.dan.fdepthsounder.FSounding;
import com.dan.fdepthsounder.FSoundingTrack;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * <b>FSoundingRepository</b> &mdash; liest und schreibt Lotungen aus der Tabelle
 * {@code DEMO.F_SOUNDING}.
 *
 * <p>Anders als bei den Schwesterkomponenten ist die Tabelle <b>flach</b>, das
 * Model aber <b>zweistufig</b>: viele Lotungen geh&ouml;ren zu einer Spur, mehrere
 * Spuren zu einem Bild. Die Gruppierung passiert deshalb hier, in
 * {@link #loadModel(String)} &mdash; nicht in der Datenbank.</p>
 *
 * <p><b>Warum nicht zwei Tabellen:</b> Eine Spur h&auml;tte au&szlig;er ihrem Namen nichts
 * zu speichern &mdash; ihr Zustand wird aus den Lotungen abgeleitet, ihre Farbe aus
 * der Staffelung. Eine zweite Tabelle w&auml;re ein Fremdschl&uuml;ssel auf einen
 * einzigen Textwert, also Verwaltungsaufwand ohne Gegenwert. Die Reihenfolge
 * innerhalb einer Spur h&auml;lt {@code SEQ_NO}, die Reihenfolge der Spuren
 * {@code TRACK_ORDER}.</p>
 *
 * @author com.dan
 */
public class FSoundingRepository extends FAbstractRepository<FSounding, Long> {

    /** Voller Tabellenname inklusive Schema. */
    public static final String TABLE = "DEMO.F_SOUNDING";

    public FSoundingRepository(FSql exec) {
        this(exec, FSqlDialect.ORACLE);
    }

    public FSoundingRepository(FSql exec, FSqlDialect dialect) {
        super(exec, dialect, TABLE,
                FColumn.generatedPk("ID"),
                FColumn.of("TRACK_NAME"),
                FColumn.of("TRACK_ORDER"),
                FColumn.of("SEQ_NO"),
                FColumn.of("STAMP_LABEL"),
                FColumn.of("BASELINE"),
                FColumn.of("PEAK_VAL"),
                FColumn.of("INFO"));
    }

    // ------------------------------------------------------------ Mapping

    @Override
    protected FSounding mapRow(ResultSet rs) throws SQLException {
        FSounding s = new FSounding();
        s.setBaseline(rs.getDouble("BASELINE"));
        s.setPeak(rs.getDouble("PEAK_VAL"));
        s.setLabel(rs.getString("STAMP_LABEL"));
        s.setInfo(rs.getString("INFO"));
        // Der Spurname reist im userObject mit: mapRow sieht immer nur eine Zeile,
        // die Gruppierung passiert eine Ebene hoeher.
        s.setUserObject(rs.getString("TRACK_NAME"));
        return s;
    }

    @Override
    protected Object value(FSounding s, String column) {
        if ("BASELINE".equals(column))    { return Double.valueOf(s.getBaseline()); }
        if ("PEAK_VAL".equals(column))    { return Double.valueOf(s.getPeak()); }
        if ("STAMP_LABEL".equals(column)) { return s.getLabel(); }
        if ("INFO".equals(column))        { return s.getInfo(); }
        if ("TRACK_NAME".equals(column))  { return s.getUserObject(); }
        return null;
    }

    // ------------------------------------------------------------ Abfragen

    /** Alle Lotungen einer Spur in Messreihenfolge. */
    public List<FSounding> findTrack(final String trackName) {
        return query("WHERE TRACK_NAME = ? ORDER BY SEQ_NO", new FParams() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                ps.setString(1, trackName);
            }
        });
    }

    /**
     * Die Lotungen mit dem geringsten freien Wasser &mdash; die Untiefen.
     *
     * <p>Dieselbe Frage, die das Bild stellt, nur als Liste: Wo kommt der Grund
     * so weit herauf, dass die Spitzen kaum noch Platz haben.</p>
     *
     * @param minTotal Mindest-Gesamtlast, ab der ein Satz interessant ist
     */
    public List<FSounding> findShoals(final double minTotal) {
        return query("WHERE BASELINE + PEAK_VAL >= ?"
                        + " ORDER BY BASELINE + PEAK_VAL DESC",
                new FParams() {
                    @Override
                    public void bind(PreparedStatement ps) throws SQLException {
                        ps.setDouble(1, minTotal);
                    }
                });
    }

    /**
     * L&auml;dt alle Spuren und baut das fertige Model.
     *
     * <p>Sortiert wird nach {@code TRACK_ORDER}, dann {@code SEQ_NO} &mdash; eine
     * einzige Abfrage, keine Schleife &uuml;ber Spurnamen. Das ist nicht nur
     * schneller, es h&auml;lt auch die Reihenfolge stabil: Wer pro Spur einzeln
     * abfragt, bekommt sie in der Reihenfolge zur&uuml;ck, in der er gefragt hat,
     * und die stammt dann aus dem Code statt aus den Daten.</p>
     *
     * @param unit Einheit f&uuml;r Skala und Tooltips, darf {@code null} sein
     */
    public DefaultFDepthSounderModel loadModel(String unit) {
        List<FSounding> all = query("ORDER BY TRACK_ORDER, SEQ_NO", FParams.NONE);

        Map<String, FSoundingTrack> byName = new LinkedHashMap<String, FSoundingTrack>();
        for (int i = 0; i < all.size(); i++) {
            FSounding s = all.get(i);
            Object o = s.getUserObject();
            String name = (o == null) ? "Spur" : o.toString();
            FSoundingTrack t = byName.get(name);
            if (t == null) {
                t = new FSoundingTrack(name);
                byName.put(name, t);
            }
            t.add(s);
        }

        DefaultFDepthSounderModel m = new DefaultFDepthSounderModel(
                new ArrayList<FSoundingTrack>(byName.values()));
        m.setValueUnit(unit);
        return m;
    }
}
