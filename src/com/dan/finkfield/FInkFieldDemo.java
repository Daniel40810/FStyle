package com.dan.finkfield;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import com.dan.fbutton.FButton;
import com.dan.fframe.FFrame;
import com.dan.flabel.FLabel;

/**
 * Demo fuer {@link FInkField} auf {@link FFrame}.
 *
 * <p>Zeigt alle vier Effekte: Tintenfuellung ab Cursorposition, Caret-Leuchtspur,
 * rotes Aufwallen bei Validierungsfehlern und den in Partikel zerfallenden
 * Platzhalter. Zusaetzlich werden Varianten, ein {@link FInkFieldStyler} und
 * das Abschalten der Animationen demonstriert.</p>
 *
 * <p>Demos gehoeren nicht ins Bibliotheks-JAR.</p>
 *
 * @author com.dan
 */
public final class FInkFieldDemo {

    private FInkFieldDemo() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override public void run() { build(); }
        });
    }

    private static void build() {
        final FFrame frame = new FFrame("FInkField \u2013 Tinte im Glas");
        frame.setPreferredFrameSize(new Dimension(680, 620));
        frame.setComponentPaneColor(new Color(0x0D, 0x12, 0x18));

        JPanel root = new JPanel(new GridBagLayout());
        root.setOpaque(false);
        root.setBorder(BorderFactory.createEmptyBorder(22, 28, 22, 28));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1.0;
        c.insets = new Insets(6, 0, 6, 0);
        int row = 0;

        // --------------------------------------------------- Feld 1: Pflichtfeld
        c.gridy = row++;
        root.add(caption("Pflichtfeld - Fokus laeuft als Tinte ein"), c);

        final FInkField name = new FInkField("Name des Praeparats");
        name.setVariant(FInkFieldVariant.LABORATORY);
        name.setValidator(FInkFieldValidator.all(
                FInkFieldValidator.notEmpty("Pflichtfeld"),
                FInkFieldValidator.minLength(3, "Mindestens 3 Zeichen")));
        c.gridy = row++;
        root.add(name, c);

        // ------------------------------------------------------- Feld 2: E-Mail
        c.gridy = row++;
        root.add(caption("Live-Pruefung - Tinte wallt bei Fehlern rot auf"), c);

        final FInkField mail = new FInkField("E-Mail-Adresse");
        mail.setVariant(FInkFieldVariant.TEAL);
        mail.setValidateOnType(true);
        mail.setValidator(FInkFieldValidator.all(
                FInkFieldValidator.notEmpty("Pflichtfeld"),
                FInkFieldValidator.email()));
        c.gridy = row++;
        root.add(mail, c);

        // ------------------------------------------------- Feld 3: Zahlenbereich
        c.gridy = row++;
        root.add(caption("Zahlenbereich 1-999 - Variante WINE, kraeftiger Zerfall"), c);

        final FInkField dosis = new FInkField("Dosis in mg");
        FInkFieldStyler.critical().apply(dosis);
        dosis.setParticleEnergy(1.8f);
        dosis.setValidator(FInkFieldValidator.intRange(1, 999, "Wert zwischen 1 und 999"));
        c.gridy = row++;
        root.add(dosis, c);

        // ------------------------------------------------------ Feld 4: Styler
        c.gridy = row++;
        root.add(caption("FInkFieldStyler.subtle() - ohne Partikel, traege Tinte"), c);

        final FInkField notiz = new FInkField("Bemerkung (optional)");
        FInkFieldStyler.subtle().apply(notiz);
        c.gridy = row++;
        root.add(notiz, c);

        // ------------------------------------- Feld 5: Animationen abgeschaltet
        c.gridy = row++;
        root.add(caption("FInkFieldStyler.still() - alle Effekte aus"), c);

        final FInkField still = new FInkField("Ohne Animation");
        FInkFieldStyler.still().apply(still);
        still.setAnimated(false);
        c.gridy = row++;
        root.add(still, c);

        // ------------------------------------------------------------- Buttons
        final FInkField[] fields = { name, mail, dosis, notiz, still };

        JPanel buttons = new JPanel();
        buttons.setOpaque(false);
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.X_AXIS));

        FButton check = new FButton("Alle pruefen");
        check.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                boolean allOk = true;
                for (int i = 0; i < fields.length; i++) {
                    allOk &= fields[i].validateInput();
                }
                System.out.println("Formular gueltig: " + allOk);
            }
        });

        FButton flash = new FButton("Serverfehler simulieren");
        flash.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                mail.flashError("Adresse bereits vergeben");
                dosis.flashError("Ausserhalb des Protokolls");
            }
        });

        FButton reset = new FButton("Zuruecksetzen");
        reset.addActionListener(new ActionListener() {
            @Override public void actionPerformed(ActionEvent e) {
                for (int i = 0; i < fields.length; i++) {
                    fields[i].setText("");
                    fields[i].clearError();
                }
                name.requestFocusInWindow();
            }
        });

        buttons.add(check);
        buttons.add(javax.swing.Box.createHorizontalStrut(10));
        buttons.add(flash);
        buttons.add(javax.swing.Box.createHorizontalStrut(10));
        buttons.add(reset);

        c.gridy = row++;
        c.insets = new Insets(18, 0, 6, 0);
        root.add(buttons, c);

        // Fuellzeile, damit alles oben buendig sitzt.
        c.gridy = row;
        c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;
        JPanel filler = new JPanel();
        filler.setOpaque(false);
        root.add(filler, c);

        frame.getComponentPane().add(root);
        frame.setVisible(true);
    }

    private static FLabel caption(String text) {
        FLabel l = new FLabel(text);
        l.setForeground(new Color(0x8F, 0xA8, 0xBC));
        l.setFont(l.getFont().deriveFont(Font.PLAIN, 12f));
        l.accentVisible = false;
        l.hoverEnabled = false;
        l.rippleEnabled = false;
        return l;
    }
}
