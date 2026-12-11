package dev.jhonnik.newyear.ui;

import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.NewYearSound;
import dev.jhonnik.newyear.ui.MenuThemePalette.ButtonRole;
import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.header.Footer;
import dev.matswuuu.simulator.element.header.Header;
import dev.matswuuu.simulator.element.menu.AbstractCanvasMenu;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.quest.QuestMenu;
import dev.matswuuu.simulator.quest.QuestTooltip;
import dev.xdark.clientapi.event.render.RenderTickPre;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.AbstractButton;
import gg.cristalix.enginex.element.carved.AbstractCarvedRectangle;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.scrollview.type.HorizontalScrollView;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.element.selector.DropDownList;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.element.selector.tabs.Tabs;
import gg.cristalix.enginex.element.selector.tabs.TabsElement;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.event.input.MouseClickEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.sound.SoundPlayer;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;

public final class NewYearMenuTheme implements Bean {

    public static final Color CAT_STAT_PANEL = MenuThemePalette.DEFAULT.color("catStatPanel");
    public static final Color CAT_STAT_BORDER = MenuThemePalette.DEFAULT.color("catStatBorder");
    public static final Color PATRON_SHADOW = MenuThemePalette.DEFAULT.color("patronShadow");
    public static final Color PATRON_PANEL = MenuThemePalette.DEFAULT.color("patronPanel");
    public static final Color PATRON_BORDER = MenuThemePalette.DEFAULT.color("patronBorder");
    public static final Color PATRON_DETAILS = MenuThemePalette.DEFAULT.color("patronDetails");
    public static final Color PATRON_SLOT = MenuThemePalette.DEFAULT.color("patronSlot");
    public static final Color SANTA_BORDER = MenuThemePalette.DEFAULT.color("santaBorder");
    public static final Color SANTA_CHANCE_PANEL = MenuThemePalette.DEFAULT.color("santaChancePanel");
    public static final Color SANTA_CHANCE_BORDER = MenuThemePalette.DEFAULT.color("santaChanceBorder");
    public static final Color SANTA_FOCUSED = MenuThemePalette.DEFAULT.color("santaFocused");
    public static final Color SANTA_NORMAL = MenuThemePalette.DEFAULT.color("santaNormal");
    public static final Color SANTA_FOCUSED_BORDER = MenuThemePalette.DEFAULT.color("santaFocusedBorder");
    public static final Color SANTA_NORMAL_BORDER = MenuThemePalette.DEFAULT.color("santaNormalBorder");
    public static final Color SANTA_SELECTED = MenuThemePalette.DEFAULT.color("santaSelected");

    public static final Color PANEL = MenuThemePalette.DEFAULT.color("panel");
    public static final Color CARD = MenuThemePalette.DEFAULT.color("card");
    public static final Color BORDER = MenuThemePalette.DEFAULT.color("border");
    public static final Color TITLE = MenuThemePalette.DEFAULT.color("title");
    public static final Color MUTED = MenuThemePalette.DEFAULT.color("muted");
    public static final Color SCROLL_TRACK = MenuThemePalette.DEFAULT.color("scrollTrack");
    public static final Color SCROLL_HANDLE = MenuThemePalette.DEFAULT.color("scrollHandle");

    public static final ButtonColor PRIMARY = MenuThemePalette.DEFAULT.button(ButtonRole.PRIMARY);
    public static final ButtonColor NEUTRAL = MenuThemePalette.DEFAULT.button(ButtonRole.NEUTRAL);
    public static final ButtonColor SELECTABLE = MenuThemePalette.DEFAULT.button(ButtonRole.SELECTABLE);
    public static final ButtonColor ITEM = MenuThemePalette.DEFAULT.button(ButtonRole.ITEM);

    private static final String[] COLOR_TOKENS = {
            "panel",
            "card",
            "border",
            "title",
            "muted",
            "scrollTrack",
            "scrollHandle",
            "primaryDefault",
            "catStatPanel",
            "catStatBorder",
            "patronShadow",
            "patronPanel",
            "patronBorder",
            "patronDetails",
            "patronSlot",
            "santaBorder",
            "santaChancePanel",
            "santaChanceBorder",
            "santaFocused",
            "santaNormal",
            "santaFocusedBorder",
            "santaNormalBorder",
            "santaSelected"
    };

    private static final Color[] NEUTRAL_COLORS = {
            Palette.GRAY_DARK_62,
            Palette.GRAY_MIDDLE_62,
            Palette.GRAY_62,
            Palette.GREY_DARK,
            Palette.GREY_MIDDLE,
            Palette.GRAY,
            Palette.GRAY_28,
            Palette.BLACK_62,
            Palette.BLACK_28,
            Palette.GRAY_DARK_86
    };

    private final Set<AbstractElement<?>> configuredRoots =
            Collections.newSetFromMap(new WeakHashMap<AbstractElement<?>, Boolean>());

    private final Set<AbstractElement<?>> watchedRoots =
            Collections.newSetFromMap(new WeakHashMap<AbstractElement<?>, Boolean>());

    private final Map<AbstractElement<?>, ElementColors> colorBindings = new WeakHashMap<>();

    private final Map<AbstractButton<?>, ButtonBinding> buttonBindings = new WeakHashMap<>();
    private final Set<AbstractButton<?>> soundButtons =
            Collections.newSetFromMap(new WeakHashMap<AbstractButton<?>, Boolean>());
    private final Set<AbstractElement<?>> soundSelectors =
            Collections.newSetFromMap(new WeakHashMap<AbstractElement<?>, Boolean>());

    private MenuThemePalette palette = MenuThemePalette.DEFAULT;

    private boolean active;
    private boolean registered;

    @Override
    public void init() {
        active = true;

        if (registered) {
            return;
        }

        registered = true;

        MessageService.registerListener(
                MenuThemePayload.class,
                MenuThemePayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> {
                    if (!active) {
                        return;
                    }

                    try {
                        palette = MenuThemePalette.from(payload);
                    } catch (IllegalArgumentException exception) {
                        LoggerUtils.error(
                                "Invalid menu theme configuration",
                                exception
                        );
                    }
                })
        );

        Enginex.registerEvent(
                RenderTickPre.class,
                event -> applyCurrentMenu()
        );
    }

    private void applyCurrentMenu() {
        if (!active) {
            return;
        }

        AbstractElement<?> screen = Enginex.getCurrentScreen();

        if (!(screen instanceof AbstractCanvasMenu)) {
            return;
        }

        AbstractCanvasMenu<?> menu = (AbstractCanvasMenu<?>) screen;

        configureTooltips(menu);
        watchRoot(menu.getRootElement());

        // The quest tooltip of the core lives over the menu, outside its tree, so it takes the theme on its own.
        if (menu instanceof QuestMenu) {
            watchRoot(QuestTooltip.INSTANCE.getElement());
        }

        AbstractElement<?> modal = Enginex.getContextManager().getCurrentModal();

        if (modal != null) {
            configureTooltips(modal);
            watchRoot(modal);
        }
    }

    public void watchRoot(AbstractElement<?> root) {
        if (root == null || !watchedRoots.add(root)) {
            return;
        }

        root.registerEvent(PreRenderEvent.class, event -> {
            if (active) {
                visit(root, 0);
            }
        });
    }

    private void configureTooltips(AbstractElement<?> root) {
        if (configuredRoots.add(root)) {
            NewYearTooltips.apply(root, NewYearTooltips.Style.CHRISTMAS_2);
        }
    }

    private void visit(AbstractElement<?> element, int surfaceDepth) {
        if (element == null || element instanceof Image) {
            return;
        }

        if (element instanceof AbstractButton) {
            AbstractButton<?> button = (AbstractButton<?>) element;
            button.setPlaySound(false);
            if (soundButtons.add(button)) {
                boolean playForInactive = button.isPlaySoundForInactive();
                button.setPlaySoundForInactive(false);
                button.registerEvent(MouseClickEvent.class, event -> {
                    if (active && (button.isActive() || playForInactive)) {
                        SoundPlayer.play(NewYearSound.UI_CLICK, 0.6f, 1.0f);
                    }
                });
            }
        }

        if (element instanceof Tabs) {
            configureTabSounds((Tabs) element);
        } else if (element instanceof Switcher) {
            configureSwitcherSounds((Switcher) element);
        }

        if (element instanceof HasRarityElement) {
            applyButton((HasRarityElement) element);
            return;
        }

        int childSurfaceDepth = surfaceDepth;

        if (element instanceof Header) {
            styleHeader((Header) element);
            childSurfaceDepth++;

        } else if (element instanceof Footer) {
            styleFooter((Footer) element);
            childSurfaceDepth++;

        } else if (element instanceof AbstractButton) {
            applyButton((AbstractButton<?>) element);
            childSurfaceDepth++;

        } else if (element instanceof TitleElement) {
            styleTitle((TitleElement) element);

        } else if (element instanceof ProgressBar) {
            ProgressBar progress = (ProgressBar) element;

            if (styleSurface(progress, false)) {
                childSurfaceDepth++;
            }

            if (sameRgb(progress.getBar().getColor(), Palette.BLUE)) {
                bindFill(progress.getBar(), "primaryDefault", 1);
            }

            applyColors(progress.getBar());

        } else if (element instanceof DropDownList) {
            // The list is blue out of the box; it takes the look of the neutral buttons, with the border of a panel.
            DropDownList list = (DropDownList) element;
            list.setColor(palette.color("neutralDefault"));
            list.setOutlineColor(palette.color("border"));
            childSurfaceDepth++;

        } else if (element instanceof Switcher) {
            Switcher switcher = (Switcher) element;

            bindFill(switcher, "card", 1);
            bindOutline(switcher, "border", 1);

            applyColors(switcher);
            switcher.setSelectedColor(palette.color("primaryDefault"));

            childSurfaceDepth++;
        } else if (element instanceof AbstractCarvedRectangle) {
            if (styleSurface((AbstractCarvedRectangle<?>) element, surfaceDepth == 0)) {
                childSurfaceDepth++;
            }

        } else if (element instanceof Rectangle) {
            styleRectangle((Rectangle) element, surfaceDepth == 0);
        }

        styleScroll(element);

        if (!(element instanceof AbstractButton)) {
            applyColors(element);
        }

        for (AbstractElement<?> child : element.getChildren()) {
            visit(child, childSurfaceDepth);
        }
    }

    private void configureTabSounds(Tabs tabs) {
        for (int index = 0; ; index++) {
            TabsElement tab = tabs.getElement(index);
            if (tab == null) {
                break;
            }
            if (soundSelectors.add(tab)) {
                Text text = tab.getTextElement();
                text.clearEventListeners(MouseLeftClickEvent.class);
                text.registerEvent(MouseLeftClickEvent.class, event -> {
                    if (tab.isAcitve() && tabs.getSelected() != tab) {
                        SoundPlayer.play(NewYearSound.UI_CLICK, 0.6f, 1.0f);
                        tabs.setSelected(tab);
                    }
                });
            }
        }
    }

    private void configureSwitcherSounds(Switcher switcher) {
        for (Switcher.SwitcherElement option : switcher.getSwitcherElements()) {
            if (soundSelectors.add(option)) {
                option.clearEventListeners(MouseLeftClickEvent.class);
                option.registerEvent(MouseLeftClickEvent.class, event -> {
                    if (option.isActive() && switcher.indexOfChild(option) != switcher.getSelected()) {
                        SoundPlayer.play(NewYearSound.UI_CLICK, 0.6f, 1.0f);
                        switcher.setSelected(option, true);
                    }
                });
            }
        }
    }

    private void styleHeader(Header header) {
        CarvedRectangle background = header.getBackgroundCarved();

        bindFill(background, "panel", 1);
        bindOutline(background, "border", 1);

        Text title = null;
        double rightEdge = background.getSizeX() - 14;
        for (AbstractElement<?> child : background.getChildren()) {
            if (child instanceof Text) {
                Text text = (Text) child;
                if (!Font.MINECRAFT_FIVE.equals(text.getFont())) {
                    text.setFont(Font.MINECRAFT_FIVE);
                }
                bindFill(text, "title", 1);
                if (title == null && text.getAlign().getX() == 0) {
                    title = text;
                    continue;
                }
                text.setScale(1.1);
            }
            if (child.isEnabled() && child.getAlign().getX() == 1) {
                double leftEdge = background.getSizeX() + child.getPosX()
                        - child.getSizeX() * child.getScale().getX() * child.getOrigin().getX();
                rightEdge = Math.min(rightEdge, leftEdge - 14);
            }
        }

        if (title != null && title.getSizeX() > 0 && background.getSizeX() > 0) {
            double availableWidth = Math.max(0, rightEdge - title.getPosX());
            title.setScale(Math.min(1.1, availableWidth / title.getSizeX()));
        }
    }

    private void styleFooter(Footer footer) {
        bindFill(footer, "panel", 1);
        bindOutline(footer, "border", 1);

        if (footer.getTextLayout().getChildCount() <= 1) {
            footer.getTextLayout().setSpacing(0);
        }
    }

    private void styleTitle(TitleElement title) {
        Text text = title.getText();

        if (sameRgb(text.getColor(), Palette.WHITE) || isNeutral(text.getColor())) {
            bindFill(text, "title", 1);
        }

        if (!Font.MINECRAFT_FIVE.equals(text.getFont())) {
            text.setFont(Font.MINECRAFT_FIVE);
        }
    }

    private boolean styleSurface(AbstractCarvedRectangle<?> surface, boolean primary) {
        ColorBinding existing = currentFillBinding(surface);

        if (existing != null) {
            return "panel".equals(existing.role) || "card".equals(existing.role);
        }

        Color original = surface.getColor();
        Color outline = surface.getOutlineColor();

        if (original == null || original.getAlpha() == 0) {
            if (isNeutral(outline) || sameRgb(outline, Palette.getOutlineColor(AbstractMenu.BACKGROUND_COLOR))) {
                bindOutline(surface, "border", 1);
            }

            return false;
        }

        if (sameRgb(original, PANEL) || sameRgb(original, CARD)) {
            return true;
        }

        if (isImageShade(original) || !isNeutral(original)) {
            return false;
        }

        boolean neutralOutline = outline == null || isNeutral(outline) || sameRgb(outline, Palette.getOutlineColor(original));

        bindFill(surface, primary ? "panel" : "card", 1);

        if (neutralOutline) {
            bindOutline(surface, "border", 1);
        }

        return true;
    }

    private void styleRectangle(Rectangle rectangle, boolean primary) {
        if (currentFillBinding(rectangle) != null) {
            return;
        }

        Color original = rectangle.getColor();

        if (!isNeutral(original) || isImageShade(original)) {
            return;
        }

        boolean thinLine = rectangle.getSizeX() <= 2 || rectangle.getSizeY() <= 2;

        String role = thinLine ? "border" : primary ? "panel" : "card";

        bindFill(rectangle, role, original.getAlpha());
    }

    private void styleScroll(AbstractElement<?> element) {
        if (element instanceof LazyVerticalScrollView) {
            LazyVerticalScrollView<?> scroll = (LazyVerticalScrollView<?>) element;

            styleScrollParts(scroll.getBar(), scroll.getHandle());

        } else if (element instanceof VerticalScrollView) {
            VerticalScrollView<?> scroll = (VerticalScrollView<?>) element;

            styleScrollParts(scroll.getBar(), scroll.getHandle());

        } else if (element instanceof HorizontalScrollView) {
            HorizontalScrollView<?> scroll = (HorizontalScrollView<?>) element;

            styleScrollParts(scroll.getBar(), scroll.getHandle());
        }
    }

    private void styleScrollParts(AbstractElement<?> bar, AbstractElement<?> handle) {
        bindFill(bar, "scrollTrack", 1);
        bindFill(handle, "scrollHandle", 1);

        applyColors(bar);
        applyColors(handle);
    }

    private void bindFill(AbstractElement<?> element, String role, double alpha) {
        ElementColors binding = colorBindings.computeIfAbsent(
                element,
                ignored -> new ElementColors()
        );

        binding.fill = explicitBinding(
                element.getColor(),
                binding.fill,
                role,
                alpha
        );
    }

    private void bindOutline(AbstractCarvedRectangle<?> element, String role, double alpha) {
        ElementColors binding = colorBindings.computeIfAbsent(
                element,
                ignored -> new ElementColors()
        );

        binding.outline = explicitBinding(
                element.getOutlineColor(),
                binding.outline,
                role,
                alpha
        );
    }

    private static ColorBinding explicitBinding(Color current, ColorBinding previous, String role, double alpha) {
        if (previous != null
                && previous.role.equals(role)
                && Double.compare(previous.alpha, alpha) == 0
                && Objects.equals(previous.applied, current)) {
            return previous;
        }

        return new ColorBinding(role, alpha, current);
    }

    private ColorBinding currentFillBinding(AbstractElement<?> element) {
        ElementColors binding = colorBindings.get(element);

        if (binding == null || binding.fill == null) {
            return null;
        }

        return Objects.equals(
                binding.fill.applied,
                element.getColor()
        ) ? binding.fill : null;
    }

    private void applyColors(AbstractElement<?> element) {
        ElementColors existing = colorBindings.get(element);

        ColorBinding fill = inferBinding(
                element.getColor(),
                existing == null ? null : existing.fill
        );

        ColorBinding outline = null;

        if (element instanceof AbstractCarvedRectangle) {
            outline = inferBinding(
                    ((AbstractCarvedRectangle<?>) element).getOutlineColor(),
                    existing == null ? null : existing.outline
            );
        }

        if (fill == null && outline == null) {
            colorBindings.remove(element);
            return;
        }

        ElementColors binding = existing;

        if (binding == null) {
            binding = new ElementColors();
            colorBindings.put(element, binding);
        }

        binding.fill = fill;
        binding.outline = outline;

        if (fill != null) {
            Color color = resolve(fill);

            if (!color.equals(element.getColor())) {
                element.setColor(color);
            }

            fill.applied = color;
        }

        if (outline != null) {
            AbstractCarvedRectangle<?> carved = (AbstractCarvedRectangle<?>) element;

            Color color = resolve(outline);

            if (!color.equals(carved.getOutlineColor())) {
                carved.setOutlineColor(color);
            }

            outline.applied = color;
        }
    }

    private static ColorBinding inferBinding(Color current, ColorBinding previous) {
        if (previous != null && Objects.equals(previous.applied, current)) {
            return previous;
        }

        if (current == null || current.getAlpha() == 0) {
            return null;
        }

        for (String role : COLOR_TOKENS) {
            if (sameRgb(current, MenuThemePalette.DEFAULT.color(role))) {
                return new ColorBinding(role, current.getAlpha(), current);
            }
        }

        return null;
    }

    private Color resolve(ColorBinding binding) {
        if (binding.resolvedFor != palette) {
            Color color = palette.color(binding.role);

            binding.resolved = binding.alpha == 1 ? color : color.setAlpha(color.getAlpha() * binding.alpha);

            binding.resolvedFor = palette;
        }

        return binding.resolved;
    }

    public Color color(String name) {
        return palette.color(name);
    }

    private void applyButton(AbstractButton<?> button) {
        ButtonColor current = button.getButtonColor();
        ButtonBinding previous = buttonBindings.get(button);
        boolean themed = previous != null && current == previous.applied;

        ButtonRole role = themed ? previous.role : findButtonRole(current);
        ButtonColor accent = themed ? previous.accent : role == null ? accentSource(current) : null;

        if (role == null && accent == null) {
            buttonBindings.remove(button);
            return;
        }

        ButtonColor configured = role != null ? palette.button(role) : palette.accent(accent);

        if (current != configured) {
            button.setButtonColor(configured);
        }

        if (previous == null || previous.role != role || previous.accent != accent) {
            previous = new ButtonBinding(role, accent);
            buttonBindings.put(button, previous);
        }

        previous.applied = configured;
    }

    /** The red or green color a button was made with, which the theme gives its dark disabled state. */
    private ButtonColor accentSource(ButtonColor color) {
        return palette.accent(color) == null ? null : color;
    }

    private static ButtonRole findButtonRole(ButtonColor color) {
        if (color == PRIMARY || color == ButtonColor.BLUE) {
            return ButtonRole.PRIMARY;
        }

        if (color == SELECTABLE || color == AbstractMenu.SELECTABLE_BUTTON) {
            return ButtonRole.SELECTABLE;
        }

        if (color == ITEM || color == HasRarityElement.COLOR) {
            return ButtonRole.ITEM;
        }

        if (color == NEUTRAL
                || color == ButtonColor.GRAY
                || color == ButtonColor.GRAY_62
                || color == ButtonColor.GRAY_86
                || color == ButtonColor.GRAY_28) {
            return ButtonRole.NEUTRAL;
        }

        return null;
    }

    private static boolean isImageShade(Color color) {
        return color != null && color.getAlpha() > 0 && color.getAlpha() < 0.5 && sameRgb(color, Palette.BLACK_62);
    }

    private static boolean isNeutral(Color color) {
        if (color == null || color.getAlpha() == 0) {
            return false;
        }

        for (Color candidate : NEUTRAL_COLORS) {
            if (sameRgb(color, candidate)) {
                return true;
            }
        }

        return false;
    }

    private static boolean sameRgb(Color first, Color second) {
        return first != null
                && second != null
                && Double.compare(first.getR(), second.getR()) == 0
                && Double.compare(first.getG(), second.getG()) == 0
                && Double.compare(first.getB(), second.getB()) == 0;
    }

    @Override
    public void destroy() {
        active = false;

        configuredRoots.clear();
        colorBindings.clear();
        buttonBindings.clear();

        palette = MenuThemePalette.DEFAULT;
    }

    private static final class ElementColors {
        private ColorBinding fill;
        private ColorBinding outline;
    }

    private static final class ColorBinding {
        private final String role;
        private final double alpha;

        private Color applied;
        private Color resolved;
        private MenuThemePalette resolvedFor;

        private ColorBinding(String role, double alpha, Color applied) {
            this.role = role;
            this.alpha = alpha;
            this.applied = applied;
        }
    }

    private static final class ButtonBinding {
        private final ButtonRole role;
        private final ButtonColor accent;
        private ButtonColor applied;

        private ButtonBinding(ButtonRole role, ButtonColor accent) {
            this.role = role;
            this.accent = accent;
        }
    }
}
