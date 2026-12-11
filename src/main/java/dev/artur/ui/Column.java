package dev.artur.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Vertical flex-like layout container arranging children from top to bottom.
 */
public class Column extends UiNode {

    private Alignment alignItems = Alignment.START;
    private JustifyContent justifyContent = JustifyContent.START;
    private float gap = 8f;

    public Column() {
    }

    public Alignment getAlignItems() {
        return alignItems;
    }

    public Column setAlignItems(Alignment alignItems) {
        this.alignItems = alignItems != null ? alignItems : Alignment.START;
        return this;
    }

    public JustifyContent getJustifyContent() {
        return justifyContent;
    }

    public Column setJustifyContent(JustifyContent justifyContent) {
        this.justifyContent = justifyContent != null ? justifyContent : JustifyContent.START;
        return this;
    }

    public float getGap() {
        return gap;
    }

    public Column setGap(float gap) {
        this.gap = Math.max(0f, gap);
        return this;
    }

    @Override
    protected float measureAutoWidth(float availW, float availH) {
        float innerW = Math.max(0f, availW - style.getHorizontalPadding());
        float innerH = Math.max(0f, availH - style.getVerticalPadding());
        float maxW = 0f;
        for (UiNode child : children) {
            if (!child.isVisible()) {
                continue;
            }
            child.measure(innerW, innerH);
            maxW = Math.max(maxW, child.getMeasuredWidth() + child.getStyle().getHorizontalMargin());
        }
        return maxW + style.getHorizontalPadding();
    }

    @Override
    protected float measureAutoHeight(float availW, float availH) {
        float innerW = Math.max(0f, availW - style.getHorizontalPadding());
        float innerH = Math.max(0f, availH - style.getVerticalPadding());
        float totalH = 0f;
        int visibleCount = 0;
        for (UiNode child : children) {
            if (!child.isVisible()) {
                continue;
            }
            child.measure(innerW, innerH);
            totalH += child.getMeasuredHeight() + child.getStyle().getVerticalMargin();
            visibleCount++;
        }
        if (visibleCount > 1) {
            totalH += gap * (visibleCount - 1);
        }
        return totalH + style.getVerticalPadding();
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
        float fixedTotalH = 0f;
        float totalGrowWeight = 0f;

        for (UiNode child : children) {
            if (!child.isVisible()) {
                continue;
            }
            visibleChildren.add(child);
            child.measure(contentW, contentH);
            if (child.getConstraints().getHeightMode() == UiConstraints.SizeMode.GROW) {
                totalGrowWeight += child.getConstraints().getHeightValue();
                fixedTotalH += child.getStyle().getVerticalMargin();
            } else {
                fixedTotalH += child.getMeasuredHeight() + child.getStyle().getVerticalMargin();
            }
        }

        int count = visibleChildren.size();
        if (count == 0) {
            return;
        }

        float totalGaps = gap * Math.max(0, count - 1);
        float remainingH = Math.max(0f, contentH - fixedTotalH - totalGaps);

        float[] childHeights = new float[count];
        float usedHeight = totalGaps;
        for (int i = 0; i < count; i++) {
            UiNode child = visibleChildren.get(i);
            float ch;
            if (child.getConstraints().getHeightMode() == UiConstraints.SizeMode.GROW && totalGrowWeight > 0f) {
                ch = remainingH * (child.getConstraints().getHeightValue() / totalGrowWeight);
                ch = child.getConstraints().clampHeight(ch);
            } else {
                ch = child.getMeasuredHeight();
            }
            childHeights[i] = ch;
            usedHeight += ch + child.getStyle().getVerticalMargin();
        }

        float extraSpace = Math.max(0f, contentH - usedHeight);
        float cursorY = contentY;
        float dynamicGap = gap;

        switch (justifyContent) {
            case START -> {
            }
            case CENTER -> cursorY += extraSpace * 0.5f;
            case END -> cursorY += extraSpace;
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

            float cw;
            if (alignItems == Alignment.STRETCH || cc.getWidthMode() == UiConstraints.SizeMode.GROW) {
                cw = cc.clampWidth(Math.max(0f, contentW - cs.getHorizontalMargin()));
            } else {
                cw = child.getMeasuredWidth();
            }

            float cx = switch (alignItems) {
                case START, STRETCH -> contentX + cs.getMarginLeft();
                case CENTER -> contentX + (contentW - cw - cs.getHorizontalMargin()) * 0.5f + cs.getMarginLeft();
                case END -> contentX + contentW - cw - cs.getMarginRight();
            };

            float cy = cursorY + cs.getMarginTop();
            child.layout(cx, cy, cw, childHeights[i]);
            cursorY += childHeights[i] + cs.getVerticalMargin() + dynamicGap;
        }
    }
}
