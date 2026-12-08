package com.dan.flighthousemonitor;

import com.dan.fbutton.FButton;
import com.dan.fframe.FFrame;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Random;

/**
 * Demo für {@link FLighthouseMonitor} im {@link FFrame}.
 *
 * <p>Zeigt: Model-Bindung, Styler-Presets, Umschalten des Systemzustands
 * (Blinkfrequenz + Farbe + Nebeldichte ändern sich gemeinsam) sowie eine
 * simulierte Live-Datenquelle, die alle zwei Sekunden neue Kennzahlen
 * einspeist.</p>
 *
 * <p>Gehört <b>nicht</b> ins Bibliotheks-JAR.</p>
 *
 * @author com.dan
 */
public final class FLighthouseMonitorDemo {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                show();
            }
        });
    }

    private static void show() {
        final FLighthouseMonitor monitor = new FLighthouseMonitor();
        final DefaultFLighthouseModel model = DefaultFLighthouseModel.sample();
        monitor.setModel(model);
        FLighthouseMonitorStyler.wallboard().apply(monitor);

        monitor.addFLighthouseMonitorListener(new FLighthouseMonitorListener() {
            @Override
            public void dataPointRevealed(FLighthouseMonitor source, FLighthouseDataPoint dp) {
                if (dp.getStatus().isAlarming()) {
                    System.out.println("[Strahl] " + dp.getLabel() + " = " + dp.getFormattedValue()
                            + "  (" + dp.getStatus().getLabel() + ")");
                }
            }

            @Override
            public void dataPointClicked(FLighthouseMonitor source, FLighthouseDataPoint dp) {
                System.out.println("[Klick]  " + dp);
            }

            @Override
            public void statusChanged(FLighthouseMonitor source, FLighthouseStatus st) {
                System.out.println("[Status] " + st.getLabel()
                        + "  Blinkperiode " + st.getBlinkPeriodMs() + " ms");
            }
        });

        // ---- Steuerleiste ---------------------------------------------------
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));

        bar.add(statusButton(monitor, model, FLighthouseStatus.CALM));
        bar.add(statusButton(monitor, model, FLighthouseStatus.ELEVATED));
        bar.add(statusButton(monitor, model, FLighthouseStatus.WARNING));
        bar.add(statusButton(monitor, model, FLighthouseStatus.CRITICAL));

        FButton auto = new FButton("Auto (Model)");
        auto.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                monitor.setStatusOverride(null);
                model.setStatusDerived(true);
            }
        });
        bar.add(auto);

        FButton storm = new FButton("Sturmnacht");
        storm.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                FLighthouseMonitorStyler.storm().apply(monitor);
            }
        });
        bar.add(storm);

        FButton wallboard = new FButton("Wandtafel");
        wallboard.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                FLighthouseMonitorStyler.wallboard().apply(monitor);
            }
        });
        bar.add(wallboard);

        FButton inspector = new FButton("Inspektor");
        inspector.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                FLighthouseMonitorStyler.inspector().apply(monitor);
            }
        });
        bar.add(inspector);

        // ---- Simulierte Live-Daten -----------------------------------------
        final Random rnd = new Random(4);
        Timer feed = new Timer(2000, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int n = model.getDataPointCount();
                if (n == 0) return;
                int idx = rnd.nextInt(n);
                FLighthouseDataPoint dp = model.getDataPoint(idx);
                double v = Math.max(0d, dp.getValue() * (0.75d + rnd.nextDouble() * 0.5d));
                FLighthouseStatus st = FLighthouseStatus.values()[rnd.nextInt(4)];
                model.updateValue(idx, v, st);

                double health = 0d;
                for (int i = 0; i < n; i++) {
                    health += 1d - model.getDataPoint(i).getStatus().ordinal() / 3d;
                }
                model.setSystemHealth(health / n);
            }
        });
        feed.start();

        // ---- Fenster --------------------------------------------------------
        FFrame frame = new FFrame("FLighthouseMonitor — Leuchtturm als Alarmzentrale");
        frame.setPreferredFrameSize(new Dimension(1040, 680));
        frame.setComponentPaneColor(new Color(0x08, 0x0E, 0x16));
        frame.getComponentPane().setLayout(new BorderLayout(0, 0));
        frame.getComponentPane().add(monitor, BorderLayout.CENTER);
        frame.getComponentPane().add(bar, BorderLayout.SOUTH);
        frame.setVisible(true);
    }

    private static FButton statusButton(final FLighthouseMonitor monitor,
                                        final DefaultFLighthouseModel model,
                                        final FLighthouseStatus st) {
        FButton b = new FButton(st.getLabel());
        b.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                model.setStatus(st);
                monitor.setStatusOverride(st);
            }
        });
        return b;
    }

    private FLighthouseMonitorDemo() {
    }
}
