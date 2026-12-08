package com.dan.fchromatographselect;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.flabel.FLabel;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Demo der {@link FChromatographSelect} im {@link FFrame}.
 *
 * <p>Zeigt drei Ausprägungen: eine mehrspurige Blattfarbstoff-Trennung mit
 * echten Rf-Werten, eine Aktionsliste ohne Chemie (automatische Verteilung,
 * Iod-Anfärbung, absteigender Lauf) und eine reduzierte Variante ohne Bloom und
 * Densitogramm. Die Schaltflächen wechseln Styler-Presets zur Laufzeit und
 * demonstrieren die Trennung Model / Styler / Komponente.</p>
 *
 * @author com.dan
 */
public final class FChromatographSelectDemo {

    private FChromatographSelectDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        final FTheme theme = FTheme.getInstance();

        FFrame frame = new FFrame("FChromatographSelect – Chromatographische Auswahl");
        frame.setPreferredFrameSize(new Dimension(1060, 740));
        frame.setComponentPaneColor(theme.getBackground());

        JPanel root = new JPanel();
        root.setOpaque(false);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(34, 44, 34, 44));

        root.add(title("FChromatographSelect"));
        root.add(Box.createVerticalStrut(4));
        root.add(caption("Klick startet die Entwicklung · die Front steigt nach √t, "
                       + "die Banden wandern mit Rf · Tippen filtert (auch Rf) · ENTER wählt"));
        root.add(Box.createVerticalStrut(26));

        // ---------------------------------------------------------- 1) Blattfarbstoffe
        final FChromatographSelect pigments = new FChromatographSelect();
        pigments.setPlaceholder("Farbstoff wählen …");
        pigments.setModel(buildPigmentModel());
        FChromatographSelectStyler.tlc().apply(pigments);

        final FLabel pigmentsOut = caption("– nichts gewählt –");
        pigments.addChromatographSelectListener(new FChromatographSelectListener.Adapter() {
            @Override
            public void selectionChanged(FChromatographSelect s, int i, FCapillaryBand b) {
                pigmentsOut.setText(b == null ? "– nichts gewählt –"
                        : "Gewählt: " + b.getLabel() + "  ·  " + b.getValue()
                          + "  ·  Rf = " + b.formatRf()
                          + "  ·  Spur " + (b.getLane() + 1)
                          + "  ·  I = " + Math.round(b.getIntensity() * 100) + " %");
            }
        });

        root.add(row("Blattfarbstoffe (zwei Spuren, echte Rf-Werte, native Farben)", pigments));
        root.add(Box.createVerticalStrut(6));
        root.add(pigmentsOut);
        root.add(Box.createVerticalStrut(24));

        // ---------------------------------------------------------- 2) Aktionen
        final FChromatographSelect actions = new FChromatographSelect();
        actions.setPlaceholder("Aktion wählen …");
        actions.setModel(buildActionModel());
        FChromatographSelectStyler.iodine().apply(actions);
        actions.setFlow(FCapillaryFlow.DESCENDING);
        actions.setRfAxisVisible(false);

        root.add(row("Aktionen (ohne Rf – automatisch verteilt, absteigender Lauf)", actions));
        root.add(Box.createVerticalStrut(24));

        // ---------------------------------------------------------- 3) Reduziert
        final FChromatographSelect quiet = new FChromatographSelect();
        quiet.setPlaceholder("Messbereich wählen …");
        quiet.setModel(buildRangeModel());
        FChromatographSelectStyler.minimal().apply(quiet);

        root.add(row("Reduziert (kein Bloom, keine Bläschen, kein Densitogramm)", quiet));
        root.add(Box.createVerticalStrut(28));

        // ---------------------------------------------------------- Steuerung
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bar.setOpaque(false);
        bar.setAlignmentX(0f);

        bar.add(preset("DC", pigments, FChromatographSelectStyler.tlc()));
        bar.add(preset("UV-Lampe", pigments, FChromatographSelectStyler.uvLamp()));
        bar.add(preset("Iod", pigments, FChromatographSelectStyler.iodine()));
        bar.add(preset("Minimal", pigments, FChromatographSelectStyler.minimal()));

        FButton flowBtn = new FButton("Laufrichtung umkehren");
        flowBtn.setVariant(FButtonVariant.GHOST);
        flowBtn.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                pigments.setFlow(pigments.getFlow() == FCapillaryFlow.ASCENDING
                        ? FCapillaryFlow.DESCENDING : FCapillaryFlow.ASCENDING);
            }
        });
        bar.add(flowBtn);

        FButton speed = new FButton("Laufzeit lang / kurz");
        speed.setVariant(FButtonVariant.GHOST);
        speed.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                pigments.setDevelopSeconds(pigments.getDevelopSeconds() > 2.0 ? 1.0 : 4.5);
            }
        });
        bar.add(speed);

        FButton toggle = new FButton("Animation an/aus");
        toggle.setVariant(FButtonVariant.GHOST);
        toggle.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                boolean on = !pigments.isAnimated();
                pigments.setAnimated(on);
                actions.setAnimated(on);
                quiet.setAnimated(on);
            }
        });
        bar.add(toggle);

        FButton open = new FButton("Programmatisch öffnen");
        open.setVariant(FButtonVariant.PRIMARY);
        open.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { pigments.openColumn(); }
        });
        bar.add(open);

        root.add(bar);
        root.add(Box.createVerticalGlue());

        frame.getComponentPane().add(root);
        frame.setVisible(true);
    }

    // ============================================================ Models

    private static DefaultFChromatographSelectModel buildPigmentModel() {
        DefaultFChromatographSelectModel m = new DefaultFChromatographSelectModel();

        // Spur 0: Blattextrakt
        m.add("Carotin",         "car", 0.95, 0.85).withLane(0)
                .withDetail("orange, unpolar").withDiffusion(0.8);
        m.add("Phaeophytin",     "pha", 0.78, 0.55).withLane(0)
                .withDetail("grau-oliv");
        m.add("Xanthophyll",     "xan", 0.60, 0.70).withLane(0)
                .withDetail("gelb").withDiffusion(1.3);
        m.add("Chlorophyll a",   "chl_a", 0.44, 1.00).withLane(0)
                .withDetail("blaugrün").withDiffusion(0.9);
        m.add("Chlorophyll b",   "chl_b", 0.30, 0.80).withLane(0)
                .withDetail("gelbgrün").withDiffusion(1.1);

        // Spur 1: Referenzgemisch
        m.add("Referenz A",      "ref_a", 0.88, 0.60).withLane(1).withDetail("Standard");
        m.add("Referenz B",      "ref_b", 0.52, 0.75).withLane(1).withDetail("Standard");
        m.add("Referenz C",      "ref_c", 0.26, 0.65).withLane(1).withDetail("Standard")
                .withDiffusion(1.6);

        FCapillaryBand start = m.add("Startfleck", "origin", 0.03, 0.50);
        start.setLane(1);
        start.setDetail("nicht gewandert – gesperrt");
        start.setEnabled(false);

        m.setLanes(new FCapillaryLane("Extrakt", null, 1.0),
                   new FCapillaryLane("Referenz", null, 0.86));
        return m;
    }

    private static DefaultFChromatographSelectModel buildActionModel() {
        DefaultFChromatographSelectModel m = new DefaultFChromatographSelectModel();
        m.add("Speichern",     "save").withIcon(FIconType.SAVE).withDetail("Strg + S");
        m.add("Bearbeiten",    "edit").withIcon(FIconType.EDIT).withDetail("F2");
        m.add("Suchen",        "search").withIcon(FIconType.SEARCH).withDetail("Strg + F");
        m.add("Aktualisieren", "refresh").withIcon(FIconType.REFRESH).withDetail("F5");
        m.add("Datenbank",     "database").withIcon(FIconType.DATABASE).withDetail("Verbindung");
        m.add("Karte",         "geo").withIcon(FIconType.GEO).withDetail("Geo-Ansicht");
        m.add("Exportieren",   "export").withIcon(FIconType.DOWNLOAD).withDetail("CSV / XLSX");
        m.add("Hochladen",     "upload").withIcon(FIconType.UPLOAD).withDetail("Server");

        m.distributeLanes(2);
        m.spread(0.15, 0.92);
        m.decayIntensity(1.0, 0.55);

        m.setLanes(new FCapillaryLane("Datei", new Color(0x2A, 0x3A, 0x22)),
                   new FCapillaryLane("Daten", new Color(0x3A, 0x2A, 0x14)));
        return m;
    }

    private static DefaultFChromatographSelectModel buildRangeModel() {
        DefaultFChromatographSelectModel m = DefaultFChromatographSelectModel.of(
                "0 – 10 mV", "0 – 100 mV", "0 – 1 V", "0 – 10 V",
                "0 – 100 V", "0 – 1 kV", "Auto-Range", "Extern");
        m.spread(0.12, 0.90);
        m.decayIntensity(0.95, 0.60);
        return m;
    }

    // ============================================================ UI-Hilfen

    private static FButton preset(String text, final FChromatographSelect target,
                                  final FChromatographSelectStyler styler) {
        FButton b = new FButton(text);
        b.setVariant(FButtonVariant.GHOST);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                styler.apply(target);
                target.repaint();
            }
        });
        return b;
    }

    private static JPanel row(String text, FChromatographSelect picker) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        p.add(caption(text));
        p.add(Box.createVerticalStrut(6));

        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        wrap.setOpaque(false);
        wrap.setAlignmentX(0f);
        picker.setPreferredSize(new Dimension(300, 40));
        wrap.add(picker);
        p.add(wrap);
        return p;
    }

    private static FLabel title(String text) {
        FTheme t = FTheme.getInstance();
        FLabel l = new FLabel(text);
        l.setAlignmentX(0f);
        l.setFont(t.getFont(FFontRole.HEADING));
        l.setForeground(t.getText());
        return l;
    }

    private static FLabel caption(String text) {
        FTheme t = FTheme.getInstance();
        FLabel l = new FLabel(text);
        l.setAlignmentX(0f);
        l.setFont(t.getFont(FFontRole.CAPTION));
        l.setForeground(FColors.withAlpha(t.getTextMuted(), 0.95f));
        return l;
    }
}
