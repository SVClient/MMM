package dev.artur.ui;

/**
 * Styled container panel with vertical column layout by default.
 */
public class Panel extends Column {

    public Panel() {
        setStyle(UiTheme.darkGlass().panelStyle());
        setGap(10f);
        setAlignItems(Alignment.STRETCH);
    }

    public Panel(UiTheme theme) {
        setStyle((theme != null ? theme : UiTheme.darkGlass()).panelStyle());
        setGap(10f);
        setAlignItems(Alignment.STRETCH);
    }

    public Panel(UiStyle style) {
        setStyle(style);
        setGap(10f);
        setAlignItems(Alignment.STRETCH);
    }
}
