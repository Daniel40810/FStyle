package com.dan.fdbconnection;

import com.dan.fDialog.FDialog;
import com.dan.fbutton.FButton;
import com.dan.fdal.FDbConfig;
import com.dan.ficons.FIconType;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import javax.swing.JPanel;

/**
 * Modaler Oracle-Verbindungs-Dialog auf Basis von {@link FDialog}.
 *
 * <p>Kapselt ein {@link FDatabaseConnectionPanel} und liefert nach dem
 * Schließen ein {@link Result} (OK/CANCEL). Bei OK ist {@link #toFDbConfig()}
 * bzw. {@link #getModel()} des Panels ausgefüllt.</p>
 *
 * <pre>{@code
 * FDbConnectionDialog dlg = new FDbConnectionDialog(parent);
 * if (dlg.showDialog() == FDbConnectionDialog.Result.OK) {
 *     FDbConfig cfg = dlg.toFDbConfig();
 *     FDatabaseManager db = new FDatabaseManager(cfg);
 * }
 * }</pre>
 */
public class FDbConnectionDialog extends FDialog {

    private static final long serialVersionUID = 1L;

    /** Ergebnis des Dialogs. */
    public enum Result {
        OK, CANCEL
    }

    private final FDatabaseConnectionPanel panel;
    private Result result = Result.CANCEL;

    public FDbConnectionDialog(Window owner) {
        this(owner, "Oracle-Verbindung", new DefaultDatabaseConnectionModel(), new ConnectionProfileManager());
    }

    public FDbConnectionDialog(Window owner, String title, DatabaseConnectionModel model,
                                ConnectionProfileManager profileManager) {
        super(owner, title, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        setLogoType(FIconType.DATABASE);
        this.panel = new FDatabaseConnectionPanel(model, profileManager);
        buildContent();
        setPreferredSize(new java.awt.Dimension(560, 430));
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildContent() {
        JPanel root = getComponentPane();
        root.setLayout(new BorderLayout(0, 10));
        root.add(panel, BorderLayout.CENTER);

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonRow.setOpaque(false);

        FButton cancelButton = new FButton("Abbrechen");
        cancelButton.addActionListener(e -> {
            result = Result.CANCEL;
            setVisible(false);
        });

        FButton okButton = new FButton("OK");
        okButton.addActionListener(e -> {
            result = Result.OK;
            setVisible(false);
        });

        buttonRow.add(cancelButton);
        buttonRow.add(okButton);
        root.add(buttonRow, BorderLayout.SOUTH);
    }

    /** Zeigt den Dialog modal an und liefert das Ergebnis, sobald er geschlossen wird. */
    public Result showDialog() {
        setVisible(true); // blockiert (APPLICATION_MODAL), bis OK/Abbrechen/Schließen
        return result;
    }

    public FDatabaseConnectionPanel getPanel() {
        return panel;
    }

    public DatabaseConnectionModel getModel() {
        return panel.getModel();
    }

    public FDbConfig toFDbConfig() {
        return panel.toFDbConfig();
    }
}
