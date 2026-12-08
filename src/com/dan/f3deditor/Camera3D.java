package com.dan.f3deditor;

import com.dan.fdal.spatial.Point3D;

import java.awt.geom.Point2D;

/**
 * Orbit-Kamera fuer den F3DEditor. Reine Mathematik, kein Swing-Bezug -
 * daher bewusst ohne F-Praefix (kein UI-Element, kein Model/Enum/Styler
 * im Sinne des f-style-swing-Skills).
 * <p>
 * Projektion ist orthographisch (kein perspektivischer Scale-Faktor) -
 * das haelt {@link #unprojectToPlaneZ(double, double, double, int, int)}
 * linear und exakt loesbar. Tiefe (camera-space Z) wird trotzdem fuer
 * Painter's-Algorithmus-Sortierung und einfaches Flat-Shading mitgefuehrt.
 */
public final class Camera3D {

    private static final double MAX_PITCH = Math.toRadians(89.0);

    private double yaw = Math.toRadians(35.0);
    private double pitch = Math.toRadians(20.0);
    private double zoom = 60.0;
    private double panX = 0.0;
    private double panY = 0.0;

    public double getYaw() {
        return yaw;
    }

    public double getPitch() {
        return pitch;
    }

    public double getZoom() {
        return zoom;
    }

    public void rotate(double dYaw, double dPitch) {
        yaw += dYaw;
        pitch = clampPitch(pitch + dPitch);
    }

    public void pan(double dx, double dy) {
        panX += dx;
        panY += dy;
    }

    public void zoomBy(double factor) {
        zoom = clampZoom(zoom * factor);
    }

    public void reset() {
        yaw = Math.toRadians(35.0);
        pitch = Math.toRadians(20.0);
        zoom = 60.0;
        panX = 0.0;
        panY = 0.0;
    }

    private static double clampPitch(double p) {
        if (p > MAX_PITCH) {
            return MAX_PITCH;
        }
        if (p < -MAX_PITCH) {
            return -MAX_PITCH;
        }
        return p;
    }

    private static double clampZoom(double z) {
        if (z < 2.0) {
            return 2.0;
        }
        if (z > 4000.0) {
            return 4000.0;
        }
        return z;
    }

    /** Weltkoordinaten -> Kamerakoordinaten (Yaw um Y, dann Pitch um X). */
    public double[] worldToCamera(double x, double y, double z) {
        double cy = Math.cos(yaw);
        double sy = Math.sin(yaw);
        double x1 = x * cy + z * sy;
        double z1 = -x * sy + z * cy;
        double y1 = y;

        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);
        double y2 = y1 * cp - z1 * sp;
        double z2 = y1 * sp + z1 * cp;
        double x2 = x1;

        return new double[]{x2, y2, z2};
    }

    /** Kamerakoordinaten -> Weltkoordinaten (inverse Rotation, da Rotationsmatrix orthogonal ist). */
    public double[] cameraToWorld(double x2, double y2, double z2) {
        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);
        double y1 = y2 * cp + z2 * sp;
        double z1 = -y2 * sp + z2 * cp;
        double x1 = x2;

        double cy = Math.cos(yaw);
        double sy = Math.sin(yaw);
        double x = x1 * cy - z1 * sy;
        double z = x1 * sy + z1 * cy;
        double y = y1;

        return new double[]{x, y, z};
    }

    public Point2D.Double cameraToScreen(double x2, double y2, int viewportW, int viewportH) {
        double sx = viewportW / 2.0 + x2 * zoom + panX;
        double sy = viewportH / 2.0 - y2 * zoom + panY;
        return new Point2D.Double(sx, sy);
    }

    /** Projiziert einen Weltpunkt auf den Bildschirm. */
    public Point2D.Double project(Point3D p, int viewportW, int viewportH) {
        double[] cam = worldToCamera(p.x, p.y, p.z);
        return cameraToScreen(cam[0], cam[1], viewportW, viewportH);
    }

    /** Wie {@link #project}, liefert zusaetzlich die Kamera-Tiefe (cam.z) fuer Sortierung/Shading. */
    public double[] projectWithDepth(Point3D p, int viewportW, int viewportH) {
        double[] cam = worldToCamera(p.x, p.y, p.z);
        Point2D.Double screen = cameraToScreen(cam[0], cam[1], viewportW, viewportH);
        return new double[]{screen.x, screen.y, cam[2]};
    }

    /**
     * Unprojiziert einen Bildschirmpunkt auf die Ebene {@code world.z == targetZ}.
     * Loest das durch Rotation + Ebenen-Constraint eindeutig bestimmte lineare
     * Gleichungssystem nach cam.z auf und transformiert zurueck nach Weltkoordinaten.
     * Bei (nahezu) achsparalleler Blickrichtung (cos(pitch)*cos(yaw) ~ 0) ist die
     * Ebene degeneriert - in diesem Grenzfall wird der Nenner auf ein Epsilon
     * geklemmt statt eine Exception zu werfen (Editor bleibt bedienbar).
     */
    public Point3D unprojectToPlaneZ(double screenX, double screenY, double targetZ, int viewportW, int viewportH) {
        double x2 = (screenX - viewportW / 2.0 - panX) / zoom;
        double y2 = (viewportH / 2.0 - screenY + panY) / zoom;

        double cy = Math.cos(yaw);
        double sy = Math.sin(yaw);
        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);

        // z = x2*sy - y2*sp*cy + z2*cp*cy  (siehe cameraToWorld, nach z2 aufgeloest)
        double denom = cp * cy;
        if (Math.abs(denom) < 1e-9) {
            denom = denom < 0 ? -1e-9 : 1e-9;
        }
        double z2 = (targetZ - x2 * sy + y2 * sp * cy) / denom;

        double[] world = cameraToWorld(x2, y2, z2);
        return new Point3D(world[0], world[1], world[2]);
    }
}
