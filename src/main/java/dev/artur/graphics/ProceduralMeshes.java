package dev.artur.graphics;

import org.joml.Vector2f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Factory for standard procedural 3D meshes with normals, UVs, and tangents.
 */
public final class ProceduralMeshes {

    private ProceduralMeshes() {
    }

    public static Mesh createCube(float size) {
        float h = size * 0.5f;
        List<Mesh.Vertex> vertices = new ArrayList<>(24);
        int[] indices = new int[36];

        // Front (+Z)
        addQuad(vertices, indices, 0, 0,
                new Vector3f(-h, -h, h), new Vector3f(h, -h, h),
                new Vector3f(h, h, h), new Vector3f(-h, h, h),
                new Vector3f(0, 0, 1), new Vector3f(1, 0, 0));
        // Back (-Z)
        addQuad(vertices, indices, 4, 6,
                new Vector3f(h, -h, -h), new Vector3f(-h, -h, -h),
                new Vector3f(-h, h, -h), new Vector3f(h, h, -h),
                new Vector3f(0, 0, -1), new Vector3f(-1, 0, 0));
        // Right (+X)
        addQuad(vertices, indices, 8, 12,
                new Vector3f(h, -h, h), new Vector3f(h, -h, -h),
                new Vector3f(h, h, -h), new Vector3f(h, h, h),
                new Vector3f(1, 0, 0), new Vector3f(0, 0, -1));
        // Left (-X)
        addQuad(vertices, indices, 12, 18,
                new Vector3f(-h, -h, -h), new Vector3f(-h, -h, h),
                new Vector3f(-h, h, h), new Vector3f(-h, h, -h),
                new Vector3f(-1, 0, 0), new Vector3f(0, 0, 1));
        // Top (+Y)
        addQuad(vertices, indices, 16, 24,
                new Vector3f(-h, h, h), new Vector3f(h, h, h),
                new Vector3f(h, h, -h), new Vector3f(-h, h, -h),
                new Vector3f(0, 1, 0), new Vector3f(1, 0, 0));
        // Bottom (-Y)
        addQuad(vertices, indices, 20, 30,
                new Vector3f(-h, -h, -h), new Vector3f(h, -h, -h),
                new Vector3f(h, -h, h), new Vector3f(-h, -h, h),
                new Vector3f(0, -1, 0), new Vector3f(1, 0, 0));

        return new Mesh(vertices, indices);
    }

    private static void addQuad(List<Mesh.Vertex> verts, int[] indices, int vBase, int iBase,
                                Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3,
                                Vector3f normal, Vector3f tangent) {
        verts.add(new Mesh.Vertex(p0, new Vector3f(normal), new Vector2f(0, 0), new Vector3f(tangent)));
        verts.add(new Mesh.Vertex(p1, new Vector3f(normal), new Vector2f(1, 0), new Vector3f(tangent)));
        verts.add(new Mesh.Vertex(p2, new Vector3f(normal), new Vector2f(1, 1), new Vector3f(tangent)));
        verts.add(new Mesh.Vertex(p3, new Vector3f(normal), new Vector2f(0, 1), new Vector3f(tangent)));

        indices[iBase] = vBase;
        indices[iBase + 1] = vBase + 1;
        indices[iBase + 2] = vBase + 2;
        indices[iBase + 3] = vBase;
        indices[iBase + 4] = vBase + 2;
        indices[iBase + 5] = vBase + 3;
    }

    public static Mesh createSphere(float radius, int sectors, int stacks) {
        int safeSectors = Math.max(3, sectors);
        int safeStacks = Math.max(2, stacks);

        List<Mesh.Vertex> vertices = new ArrayList<>((safeStacks + 1) * (safeSectors + 1));
        List<Integer> indexList = new ArrayList<>(safeStacks * safeSectors * 6);

        for (int i = 0; i <= safeStacks; i++) {
            float v = (float) i / safeStacks;
            double stackAngle = Math.PI * 0.5 - v * Math.PI;
            float xz = (float) Math.cos(stackAngle);
            float y = (float) Math.sin(stackAngle);

            for (int j = 0; j <= safeSectors; j++) {
                float u = (float) j / safeSectors;
                double sectorAngle = u * Math.PI * 2.0;

                float x = xz * (float) Math.cos(sectorAngle);
                float z = xz * (float) Math.sin(sectorAngle);

                Vector3f pos = new Vector3f(x * radius, y * radius, z * radius);
                Vector3f normal = new Vector3f(x, y, z).normalize();
                Vector2f uv = new Vector2f(u, 1.0f - v);
                Vector3f tangent = new Vector3f(-(float) Math.sin(sectorAngle), 0.0f, (float) Math.cos(sectorAngle));
                if (tangent.lengthSquared() < 1e-6f) {
                    tangent.set(1.0f, 0.0f, 0.0f);
                } else {
                    tangent.normalize();
                }

                vertices.add(new Mesh.Vertex(pos, normal, uv, tangent));
            }
        }

        for (int i = 0; i < safeStacks; i++) {
            int k1 = i * (safeSectors + 1);
            int k2 = k1 + safeSectors + 1;

            for (int j = 0; j < safeSectors; j++, k1++, k2++) {
                if (i != 0) {
                    indexList.add(k1);
                    indexList.add(k1 + 1);
                    indexList.add(k2);
                }
                if (i != safeStacks - 1) {
                    indexList.add(k1 + 1);
                    indexList.add(k2 + 1);
                    indexList.add(k2);
                }
            }
        }

        return new Mesh(vertices, toIntArray(indexList));
    }

    public static Mesh createPlane(float width, float depth, int subdivisions, float uvRepeat) {
        int segs = Math.max(1, subdivisions);
        List<Mesh.Vertex> vertices = new ArrayList<>((segs + 1) * (segs + 1));
        int[] indices = new int[segs * segs * 6];

        float halfW = width * 0.5f;
        float halfD = depth * 0.5f;

        for (int z = 0; z <= segs; z++) {
            float tz = (float) z / segs;
            float pz = -halfD + tz * depth;
            for (int x = 0; x <= segs; x++) {
                float tx = (float) x / segs;
                float px = -halfW + tx * width;
                vertices.add(new Mesh.Vertex(
                        new Vector3f(px, 0.0f, pz),
                        new Vector3f(0.0f, 1.0f, 0.0f),
                        new Vector2f(tx * uvRepeat, tz * uvRepeat),
                        new Vector3f(1.0f, 0.0f, 0.0f)
                ));
            }
        }

        int idx = 0;
        for (int z = 0; z < segs; z++) {
            for (int x = 0; x < segs; x++) {
                int row0 = z * (segs + 1) + x;
                int row1 = (z + 1) * (segs + 1) + x;
                indices[idx++] = row0;
                indices[idx++] = row1;
                indices[idx++] = row0 + 1;
                indices[idx++] = row0 + 1;
                indices[idx++] = row1;
                indices[idx++] = row1 + 1;
            }
        }

        return new Mesh(vertices, indices);
    }

    public static Mesh createTorus(float majorRadius, float minorRadius, int majorSeg, int minorSeg) {
        int maj = Math.max(3, majorSeg);
        int min = Math.max(3, minorSeg);

        List<Mesh.Vertex> vertices = new ArrayList<>((maj + 1) * (min + 1));
        int[] indices = new int[maj * min * 6];

        for (int i = 0; i <= maj; i++) {
            float u = (float) i / maj;
            double theta = u * Math.PI * 2.0;
            float cosT = (float) Math.cos(theta);
            float sinT = (float) Math.sin(theta);

            for (int j = 0; j <= min; j++) {
                float v = (float) j / min;
                double phi = v * Math.PI * 2.0;
                float cosP = (float) Math.cos(phi);
                float sinP = (float) Math.sin(phi);

                float ringR = majorRadius + minorRadius * cosP;
                Vector3f pos = new Vector3f(ringR * cosT, minorRadius * sinP, ringR * sinT);
                Vector3f normal = new Vector3f(cosP * cosT, sinP, cosP * sinT).normalize();
                Vector3f tangent = new Vector3f(-sinT, 0.0f, cosT).normalize();
                Vector2f uv = new Vector2f(u, v);

                vertices.add(new Mesh.Vertex(pos, normal, uv, tangent));
            }
        }

        int idx = 0;
        for (int i = 0; i < maj; i++) {
            for (int j = 0; j < min; j++) {
                int a = i * (min + 1) + j;
                int b = (i + 1) * (min + 1) + j;
                indices[idx++] = a;
                indices[idx++] = a + 1;
                indices[idx++] = b;
                indices[idx++] = b;
                indices[idx++] = a + 1;
                indices[idx++] = b + 1;
            }
        }

        return new Mesh(vertices, indices);
    }

    public static Mesh createCylinder(float radius, float height, int segments) {
        int segs = Math.max(3, segments);
        float halfH = height * 0.5f;

        List<Mesh.Vertex> vertices = new ArrayList<>();
        List<Integer> indices = new ArrayList<>();

        // Side wall
        int sideStart = 0;
        for (int i = 0; i <= segs; i++) {
            float u = (float) i / segs;
            double angle = u * Math.PI * 2.0;
            float cosA = (float) Math.cos(angle);
            float sinA = (float) Math.sin(angle);

            Vector3f normal = new Vector3f(cosA, 0.0f, sinA);
            Vector3f tangent = new Vector3f(-sinA, 0.0f, cosA);

            vertices.add(new Mesh.Vertex(
                    new Vector3f(cosA * radius, -halfH, sinA * radius),
                    new Vector3f(normal), new Vector2f(u, 0.0f), new Vector3f(tangent)));
            vertices.add(new Mesh.Vertex(
                    new Vector3f(cosA * radius, halfH, sinA * radius),
                    new Vector3f(normal), new Vector2f(u, 1.0f), new Vector3f(tangent)));
        }

        for (int i = 0; i < segs; i++) {
            int b0 = sideStart + i * 2;
            int t0 = b0 + 1;
            int b1 = b0 + 2;
            int t1 = b0 + 3;
            indices.add(b0);
            indices.add(t0);
            indices.add(b1);
            indices.add(b1);
            indices.add(t0);
            indices.add(t1);
        }

        // Top cap (+Y)
        int topCenterIdx = vertices.size();
        vertices.add(new Mesh.Vertex(
                new Vector3f(0.0f, halfH, 0.0f),
                new Vector3f(0.0f, 1.0f, 0.0f),
                new Vector2f(0.5f, 0.5f),
                new Vector3f(1.0f, 0.0f, 0.0f)));
        for (int i = 0; i <= segs; i++) {
            double angle = ((double) i / segs) * Math.PI * 2.0;
            float cosA = (float) Math.cos(angle);
            float sinA = (float) Math.sin(angle);
            vertices.add(new Mesh.Vertex(
                    new Vector3f(cosA * radius, halfH, sinA * radius),
                    new Vector3f(0.0f, 1.0f, 0.0f),
                    new Vector2f(cosA * 0.5f + 0.5f, sinA * 0.5f + 0.5f),
                    new Vector3f(1.0f, 0.0f, 0.0f)));
        }
        for (int i = 0; i < segs; i++) {
            indices.add(topCenterIdx);
            indices.add(topCenterIdx + 1 + i + 1);
            indices.add(topCenterIdx + 1 + i);
        }

        // Bottom cap (-Y)
        int botCenterIdx = vertices.size();
        vertices.add(new Mesh.Vertex(
                new Vector3f(0.0f, -halfH, 0.0f),
                new Vector3f(0.0f, -1.0f, 0.0f),
                new Vector2f(0.5f, 0.5f),
                new Vector3f(1.0f, 0.0f, 0.0f)));
        for (int i = 0; i <= segs; i++) {
            double angle = ((double) i / segs) * Math.PI * 2.0;
            float cosA = (float) Math.cos(angle);
            float sinA = (float) Math.sin(angle);
            vertices.add(new Mesh.Vertex(
                    new Vector3f(cosA * radius, -halfH, sinA * radius),
                    new Vector3f(0.0f, -1.0f, 0.0f),
                    new Vector2f(cosA * 0.5f + 0.5f, sinA * 0.5f + 0.5f),
                    new Vector3f(1.0f, 0.0f, 0.0f)));
        }
        for (int i = 0; i < segs; i++) {
            indices.add(botCenterIdx);
            indices.add(botCenterIdx + 1 + i);
            indices.add(botCenterIdx + 1 + i + 1);
        }

        return new Mesh(vertices, toIntArray(indices));
    }

    public static Mesh createFullscreenQuad() {
        float[] vertices = {
                // pos(x,y,z)       normal(0,0,1)   uv(u,v)     tangent(1,0,0)
                -1.0f, -1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f, 1.0f, 0.0f, 0.0f,
                 1.0f, -1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 1.0f, 0.0f, 1.0f, 0.0f, 0.0f,
                 1.0f,  1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 1.0f, 1.0f, 1.0f, 0.0f, 0.0f,
                -1.0f,  1.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, 1.0f, 1.0f, 0.0f, 0.0f
        };
        int[] indices = {0, 1, 2, 0, 2, 3};
        return new Mesh(vertices, indices);
    }

    private static int[] toIntArray(List<Integer> list) {
        int[] arr = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            arr[i] = list.get(i);
        }
        return arr;
    }
}
