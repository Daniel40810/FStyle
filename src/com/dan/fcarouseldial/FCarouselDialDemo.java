package com.dan.fcarouseldial;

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
 * Demo der {@link FCarouselDial} im {@link FFrame}.
 *
 * <p>Zeigt drei Ausprägungen: eine numerische Spannungsskala mit Haupt- und
 * Nebenmarken, einen Betriebsart-Schalter mit Glyphs und Anschlag
 * ({@link FDialMode#GAUGE}) sowie eine Trommelskala mit vielen Positionen. Die
 * Schaltflächen wechseln Styler-Presets, Bauform und Fahrverhalten zur Laufzeit
 * und demonstrieren die Trennung Model / Styler / Komponente.</p>
 *
 * @author com.dan
 */
public final class FCarouselDialDemo {

    private FCarouselDialDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        final FTheme theme = FTheme.getInstance();

        FFrame frame = new FFrame("FCarouselDial – Drehschalter");
        frame.setPreferredFrameSize(new Dimension(1060, 760));
        frame.setComponentPaneColor(theme.getBackground());

        JPanel root = new JPanel();
        root.setOpaque(false);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(34, 44, 34, 44));

        root.add(title("FCarouselDial"));
        root.add(Box.createVerticalStrut(4));
        root.add(caption("Klick öffnet die Scheibe · Ziehen dreht mit Trägheit · "
                       + "Mausrad rastet — auch ohne zu öffnen · ENTER wählt"));
        root.add(Box.createVerticalStrut(26));

        // ---------------------------------------------------------- 1) Spannung
        final FCarouselDial volts = new FCarouselDial();
        volts.setPlaceholder("Spannung wählen …");
        DefaultFCarouselDialModel vm = DefaultFCarouselDialModel.ofRange(0, 120, 2.5, "V");
        vm.markEveryNth(4);
        volts.setModel(vm);
        FCarouselDialStyler.precision().apply(volts);
        volts.setSelectedIndex(12);

        final FLabel voltsOut = caption("– nichts gewählt –");
        volts.addCarouselDialListener(new FCarouselDialListener.Adapter() {
            @Override
            public void selectionChanged(FCarouselDial s, int i, FDialEntry e) {
                voltsOut.setText(e == null ? "– nichts gewählt –"
                        : "Gewählt: " + e.getDisplayText()
                          + "   ·   Rastung " + (i + 1) + " / " + s.getModel().getEntryCount()
                          + "   ·   Wert: " + e.getValue());
            }
        });

        root.add(row("Spannungsskala (numerisch, jede 4. Marke beschriftet)", volts));
        root.add(Box.createVerticalStrut(6));
        root.add(voltsOut);
        root.add(Box.createVerticalStrut(22));

        // ---------------------------------------------------------- 2) Betriebsart
        final FCarouselDial modeDial = new FCarouselDial();
        modeDial.setPlaceholder("Betriebsart wählen …");
        modeDial.setModel(buildModeModel());
        FCarouselDialStyler.gauge().apply(modeDial);

        root.add(row("Betriebsart (Segmentskala mit Anschlag, Glyphs, ein gesperrter Modus)",
                     modeDial));
        root.add(Box.createVerticalStrut(22));

        // ---------------------------------------------------------- 3) Trommel
        final FCarouselDial drum = new FCarouselDial();
        drum.setPlaceholder("Kanal wählen …");
        drum.setModel(buildChannelModel());
        FCarouselDialStyler.drum().apply(drum);

        root.add(row("Kanalwahl (Trommel – nur ein Ausschnitt sichtbar, 48 Positionen)", drum));
        root.add(Box.createVerticalStrut(26));

        // ---------------------------------------------------------- Steuerung
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bar.setOpaque(false);
        bar.setAlignmentX(0f);

        bar.add(preset("Präzision", volts, FCarouselDialStyler.precision()));
        bar.add(preset("Schwungrad", volts, FCarouselDialStyler.flywheel()));
        bar.add(preset("Messgerät", volts, FCarouselDialStyler.gauge()));
        bar.add(preset("Trommel", volts, FCarouselDialStyler.drum()));
        bar.add(preset("Minimal", volts, FCarouselDialStyler.minimal()));

        FButton grip = new FButton("Rastung hart / weich");
        grip.setVariant(FButtonVariant.GHOST);
        grip.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                boolean hard = volts.getDetentGrip() > 0.20;
                volts.setDetentGrip(hard ? 0.06 : 0.32);
                volts.setFriction(hard ? 0.975 : 0.84);
            }
        });
        bar.add(grip);

        FButton toggle = new FButton("Animation an/aus");
        toggle.setVariant(FButtonVariant.GHOST);
        toggle.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                boolean on = !volts.isAnimated();
                volts.setAnimated(on);
                modeDial.setAnimated(on);
                drum.setAnimated(on);
            }
        });
        bar.add(toggle);

        FButton open = new FButton("Programmatisch öffnen");
        open.setVariant(FButtonVariant.PRIMARY);
        open.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { volts.openDial(); }
        });
        bar.add(open);

        root.add(bar);
        root.add(Box.createVerticalGlue());

        frame.getComponentPane().add(root);
        frame.setVisible(true);
    }

    // ============================================================ Models

    private static DefaultFCarouselDialModel buildModeModel() {
        DefaultFCarouselDialModel m = new DefaultFCarouselDialModel();
        m.add("Aus",        "off").withDetail("Gerät stromlos").withIcon(FIconType.CLOSE);
        m.add("Standby",    "standby").withDetail("Heizung aktiv").withIcon(FIconType.REFRESH);
        m.add("Messen",     "measure").withDetail("Dauermessung").withIcon(FIconType.SEARCH);
        m.add("Kalibrieren","calibrate").withDetail("Nullpunkt").withIcon(FIconType.EDIT);
        m.add("Spülen",     "purge").withDetail("60 s Spülzyklus").withIcon(FIconType.REFRESH);
        m.add("Aufzeichnen","record").withDetail("in Datenbank").withIcon(FIconType.DATABASE);
        m.add("Export",     "export").withDetail("CSV / XLSX").withIcon(FIconType.DOWNLOAD);

        FDialEntry service = m.add("Service", "service");
        service.setDetail("nur mit Schlüssel – gesperrt");
        service.setEnabled(false);
        service.setColor(new Color(0xC8, 0x4A, 0x3A));
        return m;
    }

    private static DefaultFCarouselDialModel buildChannelModel() {
        DefaultFCarouselDialModel m = new DefaultFCarouselDialModel();
        for (int i = 1; i <= 48; i++) {
            FDialEntry e = m.add("CH " + i, Integer.valueOf(i));
            e.setDetail(i <= 16 ? "Analog" : (i <= 32 ? "Digital" : "Reserve"));
            if (i % 4 != 1) e.asMinor();
        }
        return m;
    }

    // ============================================================ UI-Hilfen

    private static FButton preset(String text, final FCarouselDial target,
                                  final FCarouselDialStyler styler) {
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

    private static JPanel row(String text, FCarouselDial dial) {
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
        dial.setPreferredSize(new Dimension(300, 40));
        wrap.add(dial);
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
