package com.dan.fhistogram;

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
 * Demo für {@link FHistogram} im {@link FFrame}: 600 Messwerte mit Mittelwert
 * und Median, Knöpfe für Skala, Summenkurve, Klassenzahl und neue Daten,
 * darunter eine Zeile, die den Klick meldet.
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FHistogramDemo {

    private FHistogramDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                build();
            }
        });
    }

    private static double[] values(long seed) {
        java.util.Random rnd = new java.util.Random(seed);
        double[] v = new double[600];
        for (int i = 0; i < v.length; i++) {
            v[i] = 18 + rnd.nextGaussian() * 3.2 + (i % 5 == 0 ? 6 : 0);
        }
        return v;
    }

    private static DefaultFHistogramModel model(long seed, int bins) {
        DefaultFHistogramModel m = DefaultFHistogramModel.ofValues(values(seed), bins, true);
        m.setValueTitle("Wassertemperatur °C");
        return m;
    }

    private static void build() {
        FFrame frame = new FFrame("FHistogram — Häufigkeitsverteilung");
        frame.setPreferredFrameSize(new Dimension(980, 680));
        frame.setLogoType(FIconType.DATABASE);
        frame.setComponentPaneColor(new Color(0x12, 0x14, 0x1E));

        final FHistogram h = new FHistogram();
        h.setTitle("Wassertemperatur, 600 Messungen");
        final long[] seed = {11};
        final int[] bins = {0};
        h.setModel(model(seed[0], bins[0]));
        FHistogramStyler.laboratory().apply(h);

        final JLabel status = new JLabel("Maus über eine Säule, Klick wählt die Klasse");
        status.setForeground(FTheme.getInstance().getTextMuted());
        status.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        status.setBorder(BorderFactory.createEmptyBorder(6, 18, 10, 18));
        h.addFHistogramListener(new FHistogramListener() {
            @Override
            public void binHovered(FHistogram source, int bin) { }

            @Override
            public void binSelected(FHistogram source, int bin) {
                status.setText(bin < 0 ? "Auswahl aufgehoben" : "Gewählt: Klasse " + (bin + 1) + " mit "
                        + (long) source.getModel().getCount(bin) + " Werten");
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        buttons.setOpaque(false);
        FButton scale = new FButton("Anzahl / Anteil");
        scale.addActionListener(e -> h.setScale(h.getScale() == FHistogramScale.COUNT ? FHistogramScale.SHARE
                : FHistogramScale.COUNT));
        FButton sum = new FButton("Summenkurve");
        sum.addActionListener(e -> h.setShowCumulative(!h.isShowCumulative()));
        FButton classes = new FButton("Klassen 10 / 20 / 40");
        classes.addActionListener(e -> {
            bins[0] = bins[0] == 10 ? 20 : bins[0] == 20 ? 40 : 10;
            h.setModel(model(seed[0], bins[0]));
        });
        FButton fresh = new FButton("Neue Daten");
        fresh.addActionListener(e -> h.setModel(model(++seed[0], bins[0])));
        buttons.add(scale);
        buttons.add(sum);
        buttons.add(classes);
        buttons.add(fresh);

        JPanel content = new JPanel(new BorderLayout());
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(12, 14, 0, 14));
        content.add(buttons, BorderLayout.NORTH);
        content.add(h, BorderLayout.CENTER);
        frame.getComponentPane().setLayout(new BorderLayout());
        frame.getComponentPane().add(content, BorderLayout.CENTER);
        frame.getComponentPane().add(status, BorderLayout.SOUTH);
        frame.setVisible(true);
    }
}
