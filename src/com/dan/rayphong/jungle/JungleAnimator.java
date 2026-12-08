package com.dan.rayphong.jungle;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec3;
import com.dan.rayphong.forest.WindField;

import java.util.List;

/**
 * <b>JungleAnimator</b> — erzeugt pro Animations-Frame wind-deformierte
 * Meshes f&uuml;r alle Pflanzen eines Dschungels.
 *
 * <p>Fast identisch zu {@link com.dan.rayphong.forest.ForestAnimator} —
 * bewusst so nah wie m&ouml;glich, weil {@link com.dan.rayphong.forest.WindField}
 * direkt wiederverwendet wird, statt es zu duplizieren. Der einzige
 * Unterschied: {@link JungleTreeMesh#windWeights} nutzt eine kontinuierliche
 * H&ouml;henfunktion statt TreeMesh's Zwei-Zonen-Modell (siehe dortige
 * Javadoc), daher entf&auml;llt hier die separate Sekund&auml;rfeder-Gewichtung
 * &uuml;ber das Quadrat des Gewichts — sie wird direkt mit {@code windWeights}
 * skaliert.</p>
 *
 * @author com.dan
 */
public final class JungleAnimator {

    private JungleAnimator() { }

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt einen neuen animierten {@link Mesh} f&uuml;r genau eine Pflanze.
     *
     * @param tree Die platzierte Pflanze (enth&auml;lt Geometrie + Windgewichte)
     * @param wind Das globale Windfeld
     * @param t    Aktuelle Zeit in Sekunden
     * @return     Neuer Mesh mit verschobenen Vertex-Positionen
     */
    public static Mesh animate(PlacedJungleTree tree, WindField wind, float t) {
        JungleTreeMesh tm      = tree.treeMesh;
        Vec3[]         restPos = tm.mesh.positions;
        int            count   = restPos.length;

        Vec3 disp = wind.displacement(
                tree.position.x, tree.position.z,
                t, tree.phaseOffset);

        float secFreq  = 3.2f + tree.phaseOffset * 0.6f;
        float secAmp   = wind.strength * 0.05f;
        float secPhase = tree.phaseOffset + t * secFreq;
        float secX     = (float) Math.sin(secPhase)         * secAmp;
        float secZ     = (float) Math.cos(secPhase * 0.83f) * secAmp;

        Vec3[] newPos = new Vec3[count];
        for (int i = 0; i < count; i++) {
            float w = tm.windWeights[i];

            float dx = disp.x * w + secX * w;
            float dz = disp.z * w + secZ * w;

            Vec3 r = restPos[i];
            newPos[i] = new Vec3(r.x + dx, r.y, r.z + dz);
        }

        return new Mesh(newPos, tm.mesh.normals, tm.mesh.uvs, tm.mesh.faces);
    }

    /**
     * Animiert eine ganze Liste von Pflanzen. R&uuml;ckgabe-Array ist parallel zur
     * Eingabeliste — {@code result[i]} geh&ouml;rt zu {@code trees.get(i)}.
     */
    public static Mesh[] animateAll(List<PlacedJungleTree> trees, WindField wind, float t) {
        Mesh[] result = new Mesh[trees.size()];
        for (int i = 0; i < trees.size(); i++) {
            result[i] = animate(trees.get(i), wind, t);
        }
        return result;
    }
}
