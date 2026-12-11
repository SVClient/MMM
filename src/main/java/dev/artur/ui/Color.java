package dev.artur.ui;

import org.joml.Vector4f;

/**
 * Immutable RGBA color with float components in the range [0, 1].
 */
public record Color(float r, float g, float b, float a) {

    public static final Color TRANSPARENT = new Color(0f, 0f, 0f, 0f);
    public static final Color WHITE = new Color(1f, 1f, 1f, 1f);
    public static final Color BLACK = new Color(0f, 0f, 0f, 1f);

    public static final Color SLATE_950 = hex("#020617");
    public static final Color SLATE_900 = hex("#0F172A");
    public static final Color SLATE_800 = hex("#1E293B");
    public static final Color SLATE_700 = hex("#334155");
    public static final Color SLATE_600 = hex("#475569");
    public static final Color SLATE_500 = hex("#64748B");
    public static final Color SLATE_400 = hex("#94A3B8");
    public static final Color SLATE_300 = hex("#CBD5E1");
    public static final Color SLATE_200 = hex("#E2E8F0");
    public static final Color SLATE_100 = hex("#F1F5F9");

    public static final Color ACCENT_CYAN = hex("#06B6D4");
    public static final Color ACCENT_INDIGO = hex("#6366F1");
    public static final Color ACCENT_VIOLET = hex("#8B5CF6");
    public static final Color EMERALD = hex("#10B981");
    public static final Color AMBER = hex("#F59E0B");
    public static final Color ROSE = hex("#F43F5E");

    public Color {
        r = clamp01(r);
        g = clamp01(g);
        b = clamp01(b);
        a = clamp01(a);
    }

    /**
     * Creates a color from normalized float RGBA components [0, 1].
     */
    public static Color rgba(float r, float g, float b, float a) {
        return new Color(r, g, b, a);
    }

    /**
     * Creates an opaque color from normalized float RGB components [0, 1].
     */
    public static Color rgb(float r, float g, float b) {
        return new Color(r, g, b, 1f);
    }

    /**
     * Creates a color from 8-bit integer RGBA components [0, 255].
     */
    public static Color rgba8(int r, int g, int b, int a) {
        return new Color(r / 255f, g / 255f, b / 255f, a / 255f);
    }

    /**
     * Parses a hex color string in #RRGGBB, #RRGGBBAA, #RGB, or #RGBA format.
     */
    public static Color hex(String hex) {
        if (hex == null || hex.isEmpty()) {
            return TRANSPARENT;
        }
        String s = hex.startsWith("#") ? hex.substring(1) : hex;
        if (s.length() == 3 || s.length() == 4) {
            int r = Integer.parseInt(s.substring(0, 1), 16) * 17;
            int g = Integer.parseInt(s.substring(1, 2), 16) * 17;
            int b = Integer.parseInt(s.substring(2, 3), 16) * 17;
            int a = s.length() == 4 ? Integer.parseInt(s.substring(3, 4), 16) * 17 : 255;
            return rgba8(r, g, b, a);
        }
        if (s.length() == 6 || s.length() == 8) {
            int r = Integer.parseInt(s.substring(0, 2), 16);
            int g = Integer.parseInt(s.substring(2, 4), 16);
            int b = Integer.parseInt(s.substring(4, 6), 16);
            int a = s.length() == 8 ? Integer.parseInt(s.substring(6, 8), 16) : 255;
            return rgba8(r, g, b, a);
        }
        throw new IllegalArgumentException("Invalid hex color: " + hex);
    }

    /**
     * Linearly interpolates between two colors.
     */
    public static Color lerp(Color a, Color b, float t) {
        float clamped = clamp01(t);
        return new Color(
            a.r + (b.r - a.r) * clamped,
            a.g + (b.g - a.g) * clamped,
            a.b + (b.b - a.b) * clamped,
            a.a + (b.a - a.a) * clamped
        );
    }

    /**
     * Returns a copy of this color with the specified alpha [0, 1].
     */
    public Color withAlpha(float alpha) {
        return new Color(r, g, b, alpha);
    }

    /**
     * Returns a lighter version of this color by mixing toward white.
     */
    public Color brighter(float amount) {
        return lerp(this, WHITE.withAlpha(a), amount);
    }

    /**
     * Returns a darker version of this color by mixing toward black.
     */
    public Color darker(float amount) {
        return lerp(this, BLACK.withAlpha(a), amount);
    }

    /**
     * Converts this color to a JOML Vector4f.
     */
    public Vector4f toVector4f() {
        return new Vector4f(r, g, b, a);
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
