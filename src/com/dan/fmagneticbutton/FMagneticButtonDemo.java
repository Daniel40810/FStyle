package com.dan.fmagneticbutton;

import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.flabel.FLabel;
import com.dan.fslider.FSlider;

import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Demo für {@link FMagneticButton} auf {@link FFrame}.
 *
 * <p>Zeigt alle Varianten, alle {@link FMagneticMode}s, die
 * {@link FMagneticButtonStyler}-Presets (jedes mit eigenem Materialgefühl)
 * sowie eine Spielwiese, auf der sich Steifigkeit, Dämpfung,
 * Oberflächenspannung, Feldstärke und Tropfengröße live verstellen lassen.</p>
 *
 * <p>Demos gehören nicht ins Bibliotheks-JAR.</p>
 *
 * @author com.dan
 */
public final class FMagneticButtonDemo {

    private FMagneticButtonDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        FFrame frame = new FFrame("FMagneticButton – Flüssigkapsel");
        frame.setPreferredFrameSize(new Dimension(960, 800));
        frame.setLogoType(FIconType.SETTINGS);

        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 0, 5, 0);
        int row = 0;

        final FLabel status = new FLabel("Fahr drüber – die Kapsel greift nach dem Cursor.");
        status.setFont(new Font("Segoe UI", Font.BOLD, 14));

        // ---------------------------------------------------------- Varianten
        c.gridy = row++;
        root.add(section("Varianten"), c);

        JPanel variants = flow();
        for (FMagneticButtonVariant v : FMagneticButtonVariant.values()) {
            FMagneticButton b = new FMagneticButton(v.name(), v);
            b.addActionListener(logger(status, v.name() + " ausgelöst"));
            variants.add(b);
        }
        c.gridy = row++;
        root.add(variants, c);

        // ---------------------------------------------------------- Modi
        c.gridy = row++;
        root.add(section("Feld-Modi"), c);

        JPanel modes = flow();
        for (FMagneticMode m : FMagneticMode.values()) {
            FMagneticButton b = new FMagneticButton(m.getDisplayName());
            b.setMode(m);
            b.addActionListener(logger(status, "Modus: " + m.getDisplayName()));
            modes.add(b);
        }
        c.gridy = row++;
        root.add(modes, c);

        // ---------------------------------------------------------- Presets
        c.gridy = row++;
        root.add(section("Material-Presets – gleiche Kapsel, anderes Gefühl"), c);

        JPanel presets = flow();

        FMagneticButton mercury = new FMagneticButton("Quecksilber");
        FMagneticButtonStyler.mercury().apply(mercury);
        mercury.addActionListener(logger(status, "Quecksilber – träge und schwer"));
        presets.add(mercury);

        FMagneticButton jelly = new FMagneticButton("Wackelpudding");
        FMagneticButtonStyler.jelly().apply(jelly);
        jelly.addActionListener(logger(status, "Wackelpudding – klick und schau zu"));
        presets.add(jelly);

        FMagneticButton shy = new FMagneticButton("Lieber nicht");
        FMagneticButtonStyler.shy().apply(shy);
        shy.addActionListener(logger(status, "Doch erwischt!"));
        presets.add(shy);

        c.gridy = row++;
        root.add(presets, c);

        JPanel presets2 = flow();

        FMagneticButton hero = new FMagneticButton("Jetzt starten");
        FMagneticButtonStyler.hero().apply(hero);
        hero.setFIcon(new ImageIcon(FIconType.UPLOAD.toImage(18)));
        hero.setFont(new Font("Segoe UI", Font.BOLD, 15));
        hero.addActionListener(logger(status, "Hero-Aktion gestartet"));
        presets2.add(hero);

        FMagneticButton del = new FMagneticButton("Löschen");
        FMagneticButtonStyler.danger().apply(del);
        del.setFIcon(new ImageIcon(FIconType.DELETE.toImage(16)));
        del.addActionListener(logger(status, "Gelöscht"));
        presets2.add(del);

        FMagneticButton off = new FMagneticButton("Deaktiviert");
        off.setEnabled(false);
        presets2.add(off);

        c.gridy = row++;
        root.add(presets2, c);

        // ---------------------------------------------------------- Spielwiese
        c.gridy = row++;
        root.add(section("Spielwiese – Physik live verstellen"), c);

        final FMagneticButton play = new FMagneticButton("Zieh an mir");
        play.setVariant(FMagneticButtonVariant.ACCENT);
        play.setFont(new Font("Segoe UI", Font.BOLD, 15));
        play.setPadX(30);
        play.setPadY(13);
        play.setDeformMargin(28);
        play.addActionListener(logger(status, "Spielwiese ausgelöst"));

        JPanel playRow = flow();
        playRow.add(play);

        FMagneticButton spill = new FMagneticButton("Tropfen!");
        spill.setVariant(FMagneticButtonVariant.SUCCESS);
        spill.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                play.spillDrop();
                status.setText("Tropfen abgelöst – er fällt zurück und verschmilzt");
            }
        });
        playRow.add(spill);

        FMagneticButton reset = new FMagneticButton("Zurücksetzen");
        FMagneticButtonStyler.shy().apply(reset);
        reset.setMode(FMagneticMode.ATTRACT);
        reset.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                play.resetShape();
                status.setText("Form zurückgesetzt");
            }
        });
        playRow.add(reset);

        c.gridy = row++;
        root.add(playRow, c);

        c.gridy = row++;
        root.add(slider("Feldstärke (%)", 0, 300, 85, new IntSetter() {
            @Override public void set(int v) { play.setMagnetStrength(v / 100.0); }
        }), c);

        c.gridy = row++;
        root.add(slider("Feldreichweite (px)", 10, 200, 70, new IntSetter() {
            @Override public void set(int v) { play.setMagnetRadius(v); }
        }), c);

        c.gridy = row++;
        root.add(slider("Steifigkeit (‰)", 20, 600, 160, new IntSetter() {
            @Override public void set(int v) { play.setStiffness(v / 1000.0); }
        }), c);

        c.gridy = row++;
        root.add(slider("Dämpfung (%)", 50, 98, 80, new IntSetter() {
            @Override public void set(int v) { play.setDamping(v / 100.0); }
        }), c);

        c.gridy = row++;
        root.add(slider("Oberflächenspannung (%)", 0, 90, 30, new IntSetter() {
            @Override public void set(int v) { play.setTension(v / 100.0); }
        }), c);

        c.gridy = row++;
        root.add(slider("Max. Auslenkung (px)", 0, 60, 22, new IntSetter() {
            @Override public void set(int v) { play.setMaxDeform(v); }
        }), c);

        c.gridy = row++;
        root.add(slider("Kontrollpunkte", 8, 96, 32, new IntSetter() {
            @Override public void set(int v) { play.setHullPoints(v); }
        }), c);

        c.gridy = row++;
        root.add(slider("Tropfenradius (px)", 2, 20, 7, new IntSetter() {
            @Override public void set(int v) { play.setDropRadius(v); }
        }), c);

        // ---------------------------------------------------------- Status
        c.gridy = row++;
        c.insets = new Insets(12, 0, 4, 0);
        root.add(status, c);

        frame.getComponentPane().add(root);
        frame.setVisible(true);
    }

    // ============================================================== Bausteine

    private static JPanel flow() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 6));
        p.setOpaque(false);
        return p;
    }

    private static FLabel section(String text) {
        FLabel l = new FLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return l;
    }

    private static ActionListener logger(final FLabel target, final String msg) {
        return new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                target.setText(msg);
            }
        };
    }

    private interface IntSetter {
        void set(int value);
    }

    private static JPanel slider(String caption, int min, int max, int value,
                                 final IntSetter setter) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));

        FLabel l = new FLabel(caption);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        l.setPreferredSize(new Dimension(210, 26));

        final FSlider s = new FSlider(min, max, value);
        s.setPreferredSize(new Dimension(320, 40));
        s.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                setter.set(s.getValue());
            }
        });

        p.add(l);
        p.add(Box.createHorizontalStrut(10));
        p.add(s);
        p.add(Box.createHorizontalGlue());
        return p;
    }
}
