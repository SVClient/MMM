package dev.artur.ui;

/**
 * Overlay container that layers children on top of each other, supporting alignment
 * or explicit child {@link UiConstraints#position(float, float)} coordinates.
 */
public class Stack extends UiNode {

    private Alignment horizontalAlignment = Alignment.START;
    private Alignment verticalAlignment = Alignment.START;

    public Stack() {
    }

    public Alignment getHorizontalAlignment() {
        return horizontalAlignment;
    }

    public Stack setHorizontalAlignment(Alignment horizontalAlignment) {
        this.horizontalAlignment = horizontalAlignment != null ? horizontalAlignment : Alignment.START;
        return this;
    }

    public Alignment getVerticalAlignment() {
        return verticalAlignment;
    }

    public Stack setVerticalAlignment(Alignment verticalAlignment) {
        this.verticalAlignment = verticalAlignment != null ? verticalAlignment : Alignment.START;
        return this;
    }

    public Stack setAlignment(Alignment horizontal, Alignment vertical) {
        setHorizontalAlignment(horizontal);
        setVerticalAlignment(vertical);
        return this;
    }

    @Override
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
            child.measure(contentW, contentH);
            UiConstraints cc = child.getConstraints();
            UiStyle cs = child.getStyle();

            float cw = (horizontalAlignment == Alignment.STRETCH || cc.getWidthMode() == UiConstraints.SizeMode.GROW)
                ? cc.clampWidth(Math.max(0f, contentW - cs.getHorizontalMargin()))
                : child.getMeasuredWidth();

            float ch = (verticalAlignment == Alignment.STRETCH || cc.getHeightMode() == UiConstraints.SizeMode.GROW)
                ? cc.clampHeight(Math.max(0f, contentH - cs.getVerticalMargin()))
                : child.getMeasuredHeight();

            float cx;
            if (cc.hasX()) {
                cx = contentX + cc.getX() + cs.getMarginLeft();
            } else {
                cx = switch (horizontalAlignment) {
                    case START, STRETCH -> contentX + cs.getMarginLeft();
                    case CENTER -> contentX + (contentW - cw - cs.getHorizontalMargin()) * 0.5f + cs.getMarginLeft();
                    case END -> contentX + contentW - cw - cs.getMarginRight();
                };
            }

            float cy;
            if (cc.hasY()) {
                cy = contentY + cc.getY() + cs.getMarginTop();
            } else {
                cy = switch (verticalAlignment) {
                    case START, STRETCH -> contentY + cs.getMarginTop();
                    case CENTER -> contentY + (contentH - ch - cs.getVerticalMargin()) * 0.5f + cs.getMarginTop();
                    case END -> contentY + contentH - ch - cs.getMarginBottom();
                };
            }

            child.layout(cx, cy, cw, ch);
        }
    }
}
