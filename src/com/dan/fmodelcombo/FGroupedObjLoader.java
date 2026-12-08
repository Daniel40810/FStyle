package com.dan.fmodelcombo;

import com.dan.rayphong.Mesh;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * FGroupedObjLoader &mdash; Wavefront-OBJ-Parser wie {@link com.dan.rayphong.ObjLoader}, zerlegt
 * das Modell aber zusaetzlich in benannte Teile (Blender-Objekte/Gruppen ueber {@code o}/{@code g},
 * oder Materialslots ueber {@code usemtl} &mdash; siehe {@link FPickMode}), damit ein Klick auf
 * einen Teil des gerenderten Modells als eigener Wert auswaehlbar ist
 * ({@link FModelPartComboBox}).
 *
 * <p>Unterstuetzte Face-Schreibweisen und Fan-Triangulierung identisch zu {@code ObjLoader}
 * (Dokumentation dort). Alle Teile teilen sich dieselben Positions-/Normalen-/UV-Arrays (keine
 * Vertex-Kopien) &mdash; nur die {@code faces}-Indizes unterscheiden sich pro Teil, sodass das
 * Gesamtmesh und alle Teil-Meshes konsistent im selben Weltraum liegen.</p>
 *
 * @author com.dan
 */
public final class FGroupedObjLoader {

    private FGroupedObjLoader() {
    }

    public static final class ObjParseException extends RuntimeException {
        public ObjParseException(String message) {
            super(message);
        }
    }

    /** Ergebnis eines Ladevorgangs: das komplette Mesh plus die Liste seiner benannten Teile. */
    public static final class Result {
        public final Mesh fullMesh;
        public final List<FModelPart> parts;

        Result(Mesh fullMesh, List<FModelPart> parts) {
            this.fullMesh = fullMesh;
            this.parts = parts;
        }
    }

    public static Result load(InputStream in, FPickMode mode) throws IOException {
        List<Vec3> positions = new ArrayList<Vec3>();
        List<Vec3> readNormals = new ArrayList<Vec3>();
        List<Vec2> readUvs = new ArrayList<Vec2>();
        List<int[]> faceVertexIdx = new ArrayList<int[]>();
        List<int[]> faceNormalIdx = new ArrayList<int[]>();
        List<int[]> faceUvIdx = new ArrayList<int[]>();
        List<String> faceGroup = new ArrayList<String>(); // parallel zu faceVertexIdx

        String currentO = null;
        String currentG = null;
        String currentMtl = null;
        boolean anyO = false;

        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String line;
        int lineNo = 0;
        try {
            while ((line = reader.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] tok = line.split("\\s+");
                if (tok.length == 0) {
                    continue;
                }
                if (tok[0].equals("v")) {
                    positions.add(parseVec3(tok, lineNo));
                } else if (tok[0].equals("vn")) {
                    readNormals.add(parseVec3(tok, lineNo));
                } else if (tok[0].equals("vt")) {
                    readUvs.add(parseVec2(tok, lineNo));
                } else if (tok[0].equals("o")) {
                    currentO = line.length() > 1 ? line.substring(1).trim() : null;
                    if (currentO != null && currentO.isEmpty()) {
                        currentO = null;
                    }
                    anyO = true;
                } else if (tok[0].equals("g")) {
                    currentG = line.length() > 1 ? line.substring(1).trim() : null;
                    if (currentG != null && currentG.isEmpty()) {
                        currentG = null;
                    }
                } else if (tok[0].equals("usemtl")) {
                    currentMtl = tok.length > 1 ? tok[1] : null;
                } else if (tok[0].equals("f")) {
                    parseFace(tok, positions.size(), readNormals.size(), readUvs.size(),
                            faceVertexIdx, faceNormalIdx, faceUvIdx, lineNo);
                    faceGroup.add(groupKey(mode, currentO, currentG, currentMtl, anyO));
                }
                // alles andere (s, mtllib, ...) wird ignoriert.
            }
        } finally {
            reader.close();
        }

        if (positions.isEmpty()) {
            throw new ObjParseException("Keine Vertex-Positionen (v) im OBJ gefunden");
        }
        if (faceVertexIdx.isEmpty()) {
            throw new ObjParseException("Keine Faces (f) im OBJ gefunden");
        }

        Vec3[] posArr = positions.toArray(new Vec3[0]);
        boolean hasNormals = !readNormals.isEmpty();
        boolean hasUvs = !readUvs.isEmpty();

        Vec3[] outPositions;
        Vec3[] outNormals;
        Vec2[] outUvs;
        int[] faces;
        List<String> triGroup = new ArrayList<String>(); // ein Eintrag pro Ausgabedreieck

        if (hasNormals || hasUvs) {
            List<Vec3> op = new ArrayList<Vec3>();
            List<Vec3> on = new ArrayList<Vec3>();
            List<Vec2> ou = new ArrayList<Vec2>();
            List<Integer> of = new ArrayList<Integer>();

            for (int f = 0; f < faceVertexIdx.size(); f++) {
                int[] vIdx = faceVertexIdx.get(f);
                int[] nIdx = faceNormalIdx.get(f);
                int[] uIdx = faceUvIdx.get(f);
                String g = faceGroup.get(f);
                for (int corner = 0; corner < vIdx.length; corner++) {
                    op.add(posArr[vIdx[corner]]);
                    int ni = nIdx[corner];
                    on.add(ni >= 0 ? readNormals.get(ni) : Vec3.ZERO);
                    int ui = uIdx[corner];
                    ou.add(ui >= 0 ? readUvs.get(ui) : Vec2.ZERO);
                }
                for (int corner = 1; corner < vIdx.length - 1; corner++) {
                    int base = op.size() - vIdx.length;
                    of.add(base);
                    of.add(base + corner);
                    of.add(base + corner + 1);
                    triGroup.add(g);
                }
            }
            outPositions = op.toArray(new Vec3[0]);
            outNormals = on.toArray(new Vec3[0]);
            outUvs = ou.toArray(new Vec2[0]);
            faces = toIntArray(of);
            fillMissingNormals(outPositions, outNormals, faces);
        } else {
            List<Integer> of = new ArrayList<Integer>();
            for (int f = 0; f < faceVertexIdx.size(); f++) {
                int[] vIdx = faceVertexIdx.get(f);
                String g = faceGroup.get(f);
                for (int corner = 1; corner < vIdx.length - 1; corner++) {
                    of.add(vIdx[0]);
                    of.add(vIdx[corner]);
                    of.add(vIdx[corner + 1]);
                    triGroup.add(g);
                }
            }
            faces = toIntArray(of);
            outPositions = posArr;
            outNormals = computeSmoothNormals(outPositions, faces);
            outUvs = new Vec2[outPositions.length];
            java.util.Arrays.fill(outUvs, Vec2.ZERO);
        }

        Mesh fullMesh = new Mesh(outPositions, outNormals, outUvs, faces);

        // Nach Gruppen partitionieren, Reihenfolge = erstes Auftreten in der Datei.
        Map<String, List<Integer>> byGroup = new LinkedHashMap<String, List<Integer>>();
        for (int t = 0; t < triGroup.size(); t++) {
            String g = triGroup.get(t);
            List<Integer> tris = byGroup.get(g);
            if (tris == null) {
                tris = new ArrayList<Integer>();
                byGroup.put(g, tris);
            }
            tris.add(t);
        }

        List<FModelPart> parts = new ArrayList<FModelPart>();
        for (Map.Entry<String, List<Integer>> e : byGroup.entrySet()) {
            List<Integer> tris = e.getValue();
            int[] subFaces = new int[tris.size() * 3];
            for (int i = 0; i < tris.size(); i++) {
                int t = tris.get(i);
                subFaces[i * 3] = faces[t * 3];
                subFaces[i * 3 + 1] = faces[t * 3 + 1];
                subFaces[i * 3 + 2] = faces[t * 3 + 2];
            }
            Mesh partMesh = new Mesh(outPositions, outNormals, outUvs, subFaces);
            parts.add(new FModelPart(e.getKey(), partMesh));
        }

        return new Result(fullMesh, parts);
    }

    private static String groupKey(FPickMode mode, String o, String g, String mtl, boolean anyO) {
        if (mode == FPickMode.MATERIAL) {
            return mtl != null ? mtl : "Material";
        }
        if (anyO) {
            return o != null ? o : "Objekt";
        }
        return g != null ? g : "Objekt";
    }

    // ------------------------------------------------------------ identisch zu ObjLoader

    private static Vec2 parseVec2(String[] tok, int lineNo) {
        if (tok.length < 3) {
            throw new ObjParseException("Zeile " + lineNo + ": erwarte 2 UV-Koordinaten, war: " + String.join(" ", tok));
        }
        try {
            return new Vec2(Float.parseFloat(tok[1]), Float.parseFloat(tok[2]));
        } catch (NumberFormatException ex) {
            throw new ObjParseException("Zeile " + lineNo + ": ungueltige Zahl in " + String.join(" ", tok));
        }
    }

    private static Vec3 parseVec3(String[] tok, int lineNo) {
        if (tok.length < 4) {
            throw new ObjParseException("Zeile " + lineNo + ": erwarte 3 Koordinaten, war: " + String.join(" ", tok));
        }
        try {
            return new Vec3(Float.parseFloat(tok[1]), Float.parseFloat(tok[2]), Float.parseFloat(tok[3]));
        } catch (NumberFormatException ex) {
            throw new ObjParseException("Zeile " + lineNo + ": ungueltige Zahl in " + String.join(" ", tok));
        }
    }

    private static void parseFace(String[] tok, int vertexCount, int normalCount, int uvCount,
                                   List<int[]> outVertexIdx, List<int[]> outNormalIdx, List<int[]> outUvIdx,
                                   int lineNo) {
        int cornerCount = tok.length - 1;
        if (cornerCount < 3) {
            throw new ObjParseException("Zeile " + lineNo + ": Face braucht mindestens 3 Ecken");
        }
        int[] vIdx = new int[cornerCount];
        int[] nIdx = new int[cornerCount];
        int[] uIdx = new int[cornerCount];
        for (int i = 0; i < cornerCount; i++) {
            String[] parts = tok[i + 1].split("/", -1);
            vIdx[i] = resolveIndex(parts[0], vertexCount, lineNo);
            if (parts.length >= 3 && parts[2].length() > 0) {
                nIdx[i] = resolveIndex(parts[2], normalCount, lineNo);
            } else {
                nIdx[i] = -1;
            }
            if (parts.length >= 2 && parts[1].length() > 0) {
                uIdx[i] = resolveIndex(parts[1], uvCount, lineNo);
            } else {
                uIdx[i] = -1;
            }
        }
        outVertexIdx.add(vIdx);
        outNormalIdx.add(nIdx);
        outUvIdx.add(uIdx);
    }

    private static int resolveIndex(String raw, int currentCount, int lineNo) {
        int idx;
        try {
            idx = Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new ObjParseException("Zeile " + lineNo + ": ungueltiger Face-Index '" + raw + "'");
        }
        if (idx > 0) {
            return idx - 1;
        } else if (idx < 0) {
            return currentCount + idx;
        }
        throw new ObjParseException("Zeile " + lineNo + ": Face-Index darf nicht 0 sein");
    }

    private static int[] toIntArray(List<Integer> list) {
        int[] arr = new int[list.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = list.get(i);
        }
        return arr;
    }

    private static void fillMissingNormals(Vec3[] positions, Vec3[] normals, int[] faces) {
        for (int t = 0; t < faces.length / 3; t++) {
            int a = faces[t * 3];
            int b = faces[t * 3 + 1];
            int c = faces[t * 3 + 2];
            if (normals[a].length() < 1e-6f || normals[b].length() < 1e-6f || normals[c].length() < 1e-6f) {
                Vec3 fn = positions[b].sub(positions[a]).cross(positions[c].sub(positions[a])).normalize();
                if (normals[a].length() < 1e-6f) {
                    normals[a] = fn;
                }
                if (normals[b].length() < 1e-6f) {
                    normals[b] = fn;
                }
                if (normals[c].length() < 1e-6f) {
                    normals[c] = fn;
                }
            }
        }
    }

    private static Vec3[] computeSmoothNormals(Vec3[] positions, int[] faces) {
        Vec3[] accum = new Vec3[positions.length];
        for (int i = 0; i < accum.length; i++) {
            accum[i] = Vec3.ZERO;
        }
        for (int t = 0; t < faces.length / 3; t++) {
            int a = faces[t * 3];
            int b = faces[t * 3 + 1];
            int c = faces[t * 3 + 2];
            Vec3 fn = positions[b].sub(positions[a]).cross(positions[c].sub(positions[a]));
            accum[a] = accum[a].add(fn);
            accum[b] = accum[b].add(fn);
            accum[c] = accum[c].add(fn);
        }
        Vec3[] result = new Vec3[accum.length];
        for (int i = 0; i < result.length; i++) {
            Vec3 n = accum[i].normalize();
            result[i] = n.length() < 1e-6f ? new Vec3(0, 1, 0) : n;
        }
        return result;
    }
}
