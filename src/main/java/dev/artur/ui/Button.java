package dev.artur.ui;

/**
 * Interactive button widget with smooth hover/press color and subtle press-depth animations.
 */
public class Button extends UiNode {

    private String text = "Button";

    public Button() {
        setStyle(UiTheme.darkGlass().buttonStyle());
    }

    public Button(String text) {
        this();
        this.text = text != null ? text : "";
    }

    public Button(String text, Runnable onClick) {
        this(text);
        setOnClick(onClick);
    }

    public String getText() {
        return text;
    }

    public Button setText(String text) {
        this.text = text != null ? text : "";
        return this;
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected float measureAutoWidth(float availW, float availH) {
        float textW = cachedFont != null
            ? cachedFont.measureWidth(text, style.getFontSize())
            : text.length() * style.getFontSize() * 0.55f;
        return textW + style.getHorizontalPadding() + 8f;
    }

    @Override
    protected float measureAutoHeight(float availW, float availH) {
        float textH = cachedFont != null
            ? cachedFont.getLineHeight(style.getFontSize())
            : style.getFontSize() * 1.2f;
        return textH + style.getVerticalPadding();
    }

    @Override
    public void render(UiRenderer renderer) {
        if (!visible) {
            return;
        }
        FontAtlas font = resolveFont(renderer);
        float scaleDelta = (hoverProgress * 1.0f - pressProgress * 1.5f);
        float rx = x - scaleDelta * 0.5f;
        float ry = y - scaleDelta * 0.5f + pressProgress * 1.0f;
        float rw = Math.max(0f, width + scaleDelta);
        float rh = Math.max(0f, height + scaleDelta);

        Color bg = enabled ? currentBgColor : currentBgColor.withAlpha(currentBgColor.a() * 0.5f);
        renderer.drawStyledBox(rx, ry, rw, rh, style, bg);

        if (!text.isEmpty()) {
            float tw = font.measureWidth(text, style.getFontSize());
            float th = font.getLineHeight(style.getFontSize());
            float tx = rx + (rw - tw) * 0.5f;
            float ty = ry + (rh - th) * 0.5f;
            Color tc = enabled ? style.getTextColor() : style.getTextColor().withAlpha(0.45f);
            renderer.drawText(font, text, tx, ty, style.getFontSize(), tc);
        }

        renderChildren(renderer);
    }
}
