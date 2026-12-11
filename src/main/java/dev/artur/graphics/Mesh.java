package dev.artur.graphics;

import org.joml.Vector2f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_TRIANGLES;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_INT;
import static org.lwjgl.opengl.GL11.glDrawElements;
import static org.lwjgl.opengl.GL15.GL_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL15.GL_ELEMENT_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL15.GL_STATIC_DRAW;
import static org.lwjgl.opengl.GL15.glBindBuffer;
import static org.lwjgl.opengl.GL15.glBufferData;
import static org.lwjgl.opengl.GL15.glDeleteBuffers;
import static org.lwjgl.opengl.GL15.glGenBuffers;
import static org.lwjgl.opengl.GL20.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glVertexAttribPointer;
import static org.lwjgl.opengl.GL30.glBindVertexArray;
import static org.lwjgl.opengl.GL30.glDeleteVertexArrays;
import static org.lwjgl.opengl.GL30.glGenVertexArrays;

/**
 * GPU mesh storing interleaved vertex attributes (position, normal, UV, tangent)
 * in a VAO/VBO/EBO along with a computed bounding radius.
 */
public class Mesh {

    public static final int FLOATS_PER_VERTEX = 11;
    public static final int STRIDE_BYTES = FLOATS_PER_VERTEX * Float.BYTES;

    /**
     * Interleaved vertex layout matching the PBR shader attributes.
     */
    public record Vertex(Vector3f position, Vector3f normal, Vector2f uv, Vector3f tangent) {
    }

    private final int vaoId;
    private final int vboId;
    private final int eboId;
    private final int vertexCount;
    private final int indexCount;
    private final float boundingRadius;

    public Mesh(List<Vertex> vertices, int[] indices) {
        this(flatten(vertices), indices);
    }

    public Mesh(float[] interleavedVertices, int[] indices) {
        if (interleavedVertices.length % FLOATS_PER_VERTEX != 0) {
            throw new IllegalArgumentException(
                    "Vertex array length must be a multiple of " + FLOATS_PER_VERTEX);
        }

        this.vertexCount = interleavedVertices.length / FLOATS_PER_VERTEX;
        this.indexCount = indices.length;
        this.boundingRadius = computeBoundingRadius(interleavedVertices);

        vaoId = glGenVertexArrays();
        vboId = glGenBuffers();
        eboId = glGenBuffers();

        glBindVertexArray(vaoId);

        FloatBuffer vertexBuffer = MemoryUtil.memAllocFloat(interleavedVertices.length);
        IntBuffer indexBuffer = MemoryUtil.memAllocInt(indices.length);
        try {
            vertexBuffer.put(interleavedVertices).flip();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            glBufferData(GL_ARRAY_BUFFER, vertexBuffer, GL_STATIC_DRAW);

            indexBuffer.put(indices).flip();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indexBuffer, GL_STATIC_DRAW);

            // 0: position (vec3)
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 3, GL_FLOAT, false, STRIDE_BYTES, 0L);

            // 1: normal (vec3)
            glEnableVertexAttribArray(1);
            glVertexAttribPointer(1, 3, GL_FLOAT, false, STRIDE_BYTES, 3L * Float.BYTES);

            // 2: uv (vec2)
            glEnableVertexAttribArray(2);
            glVertexAttribPointer(2, 2, GL_FLOAT, false, STRIDE_BYTES, 6L * Float.BYTES);

            // 3: tangent (vec3)
            glEnableVertexAttribArray(3);
            glVertexAttribPointer(3, 3, GL_FLOAT, false, STRIDE_BYTES, 8L * Float.BYTES);
        } finally {
            MemoryUtil.memFree(vertexBuffer);
            MemoryUtil.memFree(indexBuffer);
            glBindVertexArray(0);
            glBindBuffer(GL_ARRAY_BUFFER, 0);
        }
    }

    private static float[] flatten(List<Vertex> vertices) {
        float[] data = new float[vertices.size() * FLOATS_PER_VERTEX];
        for (int i = 0; i < vertices.size(); i++) {
            Vertex v = vertices.get(i);
            int base = i * FLOATS_PER_VERTEX;
            data[base] = v.position().x;
            data[base + 1] = v.position().y;
            data[base + 2] = v.position().z;
            data[base + 3] = v.normal().x;
            data[base + 4] = v.normal().y;
            data[base + 5] = v.normal().z;
            data[base + 6] = v.uv().x;
            data[base + 7] = v.uv().y;
            data[base + 8] = v.tangent().x;
            data[base + 9] = v.tangent().y;
            data[base + 10] = v.tangent().z;
        }
        return data;
    }

    private static float computeBoundingRadius(float[] data) {
        float maxSq = 0.0f;
        for (int i = 0; i < data.length; i += FLOATS_PER_VERTEX) {
            float x = data[i];
            float y = data[i + 1];
            float z = data[i + 2];
            float dSq = x * x + y * y + z * z;
            if (dSq > maxSq) {
                maxSq = dSq;
            }
        }
        return (float) Math.sqrt(maxSq);
    }

    public void draw() {
        glBindVertexArray(vaoId);
        glDrawElements(GL_TRIANGLES, indexCount, GL_UNSIGNED_INT, 0L);
        glBindVertexArray(0);
    }

    public float getBoundingRadius() {
        return boundingRadius;
    }

    public int getVertexCount() {
        return vertexCount;
    }

    public int getIndexCount() {
        return indexCount;
    }

    public void destroy() {
        glDeleteBuffers(vboId);
        glDeleteBuffers(eboId);
        glDeleteVertexArrays(vaoId);
    }
}
