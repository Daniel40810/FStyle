package com.dan.fchargebutton;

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
import javax.swing.Timer;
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
 * Demo für {@link FChargeButton} auf {@link FFrame}.
 *
 * <p>Zeigt alle Varianten, die {@link FChargeButtonStyler}-Presets, den
 * Mehrstufenbetrieb mit Rasten, die Selbstentladung, den scharfen Zustand
 * ({@code autoIgniteOnFull = false}) sowie den <b>Anzeigemodus</b>: dieselbe
 * Komponente als Akku-Anzeige, die von einem Timer gespeist wird.</p>
 *
 * <p>Demos gehören nicht ins Bibliotheks-JAR.</p>
 *
 * @author com.dan
 */
public final class FChargeButtonDemo {

    private FChargeButtonDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        FFrame frame = new FFrame("FChargeButton – Kondensator im Glasgehäuse");
        frame.setPreferredFrameSize(new Dimension(980, 820));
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

        final FLabel status = new FLabel("Gedrückt halten lädt – Loslassen behält den Pegel.");
        status.setFont(new Font("Segoe UI", Font.BOLD, 14));

        // ---------------------------------------------------------- Varianten
        c.gridy = row++;
        root.add(section("Elektrolyte"), c);

        JPanel variants = flow();
        for (FChargeButtonVariant v : FChargeButtonVariant.values()) {
            FChargeButton b = new FChargeButton(v.name(), v);
            b.addActionListener(logger(status, v.name() + " gezündet"));
            variants.add(b);
        }
        c.gridy = row++;
        root.add(variants, c);

        // ---------------------------------------------------------- Presets
        c.gridy = row++;
        root.add(section("Presets"), c);

        JPanel presets = flow();

        final FChargeButton deploy = new FChargeButton("Deployen");
        FChargeButtonStyler.deploy().apply(deploy);
        deploy.setFIcon(new ImageIcon(FIconType.UPLOAD.toImage(16)));
        deploy.addActionListener(logger(status, "Deployment gestartet"));
        deploy.addChargeListener(new FChargeListener() {
            @Override public void stageReached(FChargeButton s, int stage, int total) {
                status.setText("Stufe " + stage + " von " + total + " erreicht");
            }
            @Override public void stateChanged(FChargeButton s, FChargeState st) {
                if (st == FChargeState.ARMED) {
                    status.setText("Scharf – antippen zum Zünden");
                }
            }
        });
        presets.add(deploy);

        FChargeButton del = new FChargeButton("Löschen");
        FChargeButtonStyler.danger().apply(del);
        del.setFIcon(new ImageIcon(FIconType.DELETE.toImage(16)));
        del.addActionListener(logger(status, "Gelöscht"));
        presets.add(del);

        FChargeButton save = new FChargeButton("Speichern");
        FChargeButtonStyler.confirm().apply(save);
        save.setFIcon(new ImageIcon(FIconType.SAVE.toImage(16)));
        save.addActionListener(logger(status, "Gespeichert"));
        presets.add(save);

        c.gridy = row++;
        root.add(presets, c);

        JPanel presets2 = flow();

        FChargeButton vol = new FChargeButton("Flüchtig");
        FChargeButtonStyler.volatileCap().apply(vol);
        vol.addActionListener(logger(status, "Flüchtiger Kondensator gezündet"));
        presets2.add(vol);

        FChargeButton off = new FChargeButton("Deaktiviert");
        off.setLevel(0.45);
        off.setEnabled(false);
        presets2.add(off);

        c.gridy = row++;
        root.add(presets2, c);

        // ---------------------------------------------------------- Anzeigemodus
        c.gridy = row++;
        root.add(section("Anzeigemodus – kein Laden durch den Nutzer, Pegel kommt von außen"), c);

        final FChargeButton gauge = new FChargeButton("Akku");
        FChargeButtonStyler.gauge().apply(gauge);
        gauge.setPreferredSize(new Dimension(190, 96));

        final FChargeButton quota = new FChargeButton("Kontingent");
        FChargeButtonStyler s3 = FChargeButtonStyler.gauge();
        s3.variant = FChargeButtonVariant.SUCCESS;
        s3.stages = 4;
        s3.apply(quota);
        quota.setLevel(0.72);
        quota.setPreferredSize(new Dimension(210, 96));

        JPanel gauges = flow();
        gauges.add(gauge);
        gauges.add(quota);
        c.gridy = row++;
        root.add(gauges, c);

        // Ein Timer speist die Akku-Anzeige – so würde man echte Daten anbinden.
        final double[] phase = { 0 };
        new Timer(60, new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                phase[0] += 0.012;
                gauge.setLevel(0.5 + 0.48 * Math.sin(phase[0]));
            }
        }).start();

        // ---------------------------------------------------------- Spielwiese
        c.gridy = row++;
        root.add(section("Spielwiese"), c);

        final FChargeButton play = new FChargeButton("Aufladen", FChargeButtonVariant.PRIMARY, 1);
        play.setFont(new Font("Segoe UI", Font.BOLD, 15));
        play.setPadX(30);
        play.setPadY(13);
        play.setShowLevelText(true);
        play.addActionListener(logger(status, "Spielwiese gezündet"));

        JPanel playRow = flow();
        playRow.add(play);

        FChargeButton fill = new FChargeButton("Voll setzen");
        FChargeButtonStyler fs = FChargeButtonStyler.gauge();
        fs.variant = FChargeButtonVariant.ACCENT;
        fs.chargeInteractive = false;
        fs.showLevelText = false;
        fs.apply(fill);
        fill.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                play.setLevel(1.0);
                status.setText("Pegel von außen auf 100 % gesetzt");
            }
        });
        playRow.add(fill);

        FChargeButton dis = new FChargeButton("Entladen");
        FChargeButtonStyler ds = FChargeButtonStyler.gauge();
        ds.variant = FChargeButtonVariant.DANGER;
        ds.chargeInteractive = false;
        ds.showLevelText = false;
        ds.apply(dis);
        dis.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                play.discharge();
                status.setText("Entladen ohne Zündung – kein ActionEvent");
            }
        });
        playRow.add(dis);

        c.gridy = row++;
        root.add(playRow, c);

        c.gridy = row++;
        root.add(slider("Raststufen", 1, 8, 1, new IntSetter() {
            @Override public void set(int v) { play.setStages(v); }
        }), c);

        c.gridy = row++;
        root.add(slider("Ladedauer (ms)", 200, 5000, 1400, new IntSetter() {
            @Override public void set(int v) { play.setChargeDurationMs(v); }
        }), c);

        c.gridy = row++;
        root.add(slider("Leckstrom (‰/s)", 0, 800, 0, new IntSetter() {
            @Override public void set(int v) { play.setLeakRate(v / 1000.0); }
        }), c);

        c.gridy = row++;
        root.add(slider("Bogenrate (%)", 0, 100, 35, new IntSetter() {
            @Override public void set(int v) { play.setArcRate(v / 100.0); }
        }), c);

        c.gridy = row++;
        root.add(slider("Bogen-Zackigkeit", 0, 8, 5, new IntSetter() {
            @Override public void set(int v) { play.setArcDetail(v); }
        }), c);

        c.gridy = row++;
        root.add(slider("Bogen-Auslenkung (px)", 0, 30, 9, new IntSetter() {
            @Override public void set(int v) { play.setArcJitter(v); }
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
        l.setPreferredSize(new Dimension(200, 26));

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
