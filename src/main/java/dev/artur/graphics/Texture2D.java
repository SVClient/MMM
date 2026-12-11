package dev.artur.graphics;

import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL11.GL_LINEAR;
import static org.lwjgl.opengl.GL11.GL_LINEAR_MIPMAP_LINEAR;
import static org.lwjgl.opengl.GL11.GL_REPEAT;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_RGBA8;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameteri;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL30.glGenerateMipmap;

/**
 * 2D OpenGL texture wrapper with mipmaps, filtering, wrap modes,
 * procedural texture generators, and STBImage file loading.
 * Packed integer colors use {@code 0xRRGGBBAA} format.
 */
public class Texture2D {

    private final int textureId;
    private final int width;
    private final int height;

    public Texture2D(int width, int height, ByteBuffer rgbaPixels, boolean generateMipmaps) {
        this(width, height, rgbaPixels, generateMipmaps, GL_REPEAT, GL_LINEAR);
    }

    public Texture2D(int width, int height, ByteBuffer rgbaPixels, boolean generateMipmaps,
                     int wrapMode, int magFilter) {
        this.width = width;
        this.height = height;
        this.textureId = glGenTextures();

        glBindTexture(GL_TEXTURE_2D, textureId);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrapMode);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrapMode);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER,
                generateMipmaps ? GL_LINEAR_MIPMAP_LINEAR : magFilter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, magFilter);

        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, rgbaPixels);
        if (generateMipmaps) {
            glGenerateMipmap(GL_TEXTURE_2D);
        }
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    public static Texture2D loadFromFile(String path) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer channels = stack.mallocInt(1);

            STBImage.stbi_set_flip_vertically_on_load(true);
            ByteBuffer pixels = STBImage.stbi_load(path, w, h, channels, 4);
            if (pixels == null) {
                throw new RuntimeException("Failed to load texture '" + path + "': "
                        + STBImage.stbi_failure_reason());
            }
            try {
                return new Texture2D(w.get(0), h.get(0), pixels, true);
            } finally {
                STBImage.stbi_image_free(pixels);
            }
        }
    }

    /**
     * Creates a 1x1 solid color texture from a packed {@code 0xRRGGBBAA} color.
     */
    public static Texture2D createSolidColor(int rgba) {
        ByteBuffer buf = MemoryUtil.memAlloc(4);
        try {
            putRgba(buf, rgba);
            buf.flip();
            return new Texture2D(1, 1, buf, false);
        } finally {
            MemoryUtil.memFree(buf);
        }
    }

    /**
     * Creates a checkerboard texture of {@code size x size} pixels with {@code cellSize} squares.
     */
    public static Texture2D createCheckerboard(int size, int cellSize, int rgbaA, int rgbaB) {
        int safeCell = Math.max(1, cellSize);
        ByteBuffer buf = MemoryUtil.memAlloc(size * size * 4);
        try {
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    boolean even = ((x / safeCell) + (y / safeCell)) % 2 == 0;
                    putRgba(buf, even ? rgbaA : rgbaB);
                }
            }
            buf.flip();
            return new Texture2D(size, size, buf, true);
        } finally {
            MemoryUtil.memFree(buf);
        }
    }

    /**
     * Creates a tileable grid texture with major/minor lines.
     */
    public static Texture2D createGridTexture(int size, int bgRgba, int lineRgba) {
        ByteBuffer buf = MemoryUtil.memAlloc(size * size * 4);
        try {
            int lineWidth = Math.max(1, size / 64);
            int subStep = Math.max(4, size / 4);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    boolean border = x < lineWidth || y < lineWidth || x >= size - lineWidth || y >= size - lineWidth;
                    boolean subLine = (x % subStep == 0) || (y % subStep == 0);
                    if (border) {
                        putRgba(buf, lineRgba);
                    } else if (subLine) {
                        putRgba(buf, blendRgba(bgRgba, lineRgba, 0.35f));
                    } else {
                        putRgba(buf, bgRgba);
                    }
                }
            }
            buf.flip();
            return new Texture2D(size, size, buf, true);
        } finally {
            MemoryUtil.memFree(buf);
        }
    }

    /**
     * Generates a tangent-space normal map from a 2D height field in [0, 1].
     */
    public static Texture2D createNormalFromHeight(float[][] heightMap, float strength) {
        int h = heightMap.length;
        int w = heightMap[0].length;
        ByteBuffer buf = MemoryUtil.memAlloc(w * h * 4);
        try {
            for (int y = 0; y < h; y++) {
                int yPrev = (y - 1 + h) % h;
                int yNext = (y + 1) % h;
                for (int x = 0; x < w; x++) {
                    int xPrev = (x - 1 + w) % w;
                    int xNext = (x + 1) % w;

                    float dX = (heightMap[y][xNext] - heightMap[y][xPrev]) * strength;
                    float dY = (heightMap[yNext][x] - heightMap[yPrev][x]) * strength;

                    float nx = -dX;
                    float ny = -dY;
                    float nz = 1.0f;
                    float invLen = 1.0f / (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                    nx *= invLen;
                    ny *= invLen;
                    nz *= invLen;

                    buf.put((byte) Math.round((nx * 0.5f + 0.5f) * 255.0f));
                    buf.put((byte) Math.round((ny * 0.5f + 0.5f) * 255.0f));
                    buf.put((byte) Math.round((nz * 0.5f + 0.5f) * 255.0f));
                    buf.put((byte) 255);
                }
            }
            buf.flip();
            return new Texture2D(w, h, buf, true);
        } finally {
            MemoryUtil.memFree(buf);
        }
    }

    /**
     * Generates a seamless procedural value-noise normal map.
     */
    public static Texture2D createProceduralNoiseNormalMap(int size, float scale, float strength) {
        float[][] height = new float[size][size];
        int period = Math.max(2, Math.round(scale));
        for (int y = 0; y < size; y++) {
            float v = (float) y / size * period;
            for (int x = 0; x < size; x++) {
                float u = (float) x / size * period;
                float n = tileableNoise(u, v, period) * 0.65f
                        + tileableNoise(u * 2.0f, v * 2.0f, period * 2) * 0.35f;
                height[y][x] = n;
            }
        }
        return createNormalFromHeight(height, strength);
    }

    /**
     * Generates a seamless architectural basalt/slate tile albedo texture with subtle stone grain.
     */
    public static Texture2D createArchitecturalTileTexture(int size) {
        ByteBuffer buf = MemoryUtil.memAlloc(size * size * 4);
        try {
            int cells = 2;
            int cellSize = Math.max(1, size / cells);
            for (int y = 0; y < size; y++) {
                float v = (float) y / size * 8.0f;
                int cy = y % cellSize;
                int tileY = y / cellSize;
                for (int x = 0; x < size; x++) {
                    float u = (float) x / size * 8.0f;
                    int cx = x % cellSize;
                    int tileX = x / cellSize;

                    float grain = tileableNoise(u, v, 8) * 0.6f + tileableNoise(u * 2.0f, v * 2.0f, 16) * 0.4f;
                    float tileTone = ((tileX + tileY) & 1) == 0 ? 0.92f : 1.0f;
                    boolean seam = cx < 3 || cy < 3 || cx >= cellSize - 2 || cy >= cellSize - 2;
                    float seamFactor = seam ? 0.42f : (0.78f + grain * 0.28f) * tileTone;

                    int r = Math.min(255, Math.max(0, Math.round(52 * seamFactor)));
                    int g = Math.min(255, Math.max(0, Math.round(58 * seamFactor)));
                    int b = Math.min(255, Math.max(0, Math.round(70 * seamFactor)));
                    buf.put((byte) r).put((byte) g).put((byte) b).put((byte) 255);
                }
            }
            buf.flip();
            return new Texture2D(size, size, buf, true);
        } finally {
            MemoryUtil.memFree(buf);
        }
    }

    /**
     * Generates a matching beveled architectural tile normal map with stone micro-detail.
     */
    public static Texture2D createTileNormalMap(int size) {
        float[][] height = new float[size][size];
        int cells = 2;
        int cellSize = Math.max(1, size / cells);
        for (int y = 0; y < size; y++) {
            float v = (float) y / size * 8.0f;
            int cy = y % cellSize;
            float dy = Math.min(cy, cellSize - 1 - cy);
            for (int x = 0; x < size; x++) {
                float u = (float) x / size * 8.0f;
                int cx = x % cellSize;
                float dx = Math.min(cx, cellSize - 1 - cx);
                float edgeDist = Math.min(dx, dy);
                float bevel = Math.min(1.0f, edgeDist / 6.0f);
                float grain = tileableNoise(u, v, 8) * 0.55f + tileableNoise(u * 2.0f, v * 2.0f, 16) * 0.45f;
                height[y][x] = bevel * 0.85f + grain * 0.15f;
            }
        }
        return createNormalFromHeight(height, 2.6f);
    }

    private static float tileableNoise(float x, float y, int period) {
        int x0 = ((int) Math.floor(x)) % period;
        int y0 = ((int) Math.floor(y)) % period;
        if (x0 < 0) x0 += period;
        if (y0 < 0) y0 += period;
        int x1 = (x0 + 1) % period;
        int y1 = (y0 + 1) % period;

        float fx = x - (float) Math.floor(x);
        float fy = y - (float) Math.floor(y);
        float sx = fx * fx * (3.0f - 2.0f * fx);
        float sy = fy * fy * (3.0f - 2.0f * fy);

        float n00 = hash2D(x0, y0);
        float n10 = hash2D(x1, y0);
        float n01 = hash2D(x0, y1);
        float n11 = hash2D(x1, y1);

        float nx0 = n00 + (n10 - n00) * sx;
        float nx1 = n01 + (n11 - n01) * sx;
        return nx0 + (nx1 - nx0) * sy;
    }

    private static float hash2D(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >> 13)) * 1274126177;
        return ((h ^ (h >> 16)) & 0x7FFFFFFF) / (float) 0x7FFFFFFF;
    }

    private static void putRgba(ByteBuffer buf, int rgba) {
        buf.put((byte) ((rgba >>> 24) & 0xFF));
        buf.put((byte) ((rgba >>> 16) & 0xFF));
        buf.put((byte) ((rgba >>> 8) & 0xFF));
        buf.put((byte) (rgba & 0xFF));
    }

    private static int blendRgba(int a, int b, float t) {
        int ar = (a >>> 24) & 0xFF, ag = (a >>> 16) & 0xFF, ab = (a >>> 8) & 0xFF, aa = a & 0xFF;
        int br = (b >>> 24) & 0xFF, bg = (b >>> 16) & 0xFF, bb = (b >>> 8) & 0xFF, ba = b & 0xFF;
        int r = Math.round(ar + (br - ar) * t);
        int g = Math.round(ag + (bg - ag) * t);
        int bl = Math.round(ab + (bb - ab) * t);
        int al = Math.round(aa + (ba - aa) * t);
        return (r << 24) | (g << 16) | (bl << 8) | al;
    }

    public void bind(int unit) {
        glActiveTexture(GL_TEXTURE0 + unit);
        glBindTexture(GL_TEXTURE_2D, textureId);
    }

    public void unbind() {
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    public int getId() {
        return textureId;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void destroy() {
        glDeleteTextures(textureId);
    }
}
