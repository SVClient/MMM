package dev.artur.ui;

import dev.artur.input.InputManager;

/**
 * Vertically scrollable container with smooth mouse-wheel scrolling,
 * draggable scrollbar thumb, and scissor-clipped viewport rendering.
 */
public class ScrollView extends Column {

    private static final float SCROLLBAR_WIDTH = 6f;
    private static final float SCROLLBAR_MARGIN = 4f;
    private static final float SCROLL_SPEED = 36f;

    private float scrollY = 0f;
    private float targetScrollY = 0f;
    private float contentHeight = 0f;

    private boolean draggingThumb = false;
    private float dragStartMouseY = 0f;
    private float dragStartScrollY = 0f;

    private Color scrollbarTrackColor = Color.WHITE.withAlpha(0.06f);
    private Color scrollbarThumbColor = Color.WHITE.withAlpha(0.28f);
    private Color scrollbarThumbHoverColor = Color.ACCENT_CYAN.withAlpha(0.75f);

    public ScrollView() {
        setGap(8f);
        setAlignItems(Alignment.STRETCH);
    }

    public float getScrollY() {
        return scrollY;
    }

    public ScrollView setScrollY(float scrollY) {
        this.targetScrollY = clampScroll(scrollY);
        this.scrollY = this.targetScrollY;
        return this;
    }

    public ScrollView setScrollbarColors(Color track, Color thumb, Color thumbHover) {
        if (track != null) this.scrollbarTrackColor = track;
        if (thumb != null) this.scrollbarThumbColor = thumb;
        if (thumbHover != null) this.scrollbarThumbHoverColor = thumbHover;
        return this;
    }

    private float getMaxScroll() {
        float viewportH = Math.max(0f, height - style.getVerticalPadding());
        return Math.max(0f, contentHeight - viewportH);
    }

    private float clampScroll(float val) {
        return Math.max(0f, Math.min(getMaxScroll(), val));
    }

    @Override
    public void layout(float x, float y, float w, float h) {
        this.x = x;
        this.y = y;
        this.width = Math.max(0f, w);
        this.height = Math.max(0f, h);

        float reserveScrollbar = SCROLLBAR_WIDTH + SCROLLBAR_MARGIN * 2f;
        float contentX = x + style.getPaddingLeft();
        float contentY = y + style.getPaddingTop();
        float contentW = Math.max(0f, this.width - style.getHorizontalPadding() - reserveScrollbar);
        float contentH = Math.max(0f, this.height - style.getVerticalPadding());

        float cursorY = 0f;
        int visibleCount = 0;
        for (UiNode child : children) {
            if (!child.isVisible()) {
                continue;
            }
            if (visibleCount > 0) {
                cursorY += getGap();
            }
            child.measure(contentW, 100000f);
            UiStyle cs = child.getStyle();
            UiConstraints cc = child.getConstraints();

            float cw = (getAlignItems() == Alignment.STRETCH || cc.getWidthMode() == UiConstraints.SizeMode.GROW)
                ? cc.clampWidth(Math.max(0f, contentW - cs.getHorizontalMargin()))
                : child.getMeasuredWidth();
            float ch = child.getMeasuredHeight();

            float cx = switch (getAlignItems()) {
                case START, STRETCH -> contentX + cs.getMarginLeft();
                case CENTER -> contentX + (contentW - cw - cs.getHorizontalMargin()) * 0.5f + cs.getMarginLeft();
                case END -> contentX + contentW - cw - cs.getMarginRight();
            };

            float cy = contentY + cursorY + cs.getMarginTop() - scrollY;
            child.layout(cx, cy, cw, ch);

            cursorY += ch + cs.getVerticalMargin();
            visibleCount++;
        }

        this.contentHeight = cursorY;
        this.targetScrollY = clampScroll(targetScrollY);
        this.scrollY = clampScroll(scrollY);
    }

    @Override
    public boolean handleInput(InputManager input, UiContext ctx) {
        this.cachedFont = ctx.getFont();
        this.cachedTheme = ctx.getTheme();

        if (!visible) {
            return false;
        }

        float mx = input.getMouseX();
        float my = input.getMouseY();
        boolean inside = containsPoint(mx, my);

        float maxScroll = getMaxScroll();
        if (maxScroll > 0f) {
            float trackX = x + width - SCROLLBAR_WIDTH - SCROLLBAR_MARGIN;
            float trackY = y + SCROLLBAR_MARGIN;
            float trackH = Math.max(1f, height - SCROLLBAR_MARGIN * 2f);
            float viewportH = Math.max(1f, height - style.getVerticalPadding());
            float thumbH = Math.max(24f, trackH * (viewportH / Math.max(viewportH, contentHeight)));
            float thumbY = trackY + (trackH - thumbH) * (scrollY / maxScroll);

            boolean onThumb = mx >= trackX - 3f && mx <= trackX + SCROLLBAR_WIDTH + 3f
                && my >= thumbY && my <= thumbY + thumbH;

            if (onThumb && input.isMousePressed(0)) {
                draggingThumb = true;
                dragStartMouseY = my;
                dragStartScrollY = targetScrollY;
                ctx.setActiveNode(this);
                ctx.setMouseCaptured(true);
                return true;
            }

            if (draggingThumb) {
                if (input.isMouseDown(0)) {
                    float deltaY = my - dragStartMouseY;
                    float scrollableTrack = Math.max(1f, trackH - thumbH);
                    targetScrollY = clampScroll(dragStartScrollY + (deltaY / scrollableTrack) * maxScroll);
                    scrollY = targetScrollY;
                    ctx.setMouseCaptured(true);
                    return true;
                } else {
                    draggingThumb = false;
                    if (ctx.getActiveNode() == this) {
                        ctx.setActiveNode(null);
                    }
                }
            }
        }

        if (inside) {
            float scrollDelta = input.getScrollDelta();
            if (Math.abs(scrollDelta) > 0.001f) {
                targetScrollY = clampScroll(targetScrollY - scrollDelta * SCROLL_SPEED);
                ctx.setMouseCaptured(true);
            }

            for (int i = children.size() - 1; i >= 0; i--) {
                if (children.get(i).handleInput(input, ctx)) {
                    return true;
                }
            }

            if (style.getBackgroundColor().a() > 0.01f || maxScroll > 0f) {
                ctx.setMouseCaptured(true);
                return true;
            }
        }

        return false;
    }

    @Override
    public void update(float dt) {
        if (!visible) {
            return;
        }
        float t = Math.min(1f, dt * 16f);
        scrollY += (targetScrollY - scrollY) * t;
        if (Math.abs(targetScrollY - scrollY) < 0.05f) {
            scrollY = targetScrollY;
        }
        super.update(dt);
    }

    @Override
    public void render(UiRenderer renderer) {
        if (!visible) {
            return;
        }
        renderer.drawStyledBox(x, y, width, height, style, currentBgColor);

        float clipX = x + style.getPaddingLeft();
        float clipY = y + style.getPaddingTop();
        float clipW = Math.max(1f, width - style.getHorizontalPadding());
        float clipH = Math.max(1f, height - style.getVerticalPadding());

        renderer.pushClip(clipX, clipY, clipW, clipH);
        renderChildren(renderer);
        renderer.popClip();

        float maxScroll = getMaxScroll();
        if (maxScroll > 0f) {
            float trackX = x + width - SCROLLBAR_WIDTH - SCROLLBAR_MARGIN;
            float trackY = y + SCROLLBAR_MARGIN;
            float trackH = Math.max(1f, height - SCROLLBAR_MARGIN * 2f);
            float viewportH = Math.max(1f, height - style.getVerticalPadding());
            float thumbH = Math.max(24f, trackH * (viewportH / Math.max(viewportH, contentHeight)));
            float thumbY = trackY + (trackH - thumbH) * (scrollY / maxScroll);

            renderer.drawRoundedRect(trackX, trackY, SCROLLBAR_WIDTH, trackH, SCROLLBAR_WIDTH * 0.5f, scrollbarTrackColor);
            Color thumbCol = draggingThumb ? scrollbarThumbHoverColor : scrollbarThumbColor;
            renderer.drawRoundedRect(trackX, thumbY, SCROLLBAR_WIDTH, thumbH, SCROLLBAR_WIDTH * 0.5f, thumbCol);
        }
    }
}
