package dev.artur.graphics;

import org.joml.Vector2f;
import org.joml.Vector3f;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight Wavefront OBJ mesh loader supporting positions, normals, UVs,
 * polygon fan triangulation, and automatic tangent computation.
 */
public final class ObjLoader {

    private ObjLoader() {
    }

    public static Mesh load(String path) throws IOException {
        Path fsPath = Path.of(path);
        if (Files.exists(fsPath)) {
            try (InputStream in = Files.newInputStream(fsPath)) {
                return parse(in);
            }
        }
        try (InputStream in = ObjLoader.class.getResourceAsStream(path.startsWith("/") ? path : "/" + path)) {
            if (in == null) {
                throw new IOException("OBJ resource not found: " + path);
            }
            return parse(in);
        }
    }

    public static Mesh parse(InputStream in) throws IOException {
        List<Vector3f> positions = new ArrayList<>();
        List<Vector2f> uvs = new ArrayList<>();
        List<Vector3f> normals = new ArrayList<>();

        List<Mesh.Vertex> vertices = new ArrayList<>();
        List<Integer> indices = new ArrayList<>();
        Map<String, Integer> dedup = new HashMap<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                String[] parts = line.split("\\s+");
                switch (parts[0]) {
                    case "v" -> positions.add(new Vector3f(
                            Float.parseFloat(parts[1]),
                            Float.parseFloat(parts[2]),
                            Float.parseFloat(parts[3])));
                    case "vt" -> uvs.add(new Vector2f(
                            Float.parseFloat(parts[1]),
                            Float.parseFloat(parts[2])));
                    case "vn" -> normals.add(new Vector3f(
                            Float.parseFloat(parts[1]),
                            Float.parseFloat(parts[2]),
                            Float.parseFloat(parts[3])).normalize());
                    case "f" -> {
                        int faceCount = parts.length - 1;
                        int[] faceIndices = new int[faceCount];
                        for (int i = 0; i < faceCount; i++) {
                            faceIndices[i] = resolveVertex(parts[i + 1], positions, uvs, normals, vertices, dedup);
                        }
                        for (int i = 1; i < faceCount - 1; i++) {
                            indices.add(faceIndices[0]);
                            indices.add(faceIndices[i]);
                            indices.add(faceIndices[i + 1]);
                        }
                    }
                    default -> {
                    }
                }
            }
        }

        computeTangents(vertices, indices);
        int[] indexArray = new int[indices.size()];
        for (int i = 0; i < indices.size(); i++) {
            indexArray[i] = indices.get(i);
        }
        return new Mesh(vertices, indexArray);
    }

    private static int resolveVertex(String token, List<Vector3f> positions, List<Vector2f> uvs,
                                     List<Vector3f> normals, List<Mesh.Vertex> outVerts,
                                     Map<String, Integer> dedup) {
        Integer existing = dedup.get(token);
        if (existing != null) {
            return existing;
        }
        String[] segs = token.split("/");
        int posIdx = parseObjIndex(segs[0], positions.size());
        int uvIdx = segs.length > 1 && !segs[1].isEmpty() ? parseObjIndex(segs[1], uvs.size()) : -1;
        int normIdx = segs.length > 2 && !segs[2].isEmpty() ? parseObjIndex(segs[2], normals.size()) : -1;

        Vector3f pos = new Vector3f(positions.get(posIdx));
        Vector2f uv = uvIdx >= 0 ? new Vector2f(uvs.get(uvIdx)) : new Vector2f(0.0f, 0.0f);
        Vector3f norm = normIdx >= 0 ? new Vector3f(normals.get(normIdx)) : new Vector3f(0.0f, 1.0f, 0.0f);
        Vector3f tangent = new Vector3f(0.0f, 0.0f, 0.0f);

        int idx = outVerts.size();
        outVerts.add(new Mesh.Vertex(pos, norm, uv, tangent));
        dedup.put(token, idx);
        return idx;
    }

    private static int parseObjIndex(String str, int size) {
        int raw = Integer.parseInt(str);
        return raw < 0 ? size + raw : raw - 1;
    }

    private static void computeTangents(List<Mesh.Vertex> vertices, List<Integer> indices) {
        for (int i = 0; i + 2 < indices.size(); i += 3) {
            Mesh.Vertex v0 = vertices.get(indices.get(i));
            Mesh.Vertex v1 = vertices.get(indices.get(i + 1));
            Mesh.Vertex v2 = vertices.get(indices.get(i + 2));

            Vector3f e1 = new Vector3f(v1.position()).sub(v0.position());
            Vector3f e2 = new Vector3f(v2.position()).sub(v0.position());
            float du1 = v1.uv().x - v0.uv().x;
            float dv1 = v1.uv().y - v0.uv().y;
            float du2 = v2.uv().x - v0.uv().x;
            float dv2 = v2.uv().y - v0.uv().y;

            float det = du1 * dv2 - du2 * dv1;
            Vector3f tangent = new Vector3f(1.0f, 0.0f, 0.0f);
            if (Math.abs(det) > 1e-6f) {
                float inv = 1.0f / det;
                tangent.set(
                        inv * (dv2 * e1.x - dv1 * e2.x),
                        inv * (dv2 * e1.y - dv1 * e2.y),
                        inv * (dv2 * e1.z - dv1 * e2.z)
                );
            }
            v0.tangent().add(tangent);
            v1.tangent().add(tangent);
            v2.tangent().add(tangent);
        }

        for (Mesh.Vertex v : vertices) {
            if (v.tangent().lengthSquared() < 1e-6f) {
                v.tangent().set(1.0f, 0.0f, 0.0f);
            } else {
                v.tangent().normalize();
            }
        }
    }
}
