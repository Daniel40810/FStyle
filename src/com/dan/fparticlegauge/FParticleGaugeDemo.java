package com.dan.fparticlegauge;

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
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Random;

/**
 * Demo für {@link FParticleGauge} im {@link FFrame}.
 *
 * <p>Ein großes Instrument mit Live-Reglern für Wert, Durchsatz, Partikelzahl,
 * Turbulenz, Bloom und Federdämpfung; darunter zwei kleinere Instrumente in
 * anderen Bogenformen. Der Simulationsknopf lässt Wert und Durchsatz von selbst
 * wandern, damit Schwappen, Zonenwechsel und Schockwelle sichtbar werden.</p>
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FParticleGaugeDemo {

    private FParticleGaugeDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        FFrame frame = new FFrame("FParticleGauge — Partikelstrom-Instrument");
        frame.setPreferredFrameSize(new Dimension(1120, 780));
        frame.setLogoType(FIconType.DATABASE);
        frame.setComponentPaneColor(new Color(0x12, 0x14, 0x1E));

        // ------------------------------------------------------ Hauptgerät
        final DefaultFParticleGaugeModel model =
                new DefaultFParticleGaugeModel(0, 250, 96);
        model.setUnit("bar");
        model.setFlowRate(0.45);
        model.addZone(FGaugeZone.normal(0, 170));
        model.addZone(FGaugeZone.warning(170, 215));
        model.addZone(FGaugeZone.alarm(215, 250));

        final FParticleGauge gauge = new FParticleGauge(model);
        FParticleGaugeStyler.reactor().apply(gauge);
        gauge.setShape(FGaugeShape.ARC_270);
        gauge.setInteractive(true);
        gauge.setPreferredSize(new Dimension(420, 420));

        final FLabel status = new FLabel("Ziehen auf dem Bogen setzt den Wert");
        status.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));

        gauge.addParticleGaugeListener(new FParticleGaugeListener.Adapter() {
            @Override public void zoneChanged(FParticleGauge g, FGaugeZone f, FGaugeZone t) {
                status.setText(t == null ? "Außerhalb aller Zonen"
                                         : "Zone: " + t.getLabel());
            }
        });

        // ---------------------------------------------------- Nebengeräte
        final FParticleGauge small1 = smallGauge(FGaugeShape.FULL_CIRCLE,
                FParticleGaugeStyler.cryo(), 0, 100, 38, "%");
        final FParticleGauge small2 = smallGauge(FGaugeShape.ARC_180,
                FParticleGaugeStyler.neon(), 0, 8000, 5200, "rpm");

        JPanel smalls = new JPanel(new GridLayout(1, 2, 18, 0));
        smalls.setOpaque(false);
        smalls.setPreferredSize(new Dimension(10, 210));
        smalls.add(small1);
        smalls.add(small2);

        JPanel stage = new JPanel(new BorderLayout(0, 12));
        stage.setOpaque(false);
        stage.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 8));
        stage.add(gauge, BorderLayout.CENTER);
        stage.add(smalls, BorderLayout.SOUTH);

        // ------------------------------------------------------ Steuerung
        JPanel side = new JPanel();
        side.setOpaque(false);
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBorder(BorderFactory.createEmptyBorder(18, 14, 18, 18));

        side.add(heading("Messwerte"));

        side.add(caption("Wert (0 – 250 bar)"));
        final FSlider valueSlider = new FSlider(0, 250, (int) model.getValue());
        valueSlider.setPreferredSize(new Dimension(240, 46));
        valueSlider.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                gauge.setValue(valueSlider.getValue());
            }
        });
        side.add(row(valueSlider));

        side.add(caption("Durchsatz"));
        final FSlider flowSlider = new FSlider(0, 100, (int) (model.getFlowRate() * 100));
        flowSlider.setPreferredSize(new Dimension(240, 46));
        flowSlider.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                gauge.setFlowRate(flowSlider.getValue() / 100.0);
            }
        });
        side.add(row(flowSlider));

        side.add(Box.createVerticalStrut(10));
        side.add(heading("Partikel"));

        side.add(caption("Anzahl"));
        side.add(slider(100, 6000, gauge.getParticleCount(), new IntSetter() {
            @Override public void set(int v) { gauge.setParticleCount(v); }
        }));

        side.add(caption("Größe"));
        side.add(slider(5, 60, (int) Math.round(gauge.getParticleSize() * 10), new IntSetter() {
            @Override public void set(int v) { gauge.setParticleSize(v / 10.0); }
        }));

        side.add(caption("Bloom"));
        side.add(slider(0, 100, (int) Math.round(gauge.getGlowIntensity() * 100), new IntSetter() {
            @Override public void set(int v) { gauge.setGlowIntensity(v / 100.0); }
        }));

        side.add(caption("Turbulenz"));
        side.add(slider(0, 100, (int) Math.round(gauge.getTurbulence() * 100), new IntSetter() {
            @Override public void set(int v) { gauge.setTurbulence(v / 100.0); }
        }));

        side.add(caption("Kantenweichheit"));
        side.add(slider(2, 150, (int) Math.round(gauge.getEdgeSoftness() * 1000), new IntSetter() {
            @Override public void set(int v) { gauge.setEdgeSoftness(v / 1000.0); }
        }));

        side.add(caption("Zeigerdämpfung"));
        side.add(slider(10, 90, (int) Math.round(gauge.getValueDamping() * 100), new IntSetter() {
            @Override public void set(int v) { gauge.setValueDamping(v / 100.0); }
        }));

        side.add(Box.createVerticalStrut(10));
        side.add(heading("Presets"));
        side.add(row(preset("Labor", gauge, FParticleGaugeStyler.laboratory()),
                     preset("Reaktor", gauge, FParticleGaugeStyler.reactor())));
        side.add(row(preset("Kryo", gauge, FParticleGaugeStyler.cryo()),
                     preset("Neon", gauge, FParticleGaugeStyler.neon())));
        side.add(row(preset("Sachlich", gauge, FParticleGaugeStyler.minimal())));

        side.add(heading("Bogenform"));
        side.add(row(shapeBtn("270°", gauge, FGaugeShape.ARC_270),
                     shapeBtn("300°", gauge, FGaugeShape.ARC_300)));
        side.add(row(shapeBtn("Vollkreis", gauge, FGaugeShape.FULL_CIRCLE),
                     shapeBtn("Halbkreis", gauge, FGaugeShape.ARC_180)));

        // ------------------------------------------------------ Simulation
        final Random rnd = new Random();
        final double[] drift = { model.getValue(), model.getFlowRate() };
        final Timer sim = new Timer(90, null);
        sim.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                drift[0] += (rnd.nextDouble() - 0.46) * 14.0;
                drift[0] = Math.max(0, Math.min(250, drift[0]));
                drift[1] += (rnd.nextDouble() - 0.5) * 0.09;
                drift[1] = Math.max(0, Math.min(1, drift[1]));
                gauge.setValue(drift[0]);
                gauge.setFlowRate(drift[1]);
                valueSlider.setValue((int) drift[0]);
                flowSlider.setValue((int) (drift[1] * 100));
                small1.setValue(20 + drift[1] * 70);
                small2.setValue(1200 + drift[0] * 24);
            }
        });

        final FButton simBtn = new FButton("Simulation starten");
        simBtn.setVariant(FButtonVariant.PRIMARY);
        simBtn.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                if (sim.isRunning()) {
                    sim.stop();
                    simBtn.setText("Simulation starten");
                } else {
                    sim.start();
                    simBtn.setText("Simulation stoppen");
                }
            }
        });
        side.add(Box.createVerticalStrut(10));
        side.add(row(simBtn));
        side.add(row(status));
        side.add(Box.createVerticalGlue());

        // FFrame rundet nur die untere rechte Ecke der Component-Pane ab
        // (siehe FFrame.ARC) — die ScrollPane bekaeme dort sonst eine vom
        // Frame-Clip angeschnittene Ecke. Deshalb rechts/unten einen Rand
        // in Höhe von FFrame.ARC lassen, bevor die ScrollPane einsetzt.
        FScrollPane sideScroll = new FScrollPane(side);
        sideScroll.setPreferredSize(new Dimension(300, 10));
        JPanel sideWrap = new JPanel(new BorderLayout());
        sideWrap.setOpaque(false);
        sideWrap.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 20));
        sideWrap.add(sideScroll, BorderLayout.CENTER);

        frame.getComponentPane().add(stage, BorderLayout.CENTER);
        frame.getComponentPane().add(sideWrap, BorderLayout.EAST);

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // ================================================================ Helfer

    private interface IntSetter { void set(int v); }

    private static FParticleGauge smallGauge(FGaugeShape shape,
                                             FParticleGaugeStyler styler,
                                             double min, double max, double value,
                                             String unit) {
        DefaultFParticleGaugeModel m = new DefaultFParticleGaugeModel(min, max, value);
        m.setUnit(unit);
        m.setFlowRate(0.4);
        double span = max - min;
        m.addZone(FGaugeZone.normal(min, min + span * 0.70));
        m.addZone(FGaugeZone.warning(min + span * 0.70, min + span * 0.88));
        m.addZone(FGaugeZone.alarm(min + span * 0.88, max));

        FParticleGauge g = new FParticleGauge(m);
        styler.apply(g);
        g.setShape(shape);
        g.setParticleCount(700);
        g.setBandThickness(16);
        g.setMajorTicks(4);
        g.setTickLabelsVisible(false);
        return g;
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
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3));
        p.setOpaque(false);
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        for (Component c : comps) p.add(c);
        return p;
    }

    private static JPanel slider(int min, int max, int value, final IntSetter setter) {
        FSlider s = new FSlider(min, max, Math.max(min, Math.min(max, value)));
        s.setPreferredSize(new Dimension(240, 44));
        s.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                setter.set(((FSlider) e.getSource()).getValue());
            }
        });
        return row(s);
    }

    private static FButton preset(String text, final FParticleGauge g,
                                  final FParticleGaugeStyler styler) {
        FButton b = new FButton(text);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                styler.apply(g);
                g.repaint();
            }
        });
        return b;
    }

    private static FButton shapeBtn(String text, final FParticleGauge g,
                                    final FGaugeShape shape) {
        FButton b = new FButton(text);
        b.setVariant(FButtonVariant.GHOST);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { g.setShape(shape); }
        });
        return b;
    }
}
