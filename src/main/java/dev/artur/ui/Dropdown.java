package dev.artur.ui;

import dev.artur.input.InputManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Expandable dropdown selector widget with overlay popup list and selection callback.
 */
public class Dropdown extends UiNode {

    private static final float OPTION_HEIGHT = 32f;

    private final List<String> options = new ArrayList<>();
    private int selectedIndex = -1;
    private boolean expanded = false;
    private int hoveredOptionIndex = -1;
    private String placeholder = "Select...";
    private Color accentColor = Color.ACCENT_CYAN;
    private Consumer<Integer> onSelect;

    public Dropdown() {
        setStyle(UiTheme.darkGlass().dropdownStyle());
        setConstraints(UiConstraints.create().width(180f).heightAuto());
    }

    public Dropdown(List<String> options, int initialIndex, Consumer<Integer> onSelect) {
        this();
        setOptions(options);
        setSelectedIndexSilent(initialIndex);
        this.onSelect = onSelect;
    }

    public List<String> getOptions() {
        return List.copyOf(options);
    }

    public Dropdown setOptions(List<String> options) {
        this.options.clear();
        if (options != null) {
            this.options.addAll(options);
        }
        if (this.options.isEmpty()) {
            selectedIndex = -1;
        } else if (selectedIndex < 0 || selectedIndex >= this.options.size()) {
            selectedIndex = 0;
        }
        return this;
    }

    public int getSelectedIndex() {
        return selectedIndex;
    }

    public String getSelectedOption() {
        return (selectedIndex >= 0 && selectedIndex < options.size()) ? options.get(selectedIndex) : null;
    }

    public Dropdown setSelectedIndex(int index) {
        if (index >= 0 && index < options.size() && this.selectedIndex != index) {
            this.selectedIndex = index;
            if (onSelect != null) {
                onSelect.accept(index);
            }
        }
        return this;
    }

    public Dropdown setSelectedIndexSilent(int index) {
        if (index >= 0 && index < options.size()) {
            this.selectedIndex = index;
        } else {
            this.selectedIndex = options.isEmpty() ? -1 : 0;
        }
        return this;
    }

    public Dropdown setPlaceholder(String placeholder) {
        this.placeholder = placeholder != null ? placeholder : "";
        return this;
    }

    public Dropdown setAccentColor(Color accentColor) {
        this.accentColor = accentColor != null ? accentColor : Color.ACCENT_CYAN;
        return this;
    }

    public Dropdown setOnSelect(Consumer<Integer> onSelect) {
        this.onSelect = onSelect;
        return this;
    }

    public boolean isExpanded() {
        return expanded;
    }

    public void close(UiContext ctx) {
        expanded = false;
        hoveredOptionIndex = -1;
        if (ctx != null && ctx.getOverlayNode() == this) {
            ctx.setOverlayNode(null);
        }
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected float measureAutoWidth(float availW, float availH) {
        float maxW = 120f;
        if (cachedFont != null) {
            for (String opt : options) {
                maxW = Math.max(maxW, cachedFont.measureWidth(opt, style.getFontSize()) + 28f);
            }
        }
        return maxW + style.getHorizontalPadding();
    }

    @Override
    protected float measureAutoHeight(float availW, float availH) {
        float lh = cachedFont != null
            ? cachedFont.getLineHeight(style.getFontSize())
            : style.getFontSize() * 1.2f;
        return lh + style.getVerticalPadding();
    }

    /**
     * Handles input while this dropdown's popup list is open as an overlay.
     */
    public boolean handleOverlayInput(InputManager input, UiContext ctx) {
        if (!expanded || !visible || !enabled) {
            return false;
        }
        float mx = input.getMouseX();
        float my = input.getMouseY();
        float popupX = x;
        float popupY = y + height + 4f;
        float popupW = width;
        float popupH = options.size() * OPTION_HEIGHT + 8f;

        boolean inPopup = mx >= popupX && mx <= popupX + popupW && my >= popupY && my <= popupY + popupH;
        if (inPopup) {
            hoveredOptionIndex = (int) ((my - popupY - 4f) / OPTION_HEIGHT);
            if (hoveredOptionIndex < 0 || hoveredOptionIndex >= options.size()) {
                hoveredOptionIndex = -1;
            }
            if (input.isMousePressed(0) && hoveredOptionIndex >= 0) {
                setSelectedIndex(hoveredOptionIndex);
                close(ctx);
            }
            ctx.setMouseCaptured(true);
            return true;
        }

        hoveredOptionIndex = -1;
        if (input.isMousePressed(0)) {
            boolean inHeader = containsPoint(mx, my);
            close(ctx);
            return inHeader;
        }
        return false;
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

        if (!enabled) {
            hovered = false;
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
            if (expanded) {
                close(ctx);
            } else {
                expanded = true;
                ctx.setOverlayNode(this);
            }
            ctx.setMouseCaptured(true);
            return true;
        }

        if (hovered) {
            ctx.setMouseCaptured(true);
            return true;
        }
        return false;
    }

    @Override
    public void render(UiRenderer renderer) {
        if (!visible) {
            return;
        }
        FontAtlas font = resolveFont(renderer);
        Color border = expanded ? accentColor : style.getBorderColor();
        renderer.drawRoundedRect(x, y, width, height, style.getCornerRadius(), currentBgColor, border, style.getBorderWidth());

        String label = selectedIndex >= 0 && selectedIndex < options.size() ? options.get(selectedIndex) : placeholder;
        float lh = font.getLineHeight(style.getFontSize());
        float textX = x + style.getPaddingLeft();
        float textY = y + (height - lh) * 0.5f;
        Color tc = enabled ? style.getTextColor() : style.getTextColor().withAlpha(0.45f);
        renderer.drawText(font, label, textX, textY, style.getFontSize(), tc);

        String chevron = expanded ? "^" : "v";
        float cw = font.measureWidth(chevron, style.getFontSize());
        renderer.drawText(font, chevron, x + width - style.getPaddingRight() - cw, textY, style.getFontSize(), accentColor);
    }

    /**
     * Renders the expanded dropdown option list above regular UI layers.
     */
    public void renderOverlay(UiRenderer renderer) {
        if (!expanded || !visible || options.isEmpty()) {
            return;
        }
        FontAtlas font = resolveFont(renderer);
        float popupX = x;
        float popupY = y + height + 4f;
        float popupW = width;
        float popupH = options.size() * OPTION_HEIGHT + 8f;

        renderer.drawStyledBox(popupX, popupY, popupW, popupH, style, style.getBackgroundColor());

        float lh = font.getLineHeight(style.getFontSize());
        for (int i = 0; i < options.size(); i++) {
            float oy = popupY + 4f + i * OPTION_HEIGHT;
            boolean isHovered = i == hoveredOptionIndex;
            boolean isSelected = i == selectedIndex;

            if (isHovered) {
                renderer.drawRoundedRect(popupX + 4f, oy, popupW - 8f, OPTION_HEIGHT, 6f, accentColor.withAlpha(0.24f));
            } else if (isSelected) {
                renderer.drawRoundedRect(popupX + 4f, oy, popupW - 8f, OPTION_HEIGHT, 6f, accentColor.withAlpha(0.12f));
            }

            Color textCol = isSelected ? accentColor : style.getTextColor();
            renderer.drawText(font, options.get(i), popupX + 12f, oy + (OPTION_HEIGHT - lh) * 0.5f, style.getFontSize(), textCol);
        }
    }
}
