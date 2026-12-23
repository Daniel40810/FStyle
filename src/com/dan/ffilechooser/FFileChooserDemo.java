package com.dan.ffilechooser;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fcombobox.FComboBox;
import com.dan.fframe.FFrame;
import com.dan.ficons.FIconType;
import com.dan.flabel.FLabel;
import com.dan.fstyle.FFontRole;
import com.dan.fstyle.FTheme;
import com.dan.fstyle.FThemePreset;
import com.dan.ftable.FScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.File;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

/**
 * Demo für {@link FFileChooser} im {@link FFrame}: Öffnen, mehrere öffnen, Speichern, Ordner wählen – jede Wahl
 * steht mit dem Aufruf der Kette im Protokoll darunter. Das Thema lässt sich umschalten; der nächste Dialog
 * erscheint darin. Ordner, Größe und Schalter merkt sich die Demo für ihre Laufzeit.
 *
 * <p>Nicht Teil des Bibliotheks-JARs.</p>
 */
public final class FFileChooserDemo {

    private FFileChooserDemo() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(FFileChooserDemo::build);
    }

    private static void build() {
        FTheme t = FTheme.getInstance();
        FFrame frame = new FFrame("FFileChooser — Dateidialog im F-Style");
        frame.setPreferredFrameSize(new Dimension(1000, 520));
        frame.setLogoType(FIconType.FOLDER);
        frame.setComponentPaneColor(t.getBackground());

        JTextArea log = new JTextArea();
        log.setEditable(false);
        log.setOpaque(false);
        log.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.PLAIN, 13));
        log.setForeground(t.getText());
        log.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        log.setText("Einen Knopf wählen – das Ergebnis steht hier.\n");

        FButton oeffnen = knopf("Öffnen …", FButtonVariant.PRIMARY);
        oeffnen.addActionListener(e -> {
            File f = FFileChooser.open(frame).title("Bild öffnen").filter(FFileFilter.images()).filter("Text", "txt",
                    "md").remember("demo.oeffnen").preview(true).show();
            melden(log, "FFileChooser.open(frame).title(\"Bild öffnen\").filter(FFileFilter.images())\n"
                    + "        .remember(\"demo.oeffnen\").preview(true).show()", f == null ? null : List.of(f));
        });
        FButton mehrere = knopf("Mehrere öffnen …", FButtonVariant.GHOST);
        mehrere.addActionListener(e -> {
            List<File> l = FFileChooser.open(frame).title("Dateien hinzufügen").multiple().remember("demo.mehrere")
                    .showAll();
            melden(log, "FFileChooser.open(frame).title(\"Dateien hinzufügen\").multiple()\n"
                    + "        .remember(\"demo.mehrere\").showAll()", l.isEmpty() ? null : l);
        });
        FButton speichern = knopf("Speichern …", FButtonVariant.GHOST);
        speichern.addActionListener(e -> {
            File f = FFileChooser.save(frame).title("Protokoll als SQL-Skript speichern").fileName("protokoll.sql")
                    .filter("SQL-Skript", "sql").remember("demo.speichern").show();
            melden(log, "FFileChooser.save(frame).title(\"Protokoll als SQL-Skript speichern\")\n"
                    + "        .fileName(\"protokoll.sql\").filter(\"SQL-Skript\", \"sql\").remember(\"demo.speichern\").show()",
                    f == null ? null : List.of(f));
        });
        FButton ordner = knopf("Ordner wählen …", FButtonVariant.GHOST);
        ordner.addActionListener(e -> {
            File f = FFileChooser.directory(frame).title("Zielordner wählen").remember("demo.ordner").show();
            melden(log, "FFileChooser.directory(frame).title(\"Zielordner wählen\").remember(\"demo.ordner\").show()",
                    f == null ? null : List.of(f));
        });

        FComboBox thema = new FComboBox(FThemePreset.values());
        thema.setSelectedItem(t.getCurrentPreset());
        thema.addActionListener(e -> {
            if (thema.getSelectedItem() instanceof FThemePreset p) {
                t.applyPreset(p);
                frame.setComponentPaneColor(t.getBackground());
                log.setForeground(t.getText());
                frame.repaint();
            }
        });
        FLabel themaText = new FLabel("Thema");
        themaText.setFont(t.getFont(FFontRole.LABEL));
        themaText.setForeground(new Color(0xC8, 0xD8, 0xE6));

        thema.setPreferredSize(new Dimension(250, 46));
        JPanel knoepfe = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        knoepfe.setOpaque(false);
        knoepfe.add(oeffnen);
        knoepfe.add(mehrere);
        knoepfe.add(speichern);
        knoepfe.add(ordner);
        JPanel rechts = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        rechts.setOpaque(false);
        rechts.add(themaText);
        rechts.add(thema);
        JPanel zeile = new JPanel(new BorderLayout());
        zeile.setOpaque(false);
        zeile.add(knoepfe, BorderLayout.WEST);
        zeile.add(rechts, BorderLayout.EAST);

        JPanel inhalt = frame.getComponentPane();
        inhalt.setLayout(new BorderLayout(0, 4));
        inhalt.setBorder(BorderFactory.createEmptyBorder(6, 10, 12, 10));
        inhalt.add(zeile, BorderLayout.NORTH);
        inhalt.add(new FScrollPane(log), BorderLayout.CENTER);
        frame.setVisible(true);
    }

    private static FButton knopf(String text, FButtonVariant v) {
        FButton b = new FButton(text);
        b.setVariant(v);
        return b;
    }

    private static void melden(JTextArea log, String aufruf, List<File> ergebnis) {
        StringBuilder s = new StringBuilder(log.getText());
        s.append('\n').append(aufruf).append('\n');
        if (ergebnis == null) {
            s.append("  → abgebrochen\n");
        } else {
            for (File f : ergebnis) {
                s.append("  → ").append(f.getAbsolutePath()).append('\n');
            }
        }
        log.setText(s.toString());
        log.setCaretPosition(log.getDocument().getLength());
    }
}
