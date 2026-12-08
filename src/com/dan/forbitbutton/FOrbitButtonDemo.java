package com.dan.forbitbutton;

import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.flabel.FLabel;
import com.dan.fslider.FSlider;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Demo für {@link FOrbitButton} auf {@link FFrame}.
 *
 * <p>Zeigt: alle {@link FOrbitButtonVariant}s, alle {@link FOrbitTrajectory}n,
 * die {@link FOrbitButtonStyler}-Presets, den Charge-Modus mit
 * {@link FOrbitChargeListener}-Protokoll sowie Live-Regler für Satellitenzahl,
 * Bahngeschwindigkeit, Leuchtkraft und Schweiflänge.</p>
 *
 * <p>Demos gehören nicht ins Bibliotheks-JAR.</p>
 *
 * @author com.dan
 */
public final class FOrbitButtonDemo {

    private FOrbitButtonDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        FFrame frame = new FFrame("FOrbitButton – Satelliten-Schaltfläche");
        frame.setPreferredFrameSize(new Dimension(920, 760));
        frame.setLogoType(FIconType.SETTINGS);

        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 0, 6, 0);
        int row = 0;

        final FLabel status = heading("Bereit – klick, halte, spiel.");
        status.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        // ---------------------------------------------------------- Varianten
        c.gridy = row++;
        root.add(section("Varianten"), c);

        JPanel variants = flow();
        for (FOrbitButtonVariant v : FOrbitButtonVariant.values()) {
            FOrbitButton b = new FOrbitButton(v.name(), v);
            b.addActionListener(logger(status, v.name() + " ausgelöst"));
            variants.add(b);
        }
        c.gridy = row++;
        root.add(variants, c);

        // ---------------------------------------------------------- Bahnkurven
        c.gridy = row++;
        root.add(section("Bahnkurven"), c);

        JPanel trajectories = flow();
        for (FOrbitTrajectory t : FOrbitTrajectory.values()) {
            FOrbitButton b = new FOrbitButton(t.getDisplayName());
            b.setTrajectory(t);
            b.setOrbiterCount(4);
            b.setTrailLength(8);
            b.addActionListener(logger(status, "Bahn: " + t.getDisplayName()));
            trajectories.add(b);
        }
        c.gridy = row++;
        root.add(trajectories, c);

        // ---------------------------------------------------------- Presets
        c.gridy = row++;
        root.add(section("Styler-Presets"), c);

        JPanel presets = flow();

        FOrbitButton ghost = new FOrbitButton("Abbrechen");
        FOrbitButtonStyler.ghost().apply(ghost);
        ghost.addActionListener(logger(status, "Abgebrochen"));
        presets.add(ghost);

        FOrbitButton hero = new FOrbitButton("Jetzt starten");
        FOrbitButtonStyler.hero().apply(hero);
        hero.setFIcon(new ImageIcon(FIconType.UPLOAD.toImage(18)));
        hero.addActionListener(logger(status, "Hero-Aktion gestartet"));
        presets.add(hero);

        FOrbitButton save = new FOrbitButton("Speichern");
        FOrbitButtonStyler.success().apply(save);
        save.setFIcon(new ImageIcon(FIconType.SAVE.toImage(16)));
        presets.add(save);

        c.gridy = row++;
        root.add(presets, c);

        // ---------------------------------------------------------- Charge
        c.gridy = row++;
        root.add(section("Charge-Modus – gedrückt halten bis der Bogen voll ist"), c);

        JPanel charge = flow();

        final FOrbitButton delete = new FOrbitButton("Alles löschen");
        FOrbitButtonStyler.danger().apply(delete);
        delete.setFIcon(new ImageIcon(FIconType.DELETE.toImage(16)));
        delete.addActionListener(logger(status, "GELÖSCHT – Zündung durchgelaufen"));
        delete.addChargeListener(new FOrbitChargeListener() {
            @Override public void chargeStarted(FOrbitButton s) {
                status.setText("Lade …");
            }
            @Override public void chargeProgress(FOrbitButton s, double p) {
                status.setText("Lade … " + (int) (p * 100) + " %");
            }
            @Override public void chargeAborted(FOrbitButton s, double p) {
                status.setText("Abgebrochen bei " + (int) (p * 100) + " % – kein Event gefeuert");
            }
            @Override public void chargeCompleted(FOrbitButton s) {
                status.setText("Zündung!");
            }
        });
        charge.add(delete);

        FOrbitButton deploy = new FOrbitButton("Deployen");
        FOrbitButtonStyler s2 = FOrbitButtonStyler.hero();
        s2.chargeRequired   = true;
        s2.chargeDurationMs = 1500;
        s2.variant          = FOrbitButtonVariant.PRIMARY;
        s2.apply(deploy);
        deploy.addActionListener(logger(status, "Deployment gestartet"));
        charge.add(deploy);

        FOrbitButton disabled = new FOrbitButton("Deaktiviert");
        disabled.setEnabled(false);
        charge.add(disabled);

        c.gridy = row++;
        root.add(charge, c);

        // ---------------------------------------------------------- Spielwiese
        c.gridy = row++;
        root.add(section("Spielwiese"), c);

        final FOrbitButton play = new FOrbitButton("Dreh an den Reglern");
        play.setVariant(FOrbitButtonVariant.ACCENT);
        play.setArc(999);
        play.setOrbitMargin(24);
        play.setPadX(28);
        play.setPadY(12);
        play.setFont(new Font("Segoe UI", Font.BOLD, 15));
        play.addActionListener(logger(status, "Spielwiese ausgelöst"));

        JPanel playRow = flow();
        playRow.add(play);
        c.gridy = row++;
        root.add(playRow, c);

        c.gridy = row++;
        root.add(slider("Satelliten", 0, 12, play.getOrbiterCount(), new IntSetter() {
            @Override public void set(int v) { play.setOrbiterCount(v); }
        }), c);

        c.gridy = row++;
        root.add(slider("Bahntempo (‰/Frame)", -20, 20, 6, new IntSetter() {
            @Override public void set(int v) { play.setOrbitSpeed(v / 1000.0); }
        }), c);

        c.gridy = row++;
        root.add(slider("Leuchtkraft (%)", 0, 200, 85, new IntSetter() {
            @Override public void set(int v) { play.setGlowIntensity(v / 100.0); }
        }), c);

        c.gridy = row++;
        root.add(slider("Schweif", 0, 20, play.getTrailLength(), new IntSetter() {
            @Override public void set(int v) { play.setTrailLength(v); }
        }), c);

        c.gridy = row++;
        root.add(slider("Parallaxe (%)", 0, 100, 35, new IntSetter() {
            @Override public void set(int v) { play.setParallax(v / 100.0); }
        }), c);

        // ---------------------------------------------------------- Status
        c.gridy = row++;
        c.insets = new Insets(14, 0, 4, 0);
        root.add(status, c);

        frame.getComponentPane().add(root);
        frame.setVisible(true);
    }

    // ============================================================== Bausteine

    private static JPanel flow() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 8));
        p.setOpaque(false);
        return p;
    }

    private static FLabel section(String text) {
        FLabel l = new FLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 12));
        return l;
    }

    private static FLabel heading(String text) {
        FLabel l = new FLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 14));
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
        l.setPreferredSize(new Dimension(190, 26));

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

    /** Sichtprüfung der Farbidentität ohne Frame (für schnelle Screenshots). */
    static Color[] paletteOf(FOrbitButtonVariant v) {
        return new Color[] { v.top, v.bottom, v.particleA, v.particleB };
    }
}
