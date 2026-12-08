package com.dan.f3deditor;

import com.dan.fbutton.FButton;
import com.dan.fbutton.FButtonVariant;
import com.dan.fcombobox.FComboBox;
import com.dan.fdal.spatial.GeometryDAOException;
import com.dan.fdal.spatial.GeometryDTO;
import com.dan.flabel.FLabel;
import com.dan.foptionpane.FOptionPane;
import com.dan.fstyle.FTheme;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.FlowLayout;
import java.awt.Window;
import java.beans.PropertyChangeListener;

/**
 * Toolbar oberhalb des {@link F3DEditor}: Mesh neu generieren, Darstellungs-
 * modus umschalten, Ansicht zuruecksetzen, Live-Zaehler fuer Punkte und
 * Dreiecke - sowie optional (wenn ein {@link GeometryPersistenceController}
 * uebergeben wird) Speichern/Laden gegen Oracle.
 * <p>
 * Speichern/Laden sind bewusst OPTIONAL (controller darf null sein), damit
 * die Toolbar auch ohne DB-Verbindung nutzbar bleibt (z.B. in Tests/Demos
 * ohne Oracle-Zugriff wie in den Phase-2/3-Smoke-Tests).
 * <p>
 * Jeder Button-Handler laeuft ueber {@link #runSafely}: unerwartete
 * RuntimeExceptions (nicht nur die erwarteten GeometryDAOException-Faelle)
 * enden als FOptionPane-Fehlermeldung statt als stille Stacktrace-Ausgabe
 * auf dem EDT.
 */
public class FEditorToolbar extends JPanel {

    /** Ab dieser Punktzahl wird vor "Mesh regenerieren" eine Bestaetigung eingeholt (Delaunay ist O(n^2)-artig, siehe DelaunayMeshGenerator-Doku). */
    private static final int LARGE_POINTSET_WARNING_THRESHOLD = 800;

    private final F3DEditor editor;
    private final GeometryPersistenceController controller;
    private final FLabel statsLabel;

    public FEditorToolbar(F3DEditor editor) {
        this(editor, null);
    }

    public FEditorToolbar(F3DEditor editor, GeometryPersistenceController controller) {
        if (editor == null) {
            throw new IllegalArgumentException("editor darf nicht null sein");
        }
        this.editor = editor;
        this.controller = controller;

        FTheme theme = FTheme.getInstance();
        setOpaque(true);
        setBackground(theme.getSurface());
        setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        setLayout(new FlowLayout(FlowLayout.LEFT, 10, 4));

        FButton regenerateButton = new FButton("Mesh regenerieren");
        regenerateButton.setVariant(FButtonVariant.PRIMARY);
        regenerateButton.addActionListener(e -> runSafely(this::onRegenerateClicked, "Mesh regenerieren"));
        add(regenerateButton);

        FButton resetViewButton = new FButton("Ansicht zuruecksetzen");
        resetViewButton.setVariant(FButtonVariant.GHOST);
        resetViewButton.addActionListener(e -> editor.resetView());
        add(resetViewButton);

        FComboBox renderModeBox = new FComboBox(F3DRenderMode.values());
        renderModeBox.setSelectedItem(editor.getRenderMode());
        renderModeBox.addActionListener(e -> {
            Object selected = renderModeBox.getSelectedItem();
            if (selected instanceof F3DRenderMode) {
                editor.setRenderMode((F3DRenderMode) selected);
            }
        });
        add(renderModeBox);

        if (controller != null) {
            FButton saveButton = new FButton("Speichern");
            saveButton.setVariant(FButtonVariant.SUCCESS);
            saveButton.addActionListener(e -> runSafely(this::onSaveClicked, "Speichern"));
            add(saveButton);

            FButton loadButton = new FButton("Laden");
            loadButton.setVariant(FButtonVariant.GHOST);
            loadButton.addActionListener(e -> runSafely(this::onLoadClicked, "Laden"));
            add(loadButton);

            FButton newButton = new FButton("Neu");
            newButton.setVariant(FButtonVariant.GHOST);
            newButton.addActionListener(e -> runSafely(this::onNewClicked, "Neu"));
            add(newButton);
        }

        statsLabel = new FLabel(formatStats());
        statsLabel.setForeground(theme.getTextMuted());
        add(statsLabel);

        PropertyChangeListener onModelChanged = evt -> statsLabel.setText(formatStats());
        editor.getModel().addPropertyChangeListener(onModelChanged);
    }

    /** Letzte Sicherheitsnetz um jeden Button-Handler: unerwartete Fehler landen als Meldung, nicht als stiller EDT-Stacktrace. */
    private void runSafely(Runnable action, String actionLabel) {
        try {
            action.run();
        } catch (GeometryDAOException ex) {
            FOptionPane.showMessageDialog(this, "Datenbankfehler bei \"" + actionLabel + "\":\n" + ErrorMessages.format(ex),
                    "Datenbankfehler", FOptionPane.ERROR_MESSAGE);
        } catch (RuntimeException ex) {
            FOptionPane.showMessageDialog(this, "Unerwarteter Fehler bei \"" + actionLabel + "\":\n" + ErrorMessages.format(ex),
                    "Fehler", FOptionPane.ERROR_MESSAGE);
        }
    }

    private void onRegenerateClicked() {
        int vertexCount = editor.getModel().getVertexCount();
        if (vertexCount >= LARGE_POINTSET_WARNING_THRESHOLD) {
            int confirm = FOptionPane.showConfirmDialog(this,
                    "Große Punktmenge (" + vertexCount + " Punkte) - die Triangulation kann je nach Verteilung\n"
                            + "einige hundert Millisekunden bis wenige Sekunden dauern. Fortfahren?",
                    "Große Punktmenge", FOptionPane.YES_NO_OPTION, FOptionPane.QUESTION_MESSAGE);
            if (confirm != FOptionPane.YES_OPTION) {
                return;
            }
        }
        editor.regenerateMesh();

        int triangleCount = editor.getModel().getMesh() != null ? editor.getModel().getMesh().getTriangleCount() : 0;
        if (vertexCount >= 4 && triangleCount == 0) {
            FOptionPane.showMessageDialog(this,
                    "Kein Mesh erzeugt, obwohl " + vertexCount + " Punkte vorhanden sind.\n"
                            + "Wahrscheinlichste Ursache: die Punkte liegen (nahezu) in einer Ebene -\n"
                            + "3D-Delaunay braucht echtes Volumen (siehe DelaunayMeshGenerator-Doku).\n"
                            + "Abhilfe: mindestens einen Punkt mit abweichendem Z-Wert hinzufuegen.",
                    "Kein Mesh erzeugt", FOptionPane.WARNING_MESSAGE);
        }
    }

    private void onSaveClicked() {
        if (editor.getModel().getVertexCount() == 0) {
            FOptionPane.showMessageDialog(this, "Mindestens ein Punkt erforderlich, um zu speichern.",
                    "Speichern nicht moeglich", FOptionPane.WARNING_MESSAGE);
            return;
        }

        Window owner = SwingUtilities.getWindowAncestor(this);
        String[] input = SaveGeometryDialog.showDialog(owner, controller.getCurrentName(), controller.getCurrentDescription());
        if (input == null) {
            return; // abgebrochen
        }

        boolean isUpdate = controller.getCurrentGid() != null;
        if (isUpdate) {
            int confirm = FOptionPane.showConfirmDialog(this,
                    "Bestehende Geometrie \"" + controller.getCurrentName() + "\" (gid=" + controller.getCurrentGid() + ") ueberschreiben?",
                    "Ueberschreiben bestaetigen", FOptionPane.YES_NO_OPTION, FOptionPane.WARNING_MESSAGE);
            if (confirm != FOptionPane.YES_OPTION) {
                return;
            }
        }

        long gid = controller.save(input[0], input[1], editor.getModel().getVertices(), editor.getModel().getMesh());
        FOptionPane.showMessageDialog(this,
                "Geometrie \"" + input[0] + "\" " + (isUpdate ? "aktualisiert" : "gespeichert") + " (gid=" + gid + ").",
                "Gespeichert", FOptionPane.INFORMATION_MESSAGE);
    }

    private void onLoadClicked() {
        Window owner = SwingUtilities.getWindowAncestor(this);
        GeometryDTO loaded = LoadGeometryDialog.showDialog(owner, controller);
        if (loaded == null) {
            return; // abgebrochen oder Fehler (bereits im Dialog gemeldet)
        }
        applyLoadedGeometry(loaded);
    }

    private void applyLoadedGeometry(GeometryDTO loaded) {
        editor.getModel().loadFrom(loaded.getVertices(), loaded.getMesh());
        editor.resetView();
    }

    private void onNewClicked() {
        int confirm = FOptionPane.showConfirmDialog(this,
                "Aktuelle Punkte/Mesh verwerfen und eine neue Geometrie beginnen?",
                "Neu beginnen", FOptionPane.YES_NO_OPTION, FOptionPane.QUESTION_MESSAGE);
        if (confirm != FOptionPane.YES_OPTION) {
            return;
        }
        editor.getModel().clearVertices();
        controller.resetToNew();
        editor.resetView();
    }

    private String formatStats() {
        int vertexCount = editor.getModel().getVertexCount();
        int triangleCount = editor.getModel().getMesh() != null ? editor.getModel().getMesh().getTriangleCount() : 0;
        String saveState = controller != null && controller.getCurrentGid() != null
                ? " | gid=" + controller.getCurrentGid()
                : "";
        return "Punkte: " + vertexCount + " | Dreiecke: " + triangleCount + saveState;
    }
}
