package dev.artur.ui;

/**
 * Shared per-frame UI interaction, focus, theme, and overlay context.
 */
public class UiContext {

    private FontAtlas font;
    private UiTheme theme;

    private UiNode hoveredNode;
    private UiNode focusedNode;
    private UiNode activeNode;
    private UiNode overlayNode;

    private String tooltipText;
    private float tooltipX;
    private float tooltipY;

    private boolean mouseCaptured;
    private boolean keyboardCaptured;

    public UiContext(FontAtlas font, UiTheme theme) {
        this.font = font;
        this.theme = theme != null ? theme : UiTheme.darkGlass();
    }

    public void beginFrame() {
        hoveredNode = null;
        tooltipText = null;
        mouseCaptured = false;
        keyboardCaptured = focusedNode != null && focusedNode.isVisible() && focusedNode.isEnabled();
    }

    public FontAtlas getFont() {
        return font;
    }

    public void setFont(FontAtlas font) {
        this.font = font;
    }

    public UiTheme getTheme() {
        return theme;
    }

    public void setTheme(UiTheme theme) {
        this.theme = theme != null ? theme : UiTheme.darkGlass();
    }

    public UiNode getHoveredNode() {
        return hoveredNode;
    }

    public void setHoveredNode(UiNode hoveredNode) {
        this.hoveredNode = hoveredNode;
    }

    public UiNode getFocusedNode() {
        return focusedNode;
    }

    public void setFocusedNode(UiNode newFocus) {
        if (this.focusedNode == newFocus) {
            return;
        }
        if (this.focusedNode != null) {
            this.focusedNode.setFocused(false);
        }
        this.focusedNode = newFocus;
        if (this.focusedNode != null) {
            this.focusedNode.setFocused(true);
            this.keyboardCaptured = true;
        } else {
            this.keyboardCaptured = false;
        }
    }

    public UiNode getActiveNode() {
        return activeNode;
    }

    public void setActiveNode(UiNode activeNode) {
        this.activeNode = activeNode;
    }

    public UiNode getOverlayNode() {
        return overlayNode;
    }

    public void setOverlayNode(UiNode overlayNode) {
        this.overlayNode = overlayNode;
    }

    public void requestTooltip(String text, float x, float y) {
        if (text != null && !text.isEmpty()) {
            this.tooltipText = text;
            this.tooltipX = x;
            this.tooltipY = y;
        }
    }

    public String getTooltipText() {
        return tooltipText;
    }

    public float getTooltipX() {
        return tooltipX;
    }

    public float getTooltipY() {
        return tooltipY;
    }

    public boolean isMouseCaptured() {
        return mouseCaptured || activeNode != null || overlayNode != null;
    }

    public void setMouseCaptured(boolean mouseCaptured) {
        this.mouseCaptured = mouseCaptured;
    }

    public boolean isKeyboardCaptured() {
        return keyboardCaptured;
    }

    public void setKeyboardCaptured(boolean keyboardCaptured) {
        this.keyboardCaptured = keyboardCaptured;
    }
}
