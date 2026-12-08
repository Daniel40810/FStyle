package com.dan.rayphong.water;

import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.awt.Color;

/**
 * <b>UnderwaterShader</b> &mdash; legt die Optik einer Wassers&auml;ule &uuml;ber einen
 * beliebigen anderen Fragment-Shader.
 *
 * <p>Zwei Effekte, die zusammen den Blick unter die Oberfl&auml;che ausmachen:</p>
 *
 * <ul>
 *   <li><b>Absorption.</b> Wasser schluckt Licht exponentiell mit der
 *       zur&uuml;ckgelegten Strecke und dabei zuerst die roten Anteile. Modelliert
 *       wird das &uuml;ber die Tiefe des Fragments <i>und</i> seine Entfernung zur
 *       Kamera &mdash; beide Wege f&uuml;hren durch Wasser. Das Ergebnis blendet zur
 *       Tiefenfarbe hin, weshalb ein Objekt nach unten hin nicht einfach
 *       dunkler, sondern zunehmend blaugr&uuml;n und kontrastarm wird.</li>
 *   <li><b>Kaustiken.</b> Die von den Wellen geb&uuml;ndelten Lichtnetze auf
 *       Unterwasserfl&auml;chen. Als &uuml;berlagerte, wandernde Sinusgitter in x/z
 *       gebildet und mit dem Aufw&auml;rtsanteil der Normalen gewichtet &mdash; nur
 *       Fl&auml;chen, die zur Oberfl&auml;che schauen, k&ouml;nnen das Muster &uuml;berhaupt
 *       auffangen. Nach unten hin klingen sie mit derselben Rate ab wie das
 *       Licht.</li>
 * </ul>
 *
 * <p>Als Dekorierer gebaut statt als eigener Beleuchtungsmodell-Shader: Das
 * darunterliegende Material bleibt ein normaler {@code PhongShader} mit allen
 * Texturen und Schatten, die Wassers&auml;ule ist eine reine Nachbearbeitung des
 * Farbwerts. Damit l&auml;sst sich jede vorhandene Oberfl&auml;che ohne &Auml;nderung unter
 * Wasser stellen.</p>
 *
 * @author com.dan
 */
public class UnderwaterShader implements Rasterizer.FragmentShader {

    private final Rasterizer.FragmentShader delegate;
    private final Vec3 cameraPos;

    private Color deepColor = new Color(0x0A, 0x2E, 0x3C);
    private float surfaceY = 0f;
    private float depthAbsorption = 0.18f;
    private float distanceAbsorption = 0.035f;
    private float causticStrength = 0.35f;
    private float causticScale = 1.35f;
    private float causticSpeed = 0.55f;
    private float time = 0f;
    private int alpha = 255;

    public UnderwaterShader(Rasterizer.FragmentShader delegate, Vec3 cameraPos) {
        if (delegate == null) {
            throw new IllegalArgumentException("delegate darf nicht null sein");
        }
        this.delegate = delegate;
        this.cameraPos = (cameraPos == null) ? Vec3.ZERO : cameraPos;
    }

    // ------------------------------------------------------------ Properties

    public UnderwaterShader deepColor(Color c) {
        if (c != null) { this.deepColor = c; }
        return this;
    }

    /** H&ouml;he der Wasserlinie in Weltkoordinaten. */
    public UnderwaterShader surfaceY(float y) {
        this.surfaceY = y;
        return this;
    }

    /** Absorption pro Meter Tiefe unter der Wasserlinie. */
    public UnderwaterShader depthAbsorption(float v) {
        this.depthAbsorption = Math.max(0f, v);
        return this;
    }

    /** Absorption pro Meter Sichtstrecke zur Kamera. */
    public UnderwaterShader distanceAbsorption(float v) {
        this.distanceAbsorption = Math.max(0f, v);
        return this;
    }

    public UnderwaterShader caustics(float strength, float scale, float speed) {
        this.causticStrength = Math.max(0f, strength);
        this.causticScale = Math.max(0.05f, scale);
        this.causticSpeed = speed;
        return this;
    }

    public UnderwaterShader time(float seconds) {
        this.time = seconds;
        return this;
    }

    /** Deckkraft der erzeugten Pixel &mdash; f&uuml;r Lagen, die sp&auml;ter komponiert werden. */
    public UnderwaterShader alpha(int a) {
        this.alpha = a < 0 ? 0 : (a > 255 ? 255 : a);
        return this;
    }

    // ------------------------------------------------------------ Shading

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        return apply(delegate.shade(worldPos, worldNormal), worldPos, worldNormal);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
        return apply(delegate.shade(worldPos, worldNormal, uv), worldPos, worldNormal);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent) {
        return apply(delegate.shade(worldPos, worldNormal, uv, worldTangent), worldPos, worldNormal);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent, Vec2 uvDx, Vec2 uvDy) {
        return apply(delegate.shade(worldPos, worldNormal, uv, worldTangent, uvDx, uvDy), worldPos, worldNormal);
    }

    private int apply(int argb, Vec3 worldPos, Vec3 worldNormal) {
        float depth = Math.max(0f, surfaceY - worldPos.y);
        float dist = cameraPos.sub(worldPos).length();

        // Beide Wege durch Wasser summieren sich im Exponenten.
        float transmit = (float) Math.exp(-(depth * depthAbsorption + dist * distanceAbsorption));
        if (transmit > 1f) {
            transmit = 1f;
        }

        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;

        if (causticStrength > 0f && depth > 0f) {
            float s = causticScale;
            float t = time * causticSpeed;
            float c1 = (float) Math.sin(worldPos.x * s + t);
            float c2 = (float) Math.sin(worldPos.z * s * 1.31f - t * 0.83f);
            float c3 = (float) Math.sin((worldPos.x + worldPos.z) * s * 0.77f + t * 1.19f);
            float net = (c1 * c2 + c3 * 0.6f) * 0.5f + 0.5f;   // 0..1, netzartig
            net = net * net * net;                              // scharfe Grate statt weicher Huegel
            float up = Math.max(0f, worldNormal.y);
            float k = causticStrength * net * up * transmit;
            r = Math.round(r + (255 - r) * k);
            g = Math.round(g + (255 - g) * k);
            b = Math.round(b + (255 - b) * k);
        }

        float f = 1f - transmit;
        r = Math.round(r * transmit + deepColor.getRed() * f);
        g = Math.round(g * transmit + deepColor.getGreen() * f);
        b = Math.round(b * transmit + deepColor.getBlue() * f);

        return (alpha << 24) | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
