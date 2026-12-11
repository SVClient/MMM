package dev.artur.ui;

/**
 * Layout sizing and positioning constraints for a {@link UiNode}.
 */
public class UiConstraints {

    public enum SizeMode {
        FIXED,
        PERCENT,
        AUTO,
        GROW
    }

    private SizeMode widthMode = SizeMode.AUTO;
    private SizeMode heightMode = SizeMode.AUTO;
    private float widthValue = 0f;
    private float heightValue = 0f;

    private float minWidth = 0f;
    private float maxWidth = Float.MAX_VALUE;
    private float minHeight = 0f;
    private float maxHeight = Float.MAX_VALUE;

    private float x = 0f;
    private float y = 0f;
    private boolean hasX = false;
    private boolean hasY = false;

    public UiConstraints() {
    }

    public static UiConstraints create() {
        return new UiConstraints();
    }

    public UiConstraints copy() {
        UiConstraints c = new UiConstraints();
        c.widthMode = widthMode;
        c.heightMode = heightMode;
        c.widthValue = widthValue;
        c.heightValue = heightValue;
        c.minWidth = minWidth;
        c.maxWidth = maxWidth;
        c.minHeight = minHeight;
        c.maxHeight = maxHeight;
        c.x = x;
        c.y = y;
        c.hasX = hasX;
        c.hasY = hasY;
        return c;
    }

    public SizeMode getWidthMode() {
        return widthMode;
    }

    public SizeMode getHeightMode() {
        return heightMode;
    }

    public float getWidthValue() {
        return widthValue;
    }

    public float getHeightValue() {
        return heightValue;
    }

    public UiConstraints width(float pixels) {
        this.widthMode = SizeMode.FIXED;
        this.widthValue = Math.max(0f, pixels);
        return this;
    }

    /**
     * Sets width as a fraction of the parent's available width (e.g. 0.5f for 50%).
     */
    public UiConstraints widthPercent(float fraction) {
        this.widthMode = SizeMode.PERCENT;
        this.widthValue = Math.max(0f, fraction);
        return this;
    }

    public UiConstraints widthAuto() {
        this.widthMode = SizeMode.AUTO;
        this.widthValue = 0f;
        return this;
    }

    public UiConstraints widthGrow() {
        this.widthMode = SizeMode.GROW;
        this.widthValue = 1f;
        return this;
    }

    public UiConstraints widthGrow(float weight) {
        this.widthMode = SizeMode.GROW;
        this.widthValue = Math.max(0.01f, weight);
        return this;
    }

    public UiConstraints height(float pixels) {
        this.heightMode = SizeMode.FIXED;
        this.heightValue = Math.max(0f, pixels);
        return this;
    }

    /**
     * Sets height as a fraction of the parent's available height (e.g. 0.5f for 50%).
     */
    public UiConstraints heightPercent(float fraction) {
        this.heightMode = SizeMode.PERCENT;
        this.heightValue = Math.max(0f, fraction);
        return this;
    }

    public UiConstraints heightAuto() {
        this.heightMode = SizeMode.AUTO;
        this.heightValue = 0f;
        return this;
    }

    public UiConstraints heightGrow() {
        this.heightMode = SizeMode.GROW;
        this.heightValue = 1f;
        return this;
    }

    public UiConstraints heightGrow(float weight) {
        this.heightMode = SizeMode.GROW;
        this.heightValue = Math.max(0.01f, weight);
        return this;
    }

    public UiConstraints size(float widthPixels, float heightPixels) {
        return width(widthPixels).height(heightPixels);
    }

    public UiConstraints sizeAuto() {
        return widthAuto().heightAuto();
    }

    public UiConstraints sizeGrow() {
        return widthGrow().heightGrow();
    }

    public float getMinWidth() {
        return minWidth;
    }

    public UiConstraints minWidth(float minWidth) {
        this.minWidth = Math.max(0f, minWidth);
        return this;
    }

    public float getMaxWidth() {
        return maxWidth;
    }

    public UiConstraints maxWidth(float maxWidth) {
        this.maxWidth = Math.max(0f, maxWidth);
        return this;
    }

    public float getMinHeight() {
        return minHeight;
    }

    public UiConstraints minHeight(float minHeight) {
        this.minHeight = Math.max(0f, minHeight);
        return this;
    }

    public float getMaxHeight() {
        return maxHeight;
    }

    public UiConstraints maxHeight(float maxHeight) {
        this.maxHeight = Math.max(0f, maxHeight);
        return this;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public boolean hasX() {
        return hasX;
    }

    public boolean hasY() {
        return hasY;
    }

    public UiConstraints x(float x) {
        this.x = x;
        this.hasX = true;
        return this;
    }

    public UiConstraints y(float y) {
        this.y = y;
        this.hasY = true;
        return this;
    }

    public UiConstraints position(float x, float y) {
        return x(x).y(y);
    }

    public UiConstraints clearPosition() {
        this.x = 0f;
        this.y = 0f;
        this.hasX = false;
        this.hasY = false;
        return this;
    }

    public float clampWidth(float w) {
        return Math.max(minWidth, Math.min(maxWidth, w));
    }

    public float clampHeight(float h) {
        return Math.max(minHeight, Math.min(maxHeight, h));
    }
}
