package dev.artur.ui;

import dev.artur.input.InputManager;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Draggable horizontal slider widget with configurable range, step snapping,
 * smooth thumb feedback, and optional value label.
 */
public class Slider extends UiNode {

    private static final float TRACK_HEIGHT = 6f;
    private static final float THUMB_RADIUS = 8f;

    private float min = 0f;
    private float max = 1f;
    private float value = 0.5f;
    private float step = 0f;

    private String label = "";
    private boolean showValueLabel = true;
    private String valueFormat = "%.2f";
    private Color fillColor = Color.ACCENT_CYAN;
    private Color thumbColor = Color.WHITE;
    private Consumer<Float> onChange;

    private boolean dragging = false;

    public Slider() {
        setStyle(UiTheme.darkGlass().sliderTrackStyle().padding(4f, 0f));
        setConstraints(UiConstraints.create().width(200f).heightAuto());
    }

    public Slider(float min, float max, float initialValue) {
        this();
        this.min = min;
        this.max = Math.max(min + 0.0001f, max);
        setValueSilent(initialValue);
    }

    public Slider(float min, float max, float initialValue, Consumer<Float> onChange) {
        this(min, max, initialValue);
        this.onChange = onChange;
    }

    public float getMin() {
        return min;
    }

    public Slider setMin(float min) {
        this.min = min;
        if (this.max <= this.min) {
            this.max = this.min + 1f;
        }
        setValueSilent(this.value);
        return this;
    }

    public float getMax() {
        return max;
    }

    public Slider setMax(float max) {
        this.max = Math.max(min + 0.0001f, max);
        setValueSilent(this.value);
        return this;
    }

    public float getValue() {
        return value;
    }

    public Slider setValue(float value) {
        float clamped = snapAndClamp(value);
        if (Float.compare(this.value, clamped) != 0) {
            this.value = clamped;
            if (onChange != null) {
                onChange.accept(this.value);
            }
        }
        return this;
    }

    public Slider setValueSilent(float value) {
        this.value = snapAndClamp(value);
        return this;
    }

    public float getStep() {
        return step;
    }

    public Slider setStep(float step) {
        this.step = Math.max(0f, step);
        setValueSilent(this.value);
        return this;
    }

    public String getLabel() {
        return label;
    }

    public Slider setLabel(String label) {
        this.label = label != null ? label : "";
        return this;
    }

    public boolean isShowValueLabel() {
        return showValueLabel;
    }

    public Slider setShowValueLabel(boolean showValueLabel) {
        this.showValueLabel = showValueLabel;
        return this;
    }

    public Slider setValueFormat(String valueFormat) {
        this.valueFormat = valueFormat != null ? valueFormat : "%.2f";
        return this;
    }

    public Slider setFillColor(Color fillColor) {
        this.fillColor = fillColor != null ? fillColor : Color.ACCENT_CYAN;
        return this;
    }

    public Slider setThumbColor(Color thumbColor) {
        this.thumbColor = thumbColor != null ? thumbColor : Color.WHITE;
        return this;
    }

    public Slider setOnChange(Consumer<Float> onChange) {
        this.onChange = onChange;
        return this;
    }

    private float snapAndClamp(float raw) {
        float clamped = Math.max(min, Math.min(max, raw));
        if (step > 0f) {
            float steps = Math.round((clamped - min) / step);
            clamped = Math.max(min, Math.min(max, min + steps * step));
        }
        return clamped;
    }

    private float getNormalizedValue() {
        return (value - min) / (max - min);
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected float measureAutoWidth(float availW, float availH) {
        return 200f + style.getHorizontalPadding();
    }

    @Override
    protected float measureAutoHeight(float availW, float availH) {
        float headerH = 0f;
        if (!label.isEmpty() || showValueLabel) {
            float lh = cachedFont != null
                ? cachedFont.getLineHeight(style.getFontSize())
                : style.getFontSize() * 1.2f;
            headerH = lh + 6f;
        }
        return headerH + THUMB_RADIUS * 2f + style.getVerticalPadding();
    }

    @Override
    public boolean handleInput(InputManager input, UiContext ctx) {
        this.cachedFont = ctx.getFont();
        this.cachedTheme = ctx.getTheme();

        if (!visible) {
            hovered = false;
            pressed = false;
            dragging = false;
            return false;
        }

        float mx = input.getMouseX();
        float my = input.getMouseY();
        boolean inside = containsPoint(mx, my);

        if (!enabled) {
            hovered = false;
            pressed = false;
            dragging = false;
            return inside;
        }

        hovered = inside && (ctx.getHoveredNode() == null || ctx.getHoveredNode() == this);
        if (hovered) {
            ctx.setHoveredNode(this);
            if (tooltip != null && !tooltip.isEmpty()) {
                ctx.requestTooltip(tooltip, mx + 14f, my + 16f);
            }
        }

        if (hovered && input.isMousePressed(0)) {
            dragging = true;
            pressed = true;
            ctx.setActiveNode(this);
            updateValueFromMouse(mx);
        }

        if (dragging) {
            if (input.isMouseDown(0)) {
                updateValueFromMouse(mx);
                ctx.setMouseCaptured(true);
                return true;
            } else {
                dragging = false;
                pressed = false;
                if (ctx.getActiveNode() == this) {
                    ctx.setActiveNode(null);
                }
                ctx.setMouseCaptured(true);
                return true;
            }
        }

        if (hovered) {
            ctx.setMouseCaptured(true);
            return true;
        }
        return false;
    }

    private void updateValueFromMouse(float mx) {
        float trackStart = x + style.getPaddingLeft() + THUMB_RADIUS;
        float trackEnd = x + width - style.getPaddingRight() - THUMB_RADIUS;
        float span = Math.max(1f, trackEnd - trackStart);
        float norm = Math.max(0f, Math.min(1f, (mx - trackStart) / span));
        setValue(min + norm * (max - min));
    }

    @Override
    public void render(UiRenderer renderer) {
        if (!visible) {
            return;
        }
        FontAtlas font = resolveFont(renderer);
        float contentX = x + style.getPaddingLeft();
        float contentW = Math.max(0f, width - style.getHorizontalPadding());
        float cursorY = y + style.getPaddingTop();

        if (!label.isEmpty() || showValueLabel) {
            float lh = font.getLineHeight(style.getFontSize());
            Color tc = enabled ? style.getTextColor() : style.getTextColor().withAlpha(0.45f);
            if (!label.isEmpty()) {
                renderer.drawText(font, label, contentX, cursorY, style.getFontSize(), tc);
            }
            if (showValueLabel) {
                String valStr = String.format(Locale.ROOT, valueFormat, value);
                float vw = font.measureWidth(valStr, style.getFontSize());
                renderer.drawText(font, valStr, contentX + contentW - vw, cursorY, style.getFontSize(), tc);
            }
            cursorY += lh + 6f;
        }

        float trackX = contentX + THUMB_RADIUS;
        float trackW = Math.max(0f, contentW - THUMB_RADIUS * 2f);
        float trackY = cursorY + THUMB_RADIUS - TRACK_HEIGHT * 0.5f;
        float norm = getNormalizedValue();

        renderer.drawRoundedRect(
            trackX, trackY, trackW, TRACK_HEIGHT, TRACK_HEIGHT * 0.5f,
            style.getBackgroundColor(), style.getBorderColor(), style.getBorderWidth()
        );

        float fillW = trackW * norm;
        if (fillW > 0.5f) {
            Color activeFill = enabled ? fillColor : fillColor.withAlpha(0.45f);
            renderer.drawRoundedRect(trackX, trackY, fillW, TRACK_HEIGHT, TRACK_HEIGHT * 0.5f, activeFill);
        }

        float thumbR = THUMB_RADIUS + hoverProgress * 1.5f + pressProgress * 1.0f;
        float thumbCenterX = trackX + fillW;
        float thumbCenterY = trackY + TRACK_HEIGHT * 0.5f;
        float thumbX = thumbCenterX - thumbR;
        float thumbY = thumbCenterY - thumbR;
        float thumbSize = thumbR * 2f;

        renderer.drawShadow(thumbX, thumbY + 1.5f, thumbSize, thumbSize, thumbR, 5f, Color.BLACK.withAlpha(0.35f));
        renderer.drawRoundedRect(thumbX, thumbY, thumbSize, thumbSize, thumbR, thumbColor, fillColor, 2f);
    }
}
