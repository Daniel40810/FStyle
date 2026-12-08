package com.dan.rayphong.grass;

import com.dan.rayphong.Mesh;
import java.util.List;

/**
 * <b>GrassField</b> — Datenbehälter eines vollständigen Grasfeldes.
 *
 * <p>Kapselt:</p>
 * <ul>
 *   <li>Die platzierten {@link GrassBlade}-Objekte</li>
 *   <li>Den statischen Rest-Mesh (undeformiert) — Grundlage für die Animation</li>
 *   <li>Pro-Vertex-Wind-Gewichte (0 = Wurzel, 1 = Spitze)</li>
 *   <li>Pro-Vertex-Halm-Index (welchem Halm gehört dieses Vertex?)</li>
 * </ul>
 *
 * <p>Wird von {@link GrassFactory} erzeugt. Paket-privater Konstruktor —
 * nur {@link GrassFactory} darf Instanzen anlegen.</p>
 *
 * @author com.dan
 */
public final class GrassField {

    /** Dominanter Grastyp dieses Feldes. */
    public final GrassType type;

    /** Alle platzierten Halme. */
    public final List<GrassBlade> blades;

    /**
     * Undeformierter Rest-Mesh (keine Windanwendung).
     * Dient als Basis für {@link GrassAnimator}.
     */
    public final Mesh restMesh;

    /**
     * Wind-Einflussgewicht pro Vertex: 0 = Wurzel (verankert), 1 = Spitze (frei).
     * Länge: 8 × {@code blades.size()}.
     */
    public final float[] windWeights;

    /**
     * Halm-Index pro Vertex — gibt an, welchem {@link GrassBlade}
     * dieses Vertex angehört.
     * Länge: 8 × {@code blades.size()}.
     */
    public final int[] vertexBlade;

    // ---------------------------------------------------------------- Konstruktor

    GrassField(GrassType type, List<GrassBlade> blades, Mesh restMesh,
               float[] windWeights, int[] vertexBlade) {
        this.type        = type;
        this.blades      = blades;
        this.restMesh    = restMesh;
        this.windWeights = windWeights;
        this.vertexBlade = vertexBlade;
    }
}
