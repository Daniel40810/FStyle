package com.dan.fmodelcombo;

import com.dan.rayphong.Camera;
import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.ObjLoader;
import com.dan.rayphong.PhongMaterial;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * FModelThumbnailRenderer &mdash; rendert ein Wavefront-OBJ (typischerweise ein Blender-Export)
 * mit der bestehenden RayPhong-Software-Pipeline ({@link Rasterizer} + {@link PhongShader})
 * offscreen auf ein quadratisches {@link BufferedImage} &mdash; ohne Schatten, mit
 * Zwei-Punkt-"Studiolicht" und transparentem Hintergrund, passend als Icon in einer
 * {@link FModelComboBox}.
 *
 * <p>Geladene Meshes werden nach Dateipfad gecacht &mdash; das Parsen eines OBJs ist teurer als
 * das erneute Rendern bei jedem Spin-Tick.</p>
 *
 * @author com.dan
 */
public final class FModelThumbnailRenderer {

    private static final Map<String, Mesh> MESH_CACHE = new ConcurrentHashMap<String, Mesh>();

    private FModelThumbnailRenderer() {
    }

    /** Laedt (und cached) das Mesh fuer einen OBJ-Dateipfad. */
    public static Mesh loadMesh(String objPath) throws IOException {
        Mesh cached = MESH_CACHE.get(objPath);
        if (cached != null) {
            return cached;
        }
        InputStream in = new FileInputStream(objPath);
        try {
            Mesh mesh = ObjLoader.load(in);
            MESH_CACHE.put(objPath, mesh);
            return mesh;
        } finally {
            in.close();
        }
    }

    /** Entfernt ein Mesh aus dem Cache, z. B. nachdem die Quelldatei neu exportiert wurde. */
    public static void invalidate(String objPath) {
        MESH_CACHE.remove(objPath);
    }

    /** Rendert ein bereits geladenes Mesh in ein {@code size}&times;{@code size}-Thumbnail. */
    public static BufferedImage render(Mesh mesh, int size, float rotationY, Color baseColor) {
        Vec3 center = boundsCenter(mesh);
        float radius = boundsRadius(mesh, center);

        Camera camera = new Camera();
        camera.setTarget(center);
        camera.setDistance(Math.max(0.5f, radius * 2.6f));
        camera.setYaw(22f);
        camera.setPitch(16f);
        camera.update(size, size);

        Mat4 model = Mat4.translation(center.x, center.y, center.z)
                .multiply(Mat4.rotationY(rotationY))
                .multiply(Mat4.translation(-center.x, -center.y, -center.z));

        PointLight key = new PointLight(
                center.add(new Vec3(radius * 2.5f, radius * 3f, radius * 2.5f)),
                Color.WHITE, 1.5f);
        PointLight rim = new PointLight(
                center.add(new Vec3(-radius * 3f, radius * 1.2f, -radius * 2f)),
                new Color(0x00, 0xB5, 0xAD), 0.55f);
        List<PointLight> lights = Arrays.asList(key, rim);

        PhongMaterial material = PhongMaterial.standard(baseColor);
        PhongShader shader = new PhongShader(material, camera.getPosition(), lights,
                new Color(0x30, 0x38, 0x48), 0.35f);

        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        // Bild bleibt transparent (ARGB-Default) - die Zelle malt ihren eigenen Glas-Hintergrund.
        float[] zBuffer = new float[size * size];
        Rasterizer.clearZBuffer(zBuffer);
        Rasterizer.render(mesh, model, camera.getView(), camera.getProjection(), image, zBuffer, shader);
        return image;
    }

    /** Bequemlichkeitsmethode: laedt das Mesh (gecacht) und rendert direkt. */
    public static BufferedImage renderFromPath(String objPath, int size, float rotationY, Color baseColor)
            throws IOException {
        return render(loadMesh(objPath), size, rotationY, baseColor);
    }

    // ------------------------------------------------------------------------ Bounds

    private static Vec3 boundsCenter(Mesh mesh) {
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        for (Vec3 p : mesh.positions) {
            minX = Math.min(minX, p.x);
            maxX = Math.max(maxX, p.x);
            minY = Math.min(minY, p.y);
            maxY = Math.max(maxY, p.y);
            minZ = Math.min(minZ, p.z);
            maxZ = Math.max(maxZ, p.z);
        }
        return new Vec3((minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f);
    }

    private static float boundsRadius(Mesh mesh, Vec3 center) {
        float r = 0.1f;
        for (Vec3 p : mesh.positions) {
            r = Math.max(r, p.sub(center).length());
        }
        return r;
    }
}
