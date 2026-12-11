package dev.artur.ui;

import dev.artur.input.InputManager;

import java.util.function.Consumer;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_END;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_HOME;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT;

/**
 * Single-line text input widget with cursor navigation, blinking caret,
 * placeholder text, horizontal scrolling, and change/submit callbacks.
 */
public class TextInput extends UiNode {

    private String text = "";
    private String placeholder = "Type here...";
    private int cursorIndex = 0;
    private float scrollOffsetX = 0f;
    private float blinkTimer = 0f;

    private Color focusBorderColor = Color.ACCENT_CYAN;
    private Color placeholderColor = Color.SLATE_400;
    private Consumer<String> onChange;
    private Consumer<String> onSubmit;

    public TextInput() {
        setStyle(UiTheme.darkGlass().inputStyle());
        setConstraints(UiConstraints.create().width(220f).heightAuto());
    }

    public TextInput(String placeholder) {
        this();
        this.placeholder = placeholder != null ? placeholder : "";
    }

    public String getText() {
        return text;
    }

    public TextInput setText(String text) {
        String next = text != null ? text : "";
        if (!this.text.equals(next)) {
            this.text = next;
            this.cursorIndex = Math.min(this.cursorIndex, this.text.length());
            if (onChange != null) {
                onChange.accept(this.text);
            }
        }
        return this;
    }

    public TextInput setTextSilent(String text) {
        this.text = text != null ? text : "";
        this.cursorIndex = this.text.length();
        return this;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public TextInput setPlaceholder(String placeholder) {
        this.placeholder = placeholder != null ? placeholder : "";
        return this;
    }

    public TextInput setFocusBorderColor(Color focusBorderColor) {
        this.focusBorderColor = focusBorderColor != null ? focusBorderColor : Color.ACCENT_CYAN;
        return this;
    }

    public TextInput setPlaceholderColor(Color placeholderColor) {
        this.placeholderColor = placeholderColor != null ? placeholderColor : Color.SLATE_400;
        return this;
    }

    public TextInput setOnChange(Consumer<String> onChange) {
        this.onChange = onChange;
        return this;
    }

    public TextInput setOnSubmit(Consumer<String> onSubmit) {
        this.onSubmit = onSubmit;
        return this;
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean isFocusable() {
        return true;
    }

    @Override
    protected float measureAutoWidth(float availW, float availH) {
        return 220f;
    }

    @Override
    protected float measureAutoHeight(float availW, float availH) {
        float lh = cachedFont != null
            ? cachedFont.getLineHeight(style.getFontSize())
            : style.getFontSize() * 1.2f;
        return lh + style.getVerticalPadding();
    }

    @Override
    public boolean handleInput(InputManager input, UiContext ctx) {
        boolean consumed = super.handleInput(input, ctx);

        if (focused && enabled) {
            if (input.isMousePressed(0) && containsPoint(input.getMouseX(), input.getMouseY())) {
                placeCursorFromMouse(input.getMouseX(), ctx.getFont());
                blinkTimer = 0f;
            }

            String typed = input.consumeTypedChars();
            if (typed != null && !typed.isEmpty()) {
                StringBuilder sb = new StringBuilder(text);
                sb.insert(cursorIndex, typed);
                text = sb.toString();
                cursorIndex += typed.length();
                blinkTimer = 0f;
                if (onChange != null) {
                    onChange.accept(text);
                }
            }

            if (input.isKeyPressed(GLFW_KEY_BACKSPACE) && cursorIndex > 0) {
                StringBuilder sb = new StringBuilder(text);
                sb.deleteCharAt(cursorIndex - 1);
                text = sb.toString();
                cursorIndex--;
                blinkTimer = 0f;
                if (onChange != null) {
                    onChange.accept(text);
                }
            }

            if (input.isKeyPressed(GLFW_KEY_DELETE) && cursorIndex < text.length()) {
                StringBuilder sb = new StringBuilder(text);
                sb.deleteCharAt(cursorIndex);
                text = sb.toString();
                blinkTimer = 0f;
                if (onChange != null) {
                    onChange.accept(text);
                }
            }

            if (input.isKeyPressed(GLFW_KEY_LEFT)) {
                cursorIndex = Math.max(0, cursorIndex - 1);
                blinkTimer = 0f;
            }
            if (input.isKeyPressed(GLFW_KEY_RIGHT)) {
                cursorIndex = Math.min(text.length(), cursorIndex + 1);
                blinkTimer = 0f;
            }
            if (input.isKeyPressed(GLFW_KEY_HOME)) {
                cursorIndex = 0;
                blinkTimer = 0f;
            }
            if (input.isKeyPressed(GLFW_KEY_END)) {
                cursorIndex = text.length();
                blinkTimer = 0f;
            }
            if (input.isKeyPressed(GLFW_KEY_ENTER)) {
                if (onSubmit != null) {
                    onSubmit.accept(text);
                }
                ctx.setFocusedNode(null);
            }
            if (input.isKeyPressed(GLFW_KEY_ESCAPE)) {
                ctx.setFocusedNode(null);
            }

            ctx.setKeyboardCaptured(true);
        }

        return consumed;
    }

    private void placeCursorFromMouse(float mx, FontAtlas font) {
        if (font == null || text.isEmpty()) {
            cursorIndex = 0;
            return;
        }
        float localX = mx - (x + style.getPaddingLeft()) + scrollOffsetX;
        int bestIdx = text.length();
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i <= text.length(); i++) {
            float w = font.measureWidth(text.substring(0, i), style.getFontSize());
            float dist = Math.abs(w - localX);
            if (dist < bestDist) {
                bestDist = dist;
                bestIdx = i;
            }
        }
        cursorIndex = bestIdx;
    }

    @Override
    public void update(float dt) {
        if (!visible) {
            return;
        }
        if (focused) {
            blinkTimer += dt;
        } else {
            blinkTimer = 0f;
        }
        super.update(dt);
    }

    @Override
    public void render(UiRenderer renderer) {
        if (!visible) {
            return;
        }
        FontAtlas font = resolveFont(renderer);
        Color border = Color.lerp(style.getBorderColor(), focusBorderColor, focusProgress);
        if (style.getShadowBlur() > 0f && style.getShadowColor().a() > 0.001f) {
            renderer.drawShadow(
                x + style.getShadowOffsetX(), y + style.getShadowOffsetY(),
                width, height, style.getCornerRadius(), style.getShadowBlur(), style.getShadowColor()
            );
        }
        renderer.drawRoundedRect(x, y, width, height, style.getCornerRadius(), currentBgColor, border, style.getBorderWidth());

        float contentX = x + style.getPaddingLeft();
        float contentY = y + style.getPaddingTop();
        float contentW = Math.max(1f, width - style.getHorizontalPadding());
        float contentH = Math.max(1f, height - style.getVerticalPadding());
        float lh = font.getLineHeight(style.getFontSize());
        float textY = contentY + (contentH - lh) * 0.5f;

        float cursorPixelX = font.measureWidth(text.substring(0, Math.min(cursorIndex, text.length())), style.getFontSize());
        if (cursorPixelX - scrollOffsetX > contentW - 4f) {
            scrollOffsetX = cursorPixelX - contentW + 4f;
        } else if (cursorPixelX - scrollOffsetX < 0f) {
            scrollOffsetX = Math.max(0f, cursorPixelX);
        }

        renderer.pushClip(contentX, y + 2f, contentW, Math.max(1f, height - 4f));
        if (text.isEmpty() && !placeholder.isEmpty()) {
            renderer.drawText(font, placeholder, contentX, textY, style.getFontSize(), placeholderColor);
        } else if (!text.isEmpty()) {
            Color tc = enabled ? style.getTextColor() : style.getTextColor().withAlpha(0.45f);
            renderer.drawText(font, text, contentX - scrollOffsetX, textY, style.getFontSize(), tc);
        }

        if (focused && enabled && ((int) (blinkTimer * 2f) % 2 == 0)) {
            float caretX = contentX + cursorPixelX - scrollOffsetX;
            renderer.drawRect(caretX, textY + 1f, 1.5f, Math.max(10f, lh - 2f), focusBorderColor);
        }
        renderer.popClip();
    }
}
