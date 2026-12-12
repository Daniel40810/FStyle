package com.dan.fscatterchart;

import com.dan.fbutton.FButton;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Demo für {@link FScatterChart} im {@link FFrame}: zwei Reihen mit
 * Ausgleichsgerade, Knöpfe für Punktform, Gerade und neue Daten, darunter eine
 * Zeile, die Maus und Klick meldet.
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FScatterChartDemo {

    private FScatterChartDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                build();
            }
        });
    }

    private static DefaultFScatterChartModel data(long seed) {
        DefaultFScatterChartModel m = new DefaultFScatterChartModel();
        m.setXTitle("Wassertemperatur °C");
        m.setYTitle("Badegäste gegenüber dem Mittel");
        m.setAdjusting(true);
        int a = m.addSeries("Niendorf");
        int b = m.addSeries("Scharbeutz");
        int c = m.addSeries("Travemünde");
        java.util.Random rnd = new java.util.Random(seed);
        for (int i = 0; i < 60; i++) {
            double t = 8 + i * 0.25;
            m.addPoint(a, t, -120 + t * 9 + rnd.nextGaussian() * 22, "Tag " + (i + 1));
            m.addPoint(b, t + 0.1, -210 + t * 14 + rnd.nextGaussian() * 30, "Tag " + (i + 1));
            m.addPoint(c, t - 0.1, 40 - t * 3 + rnd.nextGaussian() * 26, "Tag " + (i + 1));
        }
        m.setAdjusting(false);
        return m;
    }

    private static void build() {
        FFrame frame = new FFrame("FScatterChart — Streudiagramm");
        frame.setPreferredFrameSize(new Dimension(980, 680));
        frame.setLogoType(FIconType.DATABASE);
        frame.setComponentPaneColor(new Color(0x12, 0x14, 0x1E));

        final FScatterChart chart = new FScatterChart();
        chart.setTitle("Badegäste gegen Wassertemperatur");
        chart.setModel(data(7));
        FScatterChartStyler.laboratory().apply(chart);
        chart.setShowTrendLine(true);

        final JLabel status = new JLabel("Maus über einen Punkt, Klick wählt ihn; ein Klick in die Legende blendet eine Reihe aus");
        status.setForeground(FTheme.getInstance().getTextMuted());
        status.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        status.setBorder(BorderFactory.createEmptyBorder(6, 18, 10, 18));
        chart.addFScatterChartListener(new FScatterChartListener() {
            @Override
            public void pointHovered(FScatterChart source, int series, int index) { }

            @Override
            public void pointSelected(FScatterChart source, int series, int index) {
                status.setText(index < 0 ? "Auswahl aufgehoben" : "Gewählt: " + source.getModel().getSeriesName(series)
                        + ", " + source.getModel().getLabel(series, index));
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        buttons.setOpaque(false);
        final FButton shape = new FButton("Punktform");
        shape.addActionListener(e -> chart.setMarker(FScatterMarker.values()[(chart.getMarker().ordinal() + 1)
                % FScatterMarker.values().length]));
        final FButton trend = new FButton("Ausgleichsgerade");
        trend.addActionListener(e -> chart.setShowTrendLine(!chart.isShowTrendLine()));
        final long[] seed = {7};
        final FButton fresh = new FButton("Neue Daten");
        fresh.addActionListener(e -> chart.setModel(data(++seed[0])));
        buttons.add(shape);
        buttons.add(trend);
        buttons.add(fresh);

        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(12, 14, 0, 14));
        content.add(buttons, BorderLayout.NORTH);
        content.add(chart, BorderLayout.CENTER);
        frame.getComponentPane().setLayout(new BorderLayout());
        frame.getComponentPane().add(content, BorderLayout.CENTER);
        frame.getComponentPane().add(status, BorderLayout.SOUTH);
        frame.setVisible(true);
    }
}
