package com.dan.fsealanemap.dal;

import com.dan.fdal.FAbstractRepository;
import com.dan.fdal.FColumn;
import com.dan.fdal.FParams;
import com.dan.fdal.FSql;
import com.dan.fdal.FSqlDialect;
import com.dan.fsealanemap.DefaultFSeaLaneMapModel;
import com.dan.fsealanemap.FLane;
import com.dan.fsealanemap.FPort;
import com.dan.fsealanemap.FVessel;
import com.dan.fsealanemap.FVesselStatus;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * <b>FVesselRepository</b> &mdash; liest und schreibt Schiffe aus der Tabelle
 * {@code DEMO.F_VESSEL}.
 *
 * <h3>Eine Tabelle f&uuml;r drei Begriffe</h3>
 * <p>Das Bild kennt H&auml;fen, Routen und Schiffe; die Tabelle kennt nur Schiffe.
 * Hafen und Route stehen als <b>Namen</b> in der Schiffszeile und werden beim
 * Laden zu Objekten verdichtet &mdash; jeder neue Name wird ein Hafen, jedes neue
 * Namenspaar eine Route.</p>
 *
 * <p><b>Warum nicht drei Tabellen:</b> Ein Hafen h&auml;tte au&szlig;er seinem Namen nichts
 * zu speichern, was nicht Darstellung w&auml;re &mdash; seine Lage in der Karte ist
 * keine Fachinformation, sondern wird verteilt. Eine Route h&auml;tte nur ihre beiden
 * Enden und die Auslenkung. Drei Tabellen mit zwei Fremdschl&uuml;sseln, damit am
 * Ende zwei Textwerte und eine Zahl transportiert werden, sind
 * Verwaltungsaufwand ohne Gegenwert. Wer echte Geografie hat, setzt die Lagen
 * nach dem Laden selbst &mdash; daf&uuml;r ist {@link FPort#setPosition} da.</p>
 *
 * <p>Der Preis ist ehrlich zu nennen: Ein Hafen, den <b>kein</b> Schiff anl&auml;uft,
 * existiert in dieser Tabelle nicht und taucht im Bild nicht auf. Das ist bei
 * einer Verkehrskarte meist richtig so &mdash; wer leere H&auml;fen zeigen will, legt
 * sie nach dem Laden von Hand an.</p>
 *
 * @author com.dan
 */
public class FVesselRepository extends FAbstractRepository<FVessel, Long> {

    /** Voller Tabellenname inklusive Schema. */
    public static final String TABLE = "DEMO.F_VESSEL";

    /** Radius, auf dem die H&auml;fen verteilt werden, wenn keine Lage bekannt ist. */
    private float layoutRadius = 6.5f;

    public FVesselRepository(FSql exec) {
        this(exec, FSqlDialect.ORACLE);
    }

    public FVesselRepository(FSql exec, FSqlDialect dialect) {
        super(exec, dialect, TABLE,
                FColumn.generatedPk("ID"),
                FColumn.of("VESSEL_NAME"),
                FColumn.of("CATEGORY"),
                FColumn.of("LANE_NAME"),
                FColumn.of("FROM_PORT"),
                FColumn.of("TO_PORT"),
                FColumn.of("LANE_BOW"),
                FColumn.of("INBOUND"),
                FColumn.of("PROGRESS_PCT"),
                FColumn.of("SPEED_PCT"),
                FColumn.of("CARGO"),
                FColumn.of("STATUS"),
                FColumn.of("INFO"));
    }

    public float getLayoutRadius() { return layoutRadius; }

    public void setLayoutRadius(float r) { this.layoutRadius = Math.max(1f, r); }

    // ------------------------------------------------------------ Mapping

    /**
     * Baut ein Schiff aus einer Zeile.
     *
     * <p>Route und H&auml;fen bleiben hier noch Text: {@code mapRow} sieht immer nur
     * eine Zeile und wei&szlig; nichts von den anderen. Die Namen reisen im
     * {@code userObject} mit und werden in {@link #loadModel()} zu Indizes.</p>
     */
    @Override
    protected FVessel mapRow(ResultSet rs) throws SQLException {
        FVessel v = new FVessel();
        v.setLabel(rs.getString("VESSEL_NAME"));
        v.setCategory(rs.getString("CATEGORY"));
        v.setInbound(yes(rs.getString("INBOUND")));
        v.setReportedProgress((float) (rs.getDouble("PROGRESS_PCT") / 100d));
        v.setSpeed((float) (rs.getDouble("SPEED_PCT") / 100d));
        v.setCargo(rs.getDouble("CARGO"));
        v.setStatus(FVesselStatus.parse(rs.getString("STATUS")));
        v.setInfo(rs.getString("INFO"));
        v.setUserObject(new String[] {
                rs.getString("LANE_NAME"),
                rs.getString("FROM_PORT"),
                rs.getString("TO_PORT"),
                String.valueOf(rs.getDouble("LANE_BOW")) });
        return v;
    }

    @Override
    protected Object value(FVessel v, String column) {
        if ("VESSEL_NAME".equals(column))  { return v.getLabel(); }
        if ("CATEGORY".equals(column))     { return v.getCategory(); }
        if ("INBOUND".equals(column))      { return v.isInbound() ? "Y" : "N"; }
        if ("PROGRESS_PCT".equals(column)) { return Double.valueOf(v.getReportedProgress() * 100d); }
        if ("SPEED_PCT".equals(column))    { return Double.valueOf(v.getSpeed() * 100d); }
        if ("CARGO".equals(column))        { return Double.valueOf(v.getCargo()); }
        if ("STATUS".equals(column))       { return v.getStatus().name(); }
        if ("INFO".equals(column))         { return v.getInfo(); }
        String[] t = topo(v);
        if ("LANE_NAME".equals(column))    { return t[0]; }
        if ("FROM_PORT".equals(column))    { return t[1]; }
        if ("TO_PORT".equals(column))      { return t[2]; }
        if ("LANE_BOW".equals(column))     { return Double.valueOf(num(t[3], 0.18d)); }
        return null;
    }

    // ------------------------------------------------------------ Abfragen

    /** Alle Schiffe einer Route in Fahrtreihenfolge &mdash; das vorderste zuerst. */
    public List<FVessel> findOnLane(final String laneName) {
        return query("WHERE LANE_NAME = ? ORDER BY PROGRESS_PCT DESC", new FParams() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                ps.setString(1, laneName);
            }
        });
    }

    /** Alle Schiffe mit einem bestimmten Zustand. */
    public List<FVessel> findByStatus(final FVesselStatus status) {
        return query("WHERE STATUS = ? ORDER BY CARGO DESC", new FParams() {
            @Override
            public void bind(PreparedStatement ps) throws SQLException {
                ps.setString(1, status.name());
            }
        });
    }

    /**
     * Die Stockungen: alles, was nicht planm&auml;&szlig;ig f&auml;hrt, nach gebundener Ladung
     * sortiert.
     *
     * <p>Dieselbe Frage, die das Bild stellt, nur als Liste &mdash; wo steht das
     * meiste Geld still. Nicht die Anzahl der Schiffe z&auml;hlt, sondern was sie
     * geladen haben.</p>
     */
    public List<FVessel> findStalled() {
        return query("WHERE STATUS IN ('DELAYED','HELD') ORDER BY CARGO DESC", FParams.NONE);
    }

    /**
     * L&auml;dt alles und baut das fertige Model: H&auml;fen, Routen und Schiffe.
     *
     * <p>Eine einzige Abfrage, sortiert nach Route und Fortschritt. Die
     * Reihenfolge stammt damit aus den Daten und nicht aus dem Code &mdash; wer pro
     * Route einzeln abfragt, bekommt sie in der Reihenfolge zur&uuml;ck, in der er
     * gefragt hat.</p>
     */
    public DefaultFSeaLaneMapModel loadModel() {
        return loadModel(null);
    }

    /**
     * @param cargoUnit Einheit f&uuml;r Kopfzeile und Tooltips, darf {@code null} sein
     */
    public DefaultFSeaLaneMapModel loadModel(String cargoUnit) {
        List<FVessel> all = query("ORDER BY LANE_NAME, PROGRESS_PCT DESC", FParams.NONE);

        DefaultFSeaLaneMapModel m = new DefaultFSeaLaneMapModel();
        for (int i = 0; i < all.size(); i++) {
            FVessel v = all.get(i);
            String[] t = topo(v);
            String laneName = (t[0] == null) ? "Route" : t[0];

            int lane = m.indexOfLane(laneName);
            if (lane < 0) {
                int from = port(m, t[1]);
                int to = port(m, t[2]);
                m.addLane(new FLane(laneName, from, to, (float) num(t[3], 0.18d)));
                lane = m.indexOfLane(laneName);
            }
            v.setLane(lane);
            v.setUserObject(null);
            m.addVessel(v);
        }

        // Umschlag je Hafen: die Summe dessen, was dort ankommt oder ablegt.
        // Bestimmt die Groesse der Mole -- ohne dass dafuer eine Spalte noetig waere.
        for (int i = 0; i < all.size(); i++) {
            FVessel v = all.get(i);
            FLane l = m.getLane(v.getLane());
            m.getPort(l.getFromPort()).setThroughput(
                    m.getPort(l.getFromPort()).getThroughput() + v.getCargo() * 0.5d);
            m.getPort(l.getToPort()).setThroughput(
                    m.getPort(l.getToPort()).getThroughput() + v.getCargo() * 0.5d);
        }

        m.setCargoUnit(cargoUnit);
        m.layoutPorts(layoutRadius);
        return m;
    }

    // ------------------------------------------------------------ intern

    /** Hafenindex zum Namen; legt ihn an, wenn er noch nicht da ist. */
    private static int port(DefaultFSeaLaneMapModel m, String name) {
        String n = (name == null || name.isEmpty()) ? "Hafen" : name;
        int i = m.indexOfPort(n);
        if (i < 0) {
            m.addPort(new FPort(n));
            i = m.indexOfPort(n);
        }
        return i;
    }

    private static String[] topo(FVessel v) {
        Object o = v.getUserObject();
        if (o instanceof String[]) {
            String[] a = (String[]) o;
            if (a.length >= 4) {
                return a;
            }
        }
        return new String[] { v.getLabel(), null, null, null };
    }

    private static double num(String s, double fallback) {
        if (s == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static boolean yes(String s) {
        return s != null && (s.startsWith("Y") || s.startsWith("y")
                || s.startsWith("J") || s.startsWith("j") || "1".equals(s));
    }
}
