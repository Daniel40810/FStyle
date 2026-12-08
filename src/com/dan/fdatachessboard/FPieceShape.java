package com.dan.fdatachessboard;

/**
 * Silhouette einer Figur auf dem {@link FDataChessboard}. Jede Konstante liefert ein
 * <b>Rotationsprofil</b> — Paare aus (Radius, Höhe), beide normiert:
 * Höhe läuft von {@code 0} (Brettoberfläche) bis {@code 1} (Figurenspitze), der Radius ist in
 * Vielfachen des halben Feldmaßes angegeben ({@code 1.0} = Figur füllt das Feld exakt aus).
 *
 * <p>{@link FPieceMeshFactory} dreht dieses Profil um die Y-Achse und erzeugt daraus ein
 * Mesh mit glatten Vertex-Normalen. Die tatsächliche Höhe einer Figur ergibt sich zur
 * Laufzeit aus dem Datenwert — das Profil bestimmt nur die Form.</p>
 *
 * @author com.dan
 */
public enum FPieceShape {

    /** Bauer: gedrungener Sockel, schlanker Hals, Kugelkopf. Standard für Matrixdaten. */
    PAWN("Bauer", new float[]{
            0.00f, 0.00f,
            0.62f, 0.00f,
            0.62f, 0.05f,
            0.44f, 0.10f,
            0.26f, 0.20f,
            0.21f, 0.45f,
            0.31f, 0.55f,
            0.35f, 0.60f,
            0.21f, 0.66f,
            0.34f, 0.78f,
            0.30f, 0.92f,
            0.15f, 0.99f,
            0.00f, 1.00f
    }),

    /** Turm: zylindrisch mit ausgestellter Krone und ausgehöhltem Kopf. */
    ROOK("Turm", new float[]{
            0.00f, 0.00f,
            0.64f, 0.00f,
            0.64f, 0.06f,
            0.47f, 0.13f,
            0.41f, 0.70f,
            0.51f, 0.78f,
            0.57f, 0.85f,
            0.57f, 1.00f,
            0.41f, 1.00f,
            0.41f, 0.91f,
            0.00f, 0.91f
    }),

    /** Läufer: schlank, mit Mitra-Kragen und spitzem Abschluss. */
    BISHOP("Läufer", new float[]{
            0.00f, 0.00f,
            0.60f, 0.00f,
            0.60f, 0.06f,
            0.43f, 0.12f,
            0.27f, 0.30f,
            0.22f, 0.50f,
            0.31f, 0.58f,
            0.35f, 0.63f,
            0.19f, 0.68f,
            0.34f, 0.75f,
            0.30f, 0.87f,
            0.14f, 0.96f,
            0.09f, 0.98f,
            0.00f, 1.00f
    }),

    /** Dame: breiter Fuß, ausladende Krone — für Spitzenwerte gut lesbar. */
    QUEEN("Dame", new float[]{
            0.00f, 0.00f,
            0.67f, 0.00f,
            0.67f, 0.06f,
            0.49f, 0.13f,
            0.28f, 0.35f,
            0.24f, 0.55f,
            0.35f, 0.62f,
            0.39f, 0.67f,
            0.20f, 0.72f,
            0.43f, 0.83f,
            0.45f, 0.92f,
            0.30f, 0.95f,
            0.16f, 1.00f,
            0.00f, 1.00f
    }),

    /** König: massiver Korpus mit aufgesetztem Knauf. */
    KING("König", new float[]{
            0.00f, 0.00f,
            0.67f, 0.00f,
            0.67f, 0.06f,
            0.49f, 0.13f,
            0.28f, 0.35f,
            0.24f, 0.58f,
            0.36f, 0.66f,
            0.41f, 0.72f,
            0.22f, 0.78f,
            0.31f, 0.86f,
            0.13f, 0.88f,
            0.13f, 0.99f,
            0.00f, 1.00f
    }),

    /** Zylinder: neutrale Säule — reine Höhenablesung ohne Formkodierung. */
    TOWER("Zylinder", new float[]{
            0.00f, 0.00f,
            0.46f, 0.00f,
            0.46f, 0.96f,
            0.40f, 1.00f,
            0.00f, 1.00f
    }),

    /** Orb: Kugel auf kurzem Stiel — betont die Spitze statt der Säule. */
    ORB("Orb", new float[]{
            0.00f, 0.00f,
            0.42f, 0.00f,
            0.42f, 0.05f,
            0.21f, 0.13f,
            0.17f, 0.35f,
            0.31f, 0.46f,
            0.40f, 0.59f,
            0.42f, 0.71f,
            0.36f, 0.86f,
            0.22f, 0.96f,
            0.00f, 1.00f
    });

    private final String displayName;
    private final float[] profile;

    FPieceShape(String displayName, float[] profile) {
        this.displayName = displayName;
        this.profile = profile;
    }

    /** Anzeigename für Legende und Tooltip. */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * Rotationsprofil als Paare {@code (radius, height)}, Höhe normiert auf 0..1.
     *
     * @return defensive Kopie — Aufrufer dürfen das Array gefahrlos verändern
     */
    public float[] getProfile() {
        float[] copy = new float[profile.length];
        System.arraycopy(profile, 0, copy, 0, profile.length);
        return copy;
    }

    /** Größter Radius des Profils — für Picking und Feldabstands-Prüfungen. */
    public float getMaxRadius() {
        float max = 0f;
        for (int i = 0; i < profile.length; i += 2) {
            if (profile[i] > max) {
                max = profile[i];
            }
        }
        return max;
    }
}
