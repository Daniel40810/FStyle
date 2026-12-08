package com.dan.f3deditor;

import com.dan.fdal.spatial.ConnectionProvider;
import com.dan.fdal.spatial.GeometryDAO;
import com.dan.fframe.FFrame;

import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.sql.DriverManager;

/**
 * Demo fuer die F3DEditor-Familie (Pflicht pro Komponentenfamilie, siehe
 * f-style-swing-Skill Abschnitt 9). Nutzt FFrame statt JFrame, verkabelt
 * Toolbar + Punkt-Eingabe + Canvas ueber ein gemeinsames F3DEditorModel,
 * inkl. Speichern/Laden gegen Oracle (siehe GeometryPersistenceController).
 * <p>
 * Bitte JDBC_URL/USER/PASSWORD unten anpassen (gleiche Werte wie in
 * GeometryDAOSmokeTest aus Phase 1). Voraussetzung: f3d_geometry_ddl.sql
 * wurde bereits ausgefuehrt.
 * <p>
 * Kein Bestandteil des Bibliotheks-JARs - dient nur der manuellen
 * Verifikation/Vorfuehrung.
 */
public final class F3DEditorDemo {

    private static final String JDBC_URL = "jdbc:oracle:thin:@localhost:1521/PDBORCL";
    private static final String USER = "OGP";
    private static final String PASSWORD = "ogp";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(F3DEditorDemo::createAndShow);
    }

    private static void createAndShow() {
        DefaultF3DEditorModel model = new DefaultF3DEditorModel();

        F3DEditor editor = new F3DEditor(model);
        FPointInputPanel inputPanel = new FPointInputPanel(model);

        ConnectionProvider provider = () -> DriverManager.getConnection(JDBC_URL, USER, PASSWORD);
        GeometryDAO dao = new GeometryDAO(provider);
        GeometryPersistenceController controller = new GeometryPersistenceController(dao);
        FEditorToolbar toolbar = new FEditorToolbar(editor, controller);

        // Rechtsklick-Platzierung nutzt den aktuellen Z-Spinner-Wert der Eingabe-Leiste als Ziel-Ebene.
        editor.setPlacementZSupplier(inputPanel::getZValue);

        // Beispielpunkte (Tetraeder), damit beim Start bereits etwas zu sehen ist.
        seedTetraeder(model);
        editor.regenerateMesh();

        FFrame frame = new FFrame("F3DEditor - SpatialTerrainStudio (Variante C)");
        frame.setPreferredFrameSize(new Dimension(1024, 720));
        frame.getComponentPane().add(toolbar, BorderLayout.NORTH);
        frame.getComponentPane().add(inputPanel, BorderLayout.WEST);
        frame.getComponentPane().add(editor, BorderLayout.CENTER);
        frame.setVisible(true);

        editor.requestFocusInWindow();
    }

    private static void seedTetraeder(DefaultF3DEditorModel model) {
        model.addVertex(new com.dan.fdal.spatial.Point3D(0.0, 0.0, 0.0));
        model.addVertex(new com.dan.fdal.spatial.Point3D(2.0, 0.0, 0.0));
        model.addVertex(new com.dan.fdal.spatial.Point3D(1.0, 2.0, 0.0));
        model.addVertex(new com.dan.fdal.spatial.Point3D(1.0, 1.0, 2.0));
    }

    private F3DEditorDemo() {
    }
}
