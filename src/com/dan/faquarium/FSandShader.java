package com.dan.faquarium;

import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

/**
 * Sandboden des Beckens: ein vorgeschalteter Phong-Durchlauf, dessen Ergebnis anschliessend
 * um zwei rein prozedurale Anteile moduliert wird.
 *
 * <ul>
 *   <li><b>Rippel.</b> Zwei ueberlagerte Sinusse in X/Z erzeugen die typischen Sandwellen.
 *       Prozedural statt Textur, weil das dem Grundsatz "keine externen Bild-Assets" folgt
 *       und beliebig skaliert, ohne zu kacheln.</li>
 *   <li><b>Kaustik.</b> Ein langsam wanderndes Lichtnetz, wie es entsteht, wenn Licht durch
 *       eine bewegte Wasseroberflaeche auf den Grund faellt. Das ist der Detailgrad, an dem
 *       der Boden aufhoert, wie eine graue Platte auszusehen.</li>
 * </ul>
 *
 * <p>Als Dekorator statt als eigenstaendiger Shader gebaut: Beleuchtung, Schattenwurf und
 * Abschwaechung bleiben vollstaendig in der bewaehrten {@code PhongShader}-Implementierung,
 * hier kommt nur die Oberflaechenvariation dazu.</p>
 */
public class FSandShader implements Rasterizer.FragmentShader {

    private final Rasterizer.FragmentShader delegate;
    private final float rippleScale;
    private final float rippleDepth;
    private final float causticStrength;
    private final float time;

    /**
     * @param delegate        typischerweise ein {@code PhongShader} mit Shadow-Map
     * @param rippleScale     raeumliche Frequenz der Sandwellen (2..8 wirkt natuerlich)
     * @param rippleDepth     Kontrast der Sandwellen, 0..0.5
     * @param causticStrength Intensitaet des Lichtnetzes, 0 = aus
     * @param time            Simulationszeit in Sekunden (bewegt die Kaustik)
     */
    public FSandShader(Rasterizer.FragmentShader delegate, float rippleScale, float rippleDepth,
                        float causticStrength, float time) {
        this.delegate = delegate;
        this.rippleScale = rippleScale;
        this.rippleDepth = rippleDepth;
        this.causticStrength = causticStrength;
        this.time = time;
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        return shade(worldPos, worldNormal, Vec2.ZERO);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
        int base = delegate.shade(worldPos, worldNormal, uv);

        float x = worldPos.x * rippleScale;
        float z = worldPos.z * rippleScale;

        // Sandwellen: zwei Frequenzen, leicht gegeneinander verdreht, damit kein Streifenmuster.
        float ripple = (float) (Math.sin(x * 1.0 + Math.cos(z * 0.35) * 1.6)
                + 0.55 * Math.sin(z * 1.7 + x * 0.4));
        float rippleFactor = 1f + ripple * rippleDepth * 0.5f;

        // Kaustik: Produkt zweier wandernder Sinusgitter, hart nach oben gezogen. Das Produkt
        // (statt einer Summe) erzeugt die charakteristischen isolierten hellen Zellen.
        float caustic = 0f;
        if (causticStrength > 0f) {
            double c1 = Math.sin(worldPos.x * 3.1 + time * 0.9);
            double c2 = Math.sin(worldPos.z * 2.7 - time * 0.7);
            double c3 = Math.sin((worldPos.x + worldPos.z) * 2.2 + time * 1.3);
            double cell = (c1 * c2 + c3 * 0.5) * 0.5 + 0.5;
            caustic = (float) Math.pow(Math.max(0.0, cell), 5.0) * causticStrength;
        }

        int r = (base >> 16) & 0xFF;
        int g = (base >> 8) & 0xFF;
        int b = base & 0xFF;

        float rr = r * rippleFactor + 255f * caustic * 0.85f;
        float gg = g * rippleFactor + 255f * caustic * 0.95f;
        float bb = b * rippleFactor + 255f * caustic;

        return 0xFF000000 | (to8(rr) << 16) | (to8(gg) << 8) | to8(bb);
    }

    private static int to8(float v) {
        int i = (int) (v + 0.5f);
        if (i < 0) {
            return 0;
        }
        if (i > 255) {
            return 255;
        }
        return i;
    }
}
