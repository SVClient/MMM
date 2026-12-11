package dev.artur.ui;

import dev.artur.input.InputManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Base retained-mode UI widget providing layout bounds, styling, input handling,
 * smooth state animations, and hierarchical child management.
 */
public class UiNode {

    protected String id;
    protected UiConstraints constraints = UiConstraints.create();
    protected UiStyle style = UiStyle.create();
    protected boolean visible = true;
    protected boolean enabled = true;

    protected float x;
    protected float y;
    protected float width;
    protected float height;
    protected float measuredWidth;
    protected float measuredHeight;

    protected boolean hovered;
    protected boolean pressed;
    protected boolean focused;

    protected float hoverProgress;
    protected float pressProgress;
    protected float focusProgress;
    protected Color currentBgColor = Color.TRANSPARENT;

    protected UiNode parent;
    protected final List<UiNode> children = new ArrayList<>();

    protected Runnable onClick;
    protected String tooltip;

    protected FontAtlas cachedFont;
    protected UiTheme cachedTheme;

    public UiNode() {
    }

    public String getId() {
        return id;
    }

    public UiNode setId(String id) {
        this.id = id;
        return this;
    }

    public UiConstraints getConstraints() {
        return constraints;
    }

    public UiNode setConstraints(UiConstraints constraints) {
        this.constraints = constraints != null ? constraints : UiConstraints.create();
        return this;
    }

    public UiStyle getStyle() {
        return style;
    }

    public UiNode setStyle(UiStyle style) {
        this.style = style != null ? style : UiStyle.create();
        this.currentBgColor = this.style.getBackgroundColor();
        return this;
    }

    public boolean isVisible() {
        return visible;
    }

    public UiNode setVisible(boolean visible) {
        this.visible = visible;
        return this;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public UiNode setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (!enabled) {
            hovered = false;
            pressed = false;
        }
        return this;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public float getMeasuredWidth() {
        return measuredWidth;
    }

    public float getMeasuredHeight() {
        return measuredHeight;
    }

    public boolean isHovered() {
        return hovered;
    }

    public boolean isPressed() {
        return pressed;
    }

    public boolean isFocused() {
        return focused;
    }

    public void setFocused(boolean focused) {
        this.focused = focused;
    }

    public UiNode getParent() {
        return parent;
    }

    public List<UiNode> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public UiNode add(UiNode child) {
        if (child != null && child != this) {
            if (child.parent != null) {
                child.parent.remove(child);
            }
            child.parent = this;
            children.add(child);
        }
        return this;
    }

    public UiNode remove(UiNode child) {
        if (child != null && children.remove(child)) {
            child.parent = null;
        }
        return this;
    }

    public UiNode clear() {
        for (UiNode child : children) {
            child.parent = null;
        }
        children.clear();
        return this;
    }

    public UiNode setOnClick(Runnable onClick) {
        this.onClick = onClick;
        return this;
    }

    public String getTooltip() {
        return tooltip;
    }

    public UiNode setTooltip(String tooltip) {
        this.tooltip = tooltip;
        return this;
    }

    /**
     * Searches this subtree for a node with the matching ID.
     */
    public UiNode findById(String targetId) {
        if (targetId == null) {
            return null;
        }
        if (targetId.equals(this.id)) {
            return this;
        }
        for (UiNode child : children) {
            UiNode found = child.findById(targetId);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    public boolean containsPoint(float px, float py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    /**
     * Measures desired dimensions within the given available space.
     */
    public void measure(float availW, float availH) {
        if (!visible) {
            measuredWidth = 0f;
            measuredHeight = 0f;
            return;
        }

        float w = switch (constraints.getWidthMode()) {
            case FIXED -> constraints.getWidthValue();
            case PERCENT -> availW * constraints.getWidthValue();
            case AUTO, GROW -> measureAutoWidth(availW, availH);
        };

        float h = switch (constraints.getHeightMode()) {
            case FIXED -> constraints.getHeightValue();
            case PERCENT -> availH * constraints.getHeightValue();
            case AUTO, GROW -> measureAutoHeight(availW, availH);
        };

        measuredWidth = constraints.clampWidth(w);
        measuredHeight = constraints.clampHeight(h);
    }

    protected float measureAutoWidth(float availW, float availH) {
        float maxChildW = 0f;
        float innerAvailW = Math.max(0f, availW - style.getHorizontalPadding());
        float innerAvailH = Math.max(0f, availH - style.getVerticalPadding());
        for (UiNode child : children) {
            if (!child.isVisible()) {
                continue;
            }
            child.measure(innerAvailW, innerAvailH);
            maxChildW = Math.max(maxChildW, child.getMeasuredWidth() + child.getStyle().getHorizontalMargin());
        }
        return maxChildW + style.getHorizontalPadding();
    }

    protected float measureAutoHeight(float availW, float availH) {
        float maxChildH = 0f;
        float innerAvailW = Math.max(0f, availW - style.getHorizontalPadding());
        float innerAvailH = Math.max(0f, availH - style.getVerticalPadding());
        for (UiNode child : children) {
            if (!child.isVisible()) {
                continue;
            }
            child.measure(innerAvailW, innerAvailH);
            maxChildH = Math.max(maxChildH, child.getMeasuredHeight() + child.getStyle().getVerticalMargin());
        }
        return maxChildH + style.getVerticalPadding();
    }

    /**
     * Assigns final layout bounds and lays out child nodes.
     */
    public void layout(float x, float y, float w, float h) {
        this.x = x;
        this.y = y;
        this.width = Math.max(0f, w);
        this.height = Math.max(0f, h);

        float contentX = x + style.getPaddingLeft();
        float contentY = y + style.getPaddingTop();
        float contentW = Math.max(0f, this.width - style.getHorizontalPadding());
        float contentH = Math.max(0f, this.height - style.getVerticalPadding());

        for (UiNode child : children) {
            if (!child.isVisible()) {
                continue;
            }
            float cw = child.getConstraints().getWidthMode() == UiConstraints.SizeMode.GROW
                ? Math.max(0f, contentW - child.getStyle().getHorizontalMargin())
                : child.getMeasuredWidth();
            float ch = child.getConstraints().getHeightMode() == UiConstraints.SizeMode.GROW
                ? Math.max(0f, contentH - child.getStyle().getVerticalMargin())
                : child.getMeasuredHeight();
            float cx = (child.getConstraints().hasX() ? x + child.getConstraints().getX() : contentX)
                + child.getStyle().getMarginLeft();
            float cy = (child.getConstraints().hasY() ? y + child.getConstraints().getY() : contentY)
                + child.getStyle().getMarginTop();
            child.layout(cx, cy, cw, ch);
        }
    }

    /**
     * Processes mouse and keyboard input in reverse paint order (top-most child first).
     */
    public boolean handleInput(InputManager input, UiContext ctx) {
        this.cachedFont = ctx.getFont();
        this.cachedTheme = ctx.getTheme();

        if (!visible) {
            hovered = false;
            pressed = false;
            return false;
        }

        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode child = children.get(i);
            if (child.handleInput(input, ctx)) {
                hovered = false;
                return true;
            }
        }

        float mx = input.getMouseX();
        float my = input.getMouseY();
        boolean inside = containsPoint(mx, my);

        if (!enabled) {
            hovered = false;
            pressed = false;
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
            pressed = true;
            ctx.setActiveNode(this);
            if (isFocusable()) {
                ctx.setFocusedNode(this);
            } else {
                ctx.setFocusedNode(null);
            }
        }

        boolean consumed = false;
        if (pressed) {
            if (input.isMouseReleased(0)) {
                if (inside && onClick != null) {
                    onClick.run();
                }
                pressed = false;
                if (ctx.getActiveNode() == this) {
                    ctx.setActiveNode(null);
                }
                consumed = true;
            } else if (input.isMouseDown(0)) {
                consumed = true;
            } else {
                pressed = false;
            }
        }

        if (isInteractive() && (hovered || consumed)) {
            ctx.setMouseCaptured(true);
            return true;
        }

        // Non-interactive containers with visible backgrounds still block click-through to 3D scene
        if (inside && style.getBackgroundColor().a() > 0.05f) {
            ctx.setMouseCaptured(true);
            return true;
        }

        return false;
    }

    protected boolean isInteractive() {
        return onClick != null;
    }

    protected boolean isFocusable() {
        return false;
    }

    /**
     * Advances smooth state animations and updates children.
     */
    public void update(float dt) {
        if (!visible) {
            return;
        }
        float speed = style.getTransitionSpeed();
        float t = Math.min(1f, dt * speed);

        hoverProgress += ((hovered ? 1f : 0f) - hoverProgress) * t;
        pressProgress += ((pressed ? 1f : 0f) - pressProgress) * t;
        focusProgress += ((focused ? 1f : 0f) - focusProgress) * t;

        Color base = style.getBackgroundColor();
        Color hover = style.getHoverColor() != null ? style.getHoverColor() : base;
        Color active = style.getActiveColor() != null ? style.getActiveColor() : hover;

        Color target = Color.lerp(base, hover, hoverProgress);
        target = Color.lerp(target, active, pressProgress);
        currentBgColor = target;

        for (UiNode child : children) {
            child.update(dt);
        }
    }

    /**
     * Renders this node's background, border, shadow, content, and children.
     */
    public void render(UiRenderer renderer) {
        if (!visible) {
            return;
        }
        if (cachedFont == null) {
            cachedFont = renderer.getDefaultFont();
        }
        renderer.drawStyledBox(x, y, width, height, style, currentBgColor);
        renderContent(renderer);
        renderChildren(renderer);
    }

    protected void renderContent(UiRenderer renderer) {
        // Subclasses override to draw text, thumbs, icons, etc.
    }

    protected void renderChildren(UiRenderer renderer) {
        for (UiNode child : children) {
            child.render(renderer);
        }
    }

    protected FontAtlas resolveFont(UiRenderer renderer) {
        return cachedFont != null ? cachedFont : renderer.getDefaultFont();
    }
}
