package dev.artur.ui;

import org.lwjgl.stb.STBTTBakedChar;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_LINEAR;
import static org.lwjgl.opengl.GL11.GL_NEAREST;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_RGBA8;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameteri;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T;
import static org.lwjgl.stb.STBTruetype.stbtt_BakeFontBitmap;
import static org.lwjgl.stb.STBTruetype.stbtt_GetFontVMetrics;
import static org.lwjgl.stb.STBTruetype.stbtt_InitFont;
import static org.lwjgl.stb.STBTruetype.stbtt_ScaleForPixelHeight;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.memAlloc;
import static org.lwjgl.system.MemoryUtil.memFree;

/**
 * Font texture atlas backed by STB TrueType with an automatic procedural 8x8 fallback
 * when no system TrueType font is available.
 */
public class FontAtlas {

    private static final int FIRST_CHAR = 32;
    private static final int CHAR_COUNT = 95; // ASCII 32..126
    private static final int ATLAS_SIZE = 512;
    private static final float DEFAULT_BASE_SIZE = 32f;

    private static final List<String> SYSTEM_FONT_PATHS = List.of(
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        "/usr/share/fonts/TTF/DejaVuSans.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
        "/usr/share/fonts/liberation-sans/LiberationSans-Regular.ttf",
        "/usr/share/fonts/noto/NotoSans-Regular.ttf",
        "/usr/share/fonts/truetype/noto/NotoSans-Regular.ttf",
        "/usr/share/fonts/truetype/ubuntu/Ubuntu-R.ttf",
        "/usr/share/fonts/truetype/freefont/FreeSans.ttf"
    );

    /**
     * Metrics and UV coordinates for a single baked glyph.
     */
    public record Glyph(
        float xOff,
        float yOff,
        float width,
        float height,
        float xAdvance,
        float u0,
        float v0,
        float u1,
        float v1
    ) {
    }

    private final Glyph[] glyphs = new Glyph[CHAR_COUNT];
    private int textureId;
    private float baseSize;
    private float baseAscent;
    private float baseLineHeight;

    /**
     * Creates a FontAtlas by searching common system font locations, falling back
     * to a built-in procedural 8x8 bitmap font if none are found.
     */
    public FontAtlas() {
        this(findSystemFont(), DEFAULT_BASE_SIZE);
    }

    /**
     * Creates a FontAtlas from the given TTF path (or procedural fallback if null/unreadable).
     */
    public FontAtlas(String fontPath, float baseSize) {
        this.baseSize = Math.max(8f, baseSize);
        if (fontPath != null && tryLoadTrueType(fontPath, this.baseSize)) {
            return;
        }
        buildProceduralFallbackAtlas();
    }

    private static String findSystemFont() {
        for (String path : SYSTEM_FONT_PATHS) {
            if (Files.isRegularFile(Path.of(path))) {
                return path;
            }
        }
        return null;
    }

    private boolean tryLoadTrueType(String fontPath, float pixelHeight) {
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(Path.of(fontPath));
        } catch (IOException e) {
            return false;
        }

        ByteBuffer ttfBuffer = memAlloc(bytes.length);
        ByteBuffer alphaBitmap = memAlloc(ATLAS_SIZE * ATLAS_SIZE);
        ByteBuffer rgbaBitmap = memAlloc(ATLAS_SIZE * ATLAS_SIZE * 4);
        STBTTBakedChar.Buffer charData = STBTTBakedChar.malloc(CHAR_COUNT);

        try {
            ttfBuffer.put(bytes).flip();

            STBTTFontinfo fontInfo = STBTTFontinfo.create();
            if (!stbtt_InitFont(fontInfo, ttfBuffer)) {
                return false;
            }

            try (MemoryStack stack = stackPush()) {
                IntBuffer ascent = stack.mallocInt(1);
                IntBuffer descent = stack.mallocInt(1);
                IntBuffer lineGap = stack.mallocInt(1);
                stbtt_GetFontVMetrics(fontInfo, ascent, descent, lineGap);
                float scale = stbtt_ScaleForPixelHeight(fontInfo, pixelHeight);
                this.baseAscent = ascent.get(0) * scale;
                this.baseLineHeight = (ascent.get(0) - descent.get(0) + lineGap.get(0)) * scale;
            }

            int result = stbtt_BakeFontBitmap(ttfBuffer, pixelHeight, alphaBitmap, ATLAS_SIZE, ATLAS_SIZE, FIRST_CHAR, charData);
            if (result <= 0) {
                return false;
            }

            for (int i = 0; i < ATLAS_SIZE * ATLAS_SIZE; i++) {
                byte alpha = alphaBitmap.get(i);
                rgbaBitmap.put((byte) 255);
                rgbaBitmap.put((byte) 255);
                rgbaBitmap.put((byte) 255);
                rgbaBitmap.put(alpha);
            }
            rgbaBitmap.flip();

            this.textureId = uploadTexture(ATLAS_SIZE, ATLAS_SIZE, rgbaBitmap, GL_LINEAR);

            for (int i = 0; i < CHAR_COUNT; i++) {
                STBTTBakedChar bc = charData.get(i);
                float x0 = bc.x0();
                float y0 = bc.y0();
                float x1 = bc.x1();
                float y1 = bc.y1();
                glyphs[i] = new Glyph(
                    bc.xoff(),
                    bc.yoff(),
                    x1 - x0,
                    y1 - y0,
                    bc.xadvance(),
                    x0 / ATLAS_SIZE,
                    y0 / ATLAS_SIZE,
                    x1 / ATLAS_SIZE,
                    y1 / ATLAS_SIZE
                );
            }
            return true;
        } finally {
            charData.free();
            memFree(rgbaBitmap);
            memFree(alphaBitmap);
            memFree(ttfBuffer);
        }
    }

    private void buildProceduralFallbackAtlas() {
        this.baseSize = 8f;
        this.baseAscent = 7f;
        this.baseLineHeight = 10f;

        int cols = 16;
        int rows = 6;
        int cellW = 8;
        int cellH = 8;
        int texW = cols * cellW;
        int texH = rows * cellH;

        ByteBuffer rgba = memAlloc(texW * texH * 4);
        try {
            for (int i = 0; i < texW * texH * 4; i++) {
                rgba.put((byte) 0);
            }
            rgba.clear();

            for (int i = 0; i < CHAR_COUNT; i++) {
                int col = i % cols;
                int row = i / cols;
                int px = col * cellW;
                int py = row * cellH;
                long bits = getFallbackGlyphBits((char) (FIRST_CHAR + i));

                for (int gy = 0; gy < 7; gy++) {
                    int rowBits = (int) ((bits >> ((6 - gy) * 5)) & 0x1F);
                    for (int gx = 0; gx < 5; gx++) {
                        boolean on = ((rowBits >> (4 - gx)) & 1) != 0;
                        if (on) {
                            int idx = ((py + gy) * texW + (px + gx)) * 4;
                            rgba.put(idx, (byte) 255);
                            rgba.put(idx + 1, (byte) 255);
                            rgba.put(idx + 2, (byte) 255);
                            rgba.put(idx + 3, (byte) 255);
                        }
                    }
                }

                float u0 = (float) px / texW;
                float v0 = (float) py / texH;
                float u1 = (float) (px + 6) / texW;
                float v1 = (float) (py + 8) / texH;
                glyphs[i] = new Glyph(0f, -7f, 6f, 8f, 6f, u0, v0, u1, v1);
            }

            rgba.position(0);
            rgba.limit(texW * texH * 4);
            this.textureId = uploadTexture(texW, texH, rgba, GL_NEAREST);
        } finally {
            memFree(rgba);
        }
    }

    private static int uploadTexture(int width, int height, ByteBuffer rgbaData, int filter) {
        int tex = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, tex);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, rgbaData);
        glBindTexture(GL_TEXTURE_2D, 0);
        return tex;
    }

    /**
     * Measures the pixel width of a single-line string at the specified font size.
     */
    public float measureWidth(String text, float fontSize) {
        if (text == null || text.isEmpty()) {
            return 0f;
        }
        float scale = fontSize / baseSize;
        float width = 0f;
        for (int i = 0; i < text.length(); i++) {
            Glyph g = getGlyph(text.charAt(i));
            width += g.xAdvance() * scale;
        }
        return width;
    }

    /**
     * Returns the line height in pixels for the specified font size.
     */
    public float getLineHeight(float fontSize) {
        return baseLineHeight * (fontSize / baseSize);
    }

    /**
     * Returns the baseline ascent in pixels for the specified font size.
     */
    public float getAscent(float fontSize) {
        return baseAscent * (fontSize / baseSize);
    }

    public float getBaseSize() {
        return baseSize;
    }

    public int getTextureId() {
        return textureId;
    }

    /**
     * Returns the glyph metrics for a character, falling back to space if out of ASCII range.
     */
    public Glyph getGlyph(char c) {
        int idx = c - FIRST_CHAR;
        if (idx < 0 || idx >= CHAR_COUNT) {
            return glyphs[0];
        }
        return glyphs[idx];
    }

    public void destroy() {
        if (textureId != 0) {
            glDeleteTextures(textureId);
            textureId = 0;
        }
    }

    /**
     * Compact 5x7 bitmap glyphs (35 bits per char, row-major) for procedural fallback.
     */
    private static long getFallbackGlyphBits(char c) {
        return switch (c) {
            case ' ' -> 0x000000000L;
            case '!' -> 0x084210040L;
            case '"' -> 0x14A500000L;
            case '#' -> 0x14F54F540L;
            case '$' -> 0x0E5C39C70L;
            case '%' -> 0x192244930L;
            case '&' -> 0x0C9465268L;
            case '\'' -> 0x084200000L;
            case '(' -> 0x044421040L;
            case ')' -> 0x082108440L;
            case '*' -> 0x005471500L;
            case '+' -> 0x0021F8840L;
            case ',' -> 0x000000880L;
            case '-' -> 0x0000F8000L;
            case '.' -> 0x000000040L;
            case '/' -> 0x011224480L;
            case '0' -> 0x0E55654E0L;
            case '1' -> 0x0462108E0L;
            case '2' -> 0x0E44444F0L;
            case '3' -> 0x1E11C11E0L;
            case '4' -> 0x1152F8420L;
            case '5' -> 0x1F83C11E0L;
            case '6' -> 0x0E43E54E0L;
            case '7' -> 0x1F1111100L;
            case '8' -> 0x0E55E54E0L;
            case '9' -> 0x0E54F11E0L;
            case ':' -> 0x002000800L;
            case ';' -> 0x002000880L;
            case '<' -> 0x022442100L;
            case '=' -> 0x003E07C00L;
            case '>' -> 0x104108480L;
            case '?' -> 0x0E4440040L;
            case '@' -> 0x0E55754C0L;
            case 'A' -> 0x04547D440L;
            case 'B' -> 0x1E55E55E0L;
            case 'C' -> 0x0E54214E0L;
            case 'D' -> 0x1E54655E0L;
            case 'E' -> 0x1F43C11F0L;
            case 'F' -> 0x1F43C1100L;
            case 'G' -> 0x0E54354E0L;
            case 'H' -> 0x11547D540L;
            case 'I' -> 0x0E21084E0L;
            case 'J' -> 0x0710854E0L;
            case 'K' -> 0x115622540L;
            case 'L' -> 0x1042109F0L;
            case 'M' -> 0x117555440L;
            case 'N' -> 0x117655540L;
            case 'O' -> 0x0E54654E0L;
            case 'P' -> 0x1E55E1100L;
            case 'Q' -> 0x0E546D468L;
            case 'R' -> 0x1E55E5540L;
            case 'S' -> 0x0E54384E0L;
            case 'T' -> 0x1F2108420L;
            case 'U' -> 0x1154654E0L;
            case 'V' -> 0x115462840L;
            case 'W' -> 0x115477540L;
            case 'X' -> 0x115242540L;
            case 'Y' -> 0x115242100L;
            case 'Z' -> 0x1F12244F0L;
            case '[' -> 0x0E21084E0L;
            case '\\' -> 0x104104100L;
            case ']' -> 0x0E10842E0L;
            case '^' -> 0x045000000L;
            case '_' -> 0x00000001FL;
            case '`' -> 0x082000000L;
            case 'a' -> 0x0003C54E0L;
            case 'b' -> 0x1043E55E0L;
            case 'c' -> 0x0003A10E0L;
            case 'd' -> 0x0113E54E0L;
            case 'e' -> 0x0003A5E60L;
            case 'f' -> 0x062388420L;
            case 'g' -> 0x0003A5C1EL;
            case 'h' -> 0x1043A5540L;
            case 'i' -> 0x0403084E0L;
            case 'j' -> 0x02010854EL;
            case 'k' -> 0x104562540L;
            case 'l' -> 0x0C2108460L;
            case 'm' -> 0x0006B5540L;
            case 'n' -> 0x0003A5540L;
            case 'o' -> 0x0003A54E0L;
            case 'p' -> 0x0003A55E0L;
            case 'q' -> 0x0003A54F0L;
            case 'r' -> 0x000361100L;
            case 's' -> 0x0003A0CE0L;
            case 't' -> 0x0823C8460L;
            case 'u' -> 0x0004654E0L;
            case 'v' -> 0x000462840L;
            case 'w' -> 0x000467540L;
            case 'x' -> 0x000452540L;
            case 'y' -> 0x000465C1EL;
            case 'z' -> 0x0007C22F0L;
            case '{' -> 0x062184260L;
            case '|' -> 0x042108420L;
            case '}' -> 0x0C20C42C0L;
            case '~' -> 0x002A00000L;
            default -> 0x1F55555F0L;
        };
    }
}
