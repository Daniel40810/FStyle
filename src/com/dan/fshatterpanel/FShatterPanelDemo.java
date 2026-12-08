package com.dan.fshatterpanel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import com.dan.fbutton.FButton;
import com.dan.fcard.FCard;
import com.dan.fframe.FFrame;
import com.dan.flabel.FLabel;
import com.dan.fsegmentedcontrol.FSegmentedControl;
import com.dan.fslider.FSlider;

/**
 * Demo fuer {@link FShatterPanel} auf {@link FFrame}.
 *
 * <p>Drei Inhalte, umgeschaltet ueber ein {@code FSegmentedControl}. Darunter
 * laesst sich zur Laufzeit das Bruchmuster, die Uebergangsart und die
 * Scherbenzahl aendern &ndash; und der Einschlagpunkt ist die Mausposition,
 * also bricht das Panel dort, wo geklickt wurde.</p>
 *
 * <p>Demos gehoeren nicht ins Bibliotheks-JAR.</p>
 *
 * @author com.dan
 */
public final class FShatterPanelDemo {

    private FShatterPanelDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        FFrame frame = new FFrame("FShatterPanel \u2013 Glasbruch");
        frame.setPreferredFrameSize(new Dimension(820, 640));
        frame.setComponentPaneColor(new Color(0x0D, 0x12, 0x18));

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));

        // ------------------------------------------------------- Das Panel
        final FShatterPanel shatter = new FShatterPanel();
        shatter.setPreferredSize(new Dimension(760, 380));
        shatter.addContent("uebersicht", contentPage(
                "Uebersicht", new Color(0x14, 0x2A, 0x33),
                "Reagenzglas A-14", "Probe stabil, 24 h beobachtet",
                "Reagenzglas B-02", "Traegerloesung ausgetauscht",
                "Reagenzglas C-09", "Waermebad auf 37 Grad"));
        shatter.addContent("details", contentPage(
                "Details", new Color(0x2A, 0x16, 0x1E),
                "Charge 4711", "Reinheit 99,2 Prozent",
                "Charge 4712", "Reinheit 97,8 Prozent",
                "Charge 4713", "Zur Nachpruefung markiert"));
        shatter.addContent("diagnose", contentPage(
                "Diagnose", new Color(0x1B, 0x18, 0x33),
                "Sensor N-1", "Drift innerhalb der Toleranz",
                "Sensor N-2", "Kalibrierung faellig",
                "Sensor N-3", "Ausfall, Ersatz bestellt"));

        shatter.addShatterListener(new FShatterListener() {
            @Override
            public void transitionFinished(FShatterPanel source, String contentName) {
                System.out.println("Uebergang fertig: " + contentName);
            }
        });

        // -------------------------------------------------- Umschalter oben
        final FSegmentedControl switcher =
                new FSegmentedControl("Uebersicht", "Details", "Diagnose");
        final String[] names = { "uebersicht", "details", "diagnose" };
        switcher.getModel().addPropertyChangeListener(new PropertyChangeListener() {
            @Override public void propertyChange(PropertyChangeEvent evt) {
                if ("selectedIndex".equals(evt.getPropertyName())) {
                    int i = switcher.getSelectedIndex();
                    if (i >= 0 && i < names.length) {
                        shatter.showContent(names[i]);
                    }
                }
            }
        });

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(switcher, BorderLayout.WEST);
        root.add(top, BorderLayout.NORTH);
        root.add(shatter, BorderLayout.CENTER);

        // ------------------------------------------------- Steuerung unten
        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.X_AXIS));

        final FButton patternBtn = new FButton("Muster: Einschlag");
        patternBtn.addActionListener(new ActionListener() {
            private int i = 1;   // startet auf RADIAL
            @Override public void actionPerformed(ActionEvent e) {
                FShatterPattern[] all = FShatterPattern.values();
                i = (i + 1) % all.length;
                shatter.setPattern(all[i]);
                patternBtn.setText("Muster: " + all[i].getDisplayName());
            }
        });

        final FButton transitionBtn = new FButton("Uebergang: Zerspringen und heilen");
        transitionBtn.addActionListener(new ActionListener() {
            private int i = 2;   // startet auf SHATTER_AND_HEAL
            @Override public void actionPerformed(ActionEvent e) {
                FShatterTransition[] all = FShatterTransition.values();
                i = (i + 1) % all.length;
                shatter.setTransition(all[i]);
                transitionBtn.setText("Uebergang: " + all[i].getDisplayName());
            }
        });

        final FLabel shardLabel = caption("Scherben: 42");
        final FSlider shardSlider = new FSlider(10, 120, 42);
        shardSlider.setPreferredSize(new Dimension(200, 46));
        shardSlider.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                int n = shardSlider.getValue();
                shatter.setShardCount(n);
                shardLabel.setText("Scherben: " + n);
            }
        });

        FButton presetBtn = new FButton("Preset: explosive()");
        presetBtn.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                FShatterStyler.explosive().apply(shatter);
                patternBtn.setText("Muster: " + shatter.getPattern().getDisplayName());
                transitionBtn.setText("Uebergang: " + shatter.getTransition().getDisplayName());
                shardSlider.setValue(shatter.getShardCount());
            }
        });

        controls.add(patternBtn);
        controls.add(javax.swing.Box.createHorizontalStrut(10));
        controls.add(transitionBtn);
        controls.add(javax.swing.Box.createHorizontalStrut(10));
        controls.add(presetBtn);
        controls.add(javax.swing.Box.createHorizontalStrut(16));
        controls.add(shardLabel);
        controls.add(javax.swing.Box.createHorizontalStrut(8));
        controls.add(shardSlider);

        root.add(controls, BorderLayout.SOUTH);

        frame.getComponentPane().add(root);
        frame.setVisible(true);
    }

    /** Eine Inhaltsseite aus drei FCards &ndash; genug Struktur, damit man den Bruch sieht. */
    private static JPanel contentPage(String title, Color bg,
                                      String t1, String d1,
                                      String t2, String d2,
                                      String t3, String d3) {
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setOpaque(true);
        page.setBackground(bg);
        page.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        FLabel heading = new FLabel(title);
        heading.setForeground(new Color(0xE6, 0xF4, 0xFA));
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 20f));
        page.add(heading, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 3, 12, 0));
        grid.setOpaque(false);
        grid.add(new FCard(t1, d1, null));
        grid.add(new FCard(t2, d2, null));
        grid.add(new FCard(t3, d3, null));
        page.add(grid, BorderLayout.CENTER);

        return page;
    }

    private static FLabel caption(String text) {
        FLabel l = new FLabel(text);
        l.setForeground(new Color(0x8F, 0xA8, 0xBC));
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 12f));
        l.accentVisible = false;
        l.hoverEnabled = false;
        l.rippleEnabled = false;
        return l;
    }
}
