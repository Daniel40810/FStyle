package com.dan.fcentrifuge;

import com.dan.fbadge.FBadge;
import com.dan.fbadge.FBadgeVariant;
import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fcombobox.FComboBox;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.flabel.FLabel;
import com.dan.fslider.FSlider;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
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

/**
 * Demo für {@link FCentrifuge} im {@link FFrame}.
 *
 * <p>Links die große Zentrifuge mit Röhrchen-Lupe, rechts eine kleine
 * Tischzentrifuge im Dauerlauf. Der Knopf &bdquo;Unwucht&ldquo; nimmt eine
 * Probe heraus &mdash; dann eiert der Rotor, die Warnung blinkt und die
 * Sicherheitsverriegelung drosselt die Drehzahl, bis &bdquo;Auswuchten&ldquo;
 * die Becher wieder verteilt.</p>
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 *
 * @author com.dan
 */
public final class FCentrifugeDemo {

    private FCentrifugeDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        FFrame frame = new FFrame("FCentrifuge — Rotor und Dichtetrennung");
        frame.setPreferredFrameSize(new Dimension(1260, 880));
        frame.setLogoType(FIconType.DATABASE);
        frame.setComponentPaneColor(new Color(0x12, 0x14, 0x1E));

        // ------------------------------------------------------ Hauptgerät
        final DefaultFCentrifugeModel model = DefaultFCentrifugeModel.blood();
        final FCentrifuge cent = new FCentrifuge(model);
        FCentrifugeStyler.bloodBank().apply(cent);

        // ------------------------------------------------- Tischzentrifuge
        final FCentrifuge mini = new FCentrifuge(DefaultFCentrifugeModel.pellet());
        FCentrifugeStyler.microfuge().apply(mini);
        mini.setInspectorVisible(false);
        mini.setStatusVisible(false);
        mini.setLoop(true);
        mini.setPreferredSize(new Dimension(330, 0));

        // --------------------------------------------------------- Status
        final FLabel status = new FLabel("Becher anklicken für Details");
        status.setForeground(new Color(0xC8, 0xD8, 0xE6));
        status.setFont(FTheme.getInstance().getFont(FFontRole.LABEL));

        final FBadge imbBadge = new FBadge("0");
        imbBadge.setVariant(FBadgeVariant.NOTIFICATION);
        imbBadge.setValue((int) Math.round(cent.getImbalance() * 100));

        cent.addCentrifugeListener(new FCentrifugeListener.Adapter() {
            @Override public void phaseChanged(FCentrifuge c, FRotorPhase f, FRotorPhase t) {
                status.setText(t.getDisplayName()
                        + "  ·  " + Math.round(c.getRpm()) + " min⁻¹"
                        + "  ·  " + Math.round(c.getRcf()) + " × g");
                imbBadge.setValue((int) Math.round(c.getImbalance() * 100));
            }
            @Override public void runFinished(FCentrifuge c) {
                status.setText("Lauf beendet — Proben getrennt");
            }
            @Override public void imbalanceDetected(FCentrifuge c, double imb) {
                status.setText("Unwucht " + Math.round(imb * 100)
                        + " % — Drehzahl begrenzt, bitte auswuchten");
            }
            @Override public void sampleSelected(FCentrifuge c, int b, FSample s) {
                if (s == null) {
                    status.setText(b < 0 ? "Auswahl aufgehoben"
                            : "Becher " + (b + 1) + " ist leer");
                } else {
                    status.setText(s.getLabel() + " — " + s.getFractionCount() + " Phasen"
                            + "  ·  " + String.format("%.1f g", Double.valueOf(s.getMass()))
                            + "  ·  mittlere Dichte "
                            + String.format("%.3f g/cm³", Double.valueOf(s.getMeanDensity())));
                }
            }
        });

        // ------------------------------------------------------ Bedienung
        JPanel row1 = row();

        FButton start = button("Start", FButtonVariant.PRIMARY);
        start.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { cent.start(); }
        });

        FButton stop = button("Stopp", FButtonVariant.GHOST);
        stop.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { cent.stop(); }
        });

        FButton reset = button("Zurücksetzen", FButtonVariant.GHOST);
        reset.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { cent.reset(); }
        });

        FButton done = button("Sofort fertig", FButtonVariant.GHOST);
        done.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { cent.finishRun(); }
        });

        FButton unbalance = button("Unwucht", FButtonVariant.DANGER);
        unbalance.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                // eine Probe herausnehmen: sofort läuft der Rotor unrund
                for (int i = model.getBucketCount() - 1; i >= 0; i--) {
                    if (model.getSample(i) != null) { model.removeSample(i); break; }
                }
                imbBadge.setValue((int) Math.round(cent.getImbalance() * 100));
            }
        });

        FButton balance = button("Auswuchten", FButtonVariant.SUCCESS);
        balance.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                cent.balanceRotor();
                imbBadge.setValue((int) Math.round(cent.getImbalance() * 100));
            }
        });

        final FButton lock = button("Verriegelt", FButtonVariant.GHOST);
        lock.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                cent.setSafetyLock(!cent.isSafetyLock());
                lock.setText(cent.isSafetyLock() ? "Verriegelt" : "Entriegelt");
            }
        });

        final FComboBox rotorBox = new FComboBox(FRotorType.values());
        rotorBox.setSelectedItem(cent.getRotorType());
        rotorBox.setPreferredSize(new Dimension(180, 34));
        rotorBox.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                cent.setRotorType((FRotorType) rotorBox.getSelectedItem());
            }
        });

        final FComboBox paletteBox = new FComboBox(FCentrifugePalette.values());
        paletteBox.setSelectedItem(cent.getPalette());
        paletteBox.setPreferredSize(new Dimension(160, 34));
        paletteBox.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                cent.setPalette((FCentrifugePalette) paletteBox.getSelectedItem());
            }
        });

        final FComboBox loadBox = new FComboBox(new Object[] {
                "Beladung: Blutbank", "Beladung: Pellet", "Beladung: Gradient" });
        loadBox.setPreferredSize(new Dimension(190, 34));
        loadBox.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                DefaultFCentrifugeModel m;
                switch (loadBox.getSelectedIndex()) {
                    case 1:  m = DefaultFCentrifugeModel.pellet();   break;
                    case 2:  m = DefaultFCentrifugeModel.gradient(); break;
                    default: m = DefaultFCentrifugeModel.blood();    break;
                }
                cent.setModel(m);
                cent.reset();
                imbBadge.setValue((int) Math.round(cent.getImbalance() * 100));
            }
        });

        final FComboBox presetBox = new FComboBox(new Object[] {
                "Preset: Blutbank", "Preset: Tischzentrifuge", "Preset: Ultrazentrifuge",
                "Preset: Auswertung", "Preset: Schauversuch", "Preset: F-Style" });
        presetBox.setPreferredSize(new Dimension(200, 34));
        presetBox.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                FCentrifugeStyler s;
                switch (presetBox.getSelectedIndex()) {
                    case 1:  s = FCentrifugeStyler.microfuge();       break;
                    case 2:  s = FCentrifugeStyler.ultracentrifuge(); break;
                    case 3:  s = FCentrifugeStyler.analytic();        break;
                    case 4:  s = FCentrifugeStyler.showpiece();       break;
                    case 5:  s = FCentrifugeStyler.fStyle();          break;
                    default: s = FCentrifugeStyler.bloodBank();       break;
                }
                s.apply(cent);
                rotorBox.setSelectedItem(cent.getRotorType());
                paletteBox.setSelectedItem(cent.getPalette());
            }
        });

        row1.add(start);
        row1.add(stop);
        row1.add(reset);
        row1.add(done);
        row1.add(unbalance);
        row1.add(balance);
        row1.add(lock);
        row1.add(Box.createHorizontalStrut(8));
        row1.add(caption("Unwucht %"));
        row1.add(imbBadge);

        // --------------------------------------------------------- Regler
        JPanel row2 = row();

        row2.add(rotorBox);
        row2.add(paletteBox);
        row2.add(loadBox);
        row2.add(presetBox);

        final FLabel rpmLabel = caption("Drehzahl");
        FSlider rpmSlider = slider(0, 6000, (int) Math.round(cent.getTargetRpm()));
        rpmSlider.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                int v = ((FSlider) e.getSource()).getValue();
                cent.setTargetRpm(v);
                rpmLabel.setText("Ziel " + v + " min⁻¹");
            }
        });
        rpmLabel.setText("Ziel " + (int) Math.round(cent.getTargetRpm()) + " min⁻¹");

        final FLabel durLabel = caption("Laufzeit");
        FSlider durSlider = slider(1, 30, (int) Math.round(cent.getRunDuration()));
        durSlider.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                int v = ((FSlider) e.getSource()).getValue();
                cent.setRunDuration(v);
                durLabel.setText("Laufzeit " + v + " s");
            }
        });
        durLabel.setText("Laufzeit " + (int) Math.round(cent.getRunDuration()) + " s");

        final FLabel sepLabel = caption("Trennung");
        FSlider sepSlider = slider(0, 100, (int) Math.round(cent.getSeparation() * 100));
        sepSlider.addChangeListener(new ChangeListener() {
            @Override public void stateChanged(ChangeEvent e) {
                double v = ((FSlider) e.getSource()).getValue() / 100.0;
                cent.setSeparation(v);
                sepLabel.setText("Trennung " + Math.round(v * 100) + " %");
            }
        });
        sepLabel.setText("Trennung " + Math.round(cent.getSeparation() * 100) + " %");

        row2.add(rpmLabel); row2.add(rpmSlider);
        row2.add(durLabel); row2.add(durSlider);
        row2.add(sepLabel); row2.add(sepSlider);

        JPanel controls = new JPanel(new GridLayout(2, 1, 0, 8));
        controls.setOpaque(false);
        controls.setBorder(BorderFactory.createEmptyBorder(10, 4, 4, 4));
        controls.add(row1);
        controls.add(row2);

        // --------------------------------------------------------- Aufbau
        JPanel south = new JPanel();
        south.setOpaque(false);
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        status.setAlignmentX(Component.LEFT_ALIGNMENT);
        controls.setAlignmentX(Component.LEFT_ALIGNMENT);
        south.add(status);
        south.add(controls);

        JPanel center = new JPanel(new BorderLayout(12, 0));
        center.setOpaque(false);
        center.add(cent, BorderLayout.CENTER);
        center.add(mini, BorderLayout.EAST);

        JPanel root = new JPanel(new BorderLayout(0, 6));
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        root.add(center, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);

        frame.getComponentPane().setLayout(new BorderLayout());
        frame.getComponentPane().add(root, BorderLayout.CENTER);
        frame.setVisible(true);

        cent.start();
        mini.start();
    }

    // ------------------------------------------------------------- Helfer

    private static JPanel row() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        p.setOpaque(false);
        return p;
    }

    private static FButton button(String text, FButtonVariant variant) {
        FButton b = new FButton(text);
        b.setVariant(variant);
        b.setPreferredSize(new Dimension(Math.max(105, text.length() * 11), 34));
        return b;
    }

    private static FLabel caption(String text) {
        FLabel l = new FLabel(text);
        l.setForeground(new Color(0x8F, 0xA9, 0xB6));
        l.setFont(FTheme.getInstance().getFont(FFontRole.CAPTION));
        return l;
    }

    private static FSlider slider(int min, int max, int value) {
        FSlider s = new FSlider(min, max, Math.max(min, Math.min(max, value)));
        s.setPreferredSize(new Dimension(120, 34));
        s.setOpaque(false);
        return s;
    }
}
