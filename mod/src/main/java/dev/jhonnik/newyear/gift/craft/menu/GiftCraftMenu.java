package dev.jhonnik.newyear.gift.craft.menu;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.gift.craft.*;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.MenuManager;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.rare.Rarity;
import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.input.MouseClickEvent;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.sound.SoundPlayer;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

import java.util.*;

public final class GiftCraftMenu extends AbstractMenu {

    private static final double DESIGN_WIDTH = 1024;
    private static final double DESIGN_HEIGHT = 556;

    private static final double PANEL_WIDTH = 238;
    private static final double PANEL_HEIGHT = 394;
    private static final double PANEL_Y = 70;
    private static final double LEFT_X = 24;
    private static final double RIGHT_X = DESIGN_WIDTH - LEFT_X - PANEL_WIDTH;
    private static final double INSET = 14;
    private static final double CONTENT_WIDTH = PANEL_WIDTH - INSET * 2;
    private static final double SCROLL_WIDTH = CONTENT_WIDTH - 14;

    private static final double LIST_HEIGHT = 164;
    private static final double SELECTED_HEIGHT = 64;
    private static final int WRAPPING_FRAME_SIZE = 372;

    private static final double TITLE_SCALE = 0.76;
    private static final double BODY_SCALE = 0.68;
    private static final double CARD_SCALE = 0.68;
    private static final double META_SCALE = 0.60;
    private static final double BUTTON_SCALE = 0.76;

    private static final String[] WRAPPING_STEPS = {
            "Сложить верхнюю сторону",
            "Сложить нижнюю сторону",
            "Сложить левую сторону",
            "Сложить правую сторону",
            "Перевязать подарок лентой"
    };

    private static final int[][] FROM = {
            {512, 190},
            {512, 420},
            {360, 306},
            {664, 306},
            {474, 254}
    };

    private static final int[][] TO = {
            {512, 318},
            {512, 300},
            {514, 306},
            {514, 306},
            {550, 362}
    };

    private final Container viewport = new Container();

    private final Container ui = new Container().setSize(new V3(DESIGN_WIDTH, DESIGN_HEIGHT));

    private final TitleElement leftTitle = getTitleElement("Выберите бумагу", CONTENT_WIDTH);
    private final TitleElement selectedTitle = getTitleElement("Выбрано", CONTENT_WIDTH);
    private final TitleElement rightTitle = getTitleElement("Создание подарка", CONTENT_WIDTH);

    private final Text instructionText =
            fit(
                    new Text()
                            .setColor(MinecraftColor.MINECRAFT_7)
                            .setLineHeight(16),
                    BODY_SCALE,
                    CONTENT_WIDTH
            );

    private final VerticalScrollView<VerticalLayout> paperScroll =
            new VerticalScrollView<VerticalLayout>(VerticalLayout.class)
                    .setSize(new V3(SCROLL_WIDTH, LIST_HEIGHT));

    private final VerticalScrollView<VerticalLayout> toyScroll =
            new VerticalScrollView<VerticalLayout>(VerticalLayout.class)
                    .setSize(new V3(SCROLL_WIDTH, LIST_HEIGHT));

    private final VerticalScrollView<VerticalLayout> wrappingScroll =
            new VerticalScrollView<VerticalLayout>(VerticalLayout.class)
                    .setSize(new V3(SCROLL_WIDTH, LIST_HEIGHT));

    private final Wrapper paperWrapper = new Wrapper(paperScroll);
    private final Wrapper toyWrapper = new Wrapper(toyScroll);
    private final Wrapper wrappingWrapper = new Wrapper(wrappingScroll);

    private final Container listSlot = new Container().setSize(new V3(CONTENT_WIDTH, LIST_HEIGHT));

    private final VerticalScrollView<VerticalLayout> selectedScroll =
            new VerticalScrollView<VerticalLayout>(VerticalLayout.class)
                    .setSize(new V3(SCROLL_WIDTH, SELECTED_HEIGHT));

    private final Wrapper selectedWrapper = new Wrapper(selectedScroll);

    private final VerticalLayout progressLayout = new VerticalLayout().setSpacing(12);

    private final Container progressBox = new Container().setSize(new V3(CONTENT_WIDTH, 224));

    private final Text storageText = fit(new Text().setColor(Palette.WHITE), BODY_SCALE, CONTENT_WIDTH);
    private final Text resultText =
            fit(
                    new Text()
                            .setColor(Palette.WHITE)
                            .setLineHeight(16),
                    BODY_SCALE,
                    CONTENT_WIDTH
            );

    private final Button backButton = new Button("Назад")
            .setSize(new V3(PANEL_WIDTH - 28, 30))
            .setButtonColor(ButtonColor.GRAY)
            .setPos(new V3(LEFT_X + INSET, 479));
    private final Button actionButton = new Button("Продолжить")
            .setSize(new V3(PANEL_WIDTH - 28, 30))
            .setButtonColor(ButtonColor.BLUE)
            .setPos(new V3(RIGHT_X + INSET, 479));
    private final Button tableDropZone = new Button()
            .setSize(new V3(438, 300))
            .setPos(new V3(293, 192))
            .setButtonColor(ButtonColor.GRAY_62)
            .setAlpha(0);

    private final Container wrappingLayer = new Container().setSize(new V3(DESIGN_WIDTH, DESIGN_HEIGHT));

    private final CompoundDisplay toyOnTable = new CompoundDisplay()
            .setSize(new V3(76, 76))
            .setPos(new V3(474, 273));

    private final CompoundDisplay dragPreview = new CompoundDisplay().setSize(new V3(46, 46));

    private final Button fromPoint = pointButton("\uE403");
    private final Button toPoint = pointButton("+");

    private final Rectangle[] dragLine = new Rectangle[24];

    private final Map<Rarity, Image> wrappingFrames = new EnumMap<>(Rarity.class);
    private final Map<Rarity, String> wrappingFramePaths = new EnumMap<>(Rarity.class);

    private Image background = new Image().setOriginAndAlign(Relative.CENTER);

    private GiftCraftMenuPayload payload;
    private DragKind dragKind = DragKind.NONE;

    private String draggedPaperName;
    private UUID draggedToyId;
    private String loadedBackgroundPath;

    private boolean requestPending;
    private boolean finished;
    private boolean cancelSent;

    private int viewportWidth = -1;
    private int viewportHeight = -1;
    private double uiScale = 1;

    public GiftCraftMenu() {
        enableStack = false;

        getRootElement().setSpacing(0);
        setSpacingX(0);
        setSpacingY(0);

        viewport.setOriginAndAlign(Relative.CENTER);
        ui.setOriginAndAlign(Relative.CENTER);
        background.setPos(new V3(0, 0, -1));

        configureScroll(paperScroll);
        configureScroll(toyScroll);
        configureScroll(wrappingScroll);
        configureScroll(selectedScroll);

        leftTitle.getText().setScale(TITLE_SCALE);
        selectedTitle.getText().setScale(TITLE_SCALE);
        rightTitle.getText().setScale(TITLE_SCALE);

        backButton.getTextElement().setScale(BUTTON_SCALE);
        actionButton.getTextElement().setScale(BUTTON_SCALE);
        fromPoint.getTextElement().setScale(BUTTON_SCALE);
        toPoint.getTextElement().setScale(BUTTON_SCALE);

        listSlot.addChild(
                paperWrapper,
                toyWrapper,
                wrappingWrapper
        );

        Container instructionBox = new Container()
                .setSize(new V3(CONTENT_WIDTH, 44))
                .addChild(instructionText);

        Container resultBox = new Container()
                .setSize(new V3(CONTENT_WIDTH, 36))
                .addChild(resultText);

        progressBox.addChild(progressLayout);

        VerticalLayout leftContent = new VerticalLayout()
                .setSpacing(8)
                .setPos(new V3(INSET, INSET))
                .addChild(
                        leftTitle,
                        instructionBox,
                        listSlot,
                        separator(),
                        selectedTitle,
                        selectedWrapper
                );

        VerticalLayout rightContent = new VerticalLayout()
                .setSpacing(10)
                .setPos(new V3(INSET, INSET))
                .addChild(
                        rightTitle,
                        progressBox,
                        separator(),
                        storageText,
                        resultBox
                );

        ui.addChild(
                panel(LEFT_X).addChild(leftContent),
                panel(RIGHT_X).addChild(rightContent),
                backButton,
                actionButton,
                tableDropZone,
                wrappingLayer,
                toyOnTable,
                fromPoint,
                toPoint,
                dragPreview
        );

        for (int i = 0; i < dragLine.length; i++) {
            dragLine[i] = new Rectangle()
                    .setSize(new V3(4, 4))
                    .setColor(Palette.BLUE_LIGHT.alpha(0.95))
                    .setEnabled(false);
            ui.addChild(dragLine[i]);
        }

        viewport.addChild(background, ui);
        getRootElement().addChild(viewport);

        backButton.registerEvent(
                ButtonLeftActionEvent.class,
                event -> submitBack()
        );

        actionButton.registerEvent(
                ButtonLeftActionEvent.class,
                event -> submitMainAction()
        );

        fromPoint.registerEvent(
                MouseClickEvent.class,
                event -> {
                    if (event.getMouse() == 0
                            && payload != null
                            && payload.getStage()
                            == GiftCraftStage.WRAPPING
                            && !requestPending
                            && !finished) {
                        dragKind = DragKind.WRAPPING;
                    }
                }
        );

        registerEvent(
                PreTickEvent.class,
                event -> {
                    resizeToViewport();
                    updateDragVisuals();
                    pollDrag();
                }
        );

        resizeToViewport();
    }

    private static Text fit(Text text, double scale, double availableWidth) {
        double textWidth = Math.max(1, Math.floor((availableWidth - 4) / (2 * scale)));
        return text.setScale(scale).setClientAutoSkip(textWidth);
    }

    private static CarvedRectangle panel(double x) {
        return new CarvedRectangle().setSize(new V3(PANEL_WIDTH, PANEL_HEIGHT)).setPos(new V3(x, PANEL_Y)).setCarveSize(2).setColor(BACKGROUND_COLOR.alpha(0.88)).setOutlineColor(Palette.getOutlineColor(BACKGROUND_COLOR));
    }

    private static Rectangle separator() {
        return new Rectangle().setSize(new V3(CONTENT_WIDTH, 2)).setColor(Palette.GRAY_28);
    }

    private static Button pointButton(String label) {
        return new Button(label).setSize(new V3(26, 26)).setButtonColor(ButtonColor.BLUE);
    }

    private static void configureScroll(VerticalScrollView<VerticalLayout> scroll) {
        scroll.getLayout().setSpacing(7);
        scroll.getBar().setColor(Palette.GREY_DARK_62);
        scroll.getHandle().setColor(Palette.GREY_62);
    }

    private static Color rarityColor(Rarity rarity) {
        Color color = rarity == null ? null : HasRarityElement.fromRarity(rarity);
        return color == null ? MinecraftColor.MINECRAFT_7 : color;
    }

    private static String instructionFor(GiftCraftStage stage) {
        switch (stage) {
            case PAPER:
                return "Зажмите \uE3FE и перенесите бумагу на стол";
            case TOY:
                return "Зажмите \uE3FE и перенесите игрушку на стол";
            case READY:
                return "Упаковка завершена";
            default:
                return "Тяните выделенную точку к отметке на столе";
        }
    }

    private static CarvedRectangle createCard(Color outline) {
        return new CarvedRectangle().setSize(new V3(SCROLL_WIDTH - 2, 64)).setCarveSize(2).setColor(Palette.GRAY_28.alpha(0.9)).setOutlineColor(outline);
    }

    private static VerticalLayout cardLabels(CarvedRectangle card, String name, String details, Color nameColor) {
        double availableWidth = SCROLL_WIDTH - 58;
        Text nameText = fit(new Text(name).setColor(nameColor).setLineHeight(16), CARD_SCALE, availableWidth);
        Text detailsText = fit(new Text(details).setColor(MinecraftColor.MINECRAFT_7).setLineHeight(15), META_SCALE, availableWidth);
        VerticalLayout labels = new VerticalLayout().setSpacing(4).setPos(new V3(49, 8)).addChild(nameText, detailsText);
        card.setSizeY(Math.max(64, labels.getSizeY() + 16));
        return labels;
    }

    private static Text emptyText(String value) {
        return fit(new Text(value).setColor(MinecraftColor.MINECRAFT_7).setLineHeight(16), BODY_SCALE, SCROLL_WIDTH - 6);
    }

    public void setPayload(GiftCraftMenuPayload next) {
        if (next == null) {
            return;
        }

        GiftCraftMenuPayload previous = payload;

        boolean newSession = payload == null || payload.getSessionId() == null || !payload.getSessionId().equals(next.getSessionId());
        if (newSession) {
            finished = false;
            cancelSent = false;
        } else {
            if (previous.getSelectedPaper() == null && next.getSelectedPaper() != null) {
                SoundPlayer.play(
                        ResourceLocation.of("minecraft", "sounds/nye/paper.ogg"),
                        1.0f
                );
            }

            if (previous.getSelectedToy() == null && next.getSelectedToy() != null) {
                SoundPlayer.play(
                        ResourceLocation.of("minecraft", "sounds/nye/toy.ogg"),
                        1.0f
                );
            }
        }

        payload = next;
        requestPending = false;
        dragKind = DragKind.NONE;
        draggedPaperName = null;
        draggedToyId = null;

        dragPreview.setEnabled(false);
        hideDragLine();
        loadBackground();
        renderPayload();
    }

    public void finish(GiftCraftFinishedPayload result) {
        if (result == null || result.getGift() == null || finished) {
            return;
        }

        SoundPlayer.play(
                ResourceLocation.of("minecraft", "sounds/nye/success.ogg"),
                1.0f
        );

        finished = true;
        requestPending = false;
        dragKind = DragKind.NONE;
        dragPreview.setEnabled(false);
        hideDragLine();
        close();
    }

    private void loadBackground() {
        String path = payload.getAssetBaseUrl();
        if (path == null || path.trim().isEmpty() || path.equals(loadedBackgroundPath)) {
            return;
        }
        ResourceLocation texture = SimulatorTexture.register(path);
        Image loaded = SimulatorTexture.image(texture).setOriginAndAlign(Relative.CENTER).setPos(new V3(0, 0, -1));
        viewport.removeChild(background);
        viewport.removeChild(ui);
        background = loaded;
        loadedBackgroundPath = path;
        viewport.addChild(background, ui);
        viewportWidth = -1;
        viewportHeight = -1;
        resizeToViewport();
    }

    private void resizeToViewport() {
        int width = Math.max(1, Display.getWidth());
        int height = Math.max(1, Display.getHeight());
        if (width == viewportWidth && height == viewportHeight) {
            return;
        }
        viewportWidth = width;
        viewportHeight = height;
        viewport.setSize(new V3(width, height)).setOriginAndAlign(Relative.CENTER).setPos(new V3(0, 0));
        background.setSize(new V3(width, height)).setOriginAndAlign(Relative.CENTER).setPos(new V3(0, 0, -1));
        uiScale = Math.min(width / DESIGN_WIDTH, height / DESIGN_HEIGHT);
        ui.setScale(new V3(uiScale, uiScale, 1)).setOriginAndAlign(Relative.CENTER).setPos(new V3(0, 0));
    }

    private void renderPayload() {
        if (payload == null || finished) return;

        GiftCraftStage stage = payload.getStage();
        WrappingPaper paper = payload.getSelectedPaper();
        Toy toy = payload.getSelectedToy();

        if (stage == null) return;

        switch (stage) {
            case PAPER:
                leftTitle.setTitle("Выберите бумагу");
                break;
            case TOY:
                leftTitle.setTitle("Выберите игрушку");
                break;
            default:
                leftTitle.setTitle("Этапы упаковки");
                break;
        }

        instructionText.setValue(instructionFor(stage));

        paperScroll.clearChildren();
        toyScroll.clearChildren();
        wrappingScroll.clearChildren();

        paperWrapper.setEnabled(stage == GiftCraftStage.PAPER);
        toyWrapper.setEnabled(stage == GiftCraftStage.TOY);
        wrappingWrapper.setEnabled(stage == GiftCraftStage.WRAPPING || stage == GiftCraftStage.READY);

        if (stage == GiftCraftStage.PAPER) {
            addPapers(payload.getAvailablePapers());
        } else if (stage == GiftCraftStage.TOY) {
            addToys(payload.getAvailableToys());
        } else {
            addWrappingSteps(payload.getCompletedWrappingSteps(), stage == GiftCraftStage.READY);
        }

        updateSelected(paper, toy);
        updateProgress(stage, paper != null, toy != null);

        int storageCapacity = payload.getStorageCapacity();
        int freeStorageSlots = payload.getStorageFreeSlots();

        storageText.setValue("Мест на складе: " + (freeStorageSlots <= 0 ? "§c" : "§a") + freeStorageSlots + " §7/ §f" + storageCapacity);
        resultText.setValue(stage == GiftCraftStage.READY ? "Подарок готов к созданию" : "");

        tableDropZone.setEnabled(!requestPending && ((stage == GiftCraftStage.PAPER && paper == null) || (stage == GiftCraftStage.TOY && toy == null)));

        updateWrappingFrame();

        int step = payload.getCompletedWrappingSteps();
        boolean showToy = toy != null && (stage == GiftCraftStage.TOY || (stage == GiftCraftStage.WRAPPING && step < 2));

        toyOnTable.setEnabled(showToy);
        if (showToy) {
            toyOnTable.reset();
            toyOnTable.apply(toy);
        }

        boolean showPoints = stage == GiftCraftStage.WRAPPING && step >= 0 && step < FROM.length;

        fromPoint.setEnabled(showPoints);
        toPoint.setEnabled(showPoints);

        if (showPoints) {
            fromPoint.setPos(new V3(FROM[step][0], FROM[step][1]));
            toPoint.setPos(new V3(TO[step][0], TO[step][1]));
        }

        actionButton.setText(stage == GiftCraftStage.READY ? "Создать подарок" : "Продолжить");

        boolean canContinue = (stage == GiftCraftStage.PAPER && paper != null)
                || (stage == GiftCraftStage.TOY && toy != null)
                || stage == GiftCraftStage.READY;

        actionButton.setActiveInstant(!requestPending && canContinue);

        boolean canGoBack = (stage == GiftCraftStage.PAPER && paper != null)
                || stage == GiftCraftStage.TOY
                || stage == GiftCraftStage.WRAPPING
                || stage == GiftCraftStage.READY;

        backButton.setActiveInstant(!requestPending && canGoBack);
    }

    private void updateSelected(WrappingPaper paper, Toy toy) {
        selectedScroll.clearChildren();

        boolean hasSelection = paper != null || toy != null;

        selectedTitle.setEnabled(hasSelection);
        selectedWrapper.setEnabled(hasSelection);

        if (paper != null) {
            Text text = fit(
                    new Text("• " + paper.getDisplayName()).setColor(rarityColor(paper.getRarity())).setLineHeight(16),
                    BODY_SCALE,
                    SCROLL_WIDTH - 6
            );
            Tooltip.add(text, () -> Tooltip.update(paper));
            selectedScroll.addChild(text);
        }

        if (toy != null) {
            Text text = fit(
                    new Text("• " + toy.getDisplayName()).setColor(rarityColor(toy.getRarity())).setLineHeight(16),
                    BODY_SCALE,
                    SCROLL_WIDTH - 6
            );
            Tooltip.add(text, () -> Tooltip.update(toy));
            selectedScroll.addChild(text);
        }
    }

    private void updateProgress(GiftCraftStage stage, boolean hasPaper, boolean hasToy) {
        progressLayout.clearChildren();

        String[] labels = { "Бумага добавлена", "Игрушка добавлена", "Упаковка подарка", "Подарок готов" };
        boolean[] done = { hasPaper, hasToy, stage == GiftCraftStage.READY, false };

        int current;
        switch (stage) {
            case PAPER:
                current = hasPaper ? 1 : 0;
                break;
            case TOY:
                current = hasToy ? 2 : 1;
                break;
            case WRAPPING:
                current = 2;
                break;
            default:
                current = 3;
                break;
        }

        for (int i = 0; i < labels.length; i++) {
            boolean currentStep = i == current;

            progressLayout.addChild(fit(
                    new Text(getProgressMarker(done[i], currentStep) + labels[i])
                            .setColor(getProgressColor(done[i], currentStep)),
                    BODY_SCALE,
                    CONTENT_WIDTH
            ));
        }

        if (stage == GiftCraftStage.WRAPPING) {
            int total = Math.max(1, payload.getWrappingStepCount());
            int completed = Math.min(Math.max(0, payload.getCompletedWrappingSteps()), total - 1);

            progressLayout.addChild(fit(
                    new Text("Шаг упаковки: " + (completed + 1) + " / " + total).setColor(MinecraftColor.MINECRAFT_7),
                    META_SCALE,
                    CONTENT_WIDTH
            ));
        }
    }

    private Color getProgressColor(boolean done, boolean current) {
        if (done) {
            return Palette.GREEN_LIGHT;
        }

        if (current) {
            return Palette.BLUE_LIGHT;
        }

        return MinecraftColor.MINECRAFT_7;
    }

    private String getProgressMarker(boolean done, boolean current) {
        if (done) {
            return "\uE3F2 ";
        }
        if (current) {
            return "\uE40D ";
        }

        return "\uE403 ";
    }

    private void addPapers(List<WrappingPaper> papers) {
        if (papers == null || papers.isEmpty()) {
            paperScroll.addChild(emptyText("Нет бумаги подходящего уровня"));
            return;
        }

        for (WrappingPaper paper : papers) {
            String amount = paper.getQuantity() == null ? "0" : paper.getQuantity().getFormatted();
            CarvedRectangle card = createCard(rarityColor(paper.getRarity()));

            CompoundDisplay icon = new CompoundDisplay()
                    .setSize(new V3(34, 34))
                    .setPos(new V3(7, 9))
                    .apply(paper);

            VerticalLayout labels = cardLabels(card, paper.getDisplayName(), "Количество: " + amount, Palette.WHITE);

            card.addChild(icon, labels);
            Tooltip.add(card, () -> Tooltip.update(paper));

            card.registerEvent(MouseClickEvent.class, event -> {
                if (event.getMouse() != 0 || requestPending || payload == null || payload.getSelectedPaper() != null) return;

                dragKind = DragKind.PAPER;
                draggedPaperName = paper.getName();

                dragPreview.reset();
                dragPreview.apply(paper);
                dragPreview.setEnabled(true);
            });

            paperScroll.addChild(card);
        }
    }

    private void addToys(List<Toy> toys) {
        if (toys == null || toys.isEmpty()) {
            toyScroll.addChild(emptyText("Нет игрушек нужного уровня и редкости"));
            return;
        }

        for (Toy toy : toys) {
            String details = String.format(Locale.US, "Вес: %.2f кг · Ур. %d", toy.getWeight(), toy.getLevel());
            CarvedRectangle card = createCard(rarityColor(toy.getRarity()));

            CompoundDisplay icon = new CompoundDisplay()
                    .setSize(new V3(38, 38))
                    .setPos(new V3(5, 9))
                    .apply(toy);

            VerticalLayout labels = cardLabels(card, toy.getDisplayName(), details, Palette.WHITE);

            card.addChild(icon, labels);
            Tooltip.add(card, () -> Tooltip.update(toy));

            card.registerEvent(MouseClickEvent.class, event -> {
                if (event.getMouse() != 0 || requestPending || payload == null || payload.getSelectedToy() != null) return;

                dragKind = DragKind.TOY;
                draggedToyId = toy.getId();

                dragPreview.reset();
                dragPreview.apply(toy);
                dragPreview.setEnabled(true);
            });

            toyScroll.addChild(card);
        }
    }

    public boolean hasSession(UUID sessionId) {
        return payload != null && sessionId != null && sessionId.equals(payload.getSessionId());
    }

    private void addWrappingSteps(int completed, boolean ready) {
        for (int i = 0; i < WRAPPING_STEPS.length; i++) {
            boolean done = ready || i < completed;
            boolean current = !ready && i == completed;

            wrappingScroll.addChild(
                    fit(new Text(getProgressMarker(done, current) + WRAPPING_STEPS[i])
                                    .setColor(getProgressColor(done, current))
                                    .setLineHeight(16),
                            BODY_SCALE,
                            SCROLL_WIDTH - 6
                    )
            );
        }
    }

    private Image getWrappingImage(Rarity rarity) {
        Map<Rarity, String> textures = payload.getWrappingSpritesheets();
        if (textures == null) {
            return null;
        }

        String path = textures.get(rarity);
        if (path == null || path.trim().isEmpty()) {
            return null;
        }

        Image cached = wrappingFrames.get(rarity);
        if (cached != null && path.equals(wrappingFramePaths.get(rarity))) {
            return cached;
        }

        if (cached != null) {
            wrappingLayer.removeChild(cached);
        }

        Image image = SimulatorTexture.image(SimulatorTexture.register(path))
                .setSize(new V3(WRAPPING_FRAME_SIZE, WRAPPING_FRAME_SIZE))
                .setPos(new V3(DESIGN_WIDTH / 2 - WRAPPING_FRAME_SIZE / 2.0, DESIGN_HEIGHT / 2 - 150))
                .setEnabled(false);

        wrappingLayer.addChild(image);
        wrappingFrames.put(rarity, image);
        wrappingFramePaths.put(rarity, path);

        return image;
    }

    private void updateWrappingFrame() {
        for (Image image : wrappingFrames.values()) {
            image.setEnabled(false);
        }

        if (payload == null || payload.getSelectedPaper() == null) {
            return;
        }

        Image image = getWrappingImage(payload.getSelectedPaper().getRarity());
        if (image == null) {
            return;
        }

        int frameCount = Math.max(1, payload.getWrappingFrameCount());
        int frame = payload.getStage() == GiftCraftStage.READY
                ? frameCount - 1
                : Math.min(Math.max(0, payload.getCompletedWrappingSteps()), frameCount - 1);

        boolean horizontal = "HORIZONTAL".equalsIgnoreCase(payload.getWrappingFrameLayout());

        if (horizontal) {
            image.setMinUV(new V3((double) frame / frameCount, 0, 0))
                    .setMaxUV(new V3((double) (frame + 1) / frameCount, 1, 0));
        } else {
            image.setMinUV(new V3(0, (double) frame / frameCount, 0))
                    .setMaxUV(new V3(1, (double) (frame + 1) / frameCount, 0));
        }

        image.setEnabled(true);
    }

    private void pollDrag() {
        if (payload == null || finished || dragKind == DragKind.NONE || Mouse.isButtonDown(0)) {
            return;
        }

        DragKind completedDrag = dragKind;
        dragKind = DragKind.NONE;

        dragPreview.setEnabled(false);
        hideDragLine();

        if (!requestPending) {
            if (completedDrag == DragKind.PAPER && tableDropZone.isHover()) {
                send(GiftCraftAction.SELECT_PAPER, draggedPaperName, null, -1);
            } else if (completedDrag == DragKind.TOY && tableDropZone.isHover()) {
                send(GiftCraftAction.SELECT_TOY, null, draggedToyId, -1);
            } else if (completedDrag == DragKind.WRAPPING && toPoint.isHover()) {
                send(GiftCraftAction.COMPLETE_WRAPPING_STEP, null, null, payload.getCompletedWrappingSteps());
            } else {
                renderPayload();
            }
        }

        draggedPaperName = null;
        draggedToyId = null;
    }

    private void updateDragVisuals() {
        if (dragKind == DragKind.NONE) {
            dragPreview.setEnabled(false);
            hideDragLine();
            return;
        }

        double width = Math.max(1, Display.getWidth());
        double height = Math.max(1, Display.getHeight());

        double mouseX = Mouse.getX();
        double mouseY = height - Mouse.getY();

        double x = (mouseX - width / 2) / uiScale + DESIGN_WIDTH / 2;
        double y = (mouseY - height / 2) / uiScale + DESIGN_HEIGHT / 2;

        dragPreview.setPos(new V3(x - 23, y - 23));

        if (dragKind == DragKind.WRAPPING && payload != null) {
            int step = payload.getCompletedWrappingSteps();

            if (step >= 0 && step < FROM.length) {
                V3 start = fromPoint.getPos();
                V3 size = fromPoint.getSize();

                drawDragLine(start.getX() + size.getX() / 2, start.getY() + size.getY() / 2, x, y);
                return;
            }
        }

        hideDragLine();
    }

    private void drawDragLine(double startX, double startY, double endX, double endY) {
        for (int i = 0; i < dragLine.length; i++) {
            double progress = (i + 1.0) / (dragLine.length + 1.0);

            dragLine[i].setPos(new V3(
                    startX + (endX - startX) * progress - 2,
                    startY + (endY - startY) * progress - 2
            )).setEnabled(true);
        }
    }

    private void hideDragLine() {
        for (Rectangle dot : dragLine) {
            dot.setEnabled(false);
        }
    }

    private void submitMainAction() {
        if (payload == null || requestPending || finished) {
            return;
        }

        GiftCraftStage stage = payload.getStage();

        if (stage == GiftCraftStage.READY) {
            send(GiftCraftAction.FINISH, null, null, -1);
        } else if (stage == GiftCraftStage.PAPER && payload.getSelectedPaper() != null) {
            send(GiftCraftAction.CONTINUE, null, null, -1);
        } else if (stage == GiftCraftStage.TOY && payload.getSelectedToy() != null) {
            send(GiftCraftAction.CONTINUE, null, null, -1);
        }
    }

    private void submitBack() {
        if (payload == null || requestPending || finished) {
            return;
        }

        GiftCraftStage stage = payload.getStage();
        boolean canGoBack = (stage == GiftCraftStage.PAPER && payload.getSelectedPaper() != null)
                || stage == GiftCraftStage.TOY
                || stage == GiftCraftStage.WRAPPING
                || stage == GiftCraftStage.READY;

        if (canGoBack) {
            send(GiftCraftAction.BACK, null, null, -1);
        }
    }

    private void send(GiftCraftAction action, String paperName, UUID toyId, int step) {
        if (payload == null || requestPending) {
            return;
        }

        requestPending = true;

        actionButton.setActiveInstant(false);
        backButton.setActiveInstant(false);
        dragPreview.setEnabled(false);
        hideDragLine();

        MessageService.get().sendJson(
                NewYearChannel.GIFT_CRAFT_ACTION,
                new GiftCraftActionPayload(
                        payload.getSessionId(),
                        action,
                        paperName,
                        toyId,
                        step
                )
        );
    }

    @Override
    public void keyTyped(Screen screen, char character, int code) {
        if (code == Keyboard.KEY_ESCAPE) {
            MenuManager.get().clearMenuStack();
            close();
            return;
        }

        super.keyTyped(screen, character, code);
    }

    @Override
    public void close() {
        if (!finished && !cancelSent && payload != null && payload.getSessionId() != null) {
            cancelSent = true;

            MessageService.get().sendJson(
                    NewYearChannel.GIFT_CRAFT_ACTION,
                    new GiftCraftActionPayload(
                            payload.getSessionId(),
                            GiftCraftAction.CANCEL,
                            null,
                            null,
                            -1
                    )
            );
        }

        super.close();
    }

    private enum DragKind {
        NONE,
        PAPER,
        TOY,
        WRAPPING
    }
}