package com.dan.fdatastream;

import com.dan.fbadge.FBadgeStatus;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.fscrollpane.FScrollPane;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * Demo für {@link FDataStream}.
 *
 * <p>Zeigt beide Datenwege nebeneinander: links ein natives
 * {@link DefaultFDataStreamModel} mit allen Lane-Typen, rechts ein ganz normales
 * {@link DefaultTableModel} (also der {@code JTable}-Weg), das über
 * {@link FDataStream#setTableModel} 1:1 umgehängt wurde.</p>
 *
 * <p>Ein Hintergrund-Timer verändert laufend Werte — dadurch sind Puls,
 * steigende Liquid-Säulen und der Spring-Sort permanent in Bewegung.</p>
 *
 * <p><b>Nicht Teil des Bibliotheks-JARs.</b></p>
 *
 * @author com.dan
 */
public final class FDataStreamDemo {

    private FDataStreamDemo() { }

    /** Startet die Demo. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        FTheme theme = FTheme.getInstance();

        // ---------------------------------------------- natives Model
        final DefaultFDataStreamModel model = new DefaultFDataStreamModel(
                "Probe", "Auslastung", "Verlauf", "Status", "Typ");
        model.setIdColumn(0);
        final Random rnd = new Random(7);
        String[] namen = { "Probe A-114", "Probe B-207", "Probe C-031", "Probe D-556",
                           "Probe E-902", "Probe F-418", "Probe G-777" };
        FBadgeStatus[] stati = { FBadgeStatus.ONLINE, FBadgeStatus.IDLE,
                                 FBadgeStatus.BUSY, FBadgeStatus.OFFLINE };
        FIconType[] icons = { FIconType.DATABASE, FIconType.GEO, FIconType.SEARCH,
                              FIconType.SETTINGS, FIconType.LOCATION };
        for (int i = 0; i < namen.length; i++) {
            model.addRow(namen[i],
                    Double.valueOf(10d + rnd.nextInt(85)),
                    series(rnd, 18),
                    stati[i % stati.length],
                    icons[i % icons.length]);
        }

        final FDataStream stream = new FDataStream(model);
        stream.setLanes(
                new FLane("Probe", 0, FLaneType.TEXT).withWeight(1.5f),
                new FLane("Auslastung", 1, FLaneType.LIQUID_BAR).withWeight(2.2f).withRange(0, 100),
                new FLane("Verlauf", 2, FLaneType.SPARKLINE).withWeight(1.1f),
                new FLane("Status", 3, FLaneType.BADGE).withFixedWidth(108),
                new FLane("Typ", 4, FLaneType.ICON).withFixedWidth(28)
                        .withAlignment(SwingConstants.CENTER));
        FDataStreamStyler.bind(stream);

        // --------------------------------------- bestehendes TableModel
        DefaultTableModel jtableModel = new DefaultTableModel(
                new Object[] { "Charge", "Menge", "Temperatur" }, 0) {
            private static final long serialVersionUID = 1L;
            @Override public Class<?> getColumnClass(int c) {
                return (c == 0) ? String.class : Double.class;
            }
        };
        for (int i = 0; i < 5; i++) {
            jtableModel.addRow(new Object[] {
                    "CH-" + (2026000 + i),
                    Double.valueOf(20 + rnd.nextInt(180)),
                    Double.valueOf(60 + rnd.nextInt(40)) });
        }
        final FDataStream adapted = new FDataStream();
        adapted.setTableModel(jtableModel);          // <- der 1:1-Umzug
        adapted.setVariant(FDataStreamVariant.DENSE);
        FDataStreamStyler.bind(adapted);

        // ----------------------------------------------------- Bedienung
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        controls.setOpaque(false);

        final JTextField filter = new JTextField(12);
        filter.setToolTipText("Filter — nicht passende Kapseln zerfallen");
        styleField(filter, theme);
        filter.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { apply(); }
            @Override public void removeUpdate(DocumentEvent e) { apply(); }
            @Override public void changedUpdate(DocumentEvent e) { apply(); }
            private void apply() { stream.setFilterText(filter.getText()); }
        });

        controls.add(label("Filter:", theme));
        controls.add(filter);
        controls.add(button("Sortieren: Auslastung", theme, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { stream.toggleSort(1); }
        }));
        controls.add(button("Sortieren: Probe", theme, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { stream.toggleSort(0); }
        }));
        controls.add(button("Zeile +", theme, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                model.addRow("Probe X-" + (100 + rnd.nextInt(900)),
                        Double.valueOf(5d + rnd.nextInt(95)),
                        series(rnd, 18),
                        FBadgeStatus.values()[rnd.nextInt(FBadgeStatus.values().length)],
                        FIconType.DATABASE);
            }
        }));
        controls.add(button("Zeile −", theme, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                if (model.getRowCount() > 0) model.removeRow(model.getRowCount() - 1);
            }
        }));
        controls.add(button("Variante wechseln", theme, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                FDataStreamVariant[] v = FDataStreamVariant.values();
                int i = (stream.getVariant().ordinal() + 1) % v.length;
                stream.setVariant(v[i]);
            }
        }));
        controls.add(button("Animation an/aus", theme, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                stream.setAnimated(!stream.isAnimated());
            }
        }));

        // ---------------------------------------------------- Live-Daten
        Timer live = new Timer(1400, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                if (model.getRowCount() == 0) return;
                int r = rnd.nextInt(model.getRowCount());
                double cur = FLane.toDouble(model.getValueAt(r, 1));
                double next = Math.max(2d, Math.min(100d, cur + (rnd.nextDouble() - 0.45d) * 34d));
                model.setValueAt(Double.valueOf(next), r, 1);
            }
        });
        live.start();

        // ------------------------------------------------------- Fenster
        FFrame frame = new FFrame("F DataStream — Kapsel-Tabelle");
        frame.setLogoType(FIconType.DATABASE);
        frame.setPreferredFrameSize(new Dimension(1080, 660));
        frame.setComponentPaneColor(theme.getBackground());

        JPanel center = new JPanel(new java.awt.GridLayout(1, 2, 12, 0));
        center.setOpaque(false);
        center.add(titled("Natives FDataStreamModel", theme, new FScrollPane(stream)));
        center.add(titled("Bestehendes TableModel (Adapter)", theme, new FScrollPane(adapted)));

        JPanel root = new JPanel(new BorderLayout(0, 8));
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 12, 12));
        root.add(controls, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);

        frame.getComponentPane().setLayout(new BorderLayout());
        frame.getComponentPane().add(root, BorderLayout.CENTER);
        frame.setVisible(true);
    }

    // -------------------------------------------------------- Helferlein

    private static double[] series(Random rnd, int n) {
        double[] d = new double[n];
        double v = 40 + rnd.nextInt(30);
        for (int i = 0; i < n; i++) {
            v += (rnd.nextDouble() - 0.5d) * 14d;
            d[i] = Math.max(2d, Math.min(100d, v));
        }
        return d;
    }

    private static JComponent titled(String title, FTheme t, JComponent inner) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        javax.swing.JLabel l = new javax.swing.JLabel(title);
        l.setForeground(t.getTextMuted());
        l.setFont(t.getFont(com.dan.fstyle.FFontRole.CAPTION));
        p.add(l, BorderLayout.NORTH);
        p.add(inner, BorderLayout.CENTER);
        return p;
    }

    private static javax.swing.JLabel label(String text, FTheme t) {
        javax.swing.JLabel l = new javax.swing.JLabel(text);
        l.setForeground(t.getTextMuted());
        return l;
    }

    private static JButton button(String text, FTheme t, ActionListener al) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setForeground(t.getText());
        b.setBackground(FColors.lighten(t.getSurface(), 0.10f));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FColors.withAlpha(t.getGlassRim(), 90)),
                BorderFactory.createEmptyBorder(4, 10, 4, 10)));
        b.addActionListener(al);
        return b;
    }

    private static void styleField(JTextField f, FTheme t) {
        f.setForeground(t.getText());
        f.setCaretColor(t.getPrimary());
        f.setBackground(FColors.darken(t.getSurface(), 0.20f));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FColors.withAlpha(t.getGlassRim(), 90)),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
    }
}
