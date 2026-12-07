package dev.jhonnik.newyear.tooltip;

import gg.cristalix.enginex.util.TextUtil;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.PageIconElement;
import dev.matswuuu.simulator.player.SelectableItemElement;
import dev.matswuuu.simulator.player.hud.ValueElement;
import dev.matswuuu.simulator.lootbox.RewardPreviewElement;
import dev.matswuuu.simulator.lootbox.SlotElement;
import dev.matswuuu.simulator.quest.QuestInfoModal;
import dev.xdark.clientapi.event.render.RenderTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.tick.PostRenderEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.tooltip.custom.data.TooltipData;
import gg.cristalix.enginex.render.tooltip.textured.TexturedTooltip;
import gg.cristalix.enginex.render.tooltip.textured.data.TexturedTooltipData;
import gg.cristalix.enginex.render.tooltip.textured.data.TooltipStyle;

import java.lang.ref.WeakReference;
import java.util.*;
import java.util.function.Supplier;

public final class NewYearTooltips {

    private static final String TEXTURE_PATH = "simulator:textures/tooltip/";

    public enum Style {
        CHRISTMAS_1(
                "christmas_1_background.png",
                "christmas_1_frame.png",
                42, false, 28, 24, 1, 0
        ),
        CHRISTMAS_2(
                "christmas_2_background.png",
                "christmas_2_frame.png",
                8, true, 15, 12, 1, 0
        ),
        CHRISTMAS_3(
                "christmas_3_background.png",
                "christmas_3_frame.png",
                35, true, 24, 24, 1, 0
        );

        private final TooltipStyle value;
        private final String separator;

        Style(
                String background,
                String frame,
                int border,
                boolean stretchInner,
                double paddingX,
                double paddingY,
                int frameCount,
                long frameTimeMs
        ) {
            this.separator = TEXTURE_PATH + background.replace(
                    "_background.png",
                    "_separator.png"
            );
            value = TooltipStyle.builder()
                    .background(TEXTURE_PATH + background)
                    .frame(frame == null ? null : TEXTURE_PATH + frame)
                    .textureSize(100)
                    .border(border)
                    .stretchInner(stretchInner)
                    .frameTextureSize(100)
                    .frameBorder(border)
                    .frameStretchInner(stretchInner)
                    .frameAnimation(frameCount, frameTimeMs)
                    .padding(paddingX, paddingY)
                    .textureScale(2)
                    .build();
        }
    }

    private static final Style DEFAULT_STYLE = Style.CHRISTMAS_2;
    private static final Style ITEM_STYLE = Style.CHRISTMAS_1;
    private static final Style REWARD_STYLE = Style.CHRISTMAS_3;

    private static final Map<AbstractElement<?>, WeakReference<Binding>> BINDINGS = new WeakHashMap<>();

    private static TexturedTooltip renderer;

    private static final String DESCRIPTION_MARKER = "\u0000nye-description";

    private static Image titleSeparator;
    private static Image descriptionSeparator;

    private static Text characteristicsText;
    private static Text descriptionText;

    private static TexturedTooltipData lastRenderedData;

    private static boolean initialized;
    private static boolean rendering;
    private static boolean titleSeparatorVisible;
    private static boolean descriptionSeparatorVisible;

    private static double separatorWidth = -1;
    private static double separatorHeight = -1;

    private static final class Binding {
        private Supplier<TexturedTooltipData> content;
        private boolean chatScreenOnly;
        private boolean replacesCoreItem;
        /**
         * Core builds the tooltip of this element while it renders, so it is read back from the core renderer.
         */
        private boolean coreTooltip;
        private boolean nativeTooltip;
        private TooltipData nativeContent;
        private Style style;
        private Style subtreeStyle;
        private boolean explicit;
        private boolean watchingChildren;
        private final List<AbstractElement<?>> adaptedChildren = new ArrayList<>(0);
        private boolean automaticItem;
        private boolean rewardContext;
        private Style coreTooltipStyle;
    }

    private NewYearTooltips() {
    }

    public static void init() {
        if (initialized) return;
        initialized = true;
        for (Style style : Style.values()) {
            SimulatorTexture.register(style.value.getBackground());
            SimulatorTexture.register(style.separator);

            if (style.value.hasFrame()) {
                SimulatorTexture.register(style.value.getFrame());
            }
        }
        Enginex.getMinecraft().execute(() -> apply(Overlay.get(), Style.CHRISTMAS_2));
        Enginex.registerEvent(RenderTickPre.class, event -> {
            AbstractElement<?> screen = Enginex.getCurrentScreen();
            if (screen != null && binding(screen).subtreeStyle == null) {
                apply(screen, Style.CHRISTMAS_2);
            }
        });
    }

    public static <T extends AbstractElement<?>> T item(T element, GameObject gameObject) {
        return item(element, () -> gameObject);
    }

    public static <T extends AbstractElement<?>> T item(T element, GameObject gameObject, Style style) {
        return item(element, () -> gameObject, style);
    }

    public static <T extends AbstractElement<?>> T item(T element, Supplier<? extends GameObject> supplier) {
        return item(element, supplier, ITEM_STYLE);
    }

    public static <T extends AbstractElement<?>> T item(T element, Supplier<? extends GameObject> supplier, Style style) {
        Objects.requireNonNull(supplier, "supplier");
        Objects.requireNonNull(style, "style");
        return bind(element, () -> {
            GameObject gameObject = supplier.get();
            return gameObject == null ? null : createData(gameObject, style);
        }, false);
    }

    public static <T extends AbstractElement<?>> T itemWithNote(
            T element, Supplier<? extends GameObject> item, Supplier<String> note
    ) {
        return bind(element, () -> createData(item.get(), ITEM_STYLE, note.get()), false);
    }

    public static <T extends AbstractElement<?>> T content(
            T element,
            String title,
            List<String> lines
    ) {
        return bind(element, () -> TexturedTooltipData.builder()
                .title(cleanText(title))
                .lines(cleanLines(lines))
                .autoSkip(220)
                .style(contentStyle(title, REWARD_STYLE).value)
                .build(), false);
    }

    public static <T extends AbstractElement<?>> T content(
            T element,
            String title,
            List<String> lines,
            Style style
    ) {
        Objects.requireNonNull(style, "style");
        TexturedTooltipData data = TexturedTooltipData.builder()
                .title(cleanText(title))
                .lines(cleanLines(lines))
                .autoSkip(220)
                .style(contentStyle(title, style).value)
                .build();

        return bind(element, () -> data, false);
    }

    public static <T extends AbstractElement<?>> T content(T element, Supplier<TooltipData> supplier) {
        Objects.requireNonNull(supplier, "supplier");
        return bind(element, () -> {
            TooltipData data = supplier.get();
            if (data != null && data.isTooltipChatScreenOnly()
                    && !Enginex.getGameSettings().isChatScreenOpened()) return null;
            return nativeData(data, REWARD_STYLE);
        }, false);
    }

    public static <T extends AbstractElement<?>> T content(T element, Supplier<TooltipData> supplier, Style style) {
        return content(element, supplier, style, false);
    }

    public static <T extends AbstractElement<?>> T content(T element, Supplier<TooltipData> supplier, Style style, boolean chatScreenOnly) {
        Objects.requireNonNull(supplier, "supplier");
        Objects.requireNonNull(style, "style");
        return bind(element, () -> {
            TooltipData data = supplier.get();
            if (data != null && data.isTooltipChatScreenOnly()
                    && !Enginex.getGameSettings().isChatScreenOpened()) return null;
            return nativeData(data, style);
        }, chatScreenOnly);
    }

    public static <T extends AbstractElement<?>> T text(T element, String text) {
        return text(element, text, false);
    }

    public static <T extends AbstractElement<?>> T text(T element, String text, boolean chatScreenOnly) {
        return text(element, () -> text, chatScreenOnly);
    }

    public static <T extends AbstractElement<?>> T text(T element, String text, Style style) {
        return text(element, text, style, false);
    }

    public static <T extends AbstractElement<?>> T text(T element, String text, Style style, boolean chatScreenOnly) {
        TexturedTooltipData data = textData(text, style);
        return bind(element, () -> data, chatScreenOnly);
    }

    public static <T extends AbstractElement<?>> T text(T element, Supplier<String> text) {
        return text(element, text, false);
    }

    public static <T extends AbstractElement<?>> T text(T element, Supplier<String> text, Style style) {
        return text(element, text, style, false);
    }

    public static <T extends AbstractElement<?>> T text(T element, Supplier<String> text, boolean chatScreenOnly) {
        Objects.requireNonNull(text, "text");
        return bind(element, () -> textData(text.get(), styleFor(element)), chatScreenOnly);
    }

    public static <T extends AbstractElement<?>> T text(T element, Supplier<String> text, Style style, boolean chatScreenOnly) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(style, "style");
        return bind(element, () -> textData(text.get(), style), chatScreenOnly);
    }

    public static <T extends GameObject> SelectableItemElement<T> item(
            SelectableItemElement<T> element,
            Style style
    ) {
        return item(element, element::getItem, style);
    }

    public static <T extends GameObject> SelectableItemElement<T> item(SelectableItemElement<T> element) {
        return item(element, element::getItem);
    }

    private static Style styleFor(AbstractElement<?> element) {
        if (element instanceof PageIconElement) return Style.CHRISTMAS_2;
        Style style = binding(element).style;
        return style == null ? DEFAULT_STYLE : style;
    }

    private static Style contentStyle(String title, Style style) {
        return style == ITEM_STYLE && (title == null || title.trim().isEmpty()) ? DEFAULT_STYLE : style;
    }

    public static <T extends AbstractElement<?>> T apply(T root, Style style) {
        Objects.requireNonNull(style, "style");
        binding(root).subtreeStyle = style;
        adapt(root, style);
        return root;
    }

    public static void clear(AbstractElement<?> element) {
        bind(element, () -> null, false);
    }

    private static void adapt(AbstractElement<?> element, Style inheritedStyle) {
        adapt(element, inheritedStyle, false);
    }

    private static void adapt(AbstractElement<?> element, Style inheritedStyle, boolean rewardContext) {
        if (element == Tooltip.INSTANCE.getElement() || renderer != null && element == renderer.getElement()) return;
        Binding binding = binding(element);
        binding.rewardContext = rewardContext || element instanceof QuestInfoModal;
        binding.coreTooltipStyle = binding.rewardContext || element instanceof RewardPreviewElement || element instanceof SlotElement
                ? REWARD_STYLE : element instanceof ValueElement ? DEFAULT_STYLE : ITEM_STYLE;
        Style style = binding.subtreeStyle == null ? inheritedStyle : binding.subtreeStyle;
        binding.style = style;
        if (!binding.explicit) {
            if (element instanceof PageIconElement) {
                text(element, ((PageIconElement) element).getDisplayName(), Style.CHRISTMAS_2);
            } else if (element instanceof SelectableItemElement) {
                adaptItem(element, ((SelectableItemElement<?>) element)::getItem);
            } else if (element instanceof HasRarityElement) {
                HasRarityElement rarityElement = (HasRarityElement) element;
                adaptItem(element, () -> rarityElement.getHasRarity() instanceof GameObject
                        ? (GameObject) rarityElement.getHasRarity() : null);
            } else {
                binding.nativeTooltip = true;
            }
        }
        adaptChildren(element, binding);
        watchChildren(element, binding);
    }

    private static void adaptChildren(AbstractElement<?> element, Binding binding) {
        binding.adaptedChildren.clear();
        for (AbstractElement<?> child : element.getChildren()) {
            binding.adaptedChildren.add(child);
            adapt(child, binding.style, binding.rewardContext);
        }
    }

    /**
     * There is no event for an added child, so the element compares its children with the adapted ones when it is
     * drawn. The subtree is walked only when they differ.
     */
    private static void watchChildren(AbstractElement<?> element, Binding binding) {
        if (binding.watchingChildren) return;
        binding.watchingChildren = true;
        element.registerEvent(PreRenderEvent.class, event -> {
            AbstractElement<?> source = event.getElement();
            if (childrenChanged(source, binding)) {
                adaptChildren(source, binding);
            }
        });
    }

    private static boolean childrenChanged(AbstractElement<?> element, Binding binding) {
        if (element.getChildCount() != binding.adaptedChildren.size()) return true;
        for (int i = 0; i < binding.adaptedChildren.size(); i++) {
            if (element.getChild(i) != binding.adaptedChildren.get(i)) return true;
        }
        return false;
    }

    private static void adaptItem(AbstractElement<?> element, Supplier<? extends GameObject> supplier) {
        Binding binding = binding(element);
        if (binding.automaticItem) return;
        item(element, supplier);
        binding.explicit = false;
        binding.automaticItem = true;
    }

    private static <T extends AbstractElement<?>> T bind(
            T element,
            Supplier<TexturedTooltipData> content,
            boolean chatScreenOnly
    ) {
        Binding binding = binding(element);
        binding.explicit = true;
        binding.automaticItem = false;
        binding.replacesCoreItem = element instanceof SelectableItemElement || element instanceof HasRarityElement;
        binding.nativeTooltip = false;
        binding.nativeContent = null;
        binding.content = content;
        binding.chatScreenOnly = chatScreenOnly;
        element.setTooltip((TooltipData) null);
        element.setInteractive(true);
        return element;
    }

    private static Binding binding(AbstractElement<?> element) {
        Objects.requireNonNull(element, "element");
        WeakReference<Binding> reference = BINDINGS.get(element);
        Binding binding = reference == null ? null : reference.get();
        if (binding != null) return binding;

        Binding created = new Binding();
        created.coreTooltip = element.hasEvents(PreRenderEvent.class);
        BINDINGS.put(element, new WeakReference<>(created));
        element.registerEvent(PreRenderEvent.class, event -> {
            AbstractElement<?> source = event.getElement();
            if (created.nativeTooltip) {
                created.nativeContent = source.getTooltip();
            }
            source.setTooltip((TooltipData) null);
        });
        element.registerEvent(PostRenderEvent.class, event -> {
            AbstractElement<?> source = event.getElement();
            try {
                if (!source.isHover()) return;
                TexturedTooltipData core = created.coreTooltip
                        ? coreData(created.coreTooltipStyle == null ? ITEM_STYLE : created.coreTooltipStyle)
                        : null;
                if (created.replacesCoreItem) {
                    Tooltip.INSTANCE.getElement().setEnabled(false);
                }
                boolean chatOnly = created.nativeTooltip
                        ? created.nativeContent != null && created.nativeContent.isTooltipChatScreenOnly()
                        : created.chatScreenOnly;
                if (chatOnly && !Enginex.getGameSettings().isChatScreenOpened()) return;

                TexturedTooltipData data = created.nativeTooltip
                        ? nativeData(created.nativeContent, created.style)
                        : created.content.get();
                if (created.nativeTooltip && data == null) data = core;
                if (data != null && !data.isEmpty()) render(data);
            } finally {
                if (created.nativeTooltip) {
                    if (source.getTooltip() == null) source.setTooltip(created.nativeContent);
                    created.nativeContent = null;
                }
            }
        });
        return created;
    }

    private static TexturedTooltipData coreData(Style style) {
        AbstractElement<?> root = Tooltip.INSTANCE.getElement();
        if (!root.isEnabled() || root.getChildCount() != 2) return null;
        AbstractElement<?> header = root.getChild(0);
        AbstractElement<?> body = root.getChild(1);
        if (header.getChildCount() != 1 || body.getChildCount() != 2) return null;
        if (!(header.getChild(0) instanceof Text) || !(body.getChild(1) instanceof Text)) return null;

        String title = ((Text) header.getChild(0)).getOriginalText();
        List<String> lines = new ArrayList<>();
        AbstractElement<?> characteristics = body.getChild(0);
        for (AbstractElement<?> child : characteristics.getChildren()) {
            if (child instanceof Text) lines.add(((Text) child).getOriginalText());
        }
        Text description = (Text) body.getChild(1);

        String descriptionValue = description.getOriginalText();

        if (description.isEnabled()
                && descriptionValue != null
                && !descriptionValue.trim().isEmpty()) {
            lines.add(DESCRIPTION_MARKER);
            lines.add("§7" + TextUtil.getLocalizedText(descriptionValue));
        }

        root.setEnabled(false);
        return TexturedTooltipData.builder()
                .title(cleanText(title))
                .lines(cleanLines(lines))
                .autoSkip(220)
                .style(contentStyle(title, style).value)
                .build();
    }

    static TexturedTooltipData textData(String text, Style style) {
        Objects.requireNonNull(style, "style");
        if (text == null || text.isEmpty()) return null;
        String[] parts = cleanText(text).split("\\r?\\n", -1);
        boolean hasHeading = parts.length > 1;
        return TexturedTooltipData.builder()
                .title(hasHeading ? parts[0] : "")
                .lines(Arrays.asList(hasHeading ? Arrays.copyOfRange(parts, 1, parts.length) : parts))
                .autoSkip(220)
                .style((style == ITEM_STYLE ? DEFAULT_STYLE : style).value)
                .build();
    }

    static TexturedTooltipData nativeData(TooltipData source, Style style) {
        if (source == null || source.isEmpty()) return null;
        return TexturedTooltipData.builder()
                .title(cleanText(source.getTitle()))
                .titleColor(source.getTitleColor())
                .lines(cleanLines(source.getLines()))
                .autoSkip(source.getAutoSkip())
                .useTextShadow(source.isUseTextShadow())
                .style(contentStyle(source.getTitle(), style).value)
                .build();
    }

    static TexturedTooltipData createData(GameObject gameObject, Style style) {
        return createData(gameObject, style, null);
    }

    private static TexturedTooltipData createData(GameObject gameObject, Style style, String note) {
        if (gameObject == null) return null;
        List<String> lines = new ArrayList<>();

        List<String> extraDescription = gameObject.getExtraDescription();

        if (extraDescription != null) {
            for (String line : extraDescription) {
                if (line != null) {
                    lines.add(line);
                }
            }
        }

        String description = gameObject.getDescription();
        boolean hasDescription = description != null && !description.trim().isEmpty();
        if (hasDescription || note != null) {
            lines.add(DESCRIPTION_MARKER);
            if (hasDescription) {
                lines.add("§7" + TextUtil.getLocalizedText(description));
            }
            if (note != null) {
                lines.add("§7" + TextUtil.getLocalizedText(note));
            }
        }

        String title = gameObject.getDisplayName();
        if (title == null || title.trim().isEmpty()) {
            title = NewYearI18n.TOOLTIP_NEW_YEAR_TOOLTIPS_UNKNOWN_ITEM;
        }

        return TexturedTooltipData.builder()
                .title(cleanText(title))
                .lines(cleanLines(lines))
                .autoSkip(220)
                .style(style.value)
                .build();
    }

    private static String cleanText(String text) {
        if (text == null) {
            return "";
        }

        return TextUtil.getLocalizedText(text).replaceAll("(?im)[.…]+(?=(?:§[0-9a-fk-or])*[ \\t]*$)", "");
    }

    private static List<String> cleanLines(Collection<String> lines) {
        if (lines == null) {
            return Collections.emptyList();
        }

        List<String> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            if (line != null) {
                result.add(DESCRIPTION_MARKER.equals(line) ? line : cleanText(line));
            }
        }
        return result;
    }

    private static void initializeRenderer() {
        if (renderer != null) {
            return;
        }

        renderer = new TexturedTooltip();

        titleSeparator = new Image().setInteractive(false);
        descriptionSeparator = new Image().setInteractive(false);

        characteristicsText = new Text().setLineHeight(24);
        descriptionText = new Text().setLineHeight(24);

        titleSeparator.setEnabled(false);
        descriptionSeparator.setEnabled(false);
        characteristicsText.setEnabled(false);
        descriptionText.setEnabled(false);

        VerticalLayout layout = renderer.getLayout();

        layout.removeChild(renderer.getText());

        layout.addChild(
                titleSeparator,
                characteristicsText,
                descriptionSeparator,
                descriptionText
        );
    }

    private static String findSeparator(TooltipStyle tooltipStyle) {
        for (Style style : Style.values()) {
            if (style.value.equals(tooltipStyle)) {
                return style.separator;
            }
        }

        return null;
    }

    private static void setSectionText(Text target, List<String> lines, TexturedTooltipData data) {
        target.setClientAutoSkip(data.getAutoSkip())
                .setColor(data.getTextColor())
                .setShadow(data.isUseTextShadow())
                .setValue(lines.toArray(new String[0]));

        target.setEnabled(!lines.isEmpty());
    }

    private static void updateContent(TexturedTooltipData data) {
        List<String> characteristics = new ArrayList<>();
        List<String> description = new ArrayList<>();

        boolean readingDescription = false;

        if (data.getLines() != null) {
            for (String line : data.getLines()) {
                if (DESCRIPTION_MARKER.equals(line)) {
                    readingDescription = true;
                    continue;
                }

                if (line == null) {
                    continue;
                }

                if (readingDescription) {
                    description.add(line);
                } else {
                    characteristics.add(line);
                }
            }
        }

        setSectionText(characteristicsText, characteristics, data);
        setSectionText(descriptionText, description, data);

        String separator = findSeparator(data.getStyle());

        titleSeparatorVisible = separator != null
                && data.hasTitle()
                && (!characteristics.isEmpty() || !description.isEmpty());

        descriptionSeparatorVisible = separator != null && !characteristics.isEmpty() && !description.isEmpty();

        titleSeparator.setEnabled(titleSeparatorVisible);
        descriptionSeparator.setEnabled(descriptionSeparatorVisible);

        if (separator != null) {
            titleSeparator.setTexture(separator);
            descriptionSeparator.setTexture(separator);
        }

        titleSeparator.setSize(new V3());
        descriptionSeparator.setSize(new V3());

        separatorWidth = -1;
        separatorHeight = -1;

        lastRenderedData = data;
    }

    private static boolean updateSeparatorSizes(TexturedTooltipData data) {
        double width = 0;

        if (data.hasTitle()) {
            width = Math.max(width, renderer.getTitleText().getSizeX());
        }

        if (characteristicsText.isEnabled()) {
            width = Math.max(width, characteristicsText.getSizeX());
        }

        if (descriptionText.isEnabled()) {
            width = Math.max(width, descriptionText.getSizeX());
        }

        double height = 3 * data.getStyle().getTextureScale();

        if (Double.compare(separatorWidth, width) == 0 && Double.compare(separatorHeight, height) == 0) {
            return false;
        }

        separatorWidth = width;
        separatorHeight = height;

        if (titleSeparatorVisible) {
            titleSeparator.setSize(new V3(width, height));
        }

        if (descriptionSeparatorVisible) {
            descriptionSeparator.setSize(new V3(width, height));
        }

        return true;
    }

    private static void render(TexturedTooltipData data) {
        if (rendering) return;
        rendering = true;
        try {
            renderTooltip(data);
        } finally {
            rendering = false;
        }
    }

    private static void renderTooltip(TexturedTooltipData data) {
        initializeRenderer();

        if (data.getStyle() == null || data.isEmpty()) {
            renderer.getElement().setEnabled(false);
            return;
        }

        if (!data.equals(lastRenderedData)) {
            updateContent(data);
        }

        renderer.render(data);

        if (updateSeparatorSizes(data)) {
            renderer.render(data);
        }
    }
}
