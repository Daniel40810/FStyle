package com.dan.fchipinput;

import com.dan.fdal.color.ColorAdminDAO;
import com.dan.fdal.color.ColorAdminException;
import com.dan.fdal.color.ColorDTO;
import com.dan.fdal.color.ConnectionProvider;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Bindet {@link FChipInput} an die Tag-Verwaltung des {@code COLOR_ADMIN}-Schemas.
 * <p>
 * <b>Wichtig:</b> {@link ColorAdminDAO} bietet aktuell nur {@code findColorsByTag()}
 * (lesend) an — Tags schreibend zu verwalten ist laut Doku (Abschnitt
 * "Erweiterungsideen") noch nicht im DAO implementiert. Diese Klasse schließt die
 * Lücke, ohne das DAO selbst zu ändern: Sie nutzt denselben öffentlichen
 * {@link ConnectionProvider} und schreibt direkt per {@code MERGE} gegen
 * {@code CA_TAG}/{@code CA_COLOR_TAG} — exakt das in der fdal.color-Doku
 * dokumentierte Muster ("MERGE statt INSERT für Tag-Zuordnungen", idempotent).
 * <p>
 * Sobald {@code ColorAdminDAO} eigene {@code insertTag()}/{@code assignTag()}-Methoden
 * bekommt, kann diese Klasse durch Delegation an das DAO ersetzt werden, ohne dass sich
 * die {@link FChipInput}-Integration selbst ändert.
 */
public final class ColorAdminTagBinding {

    private ColorAdminTagBinding() {
    }

    /** Lädt die vorhandenen Tags einer Farbe (per Name) als Chip-Model — reine Lesung über das DAO. */
    public static DefaultFChipInputModel loadTagsModel(ColorAdminDAO dao, String colorName) {
        DefaultFChipInputModel model = new DefaultFChipInputModel();
        ColorDTO dto = dao.findColorByName(colorName);
        if (dto != null) {
            model.setChips(dto.getTags());
        }
        return model;
    }

    /**
     * Koppelt ein {@link FChipInput} bidirektional an die Tag-Zuordnung einer Farbe:
     * neue Chips werden per MERGE zugewiesen, entfernte Chips werden freigegeben.
     * Die Tag-Stammdaten in {@code CA_TAG} bleiben erhalten (nur die Zuordnung in
     * {@code CA_COLOR_TAG} wird gelöscht) — andere Farben können denselben Tag weiter nutzen.
     */
    public static void bindAutoPersist(FChipInput input, ConnectionProvider cp, int colorId) {
        input.addChipAddedListener(tag -> assignTag(cp, colorId, tag));
        input.addChipRemovedListener((tag, index) -> unassignTag(cp, colorId, tag));
    }

    public static void assignTag(ConnectionProvider cp, int colorId, String tagName) {
        try (Connection c = cp.getConnection()) {
            mergeTagMaster(c, tagName);
            mergeColorTagAssignment(c, colorId, tagName);
        } catch (SQLException e) {
            throw new ColorAdminException("Tag-Zuweisung fehlgeschlagen: " + tagName, e);
        }
    }

    public static void unassignTag(ConnectionProvider cp, int colorId, String tagName) {
        try (Connection c = cp.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM ca_color_tag WHERE color_id = ? "
                             + "AND tag_id = (SELECT tag_id FROM ca_tag WHERE tag_name = ?)")) {
            ps.setInt(1, colorId);
            ps.setString(2, tagName);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new ColorAdminException("Tag-Entfernung fehlgeschlagen: " + tagName, e);
        }
    }

    /**
     * Stammdaten-MERGE: legt den Tag in {@code CA_TAG} an, falls er noch nicht existiert.
     * {@code tag_id} wird bewusst nicht in der INSERT-Spaltenliste geführt — die Tabelle
     * folgt der dokumentierten Sequence+Trigger-Konvention und befüllt die ID selbst.
     */
    private static void mergeTagMaster(Connection c, String tagName) throws SQLException {
        String sql = "MERGE INTO ca_tag t "
                + "USING (SELECT ? AS tag_name FROM dual) s "
                + "ON (t.tag_name = s.tag_name) "
                + "WHEN NOT MATCHED THEN INSERT (tag_name) VALUES (s.tag_name)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tagName);
            ps.executeUpdate();
        }
    }

    /** Zuordnungs-MERGE: verknüpft Farbe und Tag in {@code CA_COLOR_TAG}, idempotent. */
    private static void mergeColorTagAssignment(Connection c, int colorId, String tagName) throws SQLException {
        String sql = "MERGE INTO ca_color_tag ct "
                + "USING (SELECT ? AS color_id, "
                + "             (SELECT tag_id FROM ca_tag WHERE tag_name = ?) AS tag_id "
                + "      FROM dual) s "
                + "ON (ct.color_id = s.color_id AND ct.tag_id = s.tag_id) "
                + "WHEN NOT MATCHED THEN INSERT (color_id, tag_id) VALUES (s.color_id, s.tag_id)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, colorId);
            ps.setString(2, tagName);
            ps.executeUpdate();
        }
    }
}
