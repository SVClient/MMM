package dev.artur.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Horizontal flex-like layout container arranging children from left to right.
 */
public class Row extends UiNode {

    private Alignment alignItems = Alignment.CENTER;
    private JustifyContent justifyContent = JustifyContent.START;
    private float gap = 8f;

    public Row() {
    }

    public Alignment getAlignItems() {
        return alignItems;
    }

    public Row setAlignItems(Alignment alignItems) {
        this.alignItems = alignItems != null ? alignItems : Alignment.CENTER;
        return this;
    }

    public JustifyContent getJustifyContent() {
        return justifyContent;
    }

    public Row setJustifyContent(JustifyContent justifyContent) {
        this.justifyContent = justifyContent != null ? justifyContent : JustifyContent.START;
        return this;
    }

    public float getGap() {
        return gap;
    }

    public Row setGap(float gap) {
        this.gap = Math.max(0f, gap);
        return this;
    }

    @Override
    protected float measureAutoWidth(float availW, float availH) {
        float innerW = Math.max(0f, availW - style.getHorizontalPadding());
        float innerH = Math.max(0f, availH - style.getVerticalPadding());
        float totalW = 0f;
        int visibleCount = 0;
        for (UiNode child : children) {
            if (!child.isVisible()) {
                continue;
            }
            child.measure(innerW, innerH);
            totalW += child.getMeasuredWidth() + child.getStyle().getHorizontalMargin();
            visibleCount++;
        }
        if (visibleCount > 1) {
            totalW += gap * (visibleCount - 1);
        }
        return totalW + style.getHorizontalPadding();
    }

    @Override
    protected float measureAutoHeight(float availW, float availH) {
        float innerW = Math.max(0f, availW - style.getHorizontalPadding());
        float innerH = Math.max(0f, availH - style.getVerticalPadding());
        float maxH = 0f;
        for (UiNode child : children) {
            if (!child.isVisible()) {
                continue;
            }
            child.measure(innerW, innerH);
            maxH = Math.max(maxH, child.getMeasuredHeight() + child.getStyle().getVerticalMargin());
        }
        return maxH + style.getVerticalPadding();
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

        List<UiNode> visibleChildren = new ArrayList<>();
        float fixedTotalW = 0f;
        float totalGrowWeight = 0f;

        for (UiNode child : children) {
            if (!child.isVisible()) {
                continue;
            }
            visibleChildren.add(child);
            child.measure(contentW, contentH);
            if (child.getConstraints().getWidthMode() == UiConstraints.SizeMode.GROW) {
                totalGrowWeight += child.getConstraints().getWidthValue();
                fixedTotalW += child.getStyle().getHorizontalMargin();
            } else {
                fixedTotalW += child.getMeasuredWidth() + child.getStyle().getHorizontalMargin();
            }
        }

        int count = visibleChildren.size();
        if (count == 0) {
            return;
        }

        float totalGaps = gap * Math.max(0, count - 1);
        float remainingW = Math.max(0f, contentW - fixedTotalW - totalGaps);

        float[] childWidths = new float[count];
        float usedWidth = totalGaps;
        for (int i = 0; i < count; i++) {
            UiNode child = visibleChildren.get(i);
            float cw;
            if (child.getConstraints().getWidthMode() == UiConstraints.SizeMode.GROW && totalGrowWeight > 0f) {
                cw = remainingW * (child.getConstraints().getWidthValue() / totalGrowWeight);
                cw = child.getConstraints().clampWidth(cw);
            } else {
                cw = child.getMeasuredWidth();
            }
            childWidths[i] = cw;
            usedWidth += cw + child.getStyle().getHorizontalMargin();
        }

        float extraSpace = Math.max(0f, contentW - usedWidth);
        float cursorX = contentX;
        float dynamicGap = gap;

        switch (justifyContent) {
            case START -> {
            }
            case CENTER -> cursorX += extraSpace * 0.5f;
            case END -> cursorX += extraSpace;
            case SPACE_BETWEEN -> {
                if (count > 1) {
                    dynamicGap += extraSpace / (count - 1);
                }
            }
        }

        for (int i = 0; i < count; i++) {
            UiNode child = visibleChildren.get(i);
            UiStyle cs = child.getStyle();
            UiConstraints cc = child.getConstraints();

            float ch;
            if (alignItems == Alignment.STRETCH || cc.getHeightMode() == UiConstraints.SizeMode.GROW) {
                ch = cc.clampHeight(Math.max(0f, contentH - cs.getVerticalMargin()));
            } else {
                ch = child.getMeasuredHeight();
            }

            float cy = switch (alignItems) {
                case START, STRETCH -> contentY + cs.getMarginTop();
                case CENTER -> contentY + (contentH - ch - cs.getVerticalMargin()) * 0.5f + cs.getMarginTop();
                case END -> contentY + contentH - ch - cs.getMarginBottom();
            };

            float cx = cursorX + cs.getMarginLeft();
            child.layout(cx, cy, childWidths[i], ch);
            cursorX += childWidths[i] + cs.getHorizontalMargin() + dynamicGap;
        }
    }
}
