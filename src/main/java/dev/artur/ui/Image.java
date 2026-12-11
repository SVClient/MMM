package dev.artur.ui;

/**
 * Widget that renders an OpenGL 2D texture with configurable UV coordinates and tint color.
 */
public class Image extends UiNode {

    private int textureId;
    private float u0 = 0f;
    private float v0 = 0f;
    private float u1 = 1f;
    private float v1 = 1f;
    private Color tint = Color.WHITE;

    public Image() {
    }

    public Image(int textureId) {
        this.textureId = textureId;
    }

    public Image(int textureId, float width, float height) {
        this.textureId = textureId;
        setConstraints(UiConstraints.create().size(width, height));
    }

    public int getTextureId() {
        return textureId;
    }

    public Image setTextureId(int textureId) {
        this.textureId = textureId;
        return this;
    }

    public Image setUv(float u0, float v0, float u1, float v1) {
        this.u0 = u0;
        this.v0 = v0;
        this.u1 = u1;
        this.v1 = v1;
        return this;
    }

    public Color getTint() {
        return tint;
    }

    public Image setTint(Color tint) {
        this.tint = tint != null ? tint : Color.WHITE;
        return this;
    }

    @Override
    protected boolean isInteractive() {
        return onClick != null;
    }

    @Override
    protected float measureAutoWidth(float availW, float availH) {
        return 64f + style.getHorizontalPadding();
    }

    @Override
    protected float measureAutoHeight(float availW, float availH) {
        return 64f + style.getVerticalPadding();
    }

    @Override
    protected void renderContent(UiRenderer renderer) {
        if (textureId == 0) {
            return;
        }
        float ix = x + style.getPaddingLeft();
        float iy = y + style.getPaddingTop();
        float iw = Math.max(0f, width - style.getHorizontalPadding());
        float ih = Math.max(0f, height - style.getVerticalPadding());
        renderer.drawTexturedRect(textureId, ix, iy, iw, ih, u0, v0, u1, v1, tint);
    }
}
