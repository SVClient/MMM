package dev.artur.ui;

import dev.artur.graphics.ShaderProgram;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayDeque;
import java.util.Deque;

import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_SCISSOR_TEST;
import static org.lwjgl.opengl.GL11.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D;
import static org.lwjgl.opengl.GL11.GL_TRIANGLES;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_INT;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glBlendFunc;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glDrawElements;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glGetInteger;
import static org.lwjgl.opengl.GL11.glIsEnabled;
import static org.lwjgl.opengl.GL11.glScissor;
import static org.lwjgl.opengl.GL13.GL_ACTIVE_TEXTURE;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL15.GL_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL15.GL_DYNAMIC_DRAW;
import static org.lwjgl.opengl.GL15.GL_ELEMENT_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL15.GL_STATIC_DRAW;
import static org.lwjgl.opengl.GL15.glBindBuffer;
import static org.lwjgl.opengl.GL15.glBufferData;
import static org.lwjgl.opengl.GL15.glBufferSubData;
import static org.lwjgl.opengl.GL15.glDeleteBuffers;
import static org.lwjgl.opengl.GL15.glGenBuffers;
import static org.lwjgl.opengl.GL20.GL_COMPILE_STATUS;
import static org.lwjgl.opengl.GL20.GL_CURRENT_PROGRAM;
import static org.lwjgl.opengl.GL20.GL_FRAGMENT_SHADER;
import static org.lwjgl.opengl.GL20.GL_LINK_STATUS;
import static org.lwjgl.opengl.GL20.GL_VERTEX_SHADER;
import static org.lwjgl.opengl.GL20.glAttachShader;
import static org.lwjgl.opengl.GL20.glCompileShader;
import static org.lwjgl.opengl.GL20.glCreateProgram;
import static org.lwjgl.opengl.GL20.glCreateShader;
import static org.lwjgl.opengl.GL20.glDeleteProgram;
import static org.lwjgl.opengl.GL20.glDeleteShader;
import static org.lwjgl.opengl.GL20.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL20.glGetProgramInfoLog;
import static org.lwjgl.opengl.GL20.glGetProgrami;
import static org.lwjgl.opengl.GL20.glGetShaderInfoLog;
import static org.lwjgl.opengl.GL20.glGetShaderi;
import static org.lwjgl.opengl.GL20.glGetUniformLocation;
import static org.lwjgl.opengl.GL20.glLinkProgram;
import static org.lwjgl.opengl.GL20.glShaderSource;
import static org.lwjgl.opengl.GL20.glUniform1i;
import static org.lwjgl.opengl.GL20.glUniform2f;
import static org.lwjgl.opengl.GL20.glUseProgram;
import static org.lwjgl.opengl.GL20.glVertexAttribPointer;
import static org.lwjgl.opengl.GL30.GL_VERTEX_ARRAY_BINDING;
import static org.lwjgl.opengl.GL30.glBindVertexArray;
import static org.lwjgl.opengl.GL30.glDeleteVertexArrays;
import static org.lwjgl.opengl.GL30.glGenVertexArrays;

/**
 * Batched OpenGL 3.3 Core 2D/UI renderer supporting SDF rounded rectangles,
 * borders, soft drop shadows, textured quads, text glyphs, and nested scissor clipping.
 */
public class UiRenderer {

    private static final int MAX_QUADS = 2048;
    private static final int FLOATS_PER_VERTEX = 20;
    private static final int VERTEX_STRIDE_BYTES = FLOATS_PER_VERTEX * Float.BYTES;
    private static final int VERTICES_PER_QUAD = 4;
    private static final int INDICES_PER_QUAD = 6;

    private static final float MODE_SDF_RECT = 0f;
    private static final float MODE_SDF_SHADOW = 1f;
    private static final float MODE_TEXTURED = 2f;

    private record ClipRect(int x, int y, int width, int height) {
    }

    private ShaderProgram shaderProgram;
    private int programId;
    private int uScreenSizeLoc;
    private int uTextureLoc;

    private int vaoId;
    private int vboId;
    private int eboId;

    private FloatBuffer vertexBuffer;
    private int quadCount;
    private int currentTextureId;

    private int screenWidth = 1280;
    private int screenHeight = 720;

    private final Deque<ClipRect> clipStack = new ArrayDeque<>();
    private FontAtlas defaultFont;
    private boolean initialized;

    // Saved GL state
    private boolean prevBlend;
    private boolean prevDepthTest;
    private boolean prevCullFace;
    private boolean prevScissorTest;
    private int prevProgram;
    private int prevVao;
    private int prevActiveTexture;
    private int prevTexture2d;

    public void init() {
        if (initialized) {
            return;
        }
        shaderProgram = ShaderProgram.fromResources("shaders/ui.vert", "shaders/ui.frag");
        programId = shaderProgram.getProgramId();
        uScreenSizeLoc = glGetUniformLocation(programId, "uScreenSize");
        uTextureLoc = glGetUniformLocation(programId, "uTexture");

        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);

        vboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboId);
        glBufferData(GL_ARRAY_BUFFER, (long) MAX_QUADS * VERTICES_PER_QUAD * VERTEX_STRIDE_BYTES, GL_DYNAMIC_DRAW);

        int[] indices = new int[MAX_QUADS * INDICES_PER_QUAD];
        for (int i = 0; i < MAX_QUADS; i++) {
            int v = i * 4;
            int idx = i * 6;
            indices[idx] = v;
            indices[idx + 1] = v + 1;
            indices[idx + 2] = v + 2;
            indices[idx + 3] = v + 2;
            indices[idx + 4] = v + 3;
            indices[idx + 5] = v;
        }
        IntBuffer indexBuffer = MemoryUtil.memAllocInt(indices.length);
        try {
            indexBuffer.put(indices).flip();
            eboId = glGenBuffers();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indexBuffer, GL_STATIC_DRAW);
        } finally {
            MemoryUtil.memFree(indexBuffer);
        }

        int offset = 0;
        offset = enableAttrib(0, 2, offset); // aPos
        offset = enableAttrib(1, 2, offset); // aUv
        offset = enableAttrib(2, 4, offset); // aColor
        offset = enableAttrib(3, 4, offset); // aBorderColor
        offset = enableAttrib(4, 4, offset); // aRectParams
        enableAttrib(5, 4, offset);          // aExtra

        glBindVertexArray(0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);

        vertexBuffer = MemoryUtil.memAllocFloat(MAX_QUADS * VERTICES_PER_QUAD * FLOATS_PER_VERTEX);
        defaultFont = new FontAtlas();
        initialized = true;
    }

    private int enableAttrib(int index, int size, int floatOffset) {
        glEnableVertexAttribArray(index);
        glVertexAttribPointer(index, size, GL_FLOAT, false, VERTEX_STRIDE_BYTES, (long) floatOffset * Float.BYTES);
        return floatOffset + size;
    }

    public FontAtlas getDefaultFont() {
        return defaultFont;
    }

    public void setDefaultFont(FontAtlas defaultFont) {
        if (this.defaultFont != null && this.defaultFont != defaultFont) {
            this.defaultFont.destroy();
        }
        this.defaultFont = defaultFont;
    }

    /**
     * Begins a UI rendering pass for the given viewport dimensions.
     */
    public void begin(int screenWidth, int screenHeight) {
        if (!initialized) {
            init();
        }
        this.screenWidth = Math.max(1, screenWidth);
        this.screenHeight = Math.max(1, screenHeight);
        this.quadCount = 0;
        this.currentTextureId = 0;
        this.clipStack.clear();
        vertexBuffer.clear();

        saveGlState();

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_CULL_FACE);
        glDisable(GL_SCISSOR_TEST);

        glUseProgram(programId);
        glUniform2f(uScreenSizeLoc, this.screenWidth, this.screenHeight);
        glUniform1i(uTextureLoc, 0);
        glActiveTexture(GL_TEXTURE0);
        glBindVertexArray(vaoId);
    }

    /**
     * Flushes any remaining batched geometry and restores prior OpenGL state.
     */
    public void end() {
        flush();
        while (!clipStack.isEmpty()) {
            clipStack.pop();
        }
        restoreGlState();
    }

    /**
     * Pushes a screen-space scissor clip rectangle (top-left origin), intersected with any active clip.
     */
    public void pushClip(float x, float y, float w, float h) {
        flush();
        int ix = Math.round(x);
        int iy = Math.round(y);
        int ix2 = Math.round(x + Math.max(0f, w));
        int iy2 = Math.round(y + Math.max(0f, h));

        if (!clipStack.isEmpty()) {
            ClipRect parent = clipStack.peek();
            ix = Math.max(ix, parent.x());
            iy = Math.max(iy, parent.y());
            ix2 = Math.min(ix2, parent.x() + parent.width());
            iy2 = Math.min(iy2, parent.y() + parent.height());
        } else {
            ix = Math.max(0, ix);
            iy = Math.max(0, iy);
            ix2 = Math.min(screenWidth, ix2);
            iy2 = Math.min(screenHeight, iy2);
        }

        int cw = Math.max(0, ix2 - ix);
        int ch = Math.max(0, iy2 - iy);
        ClipRect next = new ClipRect(ix, iy, cw, ch);
        clipStack.push(next);
        applyScissor(next);
    }

    /**
     * Pops the most recent scissor clip rectangle.
     */
    public void popClip() {
        flush();
        if (!clipStack.isEmpty()) {
            clipStack.pop();
        }
        if (clipStack.isEmpty()) {
            glDisable(GL_SCISSOR_TEST);
        } else {
            applyScissor(clipStack.peek());
        }
    }

    private void applyScissor(ClipRect rect) {
        glEnable(GL_SCISSOR_TEST);
        int glY = screenHeight - (rect.y() + rect.height());
        glScissor(rect.x(), glY, rect.width(), rect.height());
    }

    public void drawRect(float x, float y, float w, float h, Color fill) {
        drawRoundedRect(x, y, w, h, 0f, fill, Color.TRANSPARENT, 0f);
    }

    public void drawRoundedRect(float x, float y, float w, float h, float radius, Color fill) {
        drawRoundedRect(x, y, w, h, radius, fill, Color.TRANSPARENT, 0f);
    }

    public void drawRoundedRect(float x, float y, float w, float h, float radius,
                                Color fill, Color border, float borderWidth) {
        if (w <= 0f || h <= 0f) {
            return;
        }
        if (fill.a() <= 0.001f && (borderWidth <= 0f || border.a() <= 0.001f)) {
            return;
        }
        ensureBatchCapacity(0);
        pushQuad(
            x, y, x + w, y + h,
            0f, 0f, w, h,
            fill, border,
            w, h, radius, borderWidth,
            MODE_SDF_RECT, 0f
        );
    }

    public void drawShadow(float x, float y, float w, float h, float radius, float blur, Color color) {
        if (w <= 0f || h <= 0f || blur <= 0f || color.a() <= 0.001f) {
            return;
        }
        ensureBatchCapacity(0);
        float pad = blur;
        pushQuad(
            x - pad, y - pad, x + w + pad, y + h + pad,
            -pad, -pad, w + pad, h + pad,
            color, Color.TRANSPARENT,
            w, h, radius, 0f,
            MODE_SDF_SHADOW, blur
        );
    }

    /**
     * Draws a styled box including optional drop shadow, rounded background, and border.
     */
    public void drawStyledBox(float x, float y, float w, float h, UiStyle style, Color resolvedBg) {
        if (style.getShadowBlur() > 0f && style.getShadowColor().a() > 0.001f) {
            drawShadow(
                x + style.getShadowOffsetX(),
                y + style.getShadowOffsetY(),
                w, h,
                style.getCornerRadius(),
                style.getShadowBlur(),
                style.getShadowColor()
            );
        }
        drawRoundedRect(
            x, y, w, h,
            style.getCornerRadius(),
            resolvedBg,
            style.getBorderColor(),
            style.getBorderWidth()
        );
    }

    public void drawTexturedRect(int textureId, float x, float y, float w, float h,
                                 float u0, float v0, float u1, float v1, Color tint) {
        if (textureId == 0 || w <= 0f || h <= 0f || tint.a() <= 0.001f) {
            return;
        }
        ensureBatchCapacity(textureId);
        pushQuad(
            x, y, x + w, y + h,
            u0, v0, u1, v1,
            tint, Color.TRANSPARENT,
            w, h, 0f, 0f,
            MODE_TEXTURED, 0f
        );
    }

    public void drawText(String text, float x, float y, float fontSize, Color color) {
        drawText(defaultFont, text, x, y, fontSize, color);
    }

    public void drawText(FontAtlas font, String text, float x, float y, float fontSize, Color color) {
        if (font == null || text == null || text.isEmpty() || color.a() <= 0.001f) {
            return;
        }
        float scale = fontSize / font.getBaseSize();
        float cursorX = x;
        float baselineY = y + font.getAscent(fontSize);
        int texId = font.getTextureId();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            FontAtlas.Glyph g = font.getGlyph(c);
            if (g.width() > 0f && g.height() > 0f) {
                float gx = cursorX + g.xOff() * scale;
                float gy = baselineY + g.yOff() * scale;
                float gw = g.width() * scale;
                float gh = g.height() * scale;
                ensureBatchCapacity(texId);
                pushQuad(
                    gx, gy, gx + gw, gy + gh,
                    g.u0(), g.v0(), g.u1(), g.v1(),
                    color, Color.TRANSPARENT,
                    gw, gh, 0f, 0f,
                    MODE_TEXTURED, 0f
                );
            }
            cursorX += g.xAdvance() * scale;
        }
    }

    private void ensureBatchCapacity(int textureId) {
        if (textureId != 0 && textureId != currentTextureId) {
            flush();
            currentTextureId = textureId;
        } else if (quadCount >= MAX_QUADS) {
            flush();
        }
    }

    private void pushQuad(float x0, float y0, float x1, float y1,
                          float u0, float v0, float u1, float v1,
                          Color fill, Color border,
                          float rectW, float rectH, float radius, float borderW,
                          float mode, float shadowBlur) {
        putVertex(x0, y0, u0, v0, fill, border, rectW, rectH, radius, borderW, mode, shadowBlur);
        putVertex(x1, y0, u1, v0, fill, border, rectW, rectH, radius, borderW, mode, shadowBlur);
        putVertex(x1, y1, u1, v1, fill, border, rectW, rectH, radius, borderW, mode, shadowBlur);
        putVertex(x0, y1, u0, v1, fill, border, rectW, rectH, radius, borderW, mode, shadowBlur);
        quadCount++;
    }

    private void putVertex(float x, float y, float u, float v,
                           Color fill, Color border,
                           float rectW, float rectH, float radius, float borderW,
                           float mode, float shadowBlur) {
        vertexBuffer.put(x).put(y);
        vertexBuffer.put(u).put(v);
        vertexBuffer.put(fill.r()).put(fill.g()).put(fill.b()).put(fill.a());
        vertexBuffer.put(border.r()).put(border.g()).put(border.b()).put(border.a());
        vertexBuffer.put(rectW).put(rectH).put(radius).put(borderW);
        vertexBuffer.put(mode).put(shadowBlur).put(0f).put(0f);
    }

    public void flush() {
        if (quadCount == 0) {
            return;
        }
        vertexBuffer.flip();
        glBindBuffer(GL_ARRAY_BUFFER, vboId);
        glBufferSubData(GL_ARRAY_BUFFER, 0, vertexBuffer);

        if (currentTextureId != 0) {
            glBindTexture(GL_TEXTURE_2D, currentTextureId);
        }
        glDrawElements(GL_TRIANGLES, quadCount * INDICES_PER_QUAD, GL_UNSIGNED_INT, 0L);

        vertexBuffer.clear();
        quadCount = 0;
    }

    public void destroy() {
        if (!initialized) {
            return;
        }
        if (defaultFont != null) {
            defaultFont.destroy();
            defaultFont = null;
        }
        if (vertexBuffer != null) {
            MemoryUtil.memFree(vertexBuffer);
            vertexBuffer = null;
        }
        glDeleteBuffers(vboId);
        glDeleteBuffers(eboId);
        glDeleteVertexArrays(vaoId);
        if (shaderProgram != null) {
            shaderProgram.destroy();
            shaderProgram = null;
        }
        initialized = false;
    }

    private void saveGlState() {
        prevBlend = glIsEnabled(GL_BLEND);
        prevDepthTest = glIsEnabled(GL_DEPTH_TEST);
        prevCullFace = glIsEnabled(GL_CULL_FACE);
        prevScissorTest = glIsEnabled(GL_SCISSOR_TEST);
        prevProgram = glGetInteger(GL_CURRENT_PROGRAM);
        prevVao = glGetInteger(GL_VERTEX_ARRAY_BINDING);
        prevActiveTexture = glGetInteger(GL_ACTIVE_TEXTURE);
        prevTexture2d = glGetInteger(GL_TEXTURE_BINDING_2D);
    }

    private void restoreGlState() {
        if (prevBlend) glEnable(GL_BLEND); else glDisable(GL_BLEND);
        if (prevDepthTest) glEnable(GL_DEPTH_TEST); else glDisable(GL_DEPTH_TEST);
        if (prevCullFace) glEnable(GL_CULL_FACE); else glDisable(GL_CULL_FACE);
        if (prevScissorTest) glEnable(GL_SCISSOR_TEST); else glDisable(GL_SCISSOR_TEST);
        glActiveTexture(prevActiveTexture);
        glBindTexture(GL_TEXTURE_2D, prevTexture2d);
        glBindVertexArray(prevVao);
        glUseProgram(prevProgram);
    }
}
