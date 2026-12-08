package com.dan.forbitmenu;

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
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Demo für {@link FOrbitMenu} im {@link FFrame}.
 *
 * <p>Zeigt: Model mit Untermenüs (Drill-Down), Styler-Presets, Layout-Wechsel,
 * Live-Regler für Bahnradius, Federdämpfung, Versatz und Schwung sowie den
 * Overlay-Betrieb per Rechtsklick auf die Fläche.</p>
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FOrbitMenuDemo {

    private FOrbitMenuDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        final FFrame frame = new FFrame("FOrbitMenu — Laboratory Dark");
        frame.setPreferredFrameSize(new Dimension(1020, 720));
        frame.setLogoType(FIconType.SETTINGS);
        frame.setComponentPaneColor(new Color(0x12, 0x14, 0x1E));

        // ------------------------------------------------------------ Model
        final DefaultFOrbitMenuModel model = new DefaultFOrbitMenuModel();
        model.setRootItem(new FOrbitItem("root", "Werkzeuge", FIconType.SETTINGS));

        model.add("Suchen", FIconType.SEARCH).setBadgeCount(3);
        model.add("Hinzufügen", FIconType.ADD);

        FOrbitItem geo = model.add("Geo", FIconType.GEO);
        geo.child("Standort", FIconType.LOCATION);
        geo.child("Hafen", FIconType.HARBOR);
        geo.child("Park", FIconType.PARK);
        geo.child("Parkplatz", FIconType.PARKING);
        geo.child("Bushaltestelle", FIconType.BUS_STOP);

        FOrbitItem daten = model.add("Daten", FIconType.DATABASE);
        daten.child("Import", FIconType.UPLOAD);
        daten.child("Export", FIconType.DOWNLOAD);
        daten.child("Aktualisieren", FIconType.REFRESH);

        model.add("Bearbeiten", FIconType.EDIT);
        model.add("Speichern", FIconType.SAVE);
        FOrbitItem del = model.add("Löschen", FIconType.DELETE);
        del.setTint(new Color(0xD1, 0x2B, 0x3E));
        FOrbitItem gesperrt = model.add("Gesperrt", FIconType.CLOSE);
        gesperrt.setEnabled(false);

        // ------------------------------------------------------------- Menü
        final FOrbitMenu menu = new FOrbitMenu(model);
        FOrbitMenuStyler.playful().apply(menu);

        final FLabel status = new FLabel("Klick auf den Kern öffnet das Menü");
        status.setFont(FTheme.getInstance().getFont(FFontRole.TITLE));

        menu.addOrbitMenuListener(new FOrbitMenuListener.Adapter() {
            @Override public void itemSelected(FOrbitMenu m, FOrbitItem it) {
                status.setText("Ausgewählt: " + it.getLabel());
            }
            @Override public void levelChanged(FOrbitMenu m, FOrbitItem parent, int depth) {
                status.setText(parent == null
                        ? "Wurzelebene"
                        : "Ebene " + depth + ": " + parent.getLabel());
            }
            @Override public void menuClosed(FOrbitMenu m) {
                if (m.getSelectedItem() == null) status.setText("Geschlossen");
            }
        });

        // ------------------------------------------------------- Bühne
        JPanel stage = new JPanel(new BorderLayout());
        stage.setOpaque(false);
        stage.add(menu, BorderLayout.CENTER);

        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        statusBar.setOpaque(false);
        statusBar.add(status);
        stage.add(statusBar, BorderLayout.SOUTH);

        // ------------------------------------------------- Overlay-Variante
        final FOrbitMenuOverlay overlay = new FOrbitMenuOverlay(model);
        FOrbitMenuStyler.playful().apply(overlay.getMenu());
        overlay.getMenu().setVeilVisible(true);
        overlay.getMenu().addOrbitMenuListener(new FOrbitMenuListener.Adapter() {
            @Override public void itemSelected(FOrbitMenu m, FOrbitItem it) {
                status.setText("Overlay: " + it.getLabel());
            }
        });
        overlay.installContextMenu(stage);

        // ------------------------------------------------------ Steuerung
        JPanel side = new JPanel();
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        side.add(heading("Presets"));
        side.add(row(
                presetButton("Labor", menu, FOrbitMenuStyler.laboratory()),
                presetButton("Verspielt", menu, FOrbitMenuStyler.playful())));
        side.add(row(
                presetButton("Neon", menu, FOrbitMenuStyler.neon()),
                presetButton("Sachlich", menu, FOrbitMenuStyler.minimal())));

        side.add(Box.createVerticalStrut(14));
        side.add(heading("Anordnung"));
        side.add(row(
                layoutButton("Ring", menu, FOrbitLayout.RING),
                layoutButton("Halbkreis", menu, FOrbitLayout.ARC_UP)));
        side.add(row(
                layoutButton("Spirale", menu, FOrbitLayout.SPIRAL),
                layoutButton("Doppelring", menu, FOrbitLayout.DOUBLE_RING)));

        side.add(Box.createVerticalStrut(14));
        side.add(heading("Physik"));

        side.add(caption("Bahnradius"));
        side.add(slider(60, 220, menu.getOrbitRadius(), new IntSetter() {
            @Override public void set(int v) { menu.setOrbitRadius(v); menu.repaint(); }
        }));

        side.add(caption("Dämpfung (weniger = mehr Schwung)"));
        side.add(slider(5, 80, (int) Math.round(menu.getSpringDamping() * 100), new IntSetter() {
            @Override public void set(int v) { menu.setSpringDamping(v / 100.0); }
        }));

        side.add(caption("Federhärte"));
        side.add(slider(3, 40, (int) Math.round(menu.getSpringStiffness() * 200), new IntSetter() {
            @Override public void set(int v) { menu.setSpringStiffness(v / 200.0); }
        }));

        side.add(caption("Versatz zwischen Starts"));
        side.add(slider(0, 12, menu.getStaggerFrames(), new IntSetter() {
            @Override public void set(int v) { menu.setStaggerFrames(v); }
        }));

        side.add(caption("Spiral-Vorlauf"));
        side.add(slider(0, 400, (int) Math.round(menu.getSwirlAngle() * 100), new IntSetter() {
            @Override public void set(int v) { menu.setSwirlAngle(v / 100.0); }
        }));

        side.add(caption("Bahnrotation"));
        side.add(slider(0, 200, (int) Math.round(menu.getOrbitSpeed() * 10000), new IntSetter() {
            @Override public void set(int v) { menu.setOrbitSpeed(v / 10000.0); }
        }));

        side.add(caption("Schweiflänge"));
        side.add(slider(0, 40, menu.getTrailLength(), new IntSetter() {
            @Override public void set(int v) { menu.setTrailLength(v); }
        }));

        side.add(Box.createVerticalStrut(14));
        FButton toggle = new FButton("Öffnen / Schließen");
        toggle.setVariant(FButtonVariant.PRIMARY);
        toggle.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { menu.toggle(); }
        });
        side.add(row(toggle));

        side.add(caption("Rechtsklick auf die Fläche → Overlay-Menü"));
        side.add(Box.createVerticalGlue());

        FScrollPane sideScroll = new FScrollPane(side);
        sideScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        frame.getComponentPane().add(stage, BorderLayout.CENTER);
        frame.getComponentPane().add(sideScroll, BorderLayout.EAST);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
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

    private static JPanel row(java.awt.Component... comps) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        p.setOpaque(false);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        for (java.awt.Component c : comps) p.add(c);
        return p;
    }

    private static JPanel slider(int min, int max, int value, final IntSetter setter) {
        FSlider s = new FSlider(min, max, Math.max(min, Math.min(max, value)));
        s.setPreferredSize(new Dimension(230, 46));
        s.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                setter.set(((FSlider) e.getSource()).getValue());
            }
        });
        return row(s);
    }

    private static FButton presetButton(String text, final FOrbitMenu menu,
                                        final FOrbitMenuStyler styler) {
        FButton b = new FButton(text);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                styler.apply(menu);
                menu.repaint();
            }
        });
        return b;
    }

    private static FButton layoutButton(String text, final FOrbitMenu menu,
                                        final FOrbitLayout layout) {
        FButton b = new FButton(text);
        b.setVariant(FButtonVariant.GHOST);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                menu.setOrbitLayout(layout);
            }
        });
        return b;
    }
}
