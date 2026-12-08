package com.dan.fcascadetube;

import com.dan.fbreadcrumb.DefaultFBreadcrumbModel;
import com.dan.fbreadcrumb.FBreadcrumb;
import com.dan.fbreadcrumb.FBreadcrumbItem;
import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.flabel.FLabel;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/**
 * Demo der {@link FCascadeTube} im {@link FFrame}.
 *
 * <p>Zeigt drei Ausprägungen: eine dreistufige Chemikalien-Hierarchie mit
 * Volumina und Glyphs, eine aus Pfadangaben erzeugte Dateibaum-Auswahl und eine
 * flache Liste ohne Hierarchie. Die gewählte Kaskade wird zusätzlich in einer
 * {@link FBreadcrumb} gespiegelt, um das Zusammenspiel mit der bestehenden
 * Bibliothek zu zeigen.</p>
 *
 * @author com.dan
 */
public final class FCascadeTubeDemo {

    private FCascadeTubeDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        final FTheme theme = FTheme.getInstance();

        FFrame frame = new FFrame("FCascadeTube – Hierarchische Auswahl");
        frame.setPreferredFrameSize(new Dimension(1080, 760));
        frame.setComponentPaneColor(theme.getBackground());

        JPanel root = new JPanel();
        root.setOpaque(false);
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBorder(BorderFactory.createEmptyBorder(34, 44, 34, 44));

        root.add(title("FCascadeTube"));
        root.add(Box.createVerticalStrut(4));
        root.add(caption("Klick öffnet die Kaskade · jede Ebene ist ein Röhrchen · "
                       + "eine Auswahl lässt einen Tropfen ins nächste laufen · "
                       + "→ tiefer, ← zurück, ENTER wählt"));
        root.add(Box.createVerticalStrut(26));

        // ---------------------------------------------------------- 1) Chemikalien
        final FCascadeTube chem = new FCascadeTube();
        chem.setPlaceholder("Chemikalie wählen …");
        chem.setModel(buildChemModel());
        FCascadeTubeStyler.laboratory().apply(chem);

        final FBreadcrumb crumb = new FBreadcrumb();
        crumb.setAlignmentX(0f);
        crumb.setAnimated(true);

        final FLabel chemOut = caption("– nichts gewählt –");
        chem.addCascadeTubeListener(new FCascadeTubeListener.Adapter() {
            @Override
            public void selectionChanged(FCascadeTube s, FCascadeNode n, List<FCascadeNode> path) {
                chemOut.setText(n == null ? "– nichts gewählt –"
                        : "Gewählt: " + s.getSelectedPathString()
                          + "   ·   Wert: " + n.getValue()
                          + (n.getDetail() != null ? "   ·   " + n.getDetail() : ""));
                syncBreadcrumb(crumb, path);
            }
        });

        root.add(row("Chemikalien (drei Ebenen, Volumina, Glyphs)", chem));
        root.add(Box.createVerticalStrut(8));
        root.add(crumb);
        root.add(Box.createVerticalStrut(4));
        root.add(chemOut);
        root.add(Box.createVerticalStrut(22));

        // ---------------------------------------------------------- 2) Pfadbaum
        final FCascadeTube files = new FCascadeTube();
        files.setPlaceholder("Datei wählen …");
        files.setModel(DefaultFCascadeTubeModel.ofPaths("/",
                "Projekte/FStyle/src/FButton.java",
                "Projekte/FStyle/src/FLabel.java",
                "Projekte/FStyle/doc/README.md",
                "Projekte/FOrbitSelect/src/FOrbitSelect.java",
                "Projekte/FSpectrumPicker/src/FSpectrumPicker.java",
                "Archiv/2025/Q1/Bericht.pdf",
                "Archiv/2025/Q2/Bericht.pdf",
                "Archiv/2024/Jahresbericht.pdf"));
        FCascadeTubeStyler.indicator().apply(files);
        files.setPathSeparator(" / ");
        files.setMaxTubes(4);

        root.add(row("Dateibaum (aus Pfadangaben erzeugt, vier Ebenen)", files));
        root.add(Box.createVerticalStrut(22));

        // ---------------------------------------------------------- 3) Flach
        final FCascadeTube flat = new FCascadeTube();
        flat.setPlaceholder("Messbereich wählen …");
        flat.setModel(DefaultFCascadeTubeModel.of(
                "0 – 10 mV", "0 – 100 mV", "0 – 1 V", "0 – 10 V",
                "0 – 100 V", "0 – 1 kV", "Auto-Range", "Extern"));
        FCascadeTubeStyler.minimal().apply(flat);

        root.add(row("Flache Liste (nur eine Ebene – funktioniert wie eine ComboBox)", flat));
        root.add(Box.createVerticalStrut(26));

        // ---------------------------------------------------------- Steuerung
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bar.setOpaque(false);
        bar.setAlignmentX(0f);

        bar.add(preset("Labor", chem, FCascadeTubeStyler.laboratory()));
        bar.add(preset("Indikator", chem, FCascadeTubeStyler.indicator()));
        bar.add(preset("Mineral", chem, FCascadeTubeStyler.mineral()));
        bar.add(preset("Minimal", chem, FCascadeTubeStyler.minimal()));

        FButton flowBtn = new FButton("Laufrichtung umkehren");
        flowBtn.setVariant(FButtonVariant.GHOST);
        flowBtn.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                chem.setFlow(chem.getFlow() == FCascadeFlow.LEFT_TO_RIGHT
                        ? FCascadeFlow.RIGHT_TO_LEFT : FCascadeFlow.LEFT_TO_RIGHT);
            }
        });
        bar.add(flowBtn);

        FButton speed = new FButton("Fließen träge / flott");
        speed.setVariant(FButtonVariant.GHOST);
        speed.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                boolean slow = chem.getFillSeconds() > 0.7;
                chem.setFillSeconds(slow ? 0.35 : 1.4);
                chem.setDropSeconds(slow ? 0.25 : 0.9);
            }
        });
        bar.add(speed);

        FButton clear = new FButton("Auswahl löschen");
        clear.setVariant(FButtonVariant.GHOST);
        clear.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                chem.clearSelection();
                syncBreadcrumb(crumb, new ArrayList<FCascadeNode>());
            }
        });
        bar.add(clear);

        FButton open = new FButton("Programmatisch öffnen");
        open.setVariant(FButtonVariant.PRIMARY);
        open.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) { chem.openCascade(); }
        });
        bar.add(open);

        root.add(bar);
        root.add(Box.createVerticalGlue());

        frame.getComponentPane().add(root);
        frame.setVisible(true);
    }

    /** Spiegelt den Kaskadenpfad in die {@link FBreadcrumb}. */
    private static void syncBreadcrumb(FBreadcrumb crumb, List<FCascadeNode> path) {
        List<FBreadcrumbItem> items = new ArrayList<FBreadcrumbItem>();
        items.add(new FBreadcrumbItem("Start"));
        if (path != null) {
            for (int i = 0; i < path.size(); i++) {
                items.add(new FBreadcrumbItem(path.get(i).getLabel()));
            }
        }
        DefaultFBreadcrumbModel m = new DefaultFBreadcrumbModel();
        m.setItems(items);
        crumb.setModel(m);
    }

    // ============================================================ Models

    private static DefaultFCascadeTubeModel buildChemModel() {
        DefaultFCascadeTubeModel m = new DefaultFCascadeTubeModel();

        FCascadeNode säuren = m.addTop("Säuren");
        säuren.withIcon(FIconType.DATABASE).withVolume(1.3)
              .withColor(new Color(0xC8, 0x4A, 0x3A));
        FCascadeNode stark = säuren.addChild("Stark").withVolume(1.2);
        stark.addChild("Salzsäure", "HCl").withDetail("37 %, rauchend");
        stark.addChild("Schwefelsäure", "H2SO4").withDetail("96 %, hygroskopisch").withVolume(1.4);
        stark.addChild("Salpetersäure", "HNO3").withDetail("65 %, oxidierend");
        FCascadeNode schwach = säuren.addChild("Schwach");
        schwach.addChild("Essigsäure", "AcOH").withDetail("Eisessig");
        schwach.addChild("Zitronensäure", "C6H8O7").withDetail("fest");
        schwach.addChild("Kohlensäure", "H2CO3").withDetail("instabil").setEnabled(false);

        FCascadeNode basen = m.addTop("Basen");
        basen.withIcon(FIconType.GEO).withColor(new Color(0x3A, 0x8A, 0xC8));
        basen.addChild("Natronlauge", "NaOH").withDetail("32 %").withVolume(1.3);
        basen.addChild("Kalilauge", "KOH").withDetail("45 %");
        basen.addChild("Ammoniak", "NH3").withDetail("25 %, flüchtig");

        FCascadeNode lösung = m.addTop("Lösungsmittel");
        lösung.withIcon(FIconType.REFRESH).withVolume(1.1);
        FCascadeNode polar = lösung.addChild("Polar");
        polar.addLeaves("Wasser", "Ethanol", "Aceton", "Methanol");
        FCascadeNode unpolar = lösung.addChild("Unpolar");
        unpolar.addLeaves("Hexan", "Toluol", "Dichlormethan");

        FCascadeNode indik = m.addTop("Indikatoren");
        indik.withIcon(FIconType.SEARCH).withVolume(0.8);
        indik.addChild("Phenolphthalein", "pp").withDetail("Umschlag pH 8,2–10");
        indik.addChild("Methylorange", "mo").withDetail("Umschlag pH 3,1–4,4");
        indik.addChild("Bromthymolblau", "btb").withDetail("Umschlag pH 6,0–7,6");

        m.refresh();
        return m;
    }

    // ============================================================ UI-Hilfen

    private static FButton preset(String text, final FCascadeTube target,
                                  final FCascadeTubeStyler styler) {
        FButton b = new FButton(text);
        b.setVariant(FButtonVariant.GHOST);
        b.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                styler.apply(target);
                target.repaint();
            }
        });
        return b;
    }

    private static JPanel row(String text, FCascadeTube tube) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setAlignmentX(0f);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 84));

        p.add(caption(text));
        p.add(Box.createVerticalStrut(6));

        JPanel wrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        wrap.setOpaque(false);
        wrap.setAlignmentX(0f);
        tube.setPreferredSize(new Dimension(340, 40));
        wrap.add(tube);
        p.add(wrap);
        return p;
    }

    private static FLabel title(String text) {
        FTheme t = FTheme.getInstance();
        FLabel l = new FLabel(text);
        l.setAlignmentX(0f);
        l.setFont(t.getFont(FFontRole.HEADING));
        l.setForeground(t.getText());
        return l;
    }

    private static FLabel caption(String text) {
        FTheme t = FTheme.getInstance();
        FLabel l = new FLabel(text);
        l.setAlignmentX(0f);
        l.setFont(t.getFont(FFontRole.CAPTION));
        l.setForeground(FColors.withAlpha(t.getTextMuted(), 0.95f));
        return l;
    }
}
