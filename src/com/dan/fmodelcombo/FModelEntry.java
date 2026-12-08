package com.dan.fmodelcombo;

import java.awt.image.BufferedImage;

/**
 * FModelEntry &mdash; ein Eintrag in einer {@link FModelComboModel}: Anzeigename, Pfad zu einer
 * Wavefront-OBJ-Datei (typischerweise ein Blender-Export) und ein gecachtes Vorschaubild.
 *
 * <p>Reines Datenobjekt (JavaBean-freundlich). Das eigentliche {@code Mesh} wird lazy von
 * {@link FModelThumbnailRenderer} geladen und gecacht &mdash; {@code FModelEntry} h&auml;lt nur
 * den Dateipfad und das zuletzt gerenderte Thumbnail.</p>
 *
 * @author com.dan
 */
public final class FModelEntry {

    private final String name;
    private final String objPath;
    private volatile BufferedImage thumbnail;
    private volatile float rotationY;

    public FModelEntry(String name, String objPath) {
        this.name = name;
        this.objPath = objPath;
    }

    public String getName() {
        return name;
    }

    public String getObjPath() {
        return objPath;
    }

    /** Zuletzt gerendertes Vorschaubild, oder {@code null} solange noch keins vorliegt. */
    public BufferedImage getThumbnail() {
        return thumbnail;
    }

    public void setThumbnail(BufferedImage thumbnail) {
        this.thumbnail = thumbnail;
    }

    /** Aktueller Rotationswinkel (Radiant) fuer die Spin-Animation der Live-Vorschau. */
    public float getRotationY() {
        return rotationY;
    }

    public void setRotationY(float rotationY) {
        this.rotationY = rotationY;
    }

    @Override
    public String toString() {
        return name;
    }
}
