package dev.artur.ui;

import java.util.Locale;

/**
 * Animated progress bar widget supporting values in [0, 1] and an optional centered label.
 */
public class ProgressBar extends UiNode {

    private float value = 0f;
    private float animatedValue = 0f;
    private Color fillColor = Color.ACCENT_CYAN;
    private String label = null;
    private boolean showPercentage = true;

    public ProgressBar() {
        setStyle(UiTheme.darkGlass().sliderTrackStyle().fontSize(12f));
        setConstraints(UiConstraints.create().width(200f).height(20f));
    }

    public ProgressBar(float initialValue) {
        this();
        setValueImmediate(initialValue);
    }

    public float getValue() {
        return value;
    }

    public ProgressBar setValue(float value) {
        this.value = Math.max(0f, Math.min(1f, value));
        return this;
    }

    public ProgressBar setValueImmediate(float value) {
        this.value = Math.max(0f, Math.min(1f, value));
        this.animatedValue = this.value;
        return this;
    }

    public Color getFillColor() {
        return fillColor;
    }

    public ProgressBar setFillColor(Color fillColor) {
        this.fillColor = fillColor != null ? fillColor : Color.ACCENT_CYAN;
        return this;
    }

    public String getLabel() {
        return label;
    }

    public ProgressBar setLabel(String label) {
        this.label = label;
        return this;
    }

    public boolean isShowPercentage() {
        return showPercentage;
    }

    public ProgressBar setShowPercentage(boolean showPercentage) {
        this.showPercentage = showPercentage;
        return this;
    }

    @Override
    protected boolean isInteractive() {
        return false;
    }

    @Override
    protected float measureAutoWidth(float availW, float availH) {
        return 200f;
    }

    @Override
    protected float measureAutoHeight(float availW, float availH) {
        return 20f;
    }

    @Override
    public void update(float dt) {
        if (!visible) {
            return;
        }
        float t = Math.min(1f, dt * style.getTransitionSpeed());
        animatedValue += (value - animatedValue) * t;
        super.update(dt);
    }

    @Override
    public void render(UiRenderer renderer) {
        if (!visible) {
            return;
        }
        FontAtlas font = resolveFont(renderer);
        float radius = style.getCornerRadius();
        renderer.drawRoundedRect(x, y, width, height, radius, style.getBackgroundColor(), style.getBorderColor(), style.getBorderWidth());

        float fillW = Math.max(0f, width * animatedValue);
        if (fillW > 1f) {
            renderer.pushClip(x, y, fillW, height);
            renderer.drawRoundedRect(x, y, width, height, radius, fillColor);
            renderer.popClip();
        }

        String display = label != null ? label : (showPercentage ? String.format(Locale.ROOT, "%.0f%%", animatedValue * 100f) : "");
        if (!display.isEmpty()) {
            float tw = font.measureWidth(display, style.getFontSize());
            float th = font.getLineHeight(style.getFontSize());
            float tx = x + (width - tw) * 0.5f;
            float ty = y + (height - th) * 0.5f;
            renderer.drawText(font, display, tx, ty, style.getFontSize(), style.getTextColor());
        }
    }
}
