package com.dan.fliquidtabs;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.flabel.FLabel;
import com.dan.fscrollbar.FScrollBar;
import com.dan.fslider.FSlider;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.AdjustmentEvent;
import java.awt.event.AdjustmentListener;

/**
 * Demo für {@link FLiquidTabs} im {@link FFrame}.
 *
 * <p>Zeigt den Quecksilber-Indikator mit Live-Reglern für Federn, Abrissabstand,
 * Fadenwölbung, Wobble und Streckung; dazu Styler-Presets, Leistenlage,
 * Überlaufmodus und einen Knopf, der genug Tabs erzeugt, um Chevron und
 * Überlauf-Liste auszulösen.</p>
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FLiquidTabsDemo {

    private FLiquidTabsDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        FFrame frame = new FFrame("FLiquidTabs — Quecksilber-Indikator");
        frame.setPreferredFrameSize(new Dimension(1080, 720));
        frame.setLogoType(FIconType.DATABASE);
        frame.setComponentPaneColor(new Color(0x12, 0x14, 0x1E));

        // ------------------------------------------------------------ Model
        final DefaultFLiquidTabsModel model = new DefaultFLiquidTabsModel();
        model.add("Übersicht", FIconType.GEO, page("Übersicht",
                "Klick auf einen anderen Reiter — der Tropfen reißt ab und "
                + "verschmilzt am Ziel."));
        model.add("Daten", FIconType.DATABASE, page("Daten",
                "Die Brücke ist echte Geometrie, kein Distanzfeld: vier "
                + "Tangentenpunkte, zwei Bézier-Flanken.")).setBadgeCount(12);
        model.add("Suche", FIconType.SEARCH, page("Suche",
                "Der Faden reißt, sobald der Abstand den eingestellten Faktor "
                + "der beiden Radien überschreitet."));
        FLiquidTab karte = model.add("Karte", FIconType.LOCATION, page("Karte",
                "Beim Ankommen wobbelt der Tropfen elastisch aus."));
        karte.setTint(new Color(0x2E, 0x9E, 0xD9));
        model.add("Export", FIconType.DOWNLOAD, page("Export",
                "Während der Fahrt zieht die Eigengeschwindigkeit den Tropfen "
                + "in die Länge.")).setClosable(true);
        model.add("Einstellungen", FIconType.SETTINGS, page("Einstellungen",
                "Rechts lassen sich alle Parameter live verstellen."));

        // ------------------------------------------------------------- Tabs
        final FLiquidTabs tabs = new FLiquidTabs(model);
        FLiquidTabsStyler.playful().apply(tabs);

        final FLabel status = new FLabel("Bereit");
        status.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));

        tabs.addLiquidTabsListener(new FLiquidTabsListener.Adapter() {
            @Override public void tabSelected(FLiquidTabBar b, int i, FLiquidTab t) {
                status.setText("Gewählt: " + t.getLabel());
            }
            @Override public void transitionFinished(FLiquidTabBar b, int i) {
                status.setText("Verschmolzen bei Index " + i);
            }
            @Override public boolean tabClosing(FLiquidTabBar b, int i, FLiquidTab t) {
                status.setText("Geschlossen: " + t.getLabel());
                return true;
            }
        });

        // ------------------------------------------------------- Steuerung
        JPanel side = new JPanel() {
            @Override public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(280, d.height);
            }
        };
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(18, 14, 18, 18));

        side.add(heading("Presets"));
        side.add(row(preset("Labor", tabs, FLiquidTabsStyler.laboratory()),
                     preset("Verspielt", tabs, FLiquidTabsStyler.playful())));
        side.add(row(preset("Quecksilber", tabs, FLiquidTabsStyler.mercury()),
                     preset("Neon", tabs, FLiquidTabsStyler.neon())));
        side.add(row(preset("Sachlich", tabs, FLiquidTabsStyler.minimal())));

        side.add(Box.createVerticalStrut(12));
        side.add(heading("Tropfen-Physik"));

        side.add(caption("Dämpfung Kopf (weniger = mehr Schwung)"));
        side.add(slider(15, 90, pct(tabs.getBar().getHeadDamping(), 100), new IntSetter() {
            @Override public void set(int v) { tabs.getBar().setHeadDamping(v / 100.0); }
        }));

        side.add(caption("Federhärte Kopf"));
        side.add(slider(4, 45, pct(tabs.getBar().getHeadStiffness(), 200), new IntSetter() {
            @Override public void set(int v) { tabs.getBar().setHeadStiffness(v / 200.0); }
        }));

        side.add(caption("Federhärte Rest (kleiner = hängt länger)"));
        side.add(slider(1, 40, pct(tabs.getBar().getTailStiffness(), 400), new IntSetter() {
            @Override public void set(int v) { tabs.getBar().setTailStiffness(v / 400.0); }
        }));

        side.add(caption("Abrissabstand"));
        side.add(slider(10, 70, pct(tabs.getBar().getBreakDistanceFactor(), 10), new IntSetter() {
            @Override public void set(int v) { tabs.getBar().setBreakDistanceFactor(v / 10.0); }
        }));

        side.add(caption("Fadenwölbung"));
        side.add(slider(0, 100, pct(tabs.getBar().getCurvature(), 100), new IntSetter() {
            @Override public void set(int v) { tabs.getBar().setCurvature(v / 100.0); }
        }));

        side.add(caption("Wobble beim Ankommen"));
        side.add(slider(0, 70, pct(tabs.getBar().getWobbleAmount(), 100), new IntSetter() {
            @Override public void set(int v) { tabs.getBar().setWobbleAmount(v / 100.0); }
        }));

        side.add(caption("Streckung durch Geschwindigkeit"));
        side.add(slider(0, 60, pct(tabs.getBar().getStretchFactor(), 1000), new IntSetter() {
            @Override public void set(int v) { tabs.getBar().setStretchFactor(v / 1000.0); }
        }));

        side.add(Box.createVerticalStrut(12));
        side.add(heading("Leiste"));
        side.add(row(
                action("Oben", new Runnable() {
                    @Override public void run() { tabs.setPlacement(FTabPlacement.TOP); }
                }),
                action("Unten", new Runnable() {
                    @Override public void run() { tabs.setPlacement(FTabPlacement.BOTTOM); }
                })));
        side.add(row(
                action("Chevron", new Runnable() {
                    @Override public void run() { tabs.setOverflow(FTabOverflow.CHEVRON); }
                }),
                action("Stauchen", new Runnable() {
                    @Override public void run() { tabs.setOverflow(FTabOverflow.SHRINK); }
                })));

        FButton more = new FButton("Viele Tabs anhängen");
        more.setVariant(FButtonVariant.PRIMARY);
        more.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                for (int i = 1; i <= 6; i++) {
                    String name = "Sicht " + (model.getTabCount() + 1);
                    model.add(name, FIconType.EDIT, page(name, "Überlauf-Test."))
                         .setClosable(true);
                }
                tabs.setModel(model);       // Inhalte neu einhängen
                status.setText(model.getTabCount() + " Tabs — Chevron rechts öffnet die Liste");
            }
        });
        side.add(row(more));
        side.add(row(status));
        side.add(Box.createVerticalGlue());

        final JViewport sideViewport = new JViewport();
        // Opaque + eigener Hintergrund: solange der Viewport (und sein Wrapper)
        // nicht opak sind, läuft jede Scroll-Repaint-Anfrage bei Swing die
        // Ahnenkette hoch (RepaintManager.addDirtyRegion wandert weiter, bis es
        // eine opake Komponente findet) — bis hinauf zu componentPane/outerPanel,
        // die Teil des transluzenten, undekorierten Fensters sind und dessen
        // Taskbar-Verschmelzungstrick (-ARC-Clip) nutzen. Das bringt beim
        // Scrollen sichtbare Artefakte bis in die Taskbar hinein. Mit einem
        // eigenen opaken Hintergrund bleibt der Scroll-Repaint lokal.
        sideViewport.setOpaque(true);
        sideViewport.setBackground(frame.getComponentPaneColor());
        sideViewport.setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        sideViewport.setView(side);

        final FScrollBar sideScrollBar = new FScrollBar();
        sideScrollBar.setUnitIncrement(16);
        sideScrollBar.setOpaque(true);
        sideScrollBar.setBackground(frame.getComponentPaneColor());

        sideViewport.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                Dimension viewSize = sideViewport.getViewSize();
                Dimension extent = sideViewport.getExtentSize();
                sideScrollBar.setValues(sideViewport.getViewPosition().y,
                        extent.height, 0, viewSize.height);
            }
        });
        sideScrollBar.addAdjustmentListener(new AdjustmentListener() {
            @Override public void adjustmentValueChanged(AdjustmentEvent e) {
                Point p = sideViewport.getViewPosition();
                p.y = sideScrollBar.getValue();
                sideViewport.setViewPosition(p);
            }
        });

        JPanel sideWrap = new JPanel(new BorderLayout());
        sideWrap.setOpaque(true);
        sideWrap.setBackground(frame.getComponentPaneColor());
        sideWrap.add(sideViewport, BorderLayout.CENTER);
        sideWrap.add(sideScrollBar, BorderLayout.EAST);

        frame.getComponentPane().add(tabs, BorderLayout.CENTER);
        frame.getComponentPane().add(sideWrap, BorderLayout.EAST);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // ================================================================ Helfer

    private interface IntSetter { void set(int v); }

    private static int pct(double value, double factor) {
        return (int) Math.round(value * factor);
    }

    private static JPanel page(String title, String text) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(28, 30, 28, 30));

        FLabel h = new FLabel(title);
        h.setFont(FTheme.getInstance().getFont(FFontRole.DISPLAY));
        h.setAlignmentX(0f);
        p.add(h);
        p.add(Box.createVerticalStrut(12));

        FLabel b = new FLabel(text);
        b.setFont(FTheme.getInstance().getFont(FFontRole.BODY));
        b.setAlignmentX(0f);
        p.add(b);
        p.add(Box.createVerticalGlue());
        return p;
    }

    private static FLabel heading(String text) {
        FLabel l = new FLabel(text);
        l.setFont(FTheme.getInstance().getFont(FFontRole.HEADING));
        l.setAlignmentX(0f);
        return l;
    }

    private static JPanel caption(String text) {
        FLabel l = new FLabel(text);
        l.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        return row(l);
    }

    private static JPanel row(Component... comps) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        p.setOpaque(false);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        for (Component c : comps) p.add(c);
        return p;
    }

    private static JPanel slider(int min, int max, int value, final IntSetter setter) {
        FSlider s = new FSlider(min, max, Math.max(min, Math.min(max, value)));
        s.setPreferredSize(new Dimension(240, 46));
        s.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                setter.set(((FSlider) e.getSource()).getValue());
            }
        });
        return row(s);
    }

    private static FButton preset(String text, final FLiquidTabs tabs,
                                  final FLiquidTabsStyler styler) {
        FButton b = new FButton(text);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                styler.apply(tabs);
                tabs.repaint();
            }
        });
        return b;
    }

    private static FButton action(String text, final Runnable r) {
        FButton b = new FButton(text);
        b.setVariant(FButtonVariant.GHOST);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { r.run(); }
        });
        return b;
    }
}
