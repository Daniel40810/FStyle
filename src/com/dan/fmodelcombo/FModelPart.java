package com.dan.fmodelcombo;

import com.dan.rayphong.Mesh;

/**
 * FModelPart &mdash; ein benannter Teilbereich eines gruppierten OBJ-Modells (ein Blender-Objekt,
 * eine Gruppe oder ein Materialslot, je nach {@link FPickMode}), erzeugt von
 * {@link FGroupedObjLoader}.
 *
 * <p>{@link #getMesh()} referenziert dieselben Positions-/Normalen-/UV-Arrays wie das
 * Gesamtmesh (keine Kopie) &mdash; nur {@code faces} ist auf die Dreiecke dieses Teils
 * eingeschraenkt.</p>
 *
 * @author com.dan
 */
public final class FModelPart {

    private final String name;
    private final Mesh mesh;

    public FModelPart(String name, Mesh mesh) {
        this.name = name;
        this.mesh = mesh;
    }

    public String getName() {
        return name;
    }

    public Mesh getMesh() {
        return mesh;
    }

    @Override
    public String toString() {
        return name;
    }
}
