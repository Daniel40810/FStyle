package com.dan.fspectrumpicker;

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
 * Demo der {@link FSpectrumPicker} im {@link FFrame}.
 *
 * <p>Zeigt drei Ausprägungen: echte Emissionslinien mit Wellenlängen und
 * optischen Bändern, eine Aktionsliste ohne physikalische Wellenlängen
 * (automatische Verteilung, Thermo-Palette) und eine reduzierte Variante ohne
 * Diagramm und Bloom. Die Schaltflächen wechseln Styler-Presets zur Laufzeit und
 * demonstrieren die Trennung Model / Styler / Komponente.</p>
 *
 * @author com.dan
 */
public final class FSpectrumPickerDemo {

    private FSpectrumPickerDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        final FTheme theme = FTheme.getInstance();

        FFrame frame = new FFrame("FSpectrumPicker – Spektralauswahl");
        frame.setPreferredFrameSize(new Dimension(1040, 720));
        frame.setComponentPaneColor(theme.getBackground());

        JPanel root = new JPanel();
        root.setOpaque(false);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(34, 44, 34, 44));

        root.add(title("FSpectrumPicker"));
        root.add(Box.createVerticalStrut(4));
        root.add(caption("Klick startet den Scan · der Sweep entdeckt die Linien nacheinander · "
                       + "Tippen filtert (auch nm) · ENTER wählt"));
        root.add(Box.createVerticalStrut(26));

        // ---------------------------------------------------------- 1) Fraunhofer
        final FSpectrumPicker lines = new FSpectrumPicker();
        lines.setPlaceholder("Spektrallinie wählen …");
        lines.setModel(buildLineModel());
        FSpectrumPickerStyler.laboratory().apply(lines);

        final FLabel linesOut = caption("– nichts gewählt –");
        lines.addSpectrumPickerListener(new FSpectrumPickerListener.Adapter() {
            @Override
            public void selectionChanged(FSpectrumPicker s, int i, FSpectralEntry e) {
                linesOut.setText(e == null ? "– nichts gewählt –"
                        : "Gewählt: " + e.getLabel() + "  ·  " + e.getValue()
                          + "  ·  " + Math.round(e.getWavelength()) + " nm"
                          + "  ·  I = " + Math.round(e.getIntensity() * 100) + " %");
            }
        });

        root.add(row("Fraunhofer-Linien (echte Wellenlängen, optische Bänder)", lines));
        root.add(Box.createVerticalStrut(6));
        root.add(linesOut);
        root.add(Box.createVerticalStrut(24));

        // ---------------------------------------------------------- 2) Aktionen
        final FSpectrumPicker actions = new FSpectrumPicker();
        actions.setPlaceholder("Aktion wählen …");
        actions.setModel(buildActionModel());
        FSpectrumPickerStyler.thermal().apply(actions);
        actions.setScale(FSpectrumScale.CUSTOM);
        actions.setCustomMin(0.0);
        actions.setCustomMax(100.0);
        actions.setAxisVisible(false);
        actions.setBandsVisible(false);

        root.add(row("Aktionen (keine echten Wellenlängen – automatisch verteilt)", actions));
        root.add(Box.createVerticalStrut(24));

        // ---------------------------------------------------------- 3) Reduziert
        final FSpectrumPicker quiet = new FSpectrumPicker();
        quiet.setPlaceholder("Messbereich wählen …");
        quiet.setModel(buildRangeModel());
        FSpectrumPickerStyler.minimal().apply(quiet);
        quiet.setScale(FSpectrumScale.CUSTOM);
        quiet.setCustomMin(0.0);
        quiet.setCustomMax(100.0);

        root.add(row("Reduziert (kein Bloom, kein Diagramm, feste Beschriftungen)", quiet));
        root.add(Box.createVerticalStrut(28));

        // ---------------------------------------------------------- Steuerung
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bar.setOpaque(false);
        bar.setAlignmentX(0f);

        bar.add(preset("Labor", lines, FSpectrumPickerStyler.laboratory()));
        bar.add(preset("Thermisch", lines, FSpectrumPickerStyler.thermal()));
        bar.add(preset("Kryo", lines, FSpectrumPickerStyler.cryo()));
        bar.add(preset("Minimal", lines, FSpectrumPickerStyler.minimal()));

        FButton slow = new FButton("Sweep langsam / schnell");
        slow.setVariant(FButtonVariant.GHOST);
        slow.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                lines.setSweepSeconds(lines.getSweepSeconds() > 1.4 ? 0.7 : 2.6);
            }
        });
        bar.add(slow);

        FButton toggle = new FButton("Animation an/aus");
        toggle.setVariant(FButtonVariant.GHOST);
        toggle.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                boolean on = !lines.isAnimated();
                lines.setAnimated(on);
                actions.setAnimated(on);
                quiet.setAnimated(on);
            }
        });
        bar.add(toggle);

        FButton open = new FButton("Programmatisch öffnen");
        open.setVariant(FButtonVariant.PRIMARY);
        open.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { lines.openAnalyzer(); }
        });
        bar.add(open);

        root.add(bar);
        root.add(Box.createVerticalGlue());

        frame.getComponentPane().add(root);
        frame.setVisible(true);
    }

    // ============================================================ Models

    private static DefaultFSpectrumPickerModel buildLineModel() {
        DefaultFSpectrumPickerModel m = new DefaultFSpectrumPickerModel();
        m.add("Ca II K",    "K",  393.4, 0.92).withDetail("Calcium II").withBand("UV/Violett");
        m.add("Ca II H",    "H",  396.8, 0.90).withDetail("Calcium II").withBand("UV/Violett");
        m.add("H-delta",    "Hd", 410.2, 0.55).withDetail("Wasserstoff Balmer δ");
        m.add("Ca I g",     "g",  422.7, 0.48).withDetail("Calcium I");
        m.add("Fe I G",     "G",  430.8, 0.70).withDetail("Eisen / CH-Bande");
        m.add("H-gamma",    "Hg", 434.0, 0.62).withDetail("Wasserstoff Balmer γ");
        m.add("H-beta",     "F",  486.1, 0.78).withDetail("Wasserstoff Balmer β");
        m.add("Mg I b1",    "b1", 518.4, 0.66).withDetail("Magnesium-Triplett");
        m.add("Fe I E",     "E",  527.0, 0.44).withDetail("Eisen I").withWidth(1.4);
        m.add("Natrium D2", "D2", 589.0, 1.00).withDetail("Natrium-Dublett").withWidth(0.7);
        m.add("Natrium D1", "D1", 589.6, 0.96).withDetail("Natrium-Dublett").withWidth(0.7);
        m.add("H-alpha",    "C",  656.3, 0.84).withDetail("Wasserstoff Balmer α");
        m.add("O2 B",       "B",  686.7, 0.52).withDetail("Sauerstoff, tellurisch");
        m.add("O2 A",       "A",  759.4, 0.60).withDetail("Sauerstoff, tellurisch");

        FSpectralEntry blocked = m.add("Hg 546", "Hg", 546.1, 0.74);
        blocked.setDetail("Quecksilber – Kalibrierlampe, gesperrt");
        blocked.setEnabled(false);

        m.setBands(FSpectrumBand.optical());
        return m;
    }

    private static DefaultFSpectrumPickerModel buildActionModel() {
        DefaultFSpectrumPickerModel m = new DefaultFSpectrumPickerModel();
        m.add("Speichern",     "save").withIcon(FIconType.SAVE).withDetail("Strg + S");
        m.add("Bearbeiten",    "edit").withIcon(FIconType.EDIT).withDetail("F2");
        m.add("Suchen",        "search").withIcon(FIconType.SEARCH).withDetail("Strg + F");
        m.add("Aktualisieren", "refresh").withIcon(FIconType.REFRESH).withDetail("F5");
        m.add("Datenbank",     "database").withIcon(FIconType.DATABASE).withDetail("Verbindung");
        m.add("Karte",         "geo").withIcon(FIconType.GEO).withDetail("Geo-Ansicht");
        m.add("Exportieren",   "export").withIcon(FIconType.DOWNLOAD).withDetail("CSV / XLSX");

        m.spread(0.0, 100.0);
        m.decayIntensity(1.0, 0.45);

        m.setBands(new FSpectrumBand("Datei", 0.0, 40.0, new Color(0x4F, 0xC3, 0xFF)),
                   new FSpectrumBand("Daten", 40.0, 100.0, new Color(0xFF, 0x8A, 0x5C)));
        return m;
    }

    private static DefaultFSpectrumPickerModel buildRangeModel() {
        DefaultFSpectrumPickerModel m = DefaultFSpectrumPickerModel.of(
                "0 – 10 mV", "0 – 100 mV", "0 – 1 V", "0 – 10 V",
                "0 – 100 V", "0 – 1 kV", "Auto-Range", "Extern");
        m.spread(0.0, 100.0);
        m.decayIntensity(0.95, 0.55);
        return m;
    }

    // ============================================================ UI-Hilfen

    private static FButton preset(String text, final FSpectrumPicker target,
                                  final FSpectrumPickerStyler styler) {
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

    private static JPanel row(String text, FSpectrumPicker picker) {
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
