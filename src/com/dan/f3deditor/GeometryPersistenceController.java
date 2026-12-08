package com.dan.f3deditor;

import com.dan.fdal.spatial.GeometryDAO;
import com.dan.fdal.spatial.GeometryDAOException;
import com.dan.fdal.spatial.GeometryDTO;
import com.dan.fdal.spatial.MeshData;
import com.dan.fdal.spatial.Point3D;

import java.util.List;

/**
 * Bindeglied zwischen F3DEditor/UI-Dialogen und {@link GeometryDAO}: haelt
 * den Zustand "welche Geometrie wird gerade bearbeitet" (gid/Name/
 * Description) und entscheidet in {@link #save} zwischen INSERT (neue
 * Geometrie) und UPDATE (bestehende gid).
 * <p>
 * Bewusst OHNE jeden Swing-/Dialog-Bezug, damit die eigentliche
 * Speicher-/Lade-Zustandslogik unabhaengig von Fenstern/Dialogen testbar
 * ist (siehe GeometryPersistenceControllerTest im Anhang der Auslieferung -
 * lokal per Fake-DAO-Subklasse verifiziert, da hier kein Oracle-Zugriff
 * moeglich war).
 */
public class GeometryPersistenceController {

    private final GeometryDAO dao;
    private Long currentGid;
    private String currentName = "Unbenannt";
    private String currentDescription = "";

    public GeometryPersistenceController(GeometryDAO dao) {
        if (dao == null) {
            throw new IllegalArgumentException("dao darf nicht null sein");
        }
        this.dao = dao;
    }

    public Long getCurrentGid() {
        return currentGid;
    }

    public String getCurrentName() {
        return currentName;
    }

    public String getCurrentDescription() {
        return currentDescription;
    }

    /** Setzt den Bearbeitungszustand auf "neue, ungespeicherte Geometrie" zurueck - naechstes save() erzeugt eine neue Zeile. */
    public void resetToNew() {
        currentGid = null;
        currentName = "Unbenannt";
        currentDescription = "";
    }

    /**
     * Speichert vertices/mesh unter name/description. Erzeugt eine neue Zeile
     * (INSERT), falls aktuell keine gid gesetzt ist, sonst UPDATE der
     * bestehenden Zeile. Aktualisiert bei Erfolg currentGid/currentName/
     * currentDescription.
     * <p>
     * Wirft {@link IllegalArgumentException} bei fehlendem Namen oder leerer
     * Punktliste (Validierung), {@link GeometryDAOException} bei DB-Fehlern -
     * beide unveraendert an den Aufrufer durchgereicht, der die UI-seitige
     * Fehlerbehandlung (z.B. FOptionPane) uebernimmt.
     *
     * @return die gid nach dem Speichern (neu bei INSERT, unveraendert bei UPDATE)
     */
    public long save(String name, String description, Point3D[] vertices, MeshData mesh) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("name darf nicht leer sein");
        }
        if (vertices == null || vertices.length == 0) {
            throw new IllegalArgumentException("Mindestens ein Punkt erforderlich");
        }

        String trimmedName = name.trim();
        long gid;
        if (currentGid == null) {
            GeometryDTO dto = GeometryDTO.newGeometry(trimmedName, description, vertices, mesh);
            Long newGid = dao.create(dto);
            if (newGid == null) {
                throw new GeometryDAOException("create() lieferte keine gid zurueck fuer name=" + trimmedName);
            }
            gid = newGid;
        } else {
            GeometryDTO dto = new GeometryDTO(currentGid, trimmedName, description, vertices, mesh, null, null);
            dao.update(dto);
            gid = currentGid;
        }

        this.currentGid = gid;
        this.currentName = trimmedName;
        this.currentDescription = description;
        return gid;
    }

    /** Laedt eine gespeicherte Geometrie vollstaendig (inkl. Mesh) und macht sie zur aktuell bearbeiteten. */
    public GeometryDTO load(long gid) {
        GeometryDTO dto = dao.findById(gid);
        if (dto == null) {
            throw new GeometryDAOException("Geometrie gid=" + gid + " nicht gefunden (evtl. zwischenzeitlich geloescht)");
        }
        this.currentGid = dto.getGid();
        this.currentName = dto.getName();
        this.currentDescription = dto.getDescription() != null ? dto.getDescription() : "";
        return dto;
    }

    public List<GeometryDTO> listAll() {
        return dao.listAllMeta();
    }

    /** Loescht die Geometrie. Falls sie gerade bearbeitet wird (currentGid == gid), wird der Zustand auf "neu" zurueckgesetzt. */
    public void delete(long gid) {
        dao.deleteById(gid);
        if (currentGid != null && currentGid == gid) {
            resetToNew();
        }
    }
}
