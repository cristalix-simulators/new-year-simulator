package dev.jhonnik.newyear.ui;

import dev.matswuuu.message.LoggerUtils;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;

import java.util.Collections;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

final class MenuThemePalette {

    enum ButtonRole {
        PRIMARY,
        NEUTRAL,
        SELECTABLE,
        ITEM
    }

    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?$");

    static final MenuThemePalette DEFAULT = new MenuThemePalette(defaultColors());

    private final Map<String, Color> colors;
    private final Map<ButtonRole, ButtonColor> buttons;
    private final Map<ButtonColor, ButtonColor> accents;

    private MenuThemePalette(Map<String, Color> colors) {
        this.colors = Collections.unmodifiableMap(new LinkedHashMap<>(colors));

        ButtonColor primary = createButton("primary");
        ButtonColor neutral = createButton("neutral");

        Color selectionOutline = color("selectionOutline");

        ButtonColor selectable = neutral
                .withHoverColor(neutral.getDefaultColor())
                .withActiveColor(neutral.getDefaultColor())
                .withNonActiveColor(neutral.getDefaultColor())
                .withActiveOutlineColor(selectionOutline)
                .withHoverOutlineColor(selectionOutline)
                .withNonActiveOutlineColor(selectionOutline);

        ButtonColor item = neutral
                .withNonActiveColor(color("itemSelected"))
                .withNonActiveOutlineColor(color("itemSelectedOutline"));

        Map<ButtonRole, ButtonColor> buttons = new EnumMap<>(ButtonRole.class);

        buttons.put(ButtonRole.PRIMARY, primary);
        buttons.put(ButtonRole.NEUTRAL, neutral);
        buttons.put(ButtonRole.SELECTABLE, selectable);
        buttons.put(ButtonRole.ITEM, item);

        this.buttons = Collections.unmodifiableMap(buttons);

        // Red and green buttons keep their colors, but go dark like every other button when they cannot be pressed.
        Map<ButtonColor, ButtonColor> accents = new IdentityHashMap<>();
        Color disabled = color("buttonDisabled");
        for (ButtonColor accent : new ButtonColor[]{
                ButtonColor.RED, ButtonColor.RED_86, ButtonColor.RED_62, ButtonColor.RED_28,
                ButtonColor.GREEN, ButtonColor.GREEN_86, ButtonColor.GREEN_62, ButtonColor.GREEN_28}) {
            accents.put(accent, accent.withNonActiveColor(disabled));
        }
        this.accents = Collections.unmodifiableMap(accents);
    }

    static MenuThemePalette from(MenuThemePayload payload) {
        if (payload == null || payload.getColors() == null) {
            throw new IllegalArgumentException("Missing menu theme colors");
        }

        Map<String, Color> colors = new LinkedHashMap<>(DEFAULT.colors);

        // A color the client does not know, or a broken one, is skipped and logged: one key out of step with the
        // client must not throw the whole theme away.
        for (Map.Entry<String, String> entry : payload.getColors().entrySet()) {
            String name = entry.getKey();
            String value = entry.getValue();

            if (!colors.containsKey(name)) {
                LoggerUtils.error("Unknown menu theme color: " + name);
                continue;
            }

            if (value == null || !HEX_COLOR.matcher(value).matches()) {
                LoggerUtils.error("Invalid menu theme color: " + name);
                continue;
            }

            colors.put(name, new Color(value));
        }

        return new MenuThemePalette(colors);
    }

    Color color(String name) {
        Color color = colors.get(name);

        if (color == null) {
            throw new IllegalArgumentException("Unknown menu theme color: " + name);
        }

        return color;
    }

    ButtonColor button(ButtonRole role) {
        return buttons.get(role);
    }

    /** The themed version of a red or green button, or null for any other color. */
    ButtonColor accent(ButtonColor source) {
        return accents.get(source);
    }

    private ButtonColor createButton(String prefix) {
        return new ButtonColor(
                color(prefix + "Default"),
                color(prefix + "Hover"),
                color(prefix + "Active"),
                color("buttonDisabled")
        );
    }

    private static Map<String, Color> defaultColors() {
        Map<String, Color> colors = new LinkedHashMap<>();

        colors.put("panel", new Color("#17212D"));
        colors.put("card", new Color("#202D3C"));
        colors.put("border", new Color("#3C5C73"));
        colors.put("title", new Color("#A9DDF2"));
        colors.put("muted", new Color("#93AABD"));

        colors.put("scrollTrack", new Color("#142231"));
        colors.put("scrollHandle", new Color("#507B94"));

        colors.put("primaryDefault", new Color("#2B607C"));
        colors.put("primaryHover", new Color("#367892"));
        colors.put("primaryActive", new Color("#234F69"));

        colors.put("neutralDefault", new Color("#263443"));
        colors.put("neutralHover", new Color("#344A5D"));
        colors.put("neutralActive", new Color("#20303E"));

        // One look for every button that cannot be pressed: muted, without the color of an action, yet lighter than the
        // panel and the card so it does not sink into them.
        colors.put("buttonDisabled", new Color("#2E3B48"));

        colors.put("selectionOutline", new Color("#A9DDF2"));

        colors.put("itemSelected", Palette.GREEN_62);
        colors.put("itemSelectedOutline", Palette.getOutlineColor(Palette.GREEN_62));

        colors.put("catStatPanel", new Color("#42271E"));
        colors.put("catStatBorder", new Color("#956139"));
        colors.put("patronShadow", new Color("#080C12"));
        colors.put("patronPanel", new Color("#17202B"));
        colors.put("patronBorder", new Color("#344152"));
        colors.put("patronDetails", new Color("#1D2936"));
        colors.put("patronSlot", new Color("#202B39"));
        colors.put("santaBorder", new Color("#497A94"));
        colors.put("santaChancePanel", new Color("#142435"));
        colors.put("santaChanceBorder", new Color("#304C63"));
        colors.put("santaFocused", new Color("#284A60"));
        colors.put("santaNormal", new Color("#1C2D40"));
        colors.put("santaFocusedBorder", new Color("#B1EBFF"));
        colors.put("santaNormalBorder", new Color("#426079"));
        colors.put("santaSelected", new Color("#31566D"));

        return colors;
    }
}
