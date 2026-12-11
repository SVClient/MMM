package dev.artur.ui;

import dev.artur.input.InputManager;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Top-level UI lifecycle manager handling layout, input routing, animations,
 * overlay popups, tooltips, toast notifications, and rendering.
 */
public class UiManager {

    private static class Toast {
        final String message;
        final float duration;
        float elapsed;

        Toast(String message, float duration) {
            this.message = message;
            this.duration = Math.max(0.5f, duration);
        }

        float getAlpha() {
            float fadeIn = Math.min(1f, elapsed / 0.18f);
            float remaining = duration - elapsed;
            float fadeOut = Math.min(1f, Math.max(0f, remaining / 0.28f));
            return Math.min(fadeIn, fadeOut);
        }
    }

    private final UiRenderer renderer = new UiRenderer();
    private UiContext context;
    private UiNode root;
    private UiTheme theme = UiTheme.darkGlass();

    private final List<Toast> toasts = new ArrayList<>();
    private int screenWidth = 1280;
    private int screenHeight = 720;
    private boolean initialized = false;

    public void init(int width, int height) {
        if (initialized) {
            return;
        }
        this.screenWidth = Math.max(1, width);
        this.screenHeight = Math.max(1, height);
        renderer.init();
        context = new UiContext(renderer.getDefaultFont(), theme);
        initialized = true;
    }

    public UiNode getRoot() {
        return root;
    }

    public void setRoot(UiNode root) {
        this.root = root;
    }

    public UiTheme getTheme() {
        return theme;
    }

    public void setTheme(UiTheme theme) {
        this.theme = theme != null ? theme : UiTheme.darkGlass();
        if (context != null) {
            context.setTheme(this.theme);
        }
    }

    public UiRenderer getRenderer() {
        return renderer;
    }

    public FontAtlas getFontAtlas() {
        return renderer.getDefaultFont();
    }

    /**
     * Shows a floating toast notification for the given duration in seconds.
     */
    public void showToast(String message, float duration) {
        if (message != null && !message.isEmpty()) {
            toasts.add(new Toast(message, duration));
        }
    }

    /**
     * Performs layout, input routing, and animations for the current frame.
     */
    public void update(InputManager input, float dt, int width, int height) {
        if (!initialized) {
            init(width, height);
        }
        this.screenWidth = Math.max(1, width);
        this.screenHeight = Math.max(1, height);

        context.beginFrame();

        if (root != null && root.isVisible()) {
            propagateContext(root);
            root.measure(this.screenWidth, this.screenHeight);
            root.layout(0f, 0f, this.screenWidth, this.screenHeight);

            if (input != null) {
                boolean consumedByOverlay = false;
                if (context.getOverlayNode() instanceof Dropdown dropdown) {
                    consumedByOverlay = dropdown.handleOverlayInput(input, context);
                }
                if (!consumedByOverlay) {
                    root.handleInput(input, context);
                }
            }

            root.update(dt);
        }

        Iterator<Toast> it = toasts.iterator();
        while (it.hasNext()) {
            Toast toast = it.next();
            toast.elapsed += dt;
            if (toast.elapsed >= toast.duration) {
                it.remove();
            }
        }
    }

    private void propagateContext(UiNode node) {
        node.cachedFont = context.getFont();
        node.cachedTheme = context.getTheme();
        for (UiNode child : node.getChildren()) {
            propagateContext(child);
        }
    }

    /**
     * Renders the UI tree, active overlays, tooltips, and toast notifications.
     */
    public void render(int width, int height) {
        if (!initialized) {
            init(width, height);
        }
        this.screenWidth = Math.max(1, width);
        this.screenHeight = Math.max(1, height);

        renderer.begin(this.screenWidth, this.screenHeight);

        if (root != null && root.isVisible()) {
            root.render(renderer);
        }

        if (context.getOverlayNode() instanceof Dropdown dropdown) {
            dropdown.renderOverlay(renderer);
        }

        renderTooltip();
        renderToasts();

        renderer.end();
    }

    private void renderTooltip() {
        String tip = context.getTooltipText();
        if (tip == null || tip.isEmpty()) {
            return;
        }
        FontAtlas font = renderer.getDefaultFont();
        UiStyle tipStyle = theme.tooltipStyle();
        float textW = font.measureWidth(tip, tipStyle.getFontSize());
        float textH = font.getLineHeight(tipStyle.getFontSize());
        float boxW = textW + tipStyle.getHorizontalPadding();
        float boxH = textH + tipStyle.getVerticalPadding();

        float tx = Math.min(context.getTooltipX(), Math.max(8f, screenWidth - boxW - 8f));
        float ty = Math.min(context.getTooltipY(), Math.max(8f, screenHeight - boxH - 8f));

        renderer.drawStyledBox(tx, ty, boxW, boxH, tipStyle, tipStyle.getBackgroundColor());
        renderer.drawText(
            font, tip,
            tx + tipStyle.getPaddingLeft(),
            ty + tipStyle.getPaddingTop(),
            tipStyle.getFontSize(),
            tipStyle.getTextColor()
        );
    }

    private void renderToasts() {
        if (toasts.isEmpty()) {
            return;
        }
        FontAtlas font = renderer.getDefaultFont();
        UiStyle toastStyle = theme.toastStyle();
        float cursorY = 20f;

        for (Toast toast : toasts) {
            float alpha = toast.getAlpha();
            if (alpha <= 0.01f) {
                continue;
            }
            float textW = font.measureWidth(toast.message, toastStyle.getFontSize());
            float textH = font.getLineHeight(toastStyle.getFontSize());
            float boxW = textW + toastStyle.getHorizontalPadding();
            float boxH = textH + toastStyle.getVerticalPadding();

            float slideOffset = (1f - Math.min(1f, toast.elapsed / 0.18f)) * 24f;
            float bx = screenWidth - boxW - 20f + slideOffset;
            float by = cursorY;

            UiStyle faded = toastStyle.copy()
                .borderColor(toastStyle.getBorderColor().withAlpha(toastStyle.getBorderColor().a() * alpha))
                .shadowColor(toastStyle.getShadowColor().withAlpha(toastStyle.getShadowColor().a() * alpha));
            Color bg = toastStyle.getBackgroundColor().withAlpha(toastStyle.getBackgroundColor().a() * alpha);
            Color tc = toastStyle.getTextColor().withAlpha(toastStyle.getTextColor().a() * alpha);

            renderer.drawStyledBox(bx, by, boxW, boxH, faded, bg);
            renderer.drawText(
                font, toast.message,
                bx + toastStyle.getPaddingLeft(),
                by + toastStyle.getPaddingTop(),
                toastStyle.getFontSize(),
                tc
            );

            cursorY += boxH + 10f;
        }
    }

    public boolean wantsMouseCapture() {
        return context != null && context.isMouseCaptured();
    }

    public boolean wantsKeyboardCapture() {
        return context != null && context.isKeyboardCaptured();
    }

    public void destroy() {
        if (!initialized) {
            return;
        }
        renderer.destroy();
        toasts.clear();
        root = null;
        context = null;
        initialized = false;
    }
}
