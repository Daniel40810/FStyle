package com.dan.rayphong;

import java.io.Serializable;

/**
 * <b>Camera</b> &mdash; Orbit-Kamera mit Projektion und Bildschirm-R&uuml;ckrechnung.
 *
 * <p>B&uuml;ndelt drei Dinge, die jede 3D-Komponente sonst einzeln nachbaut: die
 * Kugelkoordinaten um einen Zielpunkt ({@link #setYaw}, {@link #setPitch},
 * {@link #setDistance}), die daraus abgeleiteten View- und Projektionsmatrizen
 * und die Projektion einer Weltposition auf Komponenten-Pixel
 * ({@link #project}) &mdash; letztere ist n&ouml;tig, sobald &uuml;ber dem gerasterten Bild
 * noch mit {@code Graphics2D} gezeichnet wird (Beschriftungen, Halos, Tooltips).</p>
 *
 * <p><b>Ablauf pro Frame:</b> einmal {@link #update(int, int)} mit der
 * Render-Aufl&ouml;sung aufrufen, danach liefern {@link #getView()},
 * {@link #getProjection()}, {@link #getPosition()} und {@link #project} zueinander
 * passende Werte. {@code project} rechnet dabei bewusst auf eine frei w&auml;hlbare
 * Zielgr&ouml;&szlig;e um, weil das 3D-Bild oft kleiner gerendert und hochskaliert wird,
 * das Overlay aber in voller Komponentengr&ouml;&szlig;e gezeichnet werden muss.</p>
 *
 * <p>Der Nickwinkel darf negativ werden &mdash; eine Kamera unter der Wasserlinie
 * ist damit genauso ausdr&uuml;ckbar wie eine Vogelperspektive. {@link #isBelow(float)}
 * beantwortet die Frage, auf welcher Seite einer waagerechten Ebene die Kamera
 * gerade steht.</p>
 *
 * @author com.dan
 */
public class Camera implements Serializable {

    private static final long serialVersionUID = 1L;

    private float yaw = (float) Math.toRadians(24);
    private float pitch = (float) Math.toRadians(14);
    private float distance = 17f;
    private Vec3 target = Vec3.ZERO;

    private float fovYDeg = 42f;
    private float near = 0.1f;
    private float far = 900f;

    private transient Mat4 view = Mat4.identity();
    private transient Mat4 projection = Mat4.identity();
    private transient Vec3 position = new Vec3(0, 5, 16);

    public Camera() {
        update(16, 9);
    }

    // ------------------------------------------------------------ Properties

    /** Azimut in Grad. */
    public float getYaw() { return (float) Math.toDegrees(yaw); }

    public void setYaw(float degrees) {
        this.yaw = (float) Math.toRadians(degrees);
    }

    /** Nickwinkel in Grad; negativ = Kamera unterhalb des Zielpunkts. */
    public float getPitch() { return (float) Math.toDegrees(pitch); }

    public void setPitch(float degrees) {
        this.pitch = (float) Math.toRadians(degrees);
    }

    /** Azimut in Radiant (f&uuml;r Animationsschleifen ohne st&auml;ndige Umrechnung). */
    public float getYawRadians() { return yaw; }

    public void setYawRadians(float radians) { this.yaw = radians; }

    public float getPitchRadians() { return pitch; }

    public void setPitchRadians(float radians) { this.pitch = radians; }

    public float getDistance() { return distance; }

    public void setDistance(float distance) {
        this.distance = Math.max(0.2f, distance);
    }

    public Vec3 getTarget() { return target; }

    public void setTarget(Vec3 target) {
        this.target = (target == null) ? Vec3.ZERO : target;
    }

    public float getFovY() { return fovYDeg; }

    public void setFovY(float degrees) {
        this.fovYDeg = clamp(degrees, 5f, 140f);
    }

    public float getNear() { return near; }

    public void setNear(float near) { this.near = Math.max(1e-3f, near); }

    public float getFar() { return far; }

    public void setFar(float far) { this.far = Math.max(this.near + 1e-3f, far); }

    // ------------------------------------------------------------ Ableitungen

    /**
     * Rechnet Position, View- und Projektionsmatrix f&uuml;r die angegebene
     * Render-Aufl&ouml;sung neu.
     */
    public void update(int renderWidth, int renderHeight) {
        int w = Math.max(1, renderWidth);
        int h = Math.max(1, renderHeight);
        this.position = computePosition();
        this.view = Mat4.lookAt(position, target, new Vec3(0, 1, 0));
        this.projection = Mat4.perspective((float) Math.toRadians(fovYDeg),
                (float) w / h, near, far);
    }

    /** Kameraposition in Weltkoordinaten (auch ohne vorheriges {@link #update} korrekt). */
    public Vec3 computePosition() {
        float cp = (float) Math.cos(pitch);
        return new Vec3(
                target.x + cp * (float) Math.sin(yaw) * distance,
                target.y + (float) Math.sin(pitch) * distance,
                target.z + cp * (float) Math.cos(yaw) * distance);
    }

    public Vec3 getPosition() { return position; }

    public Mat4 getView() { return view; }

    public Mat4 getProjection() { return projection; }

    /** {@code true}, wenn die Kamera unterhalb der waagerechten Ebene {@code y = planeY} steht. */
    public boolean isBelow(float planeY) {
        return computePosition().y < planeY;
    }

    /**
     * Bildschirm-Y der Horizontlinie bei einer Komponentenh&ouml;he von {@code height}.
     *
     * <p>Die Kamera blickt um {@code pitch} nach unten; ein waagerechter Sehstrahl
     * liegt also genau {@code pitch} &uuml;ber der Blickachse, was sich &uuml;ber
     * {@code tan} direkt in NDC umrechnen l&auml;sst. Bei negativem Nickwinkel liefert
     * dieselbe Formel korrekt einen Wert unterhalb der Bildmitte.</p>
     */
    public float horizonScreenY(int height) {
        double halfFov = Math.toRadians(fovYDeg) / 2.0;
        double ndc = Math.tan(pitch) / Math.tan(halfFov);
        return (float) (height * 0.5 * (1.0 - ndc));
    }

    /**
     * Projiziert eine Weltposition auf Pixel einer Zielfl&auml;che von
     * {@code width x height}.
     *
     * @return {@code {x, y, tiefe}} in Pixeln bzw. View-Raum-Tiefe (gr&ouml;&szlig;er =
     *         weiter weg), oder {@code null}, wenn der Punkt hinter der Kamera liegt
     */
    public float[] project(Vec3 world, int width, int height) {
        Vec3 viewPos = view.transform(world, 1f).toVec3PerspectiveDivide();
        Vec4 clip = projection.transform(viewPos, 1f);
        if (clip.w <= 1e-5f) {
            return null;
        }
        Vec3 ndc = clip.toVec3PerspectiveDivide();
        return new float[] {
                (ndc.x * 0.5f + 0.5f) * width,
                (1f - (ndc.y * 0.5f + 0.5f)) * height,
                -viewPos.z
        };
    }

    /** Wandelt eine lokale Position &uuml;ber die Modellmatrix in Weltkoordinaten. */
    public static Vec3 transformPoint(Mat4 model, float x, float y, float z) {
        Vec4 r = model.transform(new Vec3(x, y, z), 1f);
        return new Vec3(r.x, r.y, r.z);
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }
}
