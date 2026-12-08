package com.dan.f3deditor;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fdal.spatial.Point3D;
import com.dan.flabel.FLabel;
import com.dan.fspinner.FSpinner;
import com.dan.fstyle.FTheme;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.SpinnerNumberModel;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.beans.PropertyChangeListener;

/**
 * Punkt-Eingabe fuer den F3DEditor: je ein {@link FSpinner} fuer X/Y/Z
 * (Hybrid Textfield+Spinner - Wert direkt eintippbar ODER per Pfeiltasten
 * nudgen, entspricht der gewaehlten Variante gegenueber separaten
 * F-Buttons +X/-X). "Punkt hinzufuegen" liest die drei Spinner-Werte und
 * schreibt sie ins {@link F3DEditorModel}.
 */
public class FPointInputPanel extends JPanel {

    private F3DEditorModel model;
    private final FSpinner xSpinner;
    private final FSpinner ySpinner;
    private final FSpinner zSpinner;
    private final FLabel countLabel;
    private final PropertyChangeListener onVerticesChanged;

    /**
     * Public no-arg Konstruktor fuer NetBeans-GUI-Builder/Palette (siehe
     * f-style-swing-Skill Abschnitt 3). Erzeugt intern ein leeres
     * {@link DefaultF3DEditorModel}; per {@link #setModel} kann spaeter das
     * Model des zugehoerigen {@link F3DEditor} gesetzt werden.
     */
    public FPointInputPanel() {
        this(new DefaultF3DEditorModel());
    }

    public FPointInputPanel(F3DEditorModel model) {
        if (model == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }

        FTheme theme = FTheme.getInstance();
        setOpaque(true);
        setBackground(theme.getSurface());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        setLayout(new GridBagLayout());

        xSpinner = new FSpinner(new SpinnerNumberModel(0.0, -100000.0, 100000.0, 0.5));
        ySpinner = new FSpinner(new SpinnerNumberModel(0.0, -100000.0, 100000.0, 0.5));
        zSpinner = new FSpinner(new SpinnerNumberModel(0.0, -100000.0, 100000.0, 0.5));

        FButton addButton = new FButton("Punkt hinzufuegen");
        addButton.setVariant(FButtonVariant.PRIMARY);
        addButton.addActionListener(e -> addPointFromSpinners());

        FButton removeLastButton = new FButton("Letzten Punkt loeschen");
        removeLastButton.setVariant(FButtonVariant.DANGER);
        removeLastButton.addActionListener(e -> removeLastVertex());

        countLabel = new FLabel("Punkte: 0");
        countLabel.setForeground(theme.getTextMuted());
        onVerticesChanged = evt -> countLabel.setText(formatCount());

        layoutComponents(theme, addButton, removeLastButton);

        setModel(model);
    }

    /** Wechselt das Model (z.B. um dieses Panel an einen anderen F3DEditor zu binden) - siehe f-style-swing-Skill Abschnitt 2.1. */
    public void setModel(F3DEditorModel newModel) {
        if (newModel == null) {
            throw new IllegalArgumentException("model darf nicht null sein");
        }
        if (newModel == this.model) {
            return;
        }
        if (this.model != null) {
            this.model.removePropertyChangeListener(onVerticesChanged);
        }
        this.model = newModel;
        this.model.addPropertyChangeListener(onVerticesChanged);
        countLabel.setText(formatCount());
    }

    public F3DEditorModel getModel() {
        return model;
    }

    private void layoutComponents(FTheme theme, FButton addButton, FButton removeLastButton) {
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.fill = GridBagConstraints.HORIZONTAL;

        gc.gridx = 0;
        gc.gridy = 0;
        add(themedLabel("X:", theme), gc);
        gc.gridx = 1;
        gc.weightx = 1.0;
        add(xSpinner, gc);

        gc.gridx = 0;
        gc.gridy = 1;
        gc.weightx = 0.0;
        add(themedLabel("Y:", theme), gc);
        gc.gridx = 1;
        gc.weightx = 1.0;
        add(ySpinner, gc);

        gc.gridx = 0;
        gc.gridy = 2;
        gc.weightx = 0.0;
        add(themedLabel("Z:", theme), gc);
        gc.gridx = 1;
        gc.weightx = 1.0;
        add(zSpinner, gc);

        gc.gridx = 0;
        gc.gridy = 3;
        gc.gridwidth = 2;
        add(addButton, gc);

        gc.gridy = 4;
        add(removeLastButton, gc);

        gc.gridy = 5;
        add(countLabel, gc);
    }

    private FLabel themedLabel(String text, FTheme theme) {
        FLabel label = new FLabel(text);
        label.setForeground(theme.getText());
        return label;
    }

    private void addPointFromSpinners() {
        double x = ((Number) xSpinner.getValue()).doubleValue();
        double y = ((Number) ySpinner.getValue()).doubleValue();
        double z = ((Number) zSpinner.getValue()).doubleValue();
        model.addVertex(new Point3D(x, y, z));
    }

    private void removeLastVertex() {
        model.removeLastVertex();
    }

    private String formatCount() {
        return "Punkte: " + model.getVertexCount();
    }

    /** Aktueller Z-Wert - dient dem F3DEditor als Ziel-Ebene fuer Rechtsklick-Platzierung. */
    public double getZValue() {
        return ((Number) zSpinner.getValue()).doubleValue();
    }
}
