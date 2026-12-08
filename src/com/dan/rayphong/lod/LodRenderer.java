package com.dan.rayphong.lod;

import com.dan.rayphong.Mat4;
import com.dan.rayphong.Mesh;
import com.dan.rayphong.PhongShader;
import com.dan.rayphong.PointLight;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec3;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * <b>LodRenderer</b> — Rendert eine Liste von {@link LodObject}en mit ihren
 * vorberechneten {@link LodLevel}-Stufen.
 *
 * <p>Für jedes Objekt wird der {@link Mesh} der angegebenen Stufe aus dem
 * {@link LodMesh} gelesen und via {@link Rasterizer#render} mit einem
 * {@link PhongShader} gezeichnet. Die {@link LodLevel}-Zuweisung pro Objekt
 * ist bereits in {@code selectedLevels[]} vorberechnet (durch {@link LodSelector})
 * — dieser Klasse ist die Distanzmessung unbekannt.</p>
 *
 * <p>Alle Methoden sind statisch und zustandslos.</p>
 *
 * @author com.dan
 * @see LodSelector
 * @see LodViewport
 */
public final class LodRenderer {

    private LodRenderer() { }

    // ---------------------------------------------------------------- API

    /**
     * Rendert alle {@link LodObject}e in den Framebuffer.
     *
     * @param objects        Liste der zu rendernden Objekte
     * @param selectedLevels LOD-Stufe pro Objekt (gleiche Länge wie {@code objects})
     * @param view           Kamera-View-Matrix
     * @param proj           Kamera-Projektions-Matrix
     * @param eye            Kameraposition in Weltkoordinaten
     * @param lights         Aktive Lichtquellen
     * @param ambientColor   Ambiente Lichtfarbe
     * @param ambientIntensity Intensität des ambienten Lichts
     * @param img            Framebuffer (wird direkt beschrieben)
     * @param zBuf           Z-Buffer (NDC-Z-Werte, gleiche Größe wie img)
     */
    public static void renderAll(List<LodObject> objects,
                                  LodLevel[]     selectedLevels,
                                  Mat4           view,
                                  Mat4           proj,
                                  Vec3           eye,
                                  List<PointLight> lights,
                                  Color          ambientColor,
                                  float          ambientIntensity,
                                  BufferedImage  img,
                                  float[]        zBuf) {

        for (int i = 0; i < objects.size(); i++) {
            LodObject obj   = objects.get(i);
            LodLevel  level = selectedLevels[i];
            Mesh      mesh  = obj.lodMesh.getMesh(level);
            if (mesh == null) continue;

            Rasterizer.render(
                    mesh,
                    obj.modelMatrix,
                    view, proj,
                    img, zBuf,
                    new PhongShader(obj.material, eye, lights, ambientColor, ambientIntensity));
        }
    }
}
