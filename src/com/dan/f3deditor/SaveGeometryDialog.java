package com.dan.f3deditor;

import com.dan.fDialog.FDialog;
import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.flabel.FLabel;
import com.dan.foptionpane.FOptionPane;
import com.dan.fstyle.FTheme;
import com.dan.ftextarea.FTextArea;
import com.dan.ftextfield.FTextfield;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

/**
 * Modaler Speichern-Dialog: erfasst Name + Beschreibung, validiert (Name
 * darf nicht leer sein). Fuehrt selbst KEINEN Datenbankzugriff aus - das
 * uebernimmt {@link GeometryPersistenceController} im Aufrufer (siehe
 * {@link FEditorToolbar}), damit diese Klasse unabhaengig von einer
 * DB-Verbindung bleibt.
 * <p>
 * <b>Hinweis:</b> Fensterbasierte Dialoge (JDialog) lassen sich in einer
 * Headless-Sandbox nicht anzeigen/durchklicken - diese Klasse wurde daher
 * nur gegen FStyle.jar kompiliert, nicht interaktiv durchgeklickt. Bitte
 * einmal in NetBeans oeffnen und pruefen, ob Layout/Groesse passen.
 */
public final class SaveGeometryDialog {

    private SaveGeometryDialog() {
    }

    /**
     * Zeigt den Dialog modal an. Liefert {@code {name, description}} bei
     * Bestaetigung, oder {@code null} bei Abbruch.
     */
    public static String[] showDialog(Window owner, String initialName, String initialDescription) {
        FDialog dialog = new FDialog(owner, "Geometrie speichern", true);
        dialog.setPreferredSize(new Dimension(420, 340));

        FTheme theme = FTheme.getInstance();

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));

        FTextfield nameField = new FTextfield("Name");
        nameField.setText(initialName != null ? initialName : "");

        FTextArea descArea = new FTextArea(initialDescription != null ? initialDescription : "");
        descArea.setLineWrap(true);
        descArea.setWrapStyleWord(true);
        JScrollPane descScroll = new JScrollPane(descArea);
        descScroll.setPreferredSize(new Dimension(360, 130));

        FLabel descLabel = new FLabel("Beschreibung:");
        descLabel.setForeground(theme.getText());

        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.fill = GridBagConstraints.BOTH;
        gc.gridx = 0;
        gc.gridy = 0;
        gc.weightx = 1.0;
        form.add(nameField, gc);

        gc.gridy = 1;
        gc.weighty = 0.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        form.add(descLabel, gc);

        gc.gridy = 2;
        gc.weighty = 1.0;
        gc.fill = GridBagConstraints.BOTH;
        form.add(descScroll, gc);

        boolean[] confirmed = {false};

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttonPanel.setOpaque(false);

        FButton cancelButton = new FButton("Abbrechen");
        cancelButton.setVariant(FButtonVariant.GHOST);
        cancelButton.addActionListener(e -> dialog.setVisible(false));

        FButton saveButton = new FButton("Speichern");
        saveButton.setVariant(FButtonVariant.PRIMARY);
        saveButton.addActionListener(e -> {
            if (nameField.getText() == null || nameField.getText().trim().isEmpty()) {
                FOptionPane.showMessageDialog(dialog, "Bitte einen Namen eingeben.",
                        "Name fehlt", FOptionPane.WARNING_MESSAGE);
                return;
            }
            confirmed[0] = true;
            dialog.setVisible(false);
        });

        buttonPanel.add(cancelButton);
        buttonPanel.add(saveButton);

        dialog.getComponentPane().add(form, BorderLayout.CENTER);
        dialog.getComponentPane().add(buttonPanel, BorderLayout.SOUTH);

        dialog.setVisible(true); // modal - blockiert bis setVisible(false)
        dialog.dispose();

        if (!confirmed[0]) {
            return null;
        }
        return new String[]{nameField.getText().trim(), descArea.getText()};
    }
}
