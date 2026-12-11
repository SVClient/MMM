package dev.artur.ui;

/**
 * Defines cohesive visual themes for UI widgets and containers.
 */
public class UiTheme {

    private final String name;
    private final Color accentColor;
    private final Color accentHoverColor;
    private final Color accentActiveColor;
    private final Color textColor;
    private final Color mutedTextColor;

    private final UiStyle panelStyle;
    private final UiStyle buttonStyle;
    private final UiStyle primaryButtonStyle;
    private final UiStyle inputStyle;
    private final UiStyle sliderTrackStyle;
    private final UiStyle toggleTrackStyle;
    private final UiStyle dropdownStyle;
    private final UiStyle toastStyle;
    private final UiStyle tooltipStyle;

    private UiTheme(
        String name,
        Color accentColor,
        Color accentHoverColor,
        Color accentActiveColor,
        Color textColor,
        Color mutedTextColor,
        UiStyle panelStyle,
        UiStyle buttonStyle,
        UiStyle primaryButtonStyle,
        UiStyle inputStyle,
        UiStyle sliderTrackStyle,
        UiStyle toggleTrackStyle,
        UiStyle dropdownStyle,
        UiStyle toastStyle,
        UiStyle tooltipStyle
    ) {
        this.name = name;
        this.accentColor = accentColor;
        this.accentHoverColor = accentHoverColor;
        this.accentActiveColor = accentActiveColor;
        this.textColor = textColor;
        this.mutedTextColor = mutedTextColor;
        this.panelStyle = panelStyle;
        this.buttonStyle = buttonStyle;
        this.primaryButtonStyle = primaryButtonStyle;
        this.inputStyle = inputStyle;
        this.sliderTrackStyle = sliderTrackStyle;
        this.toggleTrackStyle = toggleTrackStyle;
        this.dropdownStyle = dropdownStyle;
        this.toastStyle = toastStyle;
        this.tooltipStyle = tooltipStyle;
    }

    /**
     * Sleek semi-transparent dark slate glassmorphic theme with cyan/indigo accents.
     */
    public static UiTheme darkGlass() {
        Color text = Color.SLATE_100;
        Color muted = Color.SLATE_400;
        Color accent = Color.ACCENT_CYAN;
        Color accentHover = accent.brighter(0.18f);
        Color accentActive = accent.darker(0.15f);

        UiStyle panel = UiStyle.create()
            .backgroundColor(Color.SLATE_900.withAlpha(0.80f))
            .border(Color.WHITE.withAlpha(0.12f), 1.25f)
            .cornerRadius(14f)
            .shadow(Color.BLACK.withAlpha(0.45f), 18f, 0f, 6f)
            .padding(16f)
            .textColor(text)
            .fontSize(15f);

        UiStyle button = UiStyle.create()
            .backgroundColor(Color.SLATE_800.withAlpha(0.85f))
            .hoverColor(Color.SLATE_700.withAlpha(0.92f))
            .activeColor(Color.SLATE_900.withAlpha(0.95f))
            .border(Color.WHITE.withAlpha(0.14f), 1f)
            .cornerRadius(8f)
            .shadow(Color.BLACK.withAlpha(0.25f), 8f, 0f, 3f)
            .padding(9f, 16f)
            .textColor(text)
            .fontSize(14f);

        UiStyle primaryButton = UiStyle.create()
            .backgroundColor(Color.ACCENT_INDIGO.withAlpha(0.92f))
            .hoverColor(Color.ACCENT_INDIGO.brighter(0.14f))
            .activeColor(Color.ACCENT_INDIGO.darker(0.18f))
            .border(Color.WHITE.withAlpha(0.22f), 1f)
            .cornerRadius(8f)
            .shadow(Color.ACCENT_INDIGO.withAlpha(0.35f), 12f, 0f, 4f)
            .padding(9f, 16f)
            .textColor(Color.WHITE)
            .fontSize(14f);

        UiStyle input = UiStyle.create()
            .backgroundColor(Color.SLATE_950.withAlpha(0.75f))
            .hoverColor(Color.SLATE_900.withAlpha(0.85f))
            .activeColor(Color.SLATE_950.withAlpha(0.95f))
            .border(Color.WHITE.withAlpha(0.14f), 1.2f)
            .cornerRadius(8f)
            .padding(8f, 12f)
            .textColor(text)
            .fontSize(14f);

        UiStyle sliderTrack = UiStyle.create()
            .backgroundColor(Color.SLATE_700.withAlpha(0.85f))
            .border(Color.WHITE.withAlpha(0.08f), 1f)
            .cornerRadius(999f)
            .textColor(text)
            .fontSize(13f);

        UiStyle toggleTrack = UiStyle.create()
            .backgroundColor(Color.SLATE_700.withAlpha(0.90f))
            .hoverColor(Color.SLATE_600.withAlpha(0.95f))
            .border(Color.WHITE.withAlpha(0.12f), 1f)
            .cornerRadius(999f)
            .textColor(text)
            .fontSize(14f);

        UiStyle dropdown = UiStyle.create()
            .backgroundColor(Color.SLATE_800.withAlpha(0.90f))
            .hoverColor(Color.SLATE_700.withAlpha(0.95f))
            .activeColor(Color.SLATE_900.withAlpha(0.98f))
            .border(Color.WHITE.withAlpha(0.15f), 1f)
            .cornerRadius(8f)
            .shadow(Color.BLACK.withAlpha(0.45f), 14f, 0f, 5f)
            .padding(8f, 12f)
            .textColor(text)
            .fontSize(14f);

        UiStyle toast = UiStyle.create()
            .backgroundColor(Color.SLATE_800.withAlpha(0.92f))
            .border(accent.withAlpha(0.55f), 1.25f)
            .cornerRadius(10f)
            .shadow(Color.BLACK.withAlpha(0.45f), 14f, 0f, 4f)
            .padding(10f, 16f)
            .textColor(Color.WHITE)
            .fontSize(14f);

        UiStyle tooltip = UiStyle.create()
            .backgroundColor(Color.SLATE_950.withAlpha(0.94f))
            .border(Color.WHITE.withAlpha(0.16f), 1f)
            .cornerRadius(6f)
            .shadow(Color.BLACK.withAlpha(0.40f), 10f, 0f, 3f)
            .padding(6f, 10f)
            .textColor(Color.SLATE_100)
            .fontSize(12.5f);

        return new UiTheme(
            "DarkGlass",
            accent, accentHover, accentActive, text, muted,
            panel, button, primaryButton, input, sliderTrack, toggleTrack, dropdown, toast, tooltip
        );
    }

    /**
     * Clean, bright modern light theme with crisp borders and indigo/cyan accents.
     */
    public static UiTheme lightModern() {
        Color text = Color.SLATE_900;
        Color muted = Color.SLATE_500;
        Color accent = Color.ACCENT_INDIGO;
        Color accentHover = accent.brighter(0.12f);
        Color accentActive = accent.darker(0.15f);

        UiStyle panel = UiStyle.create()
            .backgroundColor(Color.WHITE.withAlpha(0.90f))
            .border(Color.SLATE_300.withAlpha(0.85f), 1.25f)
            .cornerRadius(14f)
            .shadow(Color.SLATE_900.withAlpha(0.12f), 18f, 0f, 6f)
            .padding(16f)
            .textColor(text)
            .fontSize(15f);

        UiStyle button = UiStyle.create()
            .backgroundColor(Color.SLATE_100)
            .hoverColor(Color.SLATE_200)
            .activeColor(Color.SLATE_300)
            .border(Color.SLATE_300, 1f)
            .cornerRadius(8f)
            .shadow(Color.SLATE_900.withAlpha(0.08f), 6f, 0f, 2f)
            .padding(9f, 16f)
            .textColor(text)
            .fontSize(14f);

        UiStyle primaryButton = UiStyle.create()
            .backgroundColor(accent)
            .hoverColor(accentHover)
            .activeColor(accentActive)
            .border(accent.darker(0.1f), 1f)
            .cornerRadius(8f)
            .shadow(accent.withAlpha(0.28f), 10f, 0f, 3f)
            .padding(9f, 16f)
            .textColor(Color.WHITE)
            .fontSize(14f);

        UiStyle input = UiStyle.create()
            .backgroundColor(Color.WHITE)
            .hoverColor(Color.SLATE_100.withAlpha(0.5f))
            .activeColor(Color.WHITE)
            .border(Color.SLATE_300, 1.2f)
            .cornerRadius(8f)
            .padding(8f, 12f)
            .textColor(text)
            .fontSize(14f);

        UiStyle sliderTrack = UiStyle.create()
            .backgroundColor(Color.SLATE_200)
            .border(Color.SLATE_300, 1f)
            .cornerRadius(999f)
            .textColor(text)
            .fontSize(13f);

        UiStyle toggleTrack = UiStyle.create()
            .backgroundColor(Color.SLATE_300)
            .hoverColor(Color.SLATE_400)
            .border(Color.SLATE_400.withAlpha(0.4f), 1f)
            .cornerRadius(999f)
            .textColor(text)
            .fontSize(14f);

        UiStyle dropdown = UiStyle.create()
            .backgroundColor(Color.WHITE)
            .hoverColor(Color.SLATE_100)
            .activeColor(Color.SLATE_200)
            .border(Color.SLATE_300, 1f)
            .cornerRadius(8f)
            .shadow(Color.SLATE_900.withAlpha(0.14f), 12f, 0f, 4f)
            .padding(8f, 12f)
            .textColor(text)
            .fontSize(14f);

        UiStyle toast = UiStyle.create()
            .backgroundColor(Color.SLATE_900.withAlpha(0.94f))
            .border(accent.withAlpha(0.6f), 1.25f)
            .cornerRadius(10f)
            .shadow(Color.SLATE_900.withAlpha(0.22f), 14f, 0f, 4f)
            .padding(10f, 16f)
            .textColor(Color.WHITE)
            .fontSize(14f);

        UiStyle tooltip = UiStyle.create()
            .backgroundColor(Color.SLATE_900.withAlpha(0.94f))
            .border(Color.SLATE_700, 1f)
            .cornerRadius(6f)
            .shadow(Color.BLACK.withAlpha(0.20f), 8f, 0f, 3f)
            .padding(6f, 10f)
            .textColor(Color.WHITE)
            .fontSize(12.5f);

        return new UiTheme(
            "LightModern",
            accent, accentHover, accentActive, text, muted,
            panel, button, primaryButton, input, sliderTrack, toggleTrack, dropdown, toast, tooltip
        );
    }

    public String getName() {
        return name;
    }

    public Color getAccentColor() {
        return accentColor;
    }

    public Color getAccentHoverColor() {
        return accentHoverColor;
    }

    public Color getAccentActiveColor() {
        return accentActiveColor;
    }

    public Color getTextColor() {
        return textColor;
    }

    public Color getMutedTextColor() {
        return mutedTextColor;
    }

    public UiStyle panelStyle() {
        return panelStyle.copy();
    }

    public UiStyle buttonStyle() {
        return buttonStyle.copy();
    }

    public UiStyle primaryButtonStyle() {
        return primaryButtonStyle.copy();
    }

    public UiStyle inputStyle() {
        return inputStyle.copy();
    }

    public UiStyle sliderTrackStyle() {
        return sliderTrackStyle.copy();
    }

    public UiStyle toggleTrackStyle() {
        return toggleTrackStyle.copy();
    }

    public UiStyle dropdownStyle() {
        return dropdownStyle.copy();
    }

    public UiStyle toastStyle() {
        return toastStyle.copy();
    }

    public UiStyle tooltipStyle() {
        return tooltipStyle.copy();
    }
}
