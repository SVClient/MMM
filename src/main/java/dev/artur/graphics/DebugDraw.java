package dev.artur.graphics;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_LINES;
import static org.lwjgl.opengl.GL11.glDrawArrays;
import static org.lwjgl.opengl.GL15.GL_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL15.GL_DYNAMIC_DRAW;
import static org.lwjgl.opengl.GL15.glBindBuffer;
import static org.lwjgl.opengl.GL15.glBufferData;
import static org.lwjgl.opengl.GL15.glBufferSubData;
import static org.lwjgl.opengl.GL15.glDeleteBuffers;
import static org.lwjgl.opengl.GL15.glGenBuffers;
import static org.lwjgl.opengl.GL20.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glVertexAttribPointer;
import static org.lwjgl.opengl.GL30.glBindVertexArray;
import static org.lwjgl.opengl.GL30.glDeleteVertexArrays;
import static org.lwjgl.opengl.GL30.glGenVertexArrays;

/**
 * Batched 3D debug line renderer for boxes, spheres, grids, and arbitrary lines.
 */
public class DebugDraw {

    private static final int MAX_VERTICES = 65536;
    private static final int FLOATS_PER_VERTEX = 6; // pos vec3 + color vec3

    private ShaderProgram shader;
    private int vaoId;
    private int vboId;
    private final float[] buffer = new float[MAX_VERTICES * FLOATS_PER_VERTEX];
    private int vertexCount = 0;

    public void init() {
        shader = ShaderProgram.fromResources("shaders/debug.vert", "shaders/debug.frag");
        vaoId = glGenVertexArrays();
        vboId = glGenBuffers();

        glBindVertexArray(vaoId);
        glBindBuffer(GL_ARRAY_BUFFER, vboId);
        glBufferData(GL_ARRAY_BUFFER, (long) MAX_VERTICES * FLOATS_PER_VERTEX * Float.BYTES, GL_DYNAMIC_DRAW);

        int stride = FLOATS_PER_VERTEX * Float.BYTES;
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, stride, 0L);

        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1, 3, GL_FLOAT, false, stride, 3L * Float.BYTES);

        glBindVertexArray(0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
    }

    public void drawLine(Vector3f a, Vector3f b, Vector3f color) {
        if (vertexCount + 2 > MAX_VERTICES) {
            return;
        }
        putVertex(a.x, a.y, a.z, color.x, color.y, color.z);
        putVertex(b.x, b.y, b.z, color.x, color.y, color.z);
    }

    public void drawBox(Vector3f min, Vector3f max, Vector3f color) {
        Vector3f p000 = new Vector3f(min.x, min.y, min.z);
        Vector3f p100 = new Vector3f(max.x, min.y, min.z);
        Vector3f p110 = new Vector3f(max.x, max.y, min.z);
        Vector3f p010 = new Vector3f(min.x, max.y, min.z);
        Vector3f p001 = new Vector3f(min.x, min.y, max.z);
        Vector3f p101 = new Vector3f(max.x, min.y, max.z);
        Vector3f p111 = new Vector3f(max.x, max.y, max.z);
        Vector3f p011 = new Vector3f(min.x, max.y, max.z);

        drawLine(p000, p100, color);
        drawLine(p100, p110, color);
        drawLine(p110, p010, color);
        drawLine(p010, p000, color);

        drawLine(p001, p101, color);
        drawLine(p101, p111, color);
        drawLine(p111, p011, color);
        drawLine(p011, p001, color);

        drawLine(p000, p001, color);
        drawLine(p100, p101, color);
        drawLine(p110, p111, color);
        drawLine(p010, p011, color);
    }

    public void drawSphere(Vector3f center, float radius, Vector3f color) {
        int segs = 24;
        Vector3f prevXY = new Vector3f();
        Vector3f prevXZ = new Vector3f();
        Vector3f prevYZ = new Vector3f();
        Vector3f curr = new Vector3f();

        for (int i = 0; i <= segs; i++) {
            double angle = ((double) i / segs) * Math.PI * 2.0;
            float c = (float) Math.cos(angle) * radius;
            float s = (float) Math.sin(angle) * radius;

            Vector3f xy = new Vector3f(center.x + c, center.y + s, center.z);
            Vector3f xz = new Vector3f(center.x + c, center.y, center.z + s);
            Vector3f yz = new Vector3f(center.x, center.y + c, center.z + s);

            if (i > 0) {
                drawLine(prevXY, xy, color);
                drawLine(prevXZ, xz, color);
                drawLine(prevYZ, yz, color);
            }
            prevXY.set(xy);
            prevXZ.set(xz);
            prevYZ.set(yz);
        }
    }

    public void drawGrid(int halfExtent, float spacing, Vector3f color) {
        float limit = halfExtent * spacing;
        Vector3f a = new Vector3f();
        Vector3f b = new Vector3f();
        for (int i = -halfExtent; i <= halfExtent; i++) {
            float offset = i * spacing;
            drawLine(a.set(offset, 0.0f, -limit), b.set(offset, 0.0f, limit), color);
            drawLine(a.set(-limit, 0.0f, offset), b.set(limit, 0.0f, offset), color);
        }
    }

    private void putVertex(float x, float y, float z, float r, float g, float b) {
        int base = vertexCount * FLOATS_PER_VERTEX;
        buffer[base] = x;
        buffer[base + 1] = y;
        buffer[base + 2] = z;
        buffer[base + 3] = r;
        buffer[base + 4] = g;
        buffer[base + 5] = b;
        vertexCount++;
    }

    public void render(Matrix4f viewProj) {
        if (vertexCount == 0) {
            return;
        }

        FloatBuffer fb = MemoryUtil.memAllocFloat(vertexCount * FLOATS_PER_VERTEX);
        try {
            fb.put(buffer, 0, vertexCount * FLOATS_PER_VERTEX).flip();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            glBufferSubData(GL_ARRAY_BUFFER, 0L, fb);
        } finally {
            MemoryUtil.memFree(fb);
            glBindBuffer(GL_ARRAY_BUFFER, 0);
        }

        shader.bind();
        shader.setUniform("uViewProj", viewProj);

        glBindVertexArray(vaoId);
        glDrawArrays(GL_LINES, 0, vertexCount);
        glBindVertexArray(0);
        shader.unbind();

        vertexCount = 0;
    }

    public void destroy() {
        if (shader != null) {
            shader.destroy();
            shader = null;
        }
        if (vboId != 0) {
            glDeleteBuffers(vboId);
            vboId = 0;
        }
        if (vaoId != 0) {
            glDeleteVertexArrays(vaoId);
            vaoId = 0;
        }
    }
}
