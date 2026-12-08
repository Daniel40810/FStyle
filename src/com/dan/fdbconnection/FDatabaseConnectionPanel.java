package com.dan.fdbconnection;

import com.dan.fbutton.FButton;
import com.dan.fcheckbox.FCheckBox;
import com.dan.fcombobox.FComboBox;
import com.dan.fdal.FDbConfig;
import com.dan.fdal.FSqlDialect;
import com.dan.ficons.FIconComponent;
import com.dan.ficons.FIconType;
import com.dan.flabel.FLabel;
import com.dan.fstyle.FTheme;
import com.dan.ftextfield.FPasswordfield;
import com.dan.ftextfield.FTextfield;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import java.util.Vector;

/**
 * Oracle-21c-Login-Panel im F-Stil.
 *
 * <p>Drei getrennte Felder (Host/Port/Service) mit automatisch gebauter
 * JDBC-Thin-URL-Vorschau, Profil-Verwaltung (Properties-Datei + optional
 * Passwort in der Preferences-API) und asynchronem Verbindungstest mit
 * animiertem Status ({@link FValidationIndicator}).</p>
 *
 * <p>Rendert nur aus dem {@link DatabaseConnectionModel} (F-Style-Vertrag:
 * "{@code setModel(...)} ist der primäre Daten-API-Vertrag"). Für die
 * Modal-Nutzung siehe {@link FDbConnectionDialog}.</p>
 */
public class FDatabaseConnectionPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private DatabaseConnectionModel model;
    private final ConnectionProfileManager profileManager;
    private final DatabaseConnectionValidator validator = new DatabaseConnectionValidator();

    private FComboBox profileCombo;
    private FTextfield hostField;
    private FTextfield portField;
    private FTextfield serviceField;
    private FTextfield userField;
    private FPasswordfield passwordField;
    private FTextfield driverField;
    private FCheckBox savePasswordCheck;
    private FLabel urlPreviewLabel;
    private FLabel statusLabel;
    private FValidationIndicator statusIndicator;
    private FButton testButton;
    private FButton saveProfileButton;
    private FButton deleteProfileButton;
    private FIconComponent headerIcon;

    private boolean suppressModelSync = false;

    public FDatabaseConnectionPanel() {
        this(new DefaultDatabaseConnectionModel(), new ConnectionProfileManager());
    }

    public FDatabaseConnectionPanel(DatabaseConnectionModel model, ConnectionProfileManager profileManager) {
        this.profileManager = profileManager;
        setOpaque(false);
        buildUi();
        setModel(model);
        reloadProfileList();
    }

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    public DatabaseConnectionModel getModel() {
        return model;
    }

    public void setModel(DatabaseConnectionModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(this::onModelChanged);
        }
        this.model = model;
        this.model.addPropertyChangeListener(this::onModelChanged);
        syncFieldsFromModel();
    }

    /** Timeout für den Verbindungstest, Default 5000 ms (siehe {@link DatabaseConnectionValidator}). */
    public void setTestTimeoutMs(long timeoutMs) {
        validator.setTimeoutMs(timeoutMs);
    }

    public long getTestTimeoutMs() {
        return validator.getTimeoutMs();
    }

    /** Lädt ein gespeichertes Profil (inkl. Passwort, falls gespeichert) in dieses Panel. */
    public void loadProfile(String name) {
        DatabaseProfile p = profileManager.load(name);
        if (p == null) {
            return;
        }
        p.applyTo(model);
        if (p.isSavePassword()) {
            model.setPassword(profileManager.loadPassword(name));
        }
        syncFieldsFromModel();
        selectProfileInCombo(name);
    }

    /** Baut aus dem aktuellen Model-Zustand eine {@link FDbConfig} (Pool-Defaults, Dialekt ORACLE). */
    public FDbConfig toFDbConfig() {
        return FDbConfig.builder()
                .url(model.buildUrl())
                .user(model.getUser())
                .password(model.getPassword())
                .driverClass(emptyToNull(model.getDriverClass()))
                .dialect(FSqlDialect.ORACLE)
                .build();
    }

    // ------------------------------------------------------------------
    // UI-Aufbau
    // ------------------------------------------------------------------

    private void buildUi() {
        setLayout(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.gridx = 0;
        gc.gridy = 0;

        // --- Kopfzeile: Icon + Titel + Profil-Auswahl -----------------
        headerIcon = new FIconComponent(FIconType.DATABASE);
        headerIcon.setPreferredSize(new Dimension(28, 28));
        headerIcon.setHoverGlowEnabled(false);
        headerIcon.setPressEnabled(false);

        FLabel title = new FLabel("Oracle-Verbindung");
        title.setFont(FTheme.getInstance().getFont(com.dan.fstyle.FFontRole.TITLE));
        title.setHoverEnabled(false);

        gc.gridwidth = 1;
        gc.weightx = 0;
        add(headerIcon, gc);

        gc.gridx = 1;
        gc.gridwidth = 3;
        gc.weightx = 1;
        add(title, gc);
        gc.gridwidth = 1;
        gc.weightx = 0;

        gc.gridy++;
        gc.gridx = 0;
        add(new FLabel("Profil"), gc);
        profileCombo = new FComboBox();
        profileCombo.setEditable(false);
        profileCombo.addActionListener(e -> onProfileSelected());
        gc.gridx = 1;
        gc.gridwidth = 2;
        gc.weightx = 1;
        add(profileCombo, gc);
        gc.gridwidth = 1;
        gc.weightx = 0;

        saveProfileButton = new FButton("Speichern");
        saveProfileButton.addActionListener(e -> onSaveProfile());
        gc.gridx = 3;
        add(saveProfileButton, gc);

        deleteProfileButton = new FButton("Löschen");
        deleteProfileButton.addActionListener(e -> onDeleteProfile());
        gc.gridx = 4;
        add(deleteProfileButton, gc);

        // --- Host / Port / Service -------------------------------------
        gc.gridy++;
        gc.gridx = 0;
        gc.gridwidth = 5;
        gc.weightx = 1;
        JPanel hostRow = buildHostPortServiceRow();
        add(hostRow, gc);
        gc.gridwidth = 1;
        gc.weightx = 0;

        // --- URL-Vorschau ------------------------------------------------
        gc.gridy++;
        gc.gridx = 0;
        add(new FLabel("JDBC-URL"), gc);
        urlPreviewLabel = new FLabel();
        urlPreviewLabel.setHoverEnabled(false);
        urlPreviewLabel.setRippleEnabled(false);
        gc.gridx = 1;
        gc.gridwidth = 4;
        gc.weightx = 1;
        add(urlPreviewLabel, gc);
        gc.gridwidth = 1;
        gc.weightx = 0;

        // --- Benutzer / Passwort ------------------------------------------
        gc.gridy++;
        gc.gridx = 0;
        add(new FLabel("Benutzer"), gc);
        userField = new FTextfield();
        userField.setLabelText("Benutzer");
        bindTextSync(userField, t -> model.setUser(t));
        gc.gridx = 1;
        gc.gridwidth = 4;
        gc.weightx = 1;
        add(userField, gc);
        gc.gridwidth = 1;
        gc.weightx = 0;

        gc.gridy++;
        gc.gridx = 0;
        add(new FLabel("Passwort"), gc);
        passwordField = new FPasswordfield();
        passwordField.setLabelText("Passwort");
        bindTextSync(passwordField, t -> model.setPassword(t));
        gc.gridx = 1;
        gc.gridwidth = 3;
        gc.weightx = 1;
        add(passwordField, gc);
        gc.gridwidth = 1;
        gc.weightx = 0;

        savePasswordCheck = new FCheckBox("Passwort speichern");
        savePasswordCheck.addActionListener(e -> model.setSavePassword(savePasswordCheck.isSelected()));
        gc.gridx = 4;
        add(savePasswordCheck, gc);

        // --- Treiberklasse -------------------------------------------------
        gc.gridy++;
        gc.gridx = 0;
        add(new FLabel("Treiber"), gc);
        driverField = new FTextfield();
        driverField.setLabelText("Treiberklasse");
        bindTextSync(driverField, t -> model.setDriverClass(t));
        gc.gridx = 1;
        gc.gridwidth = 4;
        gc.weightx = 1;
        add(driverField, gc);
        gc.gridwidth = 1;
        gc.weightx = 0;

        // --- Test-Zeile ------------------------------------------------
        gc.gridy++;
        gc.gridx = 0;
        gc.gridwidth = 5;
        gc.weightx = 1;
        add(buildTestRow(), gc);
    }

    private JPanel buildHostPortServiceRow() {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(0, 0, 0, 6);
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridx = 0;
        gc.weightx = 0.5;
        JPanel hostCol = labeled("Host", hostField = new FTextfield());
        hostField.setLabelText("Host");
        bindTextSync(hostField, t -> model.setHost(t));
        row.add(hostCol, gc);

        gc.gridx = 1;
        gc.weightx = 0.2;
        JPanel portCol = labeled("Port", portField = new FTextfield());
        portField.setLabelText("Port");
        bindTextSync(portField, t -> {
            try {
                model.setPort(Integer.parseInt(t.trim()));
            } catch (NumberFormatException ignored) {
                // Zwischenzustand beim Tippen -> ignorieren, letzter gültiger Wert bleibt im Model
            }
        });
        row.add(portCol, gc);

        gc.gridx = 2;
        gc.weightx = 0.5;
        gc.insets = new Insets(0, 0, 0, 0);
        JPanel serviceCol = labeled("Service (SID/PDB)", serviceField = new FTextfield());
        serviceField.setLabelText("Service");
        bindTextSync(serviceField, t -> model.setService(t));
        row.add(serviceCol, gc);

        return row;
    }

    private JPanel labeled(String label, javax.swing.JComponent field) {
        JPanel p = new JPanel(new java.awt.BorderLayout(0, 2));
        p.setOpaque(false);
        FLabel l = new FLabel(label);
        l.setHoverEnabled(false);
        l.setRippleEnabled(false);
        p.add(l, java.awt.BorderLayout.NORTH);
        p.add(field, java.awt.BorderLayout.CENTER);
        return p;
    }

    private JPanel buildTestRow() {
        JPanel row = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);

        testButton = new FButton("Verbindung testen");
        testButton.addActionListener(e -> onTestConnection());
        row.add(testButton);

        statusIndicator = new FValidationIndicator();
        row.add(statusIndicator);

        statusLabel = new FLabel("Noch nicht getestet.");
        statusLabel.setHoverEnabled(false);
        statusLabel.setRippleEnabled(false);
        row.add(statusLabel);

        return row;
    }

    /**
     * Bindet ein Textfeld einweg an einen Model-Setter: bei jeder Änderung wird
     * {@code field.getText()} gelesen und über {@code apply} ins Model geschrieben.
     * {@link #suppressModelSync} verhindert Rück-Schreiben während {@link #syncFieldsFromModel()}.
     */
    private void bindTextSync(javax.swing.text.JTextComponent field, java.util.function.Consumer<String> apply) {
        field.getDocument().addDocumentListener(new DocListener(() -> {
            if (suppressModelSync) {
                return;
            }
            apply.accept(field.getText());
        }));
    }

    // ------------------------------------------------------------------
    // Model <-> UI Synchronisation
    // ------------------------------------------------------------------

    private void onModelChanged(java.beans.PropertyChangeEvent evt) {
        if (DatabaseConnectionModel.PROP_STATE.equals(evt.getPropertyName())) {
            statusIndicator.setState(model.getState());
            updateStatusLabel();
            return;
        }
        if (DatabaseConnectionModel.PROP_LAST_ERROR.equals(evt.getPropertyName())) {
            updateStatusLabel();
            return;
        }
        // Host/Port/Service -> URL-Vorschau aktualisieren
        urlPreviewLabel.setText(model.buildUrl());
    }

    private void syncFieldsFromModel() {
        suppressModelSync = true;
        try {
            hostField.setText(model.getHost());
            portField.setText(String.valueOf(model.getPort()));
            serviceField.setText(model.getService());
            userField.setText(model.getUser());
            passwordField.setText(model.getPassword());
            driverField.setText(model.getDriverClass());
            savePasswordCheck.setSelected(model.isSavePassword());
            urlPreviewLabel.setText(model.buildUrl());
            statusIndicator.setState(model.getState());
            updateStatusLabel();
        } finally {
            suppressModelSync = false;
        }
    }

    private void updateStatusLabel() {
        switch (model.getState()) {
            case TESTING:
                statusLabel.setText("Verbindung wird getestet …");
                break;
            case VALID:
                statusLabel.setText("Verbindung erfolgreich.");
                break;
            case INVALID:
                statusLabel.setText(model.getLastError() != null ? model.getLastError() : "Verbindung fehlgeschlagen.");
                break;
            case IDLE:
            default:
                statusLabel.setText("Noch nicht getestet.");
                break;
        }
    }

    // ------------------------------------------------------------------
    // Aktionen
    // ------------------------------------------------------------------

    private void onTestConnection() {
        model.setState(FConnectionState.TESTING);
        model.setLastError(null);
        String url = model.buildUrl();
        String user = model.getUser();
        String pwd = model.getPassword();
        String driver = model.getDriverClass();

        validator.testConnection(url, user, pwd, driver, result -> {
            if (result.success) {
                model.setState(FConnectionState.VALID);
                model.setLastError(null);
            } else {
                model.setState(FConnectionState.INVALID);
                model.setLastError(result.message);
            }
        });
    }

    private void onSaveProfile() {
        String suggested = model.getProfileName();
        String name = (String) javax.swing.JOptionPane.showInputDialog(this,
                "Profilname:", "Profil speichern",
                javax.swing.JOptionPane.PLAIN_MESSAGE, null, null,
                suggested != null ? suggested : "");
        if (name == null || name.trim().isEmpty()) {
            return;
        }
        name = name.trim();
        DatabaseProfile profile = DatabaseProfile.fromModel(name, model);
        profileManager.save(profile, model.isSavePassword() ? model.getPassword() : null);
        model.setProfileName(name);
        reloadProfileList();
        selectProfileInCombo(name);
    }

    private void onDeleteProfile() {
        Object sel = profileCombo.getSelectedItem();
        if (sel == null || sel.toString().trim().isEmpty()) {
            return;
        }
        String name = sel.toString();
        int confirm = javax.swing.JOptionPane.showConfirmDialog(this,
                "Profil \"" + name + "\" wirklich löschen?", "Profil löschen",
                javax.swing.JOptionPane.YES_NO_OPTION);
        if (confirm == javax.swing.JOptionPane.YES_OPTION) {
            profileManager.delete(name);
            reloadProfileList();
        }
    }

    private void onProfileSelected() {
        Object sel = profileCombo.getSelectedItem();
        if (sel == null) {
            return;
        }
        String name = sel.toString();
        if (name.trim().isEmpty()) {
            return;
        }
        if (name.equals(model.getProfileName())) {
            return;
        }
        loadProfile(name);
    }

    private void reloadProfileList() {
        List<String> names = profileManager.listProfiles();
        Vector<String> items = new Vector<>();
        items.add(""); // " -- Neue Verbindung -- " Platzhalter
        items.addAll(names);
        profileCombo.setModel(new javax.swing.DefaultComboBoxModel<>(items));
        selectProfileInCombo(model.getProfileName());
    }

    private void selectProfileInCombo(String name) {
        if (name == null) {
            name = "";
        }
        profileCombo.setSelectedItem(name);
    }

    private static String emptyToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s;
    }

    /** Minimaler DocumentListener-Adapter für "irgendetwas hat sich geändert". */
    private static final class DocListener implements javax.swing.event.DocumentListener {
        private final Runnable onChange;

        DocListener(Runnable onChange) {
            this.onChange = onChange;
        }

        @Override
        public void insertUpdate(javax.swing.event.DocumentEvent e) {
            SwingUtilities.invokeLater(onChange);
        }

        @Override
        public void removeUpdate(javax.swing.event.DocumentEvent e) {
            SwingUtilities.invokeLater(onChange);
        }

        @Override
        public void changedUpdate(javax.swing.event.DocumentEvent e) {
            SwingUtilities.invokeLater(onChange);
        }
    }
}
