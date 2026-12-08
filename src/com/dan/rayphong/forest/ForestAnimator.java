package com.dan.rayphong.forest;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.util.List;

/**
 * <b>ForestAnimator</b> — erzeugt pro Animations-Frame wind-deformierte Meshes
 * für alle Bäume eines Waldes.
 *
 * <h3>Animations-Modell</h3>
 * <p>Für jeden Baum wird der Windversatz am Stammfuß aus dem {@link WindField}
 * abgefragt. Anschließend wird pro Vertex die horizontale Auslenkung mit dem
 * gespeicherten {@link TreeMesh#windWeights}-Wert multipliziert — 0 an der Basis
 * (kein Schwingen), 1 an der Kronspitze (volle Auslenkung). Das ergibt die für
 * Bäume typische "biegende" Bewegung.</p>
 *
 * <h3>Sekundärfederbewegung</h3>
 * <p>Zusätzlich wird eine baumindividuelle Sekundärschwingung überlagert (schnelle,
 * kleine Frequenz), die das "Nachzittern" des Geästs simuliert. Die Amplitude dieser
 * Überlagerung ist deutlich kleiner als die Hauptauslenkung.</p>
 *
 * <h3>Normalen</h3>
 * <p>Um die Rechenzeit niedrig zu halten, werden die Vertex-Normalen nicht per Frame
 * neu berechnet — die Ruhelagen-Normalen sind für kleine Wind-Auslenkungen eine gute
 * Näherung. Der menschliche Betrachter bemerkt das bei organischen Objekten wie
 * Bäumen praktisch nicht.</p>
 *
 * @author com.dan
 */
public final class ForestAnimator {

    private ForestAnimator() { }

    // ---------------------------------------------------------------- API

    /**
     * Erzeugt einen neuen animierten {@link Mesh} für genau einen Baum.
     *
     * @param tree   Der platzierte Baum (enthält Geometrie + Windgewichte)
     * @param wind   Das globale Windfeld
     * @param t      Aktuelle Zeit in Sekunden
     * @return       Neuer Mesh mit verschobenen Vertex-Positionen
     */
    public static Mesh animate(PlacedTree tree, WindField wind, float t) {
        TreeMesh tm      = tree.treeMesh;
        Vec3[]   restPos = tm.mesh.positions;
        int      count   = restPos.length;

        // Hauptversatz an der Baumwurzel (inkl. baumindividuellem Phasenversatz)
        Vec3 disp = wind.displacement(
                tree.position.x, tree.position.z,
                t, tree.phaseOffset);

        // Sekundärfeder: schnellere, kleinere Oszillation (Geäst-Zittern)
        float secFreq  = 3.5f + tree.phaseOffset * 0.7f;   // 3.5 … ~5.5 Hz
        float secAmp   = wind.strength * 0.06f;
        float secPhase = tree.phaseOffset + t * secFreq;
        float secX     = (float) Math.sin(secPhase)           * secAmp;
        float secZ     = (float) Math.cos(secPhase * 0.83f)   * secAmp; // leicht unterschiedlich

        Vec3[]  newPos = new Vec3[count];
        for (int i = 0; i < count; i++) {
            float w = tm.windWeights[i];

            // Hauptwind
            float dx = disp.x * w;
            float dz = disp.z * w;

            // Sekundärfeder: nur in der Krone spürbar (Gewicht²)
            float sw = w * w;
            dx += secX * sw;
            dz += secZ * sw;

            Vec3 r = restPos[i];
            newPos[i] = new Vec3(r.x + dx, r.y, r.z + dz);
        }

        return new Mesh(newPos, tm.mesh.normals, tm.mesh.uvs, tm.mesh.faces);
    }

    /**
     * Animiert eine ganze Liste von Bäumen und gibt die entsprechenden Meshes zurück.
     * Rückgabe-Array ist parallel zur Eingabeliste — {@code result[i]} gehört zu
     * {@code trees.get(i)}.
     *
     * @param trees  Alle Bäume des Waldes
     * @param wind   Das globale Windfeld
     * @param t      Aktuelle Zeit in Sekunden
     * @return       Animierte Meshes (neues Array pro Frame, Meshes sind immutable)
     */
    public static Mesh[] animateAll(List<PlacedTree> trees, WindField wind, float t) {
        Mesh[] result = new Mesh[trees.size()];
        for (int i = 0; i < trees.size(); i++) {
            result[i] = animate(trees.get(i), wind, t);
        }
        return result;
    }
}
