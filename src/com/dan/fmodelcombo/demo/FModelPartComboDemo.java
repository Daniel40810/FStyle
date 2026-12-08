package com.dan.fmodelcombo.demo;

import com.dan.fframe.FFrame;
import com.dan.fmodelcombo.FModelPartComboBox;
import com.dan.fmodelcombo.FPickMode;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

/**
 * FModelPartComboDemo &mdash; zeigt {@link FModelPartComboBox} in einer {@link FFrame}-Demo:
 * ein einziges, aus mehreren benannten Bauteilen bestehendes OBJ-Modell IST hier die Combobox
 * &mdash; kein Popup, kein Dropdown, ein Klick auf ein Bauteil des Modells waehlt es aus.
 *
 * <p>Demos gehoeren laut f-style-swing-Skill NICHT ins Bibliotheks-JAR &mdash; diese Klasse
 * dient nur der Kompilier-Verifikation und als lauffaehiges Beispiel.</p>
 *
 * <p>Ohne einen echten Blender-Export mit mehreren Objekten/Gruppen erzeugt die Demo eine
 * einfache, aus sechs benannten Wuerfel-Bauteilen bestehende Figur ("Kopf", "Koerper",
 * "ArmLinks", "ArmRechts", "BeinLinks", "BeinRechts") als temporaere .obj-Datei mit
 * "o"-Direktiven pro Bauteil &mdash; sobald ein echter Blender-Export mit benannten
 * Objekten/Gruppen vorliegt, einfach {@link FModelPartComboBox#loadModelAsync(String)} mit
 * dessen Pfad aufrufen.</p>
 *
 * @author com.dan
 */
public final class FModelPartComboDemo {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(FModelPartComboDemo::show);
    }

    private static void show() {
        FFrame frame = new FFrame("FModelPartComboBox — 3D-Modell als Combobox");
        frame.setPreferredFrameSize(new Dimension(620, 640));

        JPanel root = frame.getComponentPane();
        root.setLayout(new BorderLayout(14, 14));
        root.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel caption = new JLabel("Auf ein Bauteil der Figur klicken, um es auszuwählen — ziehen dreht, Rad zoomt:");
        caption.setForeground(new Color(0xE8, 0xF2, 0xFF));
        root.add(caption, BorderLayout.NORTH);

        FModelPartComboBox box = new FModelPartComboBox();
        box.setPickMode(FPickMode.OBJECT_GROUP);
        root.add(box, BorderLayout.CENTER);

        JLabel status = new JLabel("Kein Bauteil ausgewählt.");
        status.setForeground(new Color(0xBF, 0xEE, 0xEB));
        status.setFont(status.getFont().deriveFont(Font.BOLD, 14f));
        status.setHorizontalAlignment(JLabel.CENTER);
        root.add(status, BorderLayout.SOUTH);

        box.addActionListener(e -> {
            String part = e.getActionCommand();
            status.setText(part == null ? "Kein Bauteil ausgewählt." : "Ausgewählt: " + part
                    + "  (Index " + box.getSelectedIndex() + " von " + box.getPartCount() + ")");
        });

        try {
            File obj = createFigureObj();
            box.loadModelAsync(obj.getAbsolutePath());
        } catch (IOException ex) {
            status.setText("Platzhalter-OBJ konnte nicht erzeugt werden: " + ex.getMessage());
        }

        frame.setVisible(true);
    }

    /**
     * Erzeugt eine simple, sechs Bauteile umfassende Figur (Kopf/Koerper/Arme/Beine) als
     * temporaere .obj-Datei mit "o"-Direktiven pro Bauteil, damit die Demo auch ohne
     * mitgelieferten Blender-Export sofort etwas Anklickbares hat.
     */
    private static File createFigureObj() throws IOException {
        File dir = new File(System.getProperty("java.io.tmpdir"), "fmodelpartcombo-demo");
        dir.mkdirs();
        File file = new File(dir, "figur.obj");

        StringBuilder sb = new StringBuilder();
        // counters[0] = naechster freier 0-basierter Vertex-Index, counters[1] = naechster freier
        // 0-basierter Normalen-Index &mdash; getrennt, weil "v" und "vn" in OBJ zwei unabhaengige
        // Indexraeume sind (je 1-basiert, aber NICHT gemeinsam durchgezaehlt).
        int[] counters = {0, 0};

        // cx,cy,cz = Mittelpunkt, sx,sy,sz = Kantenlaengen.
        appendBox(sb, "Kopf", 0f, 1.55f, 0f, 0.6f, 0.6f, 0.6f, counters);
        appendBox(sb, "Koerper", 0f, 0.75f, 0f, 0.9f, 1.0f, 0.5f, counters);
        appendBox(sb, "ArmLinks", -0.75f, 0.75f, 0f, 0.35f, 0.95f, 0.35f, counters);
        appendBox(sb, "ArmRechts", 0.75f, 0.75f, 0f, 0.35f, 0.95f, 0.35f, counters);
        appendBox(sb, "BeinLinks", -0.28f, -0.35f, 0f, 0.4f, 1.1f, 0.4f, counters);
        appendBox(sb, "BeinRechts", 0.28f, -0.35f, 0f, 0.4f, 1.1f, 0.4f, counters);

        try (FileWriter w = new FileWriter(file)) {
            w.write(sb.toString());
        }
        return file;
    }

    /**
     * Haengt einen Quader als eigenes benanntes Objekt ("o" + Name) an {@code sb} an. Vertex- und
     * Normalenindizes sind in OBJ zwei getrennte, je 1-basierte Zaehler &mdash; {@code counters[0]}
     * bzw. {@code counters[1]} tragen den fortlaufenden Stand jedes Zaehlers ueber alle bisher
     * angehaengten Quader hinweg mit (ein Quader hat 8 Vertices, aber nur 6 Normalen, die beiden
     * Zaehler laufen also unterschiedlich schnell).
     */
    private static void appendBox(StringBuilder sb, String name,
                                   float cx, float cy, float cz,
                                   float sx, float sy, float sz,
                                   int[] counters) {
        float hx = sx / 2f, hy = sy / 2f, hz = sz / 2f;
        int vBase = counters[0];
        int nBase = counters[1];

        // 8 Eckpunkte des Quaders.
        float[][] v = {
                {cx - hx, cy - hy, cz - hz}, {cx + hx, cy - hy, cz - hz},
                {cx + hx, cy + hy, cz - hz}, {cx - hx, cy + hy, cz - hz},
                {cx - hx, cy - hy, cz + hz}, {cx + hx, cy - hy, cz + hz},
                {cx + hx, cy + hy, cz + hz}, {cx - hx, cy + hy, cz + hz},
        };

        // 6 Facetten-Normalen (eine pro Seite, flach schattiert).
        float[][] n = {
                {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0},
        };

        sb.append("o ").append(name).append('\n');
        for (float[] p : v) {
            sb.append("v ").append(p[0]).append(' ').append(p[1]).append(' ').append(p[2]).append('\n');
        }
        for (float[] nrm : n) {
            sb.append("vn ").append(nrm[0]).append(' ').append(nrm[1]).append(' ').append(nrm[2]).append('\n');
        }

        // Facetten (Vertex/Normal-Indexpaare, 1-basiert, relativ zu den jeweils eigenen Zaehlern).
        int vn0 = vBase + 1, vn1 = vBase + 2, vn2 = vBase + 3, vn3 = vBase + 4;
        int vn4 = vBase + 5, vn5 = vBase + 6, vn6 = vBase + 7, vn7 = vBase + 8;
        int nFront = nBase + 1, nBack = nBase + 2, nLeft = nBase + 3;
        int nRight = nBase + 4, nBottom = nBase + 5, nTop = nBase + 6;

        appendQuad(sb, vn0, vn1, vn2, vn3, nFront);
        appendQuad(sb, vn5, vn4, vn7, vn6, nBack);
        appendQuad(sb, vn4, vn0, vn3, vn7, nLeft);
        appendQuad(sb, vn1, vn5, vn6, vn2, nRight);
        appendQuad(sb, vn4, vn5, vn1, vn0, nBottom);
        appendQuad(sb, vn3, vn2, vn6, vn7, nTop);

        counters[0] = vBase + 8;
        counters[1] = nBase + 6;
    }

    private static void appendQuad(StringBuilder sb, int a, int b, int c, int d, int normalIdx) {
        sb.append("f ")
                .append(a).append("//").append(normalIdx).append(' ')
                .append(b).append("//").append(normalIdx).append(' ')
                .append(c).append("//").append(normalIdx).append(' ')
                .append(d).append("//").append(normalIdx).append('\n');
    }
}
