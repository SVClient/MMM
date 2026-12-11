package dev.artur.ui;

import dev.artur.input.InputManager;

import java.util.function.Consumer;

/**
 * Animated boolean toggle switch with optional label and change callback.
 */
public class Toggle extends UiNode {

    private static final float TRACK_WIDTH = 44f;
    private static final float TRACK_HEIGHT = 24f;
    private static final float LABEL_GAP = 10f;

    private boolean checked;
    private float toggleProgress;
    private String label = "";
    private Color activeTrackColor = Color.ACCENT_CYAN;
    private Color knobColor = Color.WHITE;
    private Consumer<Boolean> onChange;

    public Toggle() {
        setStyle(UiTheme.darkGlass().toggleTrackStyle());
    }

    public Toggle(String label, boolean initial) {
        this();
        this.label = label != null ? label : "";
        this.checked = initial;
        this.toggleProgress = initial ? 1f : 0f;
    }

    public Toggle(String label, boolean initial, Consumer<Boolean> onChange) {
        this(label, initial);
        this.onChange = onChange;
    }

    public boolean isChecked() {
        return checked;
    }

    public Toggle setChecked(boolean checked) {
        if (this.checked != checked) {
            this.checked = checked;
            if (onChange != null) {
                onChange.accept(this.checked);
            }
        }
        return this;
    }

    public Toggle setCheckedSilent(boolean checked) {
        this.checked = checked;
        this.toggleProgress = checked ? 1f : 0f;
        return this;
    }

    public String getLabel() {
        return label;
    }

    public Toggle setLabel(String label) {
        this.label = label != null ? label : "";
        return this;
    }

    public Toggle setActiveTrackColor(Color activeTrackColor) {
        this.activeTrackColor = activeTrackColor != null ? activeTrackColor : Color.ACCENT_CYAN;
        return this;
    }

    public Toggle setKnobColor(Color knobColor) {
        this.knobColor = knobColor != null ? knobColor : Color.WHITE;
        return this;
    }

    public Toggle setOnChange(Consumer<Boolean> onChange) {
        this.onChange = onChange;
        return this;
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected float measureAutoWidth(float availW, float availH) {
        float w = TRACK_WIDTH + style.getHorizontalPadding();
        if (!label.isEmpty()) {
            float labelW = cachedFont != null
                ? cachedFont.measureWidth(label, style.getFontSize())
                : label.length() * style.getFontSize() * 0.55f;
            w += LABEL_GAP + labelW;
        }
        return w;
    }

    @Override
    protected float measureAutoHeight(float availW, float availH) {
        float labelH = cachedFont != null
            ? cachedFont.getLineHeight(style.getFontSize())
            : style.getFontSize() * 1.2f;
        return Math.max(TRACK_HEIGHT, labelH) + style.getVerticalPadding();
    }

    @Override
    public void update(float dt) {
        if (!visible) {
            return;
        }
        if (onClick == null) {
            // Handle toggle on release via super's click mechanism by wiring internal click if needed
        }
        float t = Math.min(1f, dt * style.getTransitionSpeed());
        toggleProgress += ((checked ? 1f : 0f) - toggleProgress) * t;
        super.update(dt);
    }

    @Override
    public boolean handleInput(InputManager input, UiContext ctx) {
        boolean wasPressed = pressed;
        boolean consumed = super.handleInput(input, ctx);
        if (enabled && wasPressed && !pressed && containsPoint(input.getMouseX(), input.getMouseY())) {
            setChecked(!checked);
        }
        return consumed;
    }

    @Override
    public void render(UiRenderer renderer) {
        if (!visible) {
            return;
        }
        FontAtlas font = resolveFont(renderer);
        float trackX = x + style.getPaddingLeft();
        float trackY = y + (height - TRACK_HEIGHT) * 0.5f;

        Color offColor = currentBgColor;
        Color onColor = hoverProgress > 0f ? activeTrackColor.brighter(0.12f * hoverProgress) : activeTrackColor;
        Color trackColor = Color.lerp(offColor, onColor, toggleProgress);
        if (!enabled) {
            trackColor = trackColor.withAlpha(trackColor.a() * 0.5f);
        }

        renderer.drawRoundedRect(
            trackX, trackY, TRACK_WIDTH, TRACK_HEIGHT, TRACK_HEIGHT * 0.5f,
            trackColor, style.getBorderColor(), style.getBorderWidth()
        );

        float knobSize = TRACK_HEIGHT - 6f;
        float knobMinX = trackX + 3f;
        float knobMaxX = trackX + TRACK_WIDTH - knobSize - 3f;
        float knobX = knobMinX + (knobMaxX - knobMinX) * toggleProgress;
        float knobY = trackY + 3f;

        renderer.drawShadow(knobX, knobY + 1f, knobSize, knobSize, knobSize * 0.5f, 4f, Color.BLACK.withAlpha(0.28f));
        renderer.drawRoundedRect(knobX, knobY, knobSize, knobSize, knobSize * 0.5f, knobColor);

        if (!label.isEmpty()) {
            float labelX = trackX + TRACK_WIDTH + LABEL_GAP;
            float labelH = font.getLineHeight(style.getFontSize());
            float labelY = y + (height - labelH) * 0.5f;
            Color tc = enabled ? style.getTextColor() : style.getTextColor().withAlpha(0.45f);
            renderer.drawText(font, label, labelX, labelY, style.getFontSize(), tc);
        }
    }
}
