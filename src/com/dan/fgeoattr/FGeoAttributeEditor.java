package com.dan.fgeoattr;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fgeochart.FGeoFeature;
import com.dan.flabel.FLabel;
import com.dan.foptionpane.FOptionPane;
import com.dan.fstyle.FColors;
import com.dan.fstyle.FTheme;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Editor für die Attribute eines {@code FGeoFeature} — als eingebettetes
 * Panel oder als modaler Dialog ({@link #showModal}) nutzbar, mit
 * optionaler ColorAdmin-Anbindung für die Feature-Färbung.
 *
 * <p>{@code FGeoFeature} ist unveränderlich; der Editor arbeitet daher auf
 * einem Edit-Puffer im Modell und liefert beim Speichern über
 * {@link FGeoAttributeEditorListener#featureSaved} ein <em>neues</em>
 * Feature, das der Aufrufer im Layer austauscht.
 */
public class FGeoAttributeEditor extends JPanel implements FTheme.ThemeListener {

    private FGeoAttributeModel model;
    private final PropertyChangeListener modelListener = evt -> refreshDirtyState();

    private FColorAdminBinding colorBinding;
    private FColorAdminBinding.ColorOption assignedColor;
    private List<FColorAdminBinding.ColorOption> colorOptions = new ArrayList<>();

    private final JPanel fieldsPanel = new JPanel();
    private final JPanel colorPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
    private final FLabel titleLabel = new FLabel("Feature-Attribute");
    private final FLabel statusLabel = new FLabel(" ");
    private final FButton saveButton = new FButton("Speichern");
    private final FButton cancelButton = new FButton("Verwerfen");

    private final Map<String, JTextField> editors = new LinkedHashMap<>();
    private final Map<String, FLabel> errorLabels = new LinkedHashMap<>();

    private boolean readOnly;
    private boolean showColorSection = true;

    private final List<FGeoAttributeEditorListener> listeners = new CopyOnWriteArrayList<>();

    public FGeoAttributeEditor() {
        super(new BorderLayout(6, 6));
        setOpaque(true);
        setBorder(new EmptyBorder(10, 10, 10, 10));
        setPreferredSize(new Dimension(420, 380));

        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 15f));

        fieldsPanel.setLayout(new BoxLayout(fieldsPanel, BoxLayout.Y_AXIS));
        fieldsPanel.setOpaque(false);
        JScrollPane scroll = new JScrollPane(fieldsPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(12);

        colorPanel.setOpaque(false);

        saveButton.setVariant(FButtonVariant.SUCCESS);
        saveButton.addActionListener(e -> save());
        cancelButton.setVariant(FButtonVariant.GHOST);
        cancelButton.addActionListener(e -> cancel());

        JPanel footer = new JPanel(new BorderLayout(6, 0));
        footer.setOpaque(false);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(saveButton);
        footer.add(statusLabel, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);

        JPanel south = new JPanel(new BorderLayout(0, 4));
        south.setOpaque(false);
        south.add(colorPanel, BorderLayout.NORTH);
        south.add(footer, BorderLayout.SOUTH);

        add(titleLabel, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);

        applyTheme(FTheme.getInstance());
    }

    @Override
    public void addNotify() {
        super.addNotify();
        FTheme.getInstance().addThemeListener(this);
    }

    @Override
    public void removeNotify() {
        FTheme.getInstance().removeThemeListener(this);
        super.removeNotify();
    }

    @Override
    public void themeChanged(FTheme theme) {
        applyTheme(theme);
        rebuildFields();
        repaint();
    }

    private void applyTheme(FTheme t) {
        setBackground(t.getSurface());
        fieldsPanel.setBackground(t.getSurface());
    }

    // -- Modell ---------------------------------------------------------------

    public FGeoAttributeModel getModel() {
        return model;
    }

    public void setModel(FGeoAttributeModel model) {
        if (this.model != null) {
            this.model.removePropertyChangeListener(modelListener);
        }
        this.model = model;
        if (model != null) {
            model.addPropertyChangeListener(modelListener);
            FGeoFeature f = model.getFeature();
            titleLabel.setText(f.getName() == null || f.getName().isEmpty()
                    ? "Feature #" + f.getId() : f.getName());
        }
        rebuildFields();
        refreshColorSection();
    }

    /** Verbindet den Editor mit ColorAdmin; null entfernt die Farbsektion. */
    public void setColorAdminBinding(FColorAdminBinding binding) {
        this.colorBinding = binding;
        refreshColorSection();
    }

    public FColorAdminBinding getColorAdminBinding() {
        return colorBinding;
    }

    /** Aktuell zugeordnete ColorAdmin-Farbe (null wenn keine/keine Anbindung). */
    public FColorAdminBinding.ColorOption getAssignedColor() {
        return assignedColor;
    }

    // -- Aufbau ----------------------------------------------------------------

    private void rebuildFields() {
        fieldsPanel.removeAll();
        editors.clear();
        errorLabels.clear();
        if (model != null) {
            for (FAttributeField field : model.getFields()) {
                fieldsPanel.add(buildFieldRow(field));
            }
        }
        fieldsPanel.revalidate();
        fieldsPanel.repaint();
        refreshDirtyState();
    }

    private JComponent buildFieldRow(FAttributeField field) {
        FTheme t = FTheme.getInstance();
        JPanel row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 2, 4, 2));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));

        FLabel label = new FLabel(field.getDisplayName() + (field.isRequired() ? " *" : ""));
        label.setPreferredSize(new Dimension(130, 24));
        label.setToolTipText(field.getName() + " — " + field.getType().getLabel());

        JTextField editor = new JTextField(model.getValue(field.getName()));
        editor.setEnabled(field.isEditable() && !readOnly);
        editor.setBackground(t.getBackground());
        editor.setForeground(t.getText());
        editor.setCaretColor(t.getPrimary());
        editor.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FColors.withAlpha(t.getGlassRim(), 120)),
                new EmptyBorder(2, 5, 2, 5)));

        FLabel errorLabel = new FLabel(" ");
        errorLabel.setFont(errorLabel.getFont().deriveFont(Font.PLAIN, 10f));
        errorLabel.setForeground(t.getAccent());
        errorLabel.setPreferredSize(new Dimension(120, 14));

        editor.getDocument().addDocumentListener(new DocumentListener() {
            private void update() {
                model.setValue(field.getName(), editor.getText());
                String err = field.validate(editor.getText());
                errorLabel.setText(err == null ? " " : err);
                editor.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(err == null
                                ? FColors.withAlpha(FTheme.getInstance().getGlassRim(), 120)
                                : FTheme.getInstance().getAccent()),
                        new EmptyBorder(2, 5, 2, 5)));
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                update();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                update();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                update();
            }
        });

        editors.put(field.getName(), editor);
        errorLabels.put(field.getName(), errorLabel);

        JPanel center = new JPanel(new BorderLayout(0, 1));
        center.setOpaque(false);
        center.add(editor, BorderLayout.CENTER);
        center.add(errorLabel, BorderLayout.SOUTH);

        row.add(label, BorderLayout.WEST);
        row.add(center, BorderLayout.CENTER);
        return row;
    }

    private void refreshColorSection() {
        colorPanel.removeAll();
        if (colorBinding == null || !showColorSection || model == null) {
            colorPanel.setVisible(false);
            colorPanel.revalidate();
            colorPanel.repaint();
            return;
        }
        colorPanel.setVisible(true);
        colorOptions = colorBinding.availableColors();
        assignedColor = colorBinding.findAssignedColor(model.getLayerName(),
                String.valueOf(model.getFeature().getId()));

        colorPanel.add(new FLabel("Farbe:"));
        for (final FColorAdminBinding.ColorOption option : colorOptions) {
            colorPanel.add(buildSwatch(option));
        }
        colorPanel.revalidate();
        colorPanel.repaint();
    }

    private JComponent buildSwatch(final FColorAdminBinding.ColorOption option) {
        JComponent swatch = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(option.getColor());
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
                boolean isAssigned = assignedColor != null && assignedColor.getColorId() == option.getColorId();
                g2.setColor(isAssigned ? FTheme.getInstance().getPrimary()
                        : FColors.withAlpha(FTheme.getInstance().getGlassRim(), 150));
                g2.setStroke(new java.awt.BasicStroke(isAssigned ? 2.4f : 1.2f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 8, 8);
                g2.dispose();
            }
        };
        swatch.setPreferredSize(new Dimension(26, 22));
        swatch.setToolTipText(option.getName());
        if (!readOnly) {
            swatch.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    assignColor(option);
                }
            });
        }
        return swatch;
    }

    // -- Aktionen -------------------------------------------------------------

    /** Ordnet dem Feature eine Farbe zu und schreibt sie über die Anbindung fort. */
    public void assignColor(FColorAdminBinding.ColorOption option) {
        if (colorBinding == null || model == null || option == null) {
            return;
        }
        colorBinding.assignColor(model.getLayerName(),
                String.valueOf(model.getFeature().getId()), option.getColorId());
        assignedColor = option;
        colorPanel.repaint();
        setStatus("Farbe \"" + option.getName() + "\" zugeordnet", false);
        for (FGeoAttributeEditorListener l : listeners) {
            l.colorAssigned(model.getFeature(), option);
        }
    }

    /**
     * Validiert und speichert. Bei Fehlern bleiben die Eingaben stehen,
     * die betroffenen Felder werden markiert.
     *
     * @return true wenn gespeichert wurde
     */
    public boolean save() {
        if (model == null || readOnly) {
            return false;
        }
        Map<String, String> errors = model.validate();
        if (!errors.isEmpty()) {
            for (Map.Entry<String, String> e : errors.entrySet()) {
                FLabel lbl = errorLabels.get(e.getKey());
                if (lbl != null) {
                    lbl.setText(e.getValue());
                }
            }
            setStatus(errors.size() + " Feld(er) ungültig", true);
            for (FGeoAttributeEditorListener l : listeners) {
                l.validationFailed(errors);
            }
            return false;
        }
        FGeoFeature original = model.getFeature();
        FGeoFeature updated = model.buildUpdatedFeature();
        if (model instanceof DefaultFGeoAttributeModel) {
            ((DefaultFGeoAttributeModel) model).commit();
        }
        setStatus("Gespeichert", false);
        refreshDirtyState();
        for (FGeoAttributeEditorListener l : listeners) {
            l.featureSaved(original, updated);
        }
        return true;
    }

    /** Verwirft alle Änderungen und stellt die Originalwerte in den Editoren wieder her. */
    public void cancel() {
        if (model == null) {
            return;
        }
        model.revert();
        for (Map.Entry<String, JTextField> e : editors.entrySet()) {
            e.getValue().setText(model.getValue(e.getKey()));
        }
        for (FLabel lbl : errorLabels.values()) {
            lbl.setText(" ");
        }
        setStatus("Änderungen verworfen", false);
        for (FGeoAttributeEditorListener l : listeners) {
            l.editCancelled(model.getFeature());
        }
    }

    private void refreshDirtyState() {
        boolean dirty = model != null && model.isDirty();
        saveButton.setEnabled(dirty && !readOnly);
        cancelButton.setEnabled(dirty && !readOnly);
    }

    private void setStatus(String text, boolean error) {
        statusLabel.setText(text);
        statusLabel.setForeground(error ? FTheme.getInstance().getAccent() : FTheme.getInstance().getTextMuted());
    }

    // -- Bean-Properties -------------------------------------------------------

    public boolean isReadOnly() {
        return readOnly;
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
        rebuildFields();
        refreshColorSection();
    }

    public boolean isShowColorSection() {
        return showColorSection;
    }

    public void setShowColorSection(boolean v) {
        this.showColorSection = v;
        refreshColorSection();
    }

    public String getTitle() {
        return titleLabel.getText();
    }

    public void setTitle(String title) {
        titleLabel.setText(title);
    }

    // -- Listener ---------------------------------------------------------------

    public void addAttributeEditorListener(FGeoAttributeEditorListener l) {
        listeners.add(l);
    }

    public void removeAttributeEditorListener(FGeoAttributeEditorListener l) {
        listeners.remove(l);
    }

    // -- Modaler Betrieb ----------------------------------------------------------

    /**
     * Zeigt den Editor als modalen Dialog im F-Style (über {@code FOptionPane}).
     * "OK" löst {@link #save()} aus; schlägt die Validierung fehl, gilt der
     * Dialog als nicht bestätigt.
     *
     * @return true wenn bestätigt und erfolgreich gespeichert
     */
    public static boolean showModal(Component parent, FGeoAttributeEditor editor, String title) {
        int result = FOptionPane.showConfirmDialog(parent, editor, title, FOptionPane.OK_CANCEL_OPTION);
        if (result == FOptionPane.OK_OPTION) {
            return editor.save();
        }
        editor.cancel();
        return false;
    }

    /** Kurzform: baut Modell + Editor für ein Feature und zeigt ihn modal. */
    public static boolean showModal(Component parent, FGeoFeature feature, String layerName,
                                     List<FAttributeField> fields, FColorAdminBinding binding) {
        DefaultFGeoAttributeModel m = new DefaultFGeoAttributeModel(feature, layerName);
        if (fields == null || fields.isEmpty()) {
            m.deriveFieldsFromFeature();
        } else {
            m.addFields(fields);
        }
        FGeoAttributeEditor editor = new FGeoAttributeEditor();
        editor.setModel(m);
        editor.setColorAdminBinding(binding);
        return showModal(parent, editor, "Attribute bearbeiten");
    }

    /** Test-Hook: setzt einen Feldwert über denselben Pfad wie eine echte Tastatureingabe. */
    public void editForTest(String attributeName, String value) {
        JTextField editor = editors.get(attributeName);
        if (editor != null) {
            editor.setText(value);
        } else if (model != null) {
            model.setValue(attributeName, value);
        }
    }

    /** Test-Hook: liefert die aktuell angezeigte Fehlermeldung eines Feldes (leer = keine). */
    public String errorTextForTest(String attributeName) {
        FLabel lbl = errorLabels.get(attributeName);
        return lbl == null ? "" : lbl.getText().trim();
    }

    /** Test-Hook: verfügbare Farboptionen, wie sie als Swatches gezeigt werden. */
    public List<FColorAdminBinding.ColorOption> colorOptionsForTest() {
        return new ArrayList<>(colorOptions);
    }
}
