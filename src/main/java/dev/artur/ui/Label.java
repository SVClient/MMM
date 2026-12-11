package dev.artur.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Single- or multi-line text label widget with alignment and optional word wrapping.
 */
public class Label extends UiNode {

    private String text = "";
    private Alignment textAlignment = Alignment.START;
    private boolean wrap = false;
    private float lineSpacing = 1.2f;

    public Label() {
    }

    public Label(String text) {
        this.text = text != null ? text : "";
    }

    public Label(String text, float fontSize, Color color) {
        this.text = text != null ? text : "";
        style.fontSize(fontSize).textColor(color);
    }

    public String getText() {
        return text;
    }

    public Label setText(String text) {
        this.text = text != null ? text : "";
        return this;
    }

    public Alignment getTextAlignment() {
        return textAlignment;
    }

    public Label setTextAlignment(Alignment textAlignment) {
        this.textAlignment = textAlignment != null ? textAlignment : Alignment.START;
        return this;
    }

    public boolean isWrap() {
        return wrap;
    }

    public Label setWrap(boolean wrap) {
        this.wrap = wrap;
        return this;
    }

    public Label setColor(Color color) {
        style.textColor(color);
        return this;
    }

    public Label setFontSize(float fontSize) {
        style.fontSize(fontSize);
        return this;
    }

    @Override
    protected boolean isInteractive() {
        return onClick != null;
    }

    @Override
    protected float measureAutoWidth(float availW, float availH) {
        List<String> lines = computeLines(Math.max(0f, availW - style.getHorizontalPadding()), cachedFont);
        float maxW = 0f;
        for (String line : lines) {
            maxW = Math.max(maxW, measureLineWidth(line, cachedFont));
        }
        return maxW + style.getHorizontalPadding();
    }

    @Override
    protected float measureAutoHeight(float availW, float availH) {
        List<String> lines = computeLines(Math.max(0f, availW - style.getHorizontalPadding()), cachedFont);
        float lh = getLineHeight(cachedFont);
        int count = Math.max(1, lines.size());
        return count * lh + style.getVerticalPadding();
    }

    @Override
    protected void renderContent(UiRenderer renderer) {
        if (text.isEmpty()) {
            return;
        }
        FontAtlas font = resolveFont(renderer);
        float contentW = Math.max(0f, width - style.getHorizontalPadding());
        float contentX = x + style.getPaddingLeft();
        float contentY = y + style.getPaddingTop();
        float lh = getLineHeight(font);
        float fontSize = style.getFontSize();
        Color color = enabled ? style.getTextColor() : style.getTextColor().withAlpha(0.45f);

        List<String> lines = computeLines(contentW, font);
        float totalTextH = lines.size() * lh;
        float startY = contentY;
        if (height > totalTextH + style.getVerticalPadding()) {
            startY = contentY + (height - style.getVerticalPadding() - totalTextH) * 0.5f;
        }

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            float lw = measureLineWidth(line, font);
            float lx = switch (textAlignment) {
                case START, STRETCH -> contentX;
                case CENTER -> contentX + (contentW - lw) * 0.5f;
                case END -> contentX + contentW - lw;
            };
            renderer.drawText(font, line, lx, startY + i * lh, fontSize, color);
        }
    }

    private float measureLineWidth(String line, FontAtlas font) {
        if (font != null) {
            return font.measureWidth(line, style.getFontSize());
        }
        return line.length() * style.getFontSize() * 0.55f;
    }

    private float getLineHeight(FontAtlas font) {
        if (font != null) {
            return Math.max(font.getLineHeight(style.getFontSize()), style.getFontSize() * lineSpacing);
        }
        return style.getFontSize() * lineSpacing;
    }

    private List<String> computeLines(float maxWidth, FontAtlas font) {
        List<String> result = new ArrayList<>();
        if (text.isEmpty()) {
            return result;
        }
        String[] paragraphs = text.split("\n", -1);
        for (String paragraph : paragraphs) {
            if (!wrap || maxWidth <= 1f) {
                result.add(paragraph);
                continue;
            }
            String[] words = paragraph.split(" ");
            StringBuilder current = new StringBuilder();
            for (String word : words) {
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (!current.isEmpty() && measureLineWidth(candidate, font) > maxWidth) {
                    result.add(current.toString());
                    current.setLength(0);
                    current.append(word);
                } else {
                    current.setLength(0);
                    current.append(candidate);
                }
            }
            result.add(current.toString());
        }
        return result;
    }
}
