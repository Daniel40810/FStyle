package com.dan.fconstellationtree;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.flabel.FLabel;
import com.dan.fscrollpane.FScrollPane;
import com.dan.fslider.FSlider;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Demo für {@link FConstellationTree} im {@link FFrame}.
 *
 * <p>Bedienung: Ziehen schwenkt, Mausrad zoomt auf den Cursor, Klick wählt und
 * klappt auf/zu, Doppelklick zentriert den Stern. Rechts lassen sich Federn,
 * Abstoßung, Ringabstand, Wurfstärke und Sternenfeld live verstellen.</p>
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FConstellationTreeDemo {

    private FConstellationTreeDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        FFrame frame = new FFrame("FConstellationTree — Sternenkarte");
        frame.setPreferredFrameSize(new Dimension(1180, 800));
        frame.setLogoType(FIconType.GEO);
        frame.setComponentPaneColor(new Color(0x08, 0x0B, 0x14));

        final DefaultFConstellationTreeModel model = buildModel();
        final FConstellationTree tree = new FConstellationTree(model);
        FConstellationTreeStyler.deepSpace().apply(tree);

        final FLabel status = new FLabel("Ziehen schwenkt · Rad zoomt · Klick klappt auf");
        status.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));

        tree.addConstellationTreeListener(new FConstellationTreeListener.Adapter() {
            @Override public void starSelected(FConstellationTree t, FStarNode n) {
                status.setText(n == null ? "Nichts ausgewählt" : "Stern: " + n.getLabel());
            }
            @Override public void starExpanded(FConstellationTree t, FStarNode n) {
                status.setText("Aufgeklappt: " + n.getLabel());
            }
            @Override public void starCollapsed(FConstellationTree t, FStarNode n) {
                status.setText("Zugeklappt: " + n.getLabel());
            }
        });

        JPanel side = new JPanel() {
            @Override public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                return new Dimension(288, d.height);
            }
        };
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(18, 14, 18, 18));

        side.add(heading("Presets"));
        side.add(row(preset("Labor", tree, FConstellationTreeStyler.laboratory()),
                     preset("Tiefer Raum", tree, FConstellationTreeStyler.deepSpace())));
        side.add(row(preset("Nebel", tree, FConstellationTreeStyler.nebula()),
                     preset("Neon", tree, FConstellationTreeStyler.neon())));
        side.add(row(preset("Sachlich", tree, FConstellationTreeStyler.minimal())));

        side.add(heading("Ruhelage"));
        side.add(row(layoutBtn("Radial", tree, FStarLayout.RADIAL),
                     layoutBtn("Spiralig", tree, FStarLayout.SPIRAL),
                     layoutBtn("Frei", tree, FStarLayout.FREE)));

        side.add(heading("Namen"));
        side.add(row(labelBtn("Hover", tree, FLabelPolicy.HOVER),
                     labelBtn("+ Zoom", tree, FLabelPolicy.HOVER_AND_ZOOM)));
        side.add(row(labelBtn("Immer", tree, FLabelPolicy.ALWAYS),
                     labelBtn("Nie", tree, FLabelPolicy.NEVER)));

        side.add(Box.createVerticalStrut(10));
        side.add(heading("Physik"));

        side.add(caption("Ringabstand"));
        side.add(slider(50, 300, (int) tree.getRingGap(), new IntSetter() {
            @Override public void set(int v) { tree.setRingGap(v); }
        }));

        side.add(caption("Ankerfeder (0 = frei driftend)"));
        side.add(slider(0, 120, (int) Math.round(tree.getAnchorStiffness() * 1000), new IntSetter() {
            @Override public void set(int v) { tree.setAnchorStiffness(v / 1000.0); }
        }));

        side.add(caption("Dämpfung (höher = träger)"));
        side.add(slider(50, 98, (int) Math.round(tree.getDamping() * 100), new IntSetter() {
            @Override public void set(int v) { tree.setDamping(v / 100.0); }
        }));

        side.add(caption("Abstoßung"));
        side.add(slider(0, 4000, (int) tree.getRepulsion(), new IntSetter() {
            @Override public void set(int v) { tree.setRepulsion(v); }
        }));

        side.add(caption("Wurfstärke beim Aufklappen"));
        side.add(slider(0, 30, (int) tree.getSpawnImpulse(), new IntSetter() {
            @Override public void set(int v) { tree.setSpawnImpulse(v); }
        }));

        side.add(Box.createVerticalStrut(10));
        side.add(heading("Optik"));

        side.add(caption("Leuchtkraft"));
        side.add(slider(0, 100, (int) Math.round(tree.getGlowIntensity() * 100), new IntSetter() {
            @Override public void set(int v) { tree.setGlowIntensity(v / 100.0); }
        }));

        side.add(caption("Hintergrundsterne"));
        side.add(slider(0, 1500, tree.getStarfieldCount(), new IntSetter() {
            @Override public void set(int v) { tree.setStarfieldCount(v); }
        }));

        side.add(caption("Impulsgeschwindigkeit"));
        side.add(slider(0, 200, (int) Math.round(tree.getPulseSpeed() * 10000), new IntSetter() {
            @Override public void set(int v) { tree.setPulseSpeed(v / 10000.0); }
        }));

        side.add(caption("Bahnkrümmung"));
        side.add(slider(-40, 40, (int) Math.round(tree.getEdgeBow() * 100), new IntSetter() {
            @Override public void set(int v) { tree.setEdgeBow(v / 100.0); }
        }));

        side.add(Box.createVerticalStrut(10));
        side.add(row(
                action("Alles auf", FButtonVariant.PRIMARY, new Runnable() {
                    @Override public void run() { tree.expandAll(); }
                }),
                action("Alles zu", FButtonVariant.GHOST, new Runnable() {
                    @Override public void run() { tree.collapseAll(); }
                })));
        side.add(row(
                action("Einpassen", FButtonVariant.GHOST, new Runnable() {
                    @Override public void run() { tree.fitToView(); }
                }),
                action("Zoom zurück", FButtonVariant.GHOST, new Runnable() {
                    @Override public void run() { tree.setZoom(1.0); tree.setCamera(0, 0); }
                })));
        side.add(row(status));
        side.add(Box.createVerticalGlue());

        FScrollPane sideScroll = new FScrollPane(side);
        sideScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sideScroll.setPreferredSize(new Dimension(300, 10));
        sideScroll.getVerticalScrollBar().setUnitIncrement(16);

        frame.getComponentPane().add(tree, BorderLayout.CENTER);
        frame.getComponentPane().add(sideScroll, BorderLayout.EAST);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // ================================================================ Model

    private static DefaultFConstellationTreeModel buildModel() {
        FStarNode root = new FStarNode("root", "Proj001", FIconType.DATABASE);
        root.setMagnitude(1.0);
        root.setExpanded(true);

        FStarNode ui = root.child("Komponenten", FIconType.SETTINGS);
        ui.setMagnitude(0.85);
        ui.setExpanded(true);
        FStarNode tabs = ui.child("FLiquidTabs", FIconType.MENU);
        tabs.child("FMetaball", FIconType.EDIT);
        tabs.child("FLiquidTabBar", FIconType.MENU);
        FStarNode gauge = ui.child("FParticleGauge", FIconType.REFRESH);
        gauge.child("FGlowBuffer", FIconType.MAXIMIZE);
        gauge.child("FGaugeZone", FIconType.LOCATION);
        FStarNode orbit = ui.child("FOrbitMenu", FIconType.ADD);
        orbit.child("FOrbitItem", FIconType.LOCATION);
        orbit.setBadgeCount(3);

        FStarNode dal = root.child("Datenzugriff", FIconType.DATABASE);
        dal.setMagnitude(0.8);
        dal.setExpanded(true);
        dal.child("FRepository", FIconType.SAVE);
        dal.child("FSql", FIconType.SEARCH).setBadgeCount(12);
        FStarNode spatial = dal.child("Spatial", FIconType.GEO);
        spatial.child("GeometryDAO", FIconType.PARK);
        spatial.child("RasterTerrain", FIconType.BEACH);

        FStarNode style = root.child("FStyle", FIconType.EDIT);
        style.setMagnitude(0.75);
        style.child("FTheme", FIconType.SETTINGS);
        style.child("FColors", FIconType.ADD);
        style.child("FGlowBuffer", FIconType.MAXIMIZE);

        FStarNode icons = root.child("FIcons", FIconType.CAT);
        icons.setMagnitude(0.65);
        icons.child("FIconType", FIconType.CAT);
        icons.child("FIconPaint", FIconType.EDIT);

        DefaultFConstellationTreeModel m = new DefaultFConstellationTreeModel(root);
        m.link(gauge.getChildren().get(0), style.getChildren().get(2), 0.85)
         .setLabel("teilt FGlowBuffer");
        m.link(tabs, orbit, 0.45);
        m.link(spatial, icons, 0.30);
        return m;
    }

    // ================================================================ Helfer

    private interface IntSetter { void set(int v); }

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
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        p.setOpaque(false);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        for (Component c : comps) p.add(c);
        return p;
    }

    private static JPanel slider(int min, int max, int value, final IntSetter setter) {
        FSlider s = new FSlider(min, max, Math.max(min, Math.min(max, value)));
        s.setPreferredSize(new Dimension(242, 44));
        s.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                setter.set(((FSlider) e.getSource()).getValue());
            }
        });
        return row(s);
    }

    private static FButton preset(String text, final FConstellationTree t,
                                  final FConstellationTreeStyler styler) {
        FButton b = new FButton(text);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                styler.apply(t);
                t.repaint();
            }
        });
        return b;
    }

    private static FButton layoutBtn(String text, final FConstellationTree t,
                                     final FStarLayout l) {
        FButton b = new FButton(text);
        b.setVariant(FButtonVariant.GHOST);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { t.setStarLayout(l); }
        });
        return b;
    }

    private static FButton labelBtn(String text, final FConstellationTree t,
                                    final FLabelPolicy p) {
        FButton b = new FButton(text);
        b.setVariant(FButtonVariant.GHOST);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { t.setLabelPolicy(p); }
        });
        return b;
    }

    private static FButton action(String text, FButtonVariant variant, final Runnable r) {
        FButton b = new FButton(text);
        b.setVariant(variant);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { r.run(); }
        });
        return b;
    }
}
