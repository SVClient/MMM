package dev.artur.ui;

/**
 * Visual styling properties for a {@link UiNode}, supporting fluent configuration and copying.
 */
public class UiStyle {

    private Color backgroundColor = Color.TRANSPARENT;
    private Color hoverColor = null;
    private Color activeColor = null;
    private Color borderColor = Color.TRANSPARENT;
    private float borderWidth = 0f;
    private float cornerRadius = 0f;

    private Color shadowColor = Color.TRANSPARENT;
    private float shadowBlur = 0f;
    private float shadowOffsetX = 0f;
    private float shadowOffsetY = 0f;

    private Color textColor = Color.SLATE_100;
    private float fontSize = 15f;

    private float paddingTop = 0f;
    private float paddingRight = 0f;
    private float paddingBottom = 0f;
    private float paddingLeft = 0f;

    private float marginTop = 0f;
    private float marginRight = 0f;
    private float marginBottom = 0f;
    private float marginLeft = 0f;

    private float transitionSpeed = 12f;

    public UiStyle() {
    }

    public static UiStyle create() {
        return new UiStyle();
    }

    /**
     * Creates an independent deep copy of this style.
     */
    public UiStyle copy() {
        UiStyle s = new UiStyle();
        s.backgroundColor = backgroundColor;
        s.hoverColor = hoverColor;
        s.activeColor = activeColor;
        s.borderColor = borderColor;
        s.borderWidth = borderWidth;
        s.cornerRadius = cornerRadius;
        s.shadowColor = shadowColor;
        s.shadowBlur = shadowBlur;
        s.shadowOffsetX = shadowOffsetX;
        s.shadowOffsetY = shadowOffsetY;
        s.textColor = textColor;
        s.fontSize = fontSize;
        s.paddingTop = paddingTop;
        s.paddingRight = paddingRight;
        s.paddingBottom = paddingBottom;
        s.paddingLeft = paddingLeft;
        s.marginTop = marginTop;
        s.marginRight = marginRight;
        s.marginBottom = marginBottom;
        s.marginLeft = marginLeft;
        s.transitionSpeed = transitionSpeed;
        return s;
    }

    public Color getBackgroundColor() {
        return backgroundColor;
    }

    public UiStyle backgroundColor(Color backgroundColor) {
        this.backgroundColor = backgroundColor != null ? backgroundColor : Color.TRANSPARENT;
        return this;
    }

    public Color getHoverColor() {
        return hoverColor;
    }

    public UiStyle hoverColor(Color hoverColor) {
        this.hoverColor = hoverColor;
        return this;
    }

    public Color getActiveColor() {
        return activeColor;
    }

    public UiStyle activeColor(Color activeColor) {
        this.activeColor = activeColor;
        return this;
    }

    public Color getBorderColor() {
        return borderColor;
    }

    public UiStyle borderColor(Color borderColor) {
        this.borderColor = borderColor != null ? borderColor : Color.TRANSPARENT;
        return this;
    }

    public float getBorderWidth() {
        return borderWidth;
    }

    public UiStyle borderWidth(float borderWidth) {
        this.borderWidth = Math.max(0f, borderWidth);
        return this;
    }

    public UiStyle border(Color color, float width) {
        this.borderColor = color != null ? color : Color.TRANSPARENT;
        this.borderWidth = Math.max(0f, width);
        return this;
    }

    public float getCornerRadius() {
        return cornerRadius;
    }

    public UiStyle cornerRadius(float cornerRadius) {
        this.cornerRadius = Math.max(0f, cornerRadius);
        return this;
    }

    public Color getShadowColor() {
        return shadowColor;
    }

    public UiStyle shadowColor(Color shadowColor) {
        this.shadowColor = shadowColor != null ? shadowColor : Color.TRANSPARENT;
        return this;
    }

    public float getShadowBlur() {
        return shadowBlur;
    }

    public UiStyle shadowBlur(float shadowBlur) {
        this.shadowBlur = Math.max(0f, shadowBlur);
        return this;
    }

    public float getShadowOffsetX() {
        return shadowOffsetX;
    }

    public UiStyle shadowOffsetX(float shadowOffsetX) {
        this.shadowOffsetX = shadowOffsetX;
        return this;
    }

    public float getShadowOffsetY() {
        return shadowOffsetY;
    }

    public UiStyle shadowOffsetY(float shadowOffsetY) {
        this.shadowOffsetY = shadowOffsetY;
        return this;
    }

    public UiStyle shadow(Color color, float blur, float offsetX, float offsetY) {
        this.shadowColor = color != null ? color : Color.TRANSPARENT;
        this.shadowBlur = Math.max(0f, blur);
        this.shadowOffsetX = offsetX;
        this.shadowOffsetY = offsetY;
        return this;
    }

    public Color getTextColor() {
        return textColor;
    }

    public UiStyle textColor(Color textColor) {
        this.textColor = textColor != null ? textColor : Color.WHITE;
        return this;
    }

    public float getFontSize() {
        return fontSize;
    }

    public UiStyle fontSize(float fontSize) {
        this.fontSize = Math.max(6f, fontSize);
        return this;
    }

    public float getPaddingTop() {
        return paddingTop;
    }

    public UiStyle paddingTop(float paddingTop) {
        this.paddingTop = Math.max(0f, paddingTop);
        return this;
    }

    public float getPaddingRight() {
        return paddingRight;
    }

    public UiStyle paddingRight(float paddingRight) {
        this.paddingRight = Math.max(0f, paddingRight);
        return this;
    }

    public float getPaddingBottom() {
        return paddingBottom;
    }

    public UiStyle paddingBottom(float paddingBottom) {
        this.paddingBottom = Math.max(0f, paddingBottom);
        return this;
    }

    public float getPaddingLeft() {
        return paddingLeft;
    }

    public UiStyle paddingLeft(float paddingLeft) {
        this.paddingLeft = Math.max(0f, paddingLeft);
        return this;
    }

    public UiStyle padding(float all) {
        float p = Math.max(0f, all);
        this.paddingTop = p;
        this.paddingRight = p;
        this.paddingBottom = p;
        this.paddingLeft = p;
        return this;
    }

    public UiStyle padding(float vertical, float horizontal) {
        float v = Math.max(0f, vertical);
        float h = Math.max(0f, horizontal);
        this.paddingTop = v;
        this.paddingBottom = v;
        this.paddingLeft = h;
        this.paddingRight = h;
        return this;
    }

    public UiStyle padding(float top, float right, float bottom, float left) {
        this.paddingTop = Math.max(0f, top);
        this.paddingRight = Math.max(0f, right);
        this.paddingBottom = Math.max(0f, bottom);
        this.paddingLeft = Math.max(0f, left);
        return this;
    }

    public float getHorizontalPadding() {
        return paddingLeft + paddingRight;
    }

    public float getVerticalPadding() {
        return paddingTop + paddingBottom;
    }

    public float getMarginTop() {
        return marginTop;
    }

    public UiStyle marginTop(float marginTop) {
        this.marginTop = marginTop;
        return this;
    }

    public float getMarginRight() {
        return marginRight;
    }

    public UiStyle marginRight(float marginRight) {
        this.marginRight = marginRight;
        return this;
    }

    public float getMarginBottom() {
        return marginBottom;
    }

    public UiStyle marginBottom(float marginBottom) {
        this.marginBottom = marginBottom;
        return this;
    }

    public float getMarginLeft() {
        return marginLeft;
    }

    public UiStyle marginLeft(float marginLeft) {
        this.marginLeft = marginLeft;
        return this;
    }

    public UiStyle margin(float all) {
        this.marginTop = all;
        this.marginRight = all;
        this.marginBottom = all;
        this.marginLeft = all;
        return this;
    }

    public UiStyle margin(float vertical, float horizontal) {
        this.marginTop = vertical;
        this.marginBottom = vertical;
        this.marginLeft = horizontal;
        this.marginRight = horizontal;
        return this;
    }

    public UiStyle margin(float top, float right, float bottom, float left) {
        this.marginTop = top;
        this.marginRight = right;
        this.marginBottom = bottom;
        this.marginLeft = left;
        return this;
    }

    public float getHorizontalMargin() {
        return marginLeft + marginRight;
    }

    public float getVerticalMargin() {
        return marginTop + marginBottom;
    }

    public float getTransitionSpeed() {
        return transitionSpeed;
    }

    public UiStyle transitionSpeed(float transitionSpeed) {
        this.transitionSpeed = Math.max(0.1f, transitionSpeed);
        return this;
    }
}
