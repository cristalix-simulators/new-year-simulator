package dev.jhonnik.newyear.gift.craft.menu;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.jhonnik.newyear.gift.craft.*;
import dev.jhonnik.newyear.NewYearSound;
import gg.cristalix.enginex.sound.SoundPlayer;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.ui.ItemSpinModal;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractCanvasMenu;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.xdark.clientapi.game.Minecraft;
import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.render.ScaledResolution;
import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.texture.RenderEngine;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.*;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.event.input.MouseClickEvent;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

import java.util.*;

public final class GiftCraftMenu extends AbstractCanvasMenu<Container> {

    private final LazyVerticalScroll catalog = new LazyVerticalScroll()
            .setElementSize(new V3(68, 68))
            .setGrid(5, 4)
            .setSpacing(8);
    private final double contentWidth = catalog.getSizeX();
    private final double slotWidth = (contentWidth - 14) / 2;

    private final Container leftColumn = new Container()
            .setPos(new V3(48, 0))
            .setSize(new V3(contentWidth + 24, 470))
            .setOriginAndAlign(Relative.LEFT);
    private final Switcher categories = new Switcher(NewYearI18n.COMMON_PAPER, NewYearI18n.COMMON_TOYS);
    private final CompoundDisplay selectedPaperPreview = new CompoundDisplay()
            .setSize(new V3(32, 32));
    private final Text selectedPaper = new Text();
    private final CompoundDisplay selectedToyPreview = new CompoundDisplay()
            .setSize(new V3(32, 32));
    private final Text selectedToy = new Text();

    private final Container sceneArea = new Container()
            .setSize(new V3(460, 310))
            .setOriginAndAlign(Relative.CENTER);
    private final GiftAssemblyScene scene = new GiftAssemblyScene();
    private final Text pageTitle = new Text("")
            .setPos(new V3(0, -35))
            .setColor(Palette.WHITE)
            .setOrigin(Relative.TOP)
            .setAlign(Relative.TOP);
    private final Text gestureLabel = new Text("")
            .setPos(new V3(0, 9))
            .setColor(NewYearMenuTheme.TITLE)
            .setOrigin(Relative.TOP)
            .setAlign(Relative.BOTTOM);
    private final Container gestureLayer = new Container()
            .setSize(new V3(460, 310));
    private final CompoundDisplay paperPreview = new CompoundDisplay()
            .setSize(new V3(42, 42))
            .setInteractive(false);
    private final CarvedRectangle from = new CarvedRectangle();
    private final CarvedRectangle target = new CarvedRectangle()
            .setInteractive(false);
    private final Rectangle[] line = new Rectangle[22], ring = new Rectangle[32];

    private final Container rightColumn = new Container()
            .setPos(new V3(-48, 0))
            .setSize(new V3(contentWidth + 24, 470))
            .setOriginAndAlign(Relative.RIGHT);
    private final TitleElement stagesHeading = sectionTitle(NewYearI18n.GIFT_GIFT_CRAFT_MENU_ASSEMBLY_STAGES, 14, 16, contentWidth);
    private final VerticalLayout stages = new VerticalLayout()
            .setSpacing(4)
            .setPos(new V3(14, 52));
    private final Container actionSection = new Container()
            .setSize(new V3(contentWidth + 24, 314));
    private final TitleElement rightHeading = sectionTitle(NewYearI18n.GIFT_GIFT_CRAFT_MENU_CURRENT_ACTION, 14, 16, contentWidth);
    private final Text instruction = new Text("")
            .setPos(new V3(14, 55))
            .setColor(Palette.WHITE)
            .setLineHeight(24);
    private final Container meter = new Container()
            .setPos(new V3(14, 138))
            .setSize(new V3(contentWidth, 16));
    private final Rectangle meterTrack = new Rectangle()
            .setSize(new V3(contentWidth, 14))
            .setPos(new V3(0, 2))
            .setColor(Palette.GRAY_DARK)
            .setInteractive(false);
    private final Rectangle meterZone = new Rectangle()
            .setSize(new V3(64, 14))
            .setPos(new V3(86, 2))
            .setColor(Palette.GREEN)
            .setInteractive(false);
    private final Rectangle meterPin = new Rectangle()
            .setSize(new V3(4, 16))
            .setColor(Palette.YELLOW_LIGHT)
            .setInteractive(false);
    private final Text progress = new Text("")
            .setPos(new V3(14, 167))
            .setColor(Palette.WHITE)
            .setLineHeight(24);
    private final Button pressButton = new Button(NewYearI18n.GIFT_GIFT_CRAFT_MENU_HOLD_PRESS)
            .setPos(new V3(14, 218))
            .setSize(new V3(contentWidth, 42));
    private final Text feedback = new Text("")
            .setPos(new V3(14, 270))
            .setLineHeight(24)
            .setColor(Palette.GREEN_LIGHT);
    private final Button next = new Button(NewYearI18n.GIFT_GIFT_CRAFT_MENU_START_ASSEMBLY)
            .setPos(new V3(-48, -48))
            .setSize(new V3(contentWidth + 24, 42))
            .setOriginAndAlign(Relative.BOTTOM_RIGHT);
    private final ItemSpinModal craftedModal = new ItemSpinModal();

    private final List<GameObject> catalogItems = new ArrayList<>();
    private GiftCraftItemsPayload.Category category = GiftCraftItemsPayload.Category.PAPER;
    private int catalogTotal = -1;
    private UUID catalogRequest;
    private long catalogRequestedAt;
    private WrappingPaper chosenPaper;
    private Toy chosenToy;

    private GiftCraftMenuPayload payload;
    private boolean requestPending, finished, cancelSent, dragging, pressureHeld;
    private boolean openingLayoutPending;
    private int dragIndex = -1;
    private double turns;
    private double angle = -Math.PI / 2;
    private double lastAngle;
    private long receivedAt, cooldownUntil, pressureFrame;
    private double localPressure, localPressureWork;
    private UUID pendingId;
    private V3 dragFrom, dragTo, rotationCenter;
    private double boxGrabX, boxGrabZ;

    public GiftCraftMenu() {
        super(new Container());
        enableStack = false;

        catalog.setEmptyText("");
        catalog.setPos(new V3(14, 94));
        catalog.setScrollStep(76);
        catalog.setHasMoreData(this::hasMoreCatalog);
        catalog.setTotalCount(() -> catalogTotal);
        catalog.setLoadedCount(catalogItems::size);
        catalog.setLoadMore(this::requestCatalog);
        categories
                .setPos(new V3(14, 44))
                .setSize(new V3(contentWidth, 38));
        categories
                .getSwitcherElements()
                .forEach(element -> element.setSizeX(contentWidth / 2));
        categories.registerEvent(SwitcherUpdateEvent.class, e -> selectCategory(
                e.getIndex() == 1 ? GiftCraftItemsPayload.Category.TOY : GiftCraftItemsPayload.Category.PAPER));
        scene.setSize(sceneArea.getSize());
        next.setButtonColorInstant(AbstractMenu.SUCCESS_BUTTON);
        pressButton
                .setButtonColorInstant(ButtonColor.GREEN)
                .setOutline(2);
        from
                .setSize(new V3(20, 20))
                .setColor(Palette.YELLOW_LIGHT)
                .setOutlineColor(Palette.YELLOW_DARK);
        target
                .setSize(new V3(32, 32))
                .setColor(Palette.YELLOW_LIGHT)
                .setOutlineColor(Palette.YELLOW_LIGHT);

        Text selectedPaperTitle = new Text(NewYearI18n.COMMON_PAPER)
                .setColor(NewYearMenuTheme.MUTED);
        Text selectedToyTitle = new Text(NewYearI18n.GIFT_GIFT_CRAFT_MENU_TOY)
                .setColor(NewYearMenuTheme.MUTED);
        TitleElement leftHeading = sectionTitle(NewYearI18n.GIFT_GIFT_CRAFT_MENU_COMPONENTS, 14, 16, contentWidth);
        leftColumn.addChild(panel(leftColumn),
                leftHeading,
                categories,
                catalog,
                new Rectangle()
                        .setPos(new V3(14, 402))
                        .setSize(new V3(contentWidth, 2))
                        .setColor(NewYearMenuTheme.BORDER)
                        .setInteractive(false),
                new Container()
                        .setSize(new V3(contentWidth, 42))
                        .setPos(new V3(14, -14))
                        .setOriginAndAlign(Relative.BOTTOM_LEFT)
                        .addChild(selectionSlot(0, selectedPaperPreview, selectedPaperTitle, selectedPaper),
                                selectionSlot(slotWidth + 14, selectedToyPreview, selectedToyTitle, selectedToy)));

        gestureLayer.addChild(paperPreview, from, target);
        for (int i = 0; i < line.length; i++) {
            line[i] = new Rectangle()
                    .setSize(new V3(3, 3))
                    .setColor(Palette.YELLOW_LIGHT)
                    .setEnabled(false)
                    .setInteractive(false);
            gestureLayer.addChild(line[i]);
        }
        for (int i = 0; i < ring.length; i++) {
            ring[i] = new Rectangle()
                    .setSize(new V3(4, 4))
                    .setColor(Palette.GRAY_LIGHT)
                    .setEnabled(false)
                    .setInteractive(false);
            gestureLayer.addChild(ring[i]);
        }
        sceneArea.addChild(scene, pageTitle, gestureLabel, gestureLayer);

        meter.addChild(meterTrack, meterZone, meterPin);
        actionSection.addChild(rightHeading,
                instruction,
                meter,
                progress,
                pressButton,
                feedback);
        rightColumn.addChild(panel(rightColumn),
                stagesHeading,
                stages,
                actionSection);
        Container ui = new Container()
                .setSize(new V3(1920, 1080))
                .setOriginAndAlign(Relative.CENTER);
        ui.addChild(leftColumn, sceneArea, rightColumn, next);

        from.registerEvent(MouseClickEvent.class, e -> {
            if (e.getMouse() == 0) {
                startDrag();
            }
        });
        next.registerEvent(ButtonLeftActionEvent.class, e -> {
            if (!canAct() || !canContinue()) {
                return;
            }
            if (payload.getStage() == GiftCraftStage.COMPONENTS) {
                GiftCraftActionPayload confirm = input(GiftCraftAction.CONTINUE);
                confirm.setPaperName(chosenPaper.getName());
                confirm.setToyId(chosenToy.getId());
                send(confirm);
            } else {
                send(input(isFinalPageComplete() ? GiftCraftAction.FINISH : GiftCraftAction.CONTINUE));
            }
        });
        pressButton.registerEvent(MouseClickEvent.class, e -> {
            if (e.getMouse() == 0 && canAct() &&
                    step() == GiftAssemblyStep.PRESS_FORCE) {
                pressureHeld = true;
            }
        });
        pressButton.registerEvent(ButtonLeftActionEvent.class, e -> {
            if (canAct() && step() == GiftAssemblyStep.STAMP) {
                send(input(GiftCraftAction.COMPLETE_WRAPPING_STEP));
            }
        });
        NewYearTooltips.text(from, NewYearI18n.GIFT_GIFT_CRAFT_MENU_HOLD_LMB_AND_MOVE);
        NewYearTooltips.item(selectedPaperPreview, () -> currentPaper());
        NewYearTooltips.item(selectedPaper, () -> currentPaper());
        NewYearTooltips.item(selectedToyPreview, () -> currentToy());
        NewYearTooltips.item(selectedToy, () -> currentToy());

        setOpenAnimation(false);
        setCloseAnimation(false);
        setSpacingX(0);
        setSpacingY(0);
        setUseVanillaBackgroundFormat(false);
        getRootElement().addChild(ui);
        craftedModal.setOnDismiss(this::restart);
        addModal(craftedModal);
        registerEvent(PreTransformEvent.class, e -> prepareOpeningLayout());
        registerEvent(PreRenderEvent.class, e -> tick());
        registerTutorial(ui);
    }

    private static CarvedRectangle panel(Container column) {
        return new CarvedRectangle()
                .setSize(column.getSize())
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER);
    }

    private AbstractElement<?> selectionSlot(double x, CompoundDisplay preview,
                                             Text title, Text value) {
        VerticalLayout textLayout = new VerticalLayout()
                .setSpacing(8)
                .addChild(title, value);
        return new HorizontalLayout()
                .setSpacing(10)
                .setPos(new V3(x, 0))
                .addChild(preview, textLayout);
    }

    private static TitleElement sectionTitle(String title, double x, double y,
                                             double width) {
        TitleElement heading = AbstractMenu.getTitleElement(title, width);
        heading.setPos(new V3(x, y));
        heading
                .getText()
                .setColor(NewYearMenuTheme.TITLE);
        return heading;
    }

    private static String paperName(WrappingPaper paper) {
        return TextUtil.getLocalizedText(paper.getDisplayName())
                .replace(TextUtil.getLocalizedText(NewYearI18n.GIFT_GIFT_CRAFT_MENU_WRAPPING_PAPER_LOWER),
                        TextUtil.getLocalizedText(NewYearI18n.COMMON_PAPER_LOWER));
    }

    private static void setWrapped(Text text, String value, double width,
                                   int maxLines) {
        int fontWidth = (int) (width / (2 * text
                .getScale()
                .getX()));
        List<String> lines = TextUtil.wrapMessageIntoLines(TextUtil.getLocalizedText(value), fontWidth);
        if (lines.size() > maxLines) {
            lines = new ArrayList<>(lines.subList(0, maxLines));
            int last = maxLines - 1;
            lines.set(last, TextUtil.truncateMessage(lines.get(last) + "...", fontWidth, false));
        }
        text.setValue(String.join("\n", lines));
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }

    private void registerTutorial(Container ui) {
        UIHintElement components = new UIHintElement("components")
                .setText(
                        NewYearI18n.GIFT_GIFT_CRAFT_MENU_TUTORIAL_SELECT_COMPONENTS)
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT)
                .follow(catalog);
        UIHintElement assembly = new UIHintElement("assembly")
                .setText(
                        NewYearI18n.GIFT_GIFT_CRAFT_MENU_TUTORIAL_WORK_AREA)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP)
                .follow(scene);
        UIHintElement confirm = new UIHintElement("continue")
                .setText(
                        NewYearI18n.GIFT_GIFT_CRAFT_MENU_TUTORIAL_START_BUTTON)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP)
                .follow(next);
        ui.addChild(components, assembly, confirm);
        TutorialSequence sequence = new TutorialSequence("new-year-gift-craft",
                components,
                assembly,
                confirm);
        addTutorialSequence(sequence);
        setInfoSequence(sequence);
    }

    public boolean hasSession(UUID id) {
        return payload != null && Objects.equals(payload.getSessionId(), id);
    }

    public void setPayload(GiftCraftMenuPayload value) {
        if (value == null || value.getSessionId() == null ||
                value.getAssembly() == null ||
                value.getSelectedWrapping() == null) {
            return;
        }
        boolean wasPending = requestPending;
        GiftCraftMenuPayload old = payload;
        boolean fresh = old == null || !value
                .getSessionId()
                .equals(old.getSessionId());
        if (!fresh && requestPending && pendingId != null &&
                !pendingId.equals(value.getRequestId())) {
            return;
        }
        boolean changed = fresh || old.getStage() != value.getStage() ||
                old.getAssemblyPage() != value.getAssemblyPage() ||
                old.getCompletedWrappingSteps() !=
                        value.getCompletedWrappingSteps();
        if (fresh) {
            finished = cancelSent = false;
            turns = 0;
            cooldownUntil = 0;
            chosenPaper = null;
            chosenToy = null;
            if (craftedModal.isActive()) {
                craftedModal.closeInstant();
            }
        }
        if (!fresh && changed) {
            cooldownUntil = now() + 500;
        }
        if (old != null && !fresh && value.getCompletedWrappingSteps() >
                old.getCompletedWrappingSteps()) {
            cooldownUntil = now() + 500;
            SoundPlayer.play(NewYearSound.PAPER, 0.5f, 1.0f);
        }
        boolean pageChanged = fresh || old.getStage() != value.getStage() ||
                old.getAssemblyPage() != value.getAssemblyPage();
        payload = value;
        receivedAt = now();
        requestPending = false;
        pendingId = null;
        if (pageChanged ||
                wasPending && step() == GiftAssemblyStep.PRESS_FORCE &&
                        value.getFeedback() != null) {
            localPressure = localPressureWork = 0;
            pressureFrame = System.nanoTime();
        }
        if (changed) {
            dragging = pressureHeld = false;
            turns = 0;
            angle = -Math.PI / 2;
        }
        scene.apply(value, old);
        if (pageChanged) {
            scene.setPressure(0);
        }

        loadBackground(value.getAssetBaseUrl());
        setHasImageBackground(true);

        if (changed || value.getStage() == GiftCraftStage.COMPONENTS) {
            render();
        }
        if (value.getStage() == GiftCraftStage.COMPONENTS && (fresh || wasPending)) {
            if (fresh) {
                categories.setSelectedInstant(0, false);
                category = GiftCraftItemsPayload.Category.PAPER;
            }
            reloadCatalog();
        }
        if (value.getFeedback() != null && !value
                .getFeedback()
                .isEmpty()) {
            feedback.setColor(Palette.YELLOW_LIGHT);
            setWrapped(feedback, value.getFeedback(), contentWidth, 2);
        } else if (changed) feedback.setValue("");
        controls();
    }

    private void loadBackground(String texture) {
        if (texture == null || texture.isEmpty() || texture.startsWith("http")) {
            SimulatorTexture.loadRemote(texture, this::setBackgroundImageResource);
            return;
        }
        // Local resources are not loaded into the render engine by SimulatorTexture and render white.
        ResourceLocation location = SimulatorTexture.register(texture);
        Enginex.getMinecraft().execute(() -> {
            RenderEngine renderEngine = Enginex.getClientApi().renderEngine();
            if (renderEngine.getTexture(location) == null) {
                renderEngine.loadTexture(location, renderEngine.newSimpleTexture(location));
            }
        });
        setBackgroundImageResource(location);
    }

    private void render() {
        boolean components = payload.getStage() == GiftCraftStage.COMPONENTS;
        GiftWrapping wrapping = payload.getSelectedWrapping();
        leftColumn.setEnabled(components);
        stagesHeading.setEnabled(!components);
        stages.setEnabled(!components);
        actionSection.setPos(new V3(0, components ? 0 : 156));
        next.setText(components ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_START_ASSEMBLY : NewYearI18n.GIFT_GIFT_CRAFT_MENU_CREATE_GIFT);
        pressButton.setText(step() ==
                GiftAssemblyStep.STAMP ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_STAMP : NewYearI18n.GIFT_GIFT_CRAFT_MENU_HOLD_PRESS);
        stages.clearChildren();
        int current = components ? 0 : payload.getAssemblyPage() + 1;
        for (int i = 0; i < 4; i++) {
            boolean done =
                    i < current || i == current && payload.isPageComplete();
            Container row = new Container().setSize(new V3(contentWidth, 24));
            String s = done ? "\uE3F2" : Integer.toString(i + 1);
            Color color1 = done
                    ? Palette.GREEN_LIGHT
                    : i == current
                    ? Palette.YELLOW_LIGHT
                    : Palette.GRAY_LIGHT;
            Text number = new Text(s)
                    .setPos(new V3(0, 0))
                    .setColor(color1);
            Text title = new Text("")
                    .setPos(new V3(20, 0))
                    .setLineHeight(25)
                    .setColor(color1);
            setWrapped(title,
                    i == 0 ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_COMPONENTS : GiftAssemblyRecipe.pageTitle(
                            wrapping,
                            i - 1),
                    contentWidth - 20,
                    1);
            row.addChild(number, title);
            stages.addChild(row);
        }
        renderSelection();
        configureGesture();
        controls();
    }

    private void renderSelection() {
        boolean components = payload.getStage() == GiftCraftStage.COMPONENTS;
        WrappingPaper paper = currentPaper();
        Toy toy = currentToy();
        setWrapped(pageTitle,
                components ? (paper == null ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_SELECT_PAPER
                        : toy == null ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_SELECT_TOY : NewYearI18n.GIFT_GIFT_CRAFT_MENU_READY_TO_ASSEMBLE)
                        : GiftAssemblyRecipe.pageTitle(payload.getSelectedWrapping(), payload.getAssemblyPage()),
                sceneArea.getSizeX(),
                1);
        setWrapped(selectedPaper,
                paper != null ? paperName(paper) : NewYearI18n.GIFT_GIFT_CRAFT_MENU_NOT_SELECTED,
                paper != null ? slotWidth - 40 : slotWidth,
                1);
        setWrapped(selectedToy,
                toy != null ? toy.getDisplayName() : NewYearI18n.GIFT_GIFT_CRAFT_MENU_NOT_SELECTED,
                toy != null ? slotWidth - 40 : slotWidth,
                1);
        selectedPaperPreview.reset();
        selectedPaperPreview.setEnabled(paper != null);
        if (paper != null) {
            selectedPaperPreview.apply(paper);
        }
        selectedToyPreview.reset();
        selectedToyPreview.setEnabled(toy != null);
        if (toy != null) {
            selectedToyPreview.apply(toy);
        }
        String description = components ? (paper == null && toy == null
                ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_SELECT_PAPER_AND_TOY_HINT
                : paper == null ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_SELECT_PAPER_HINT
                : toy == null ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_SELECT_TOY_HINT
                : NewYearI18n.GIFT_GIFT_CRAFT_MENU_COMPONENTS_READY_HINT)
                : isFinalPageComplete() ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_WRAPPING_DONE_HINT
                : payload.isPageComplete() ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_NEXT_ACTION
                : GiftAssemblyVisuals
                .instruction(step())
                .replace('\n', ' ');
        setWrapped(instruction, description, contentWidth, 4);
        scene.previewToy(components ? toy : null);
        paperPreview.setEnabled(components && paper != null);
        if (components && paper != null) {
            paperPreview.reset();
            paperPreview.apply(paper);
            V3 point = point(11, 3, 0);
            paperPreview.setPos(new V3(point.getX() - 21, point.getY() - 32));
        }
    }

    private WrappingPaper currentPaper() {
        if (payload == null) {
            return null;
        }
        return payload.getStage() == GiftCraftStage.COMPONENTS ? chosenPaper : payload.getSelectedPaper();
    }

    private Toy currentToy() {
        if (payload == null) {
            return null;
        }
        return payload.getStage() == GiftCraftStage.COMPONENTS ? chosenToy : payload.getSelectedToy();
    }

    private void selectCategory(GiftCraftItemsPayload.Category value) {
        if (category == value) {
            return;
        }
        category = value;
        reloadCatalog();
    }

    private Rarity catalogRarity() {
        if (category == GiftCraftItemsPayload.Category.PAPER) {
            return chosenToy == null ? null : chosenToy.getRarity();
        }
        return chosenPaper == null ? null : chosenPaper.getRarity();
    }

    private boolean hasMoreCatalog() {
        return catalogTotal == -1 || catalogTotal > catalogItems.size();
    }

    private void reloadCatalog() {
        catalogItems.clear();
        catalogTotal = -1;
        catalogRequest = null;
        catalog.reset();
        catalog.setScrollProgress(0);
        catalog.manualLoading();
    }

    private void requestCatalog(int offset) {
        if (payload == null || payload.getStage() != GiftCraftStage.COMPONENTS) {
            catalog.finishLoading();
            return;
        }
        catalog.prepareLoading();
        catalogRequest = UUID.randomUUID();
        catalogRequestedAt = now();
        GiftCraftItemsPayload request = new GiftCraftItemsPayload();
        request.setSessionId(payload.getSessionId());
        request.setRequestId(catalogRequest);
        request.setCategory(category);
        request.setRarity(catalogRarity());
        request.setOffset(offset);
        MessageService
                .get()
                .sendJson(NewYearChannel.GIFT_CRAFT_ITEMS_REQUEST, request);
    }

    public void receiveItems(GiftCraftItemsPayload response) {
        if (catalogRequest == null || !catalogRequest.equals(response.getRequestId())) {
            return;
        }
        catalogRequest = null;
        if (response.getOffset() > 0 && response.getTotalCount() != catalogTotal) {
            reloadCatalog();
            return;
        }
        catalogTotal = response.getTotalCount();
        List<? extends GameObject> batch = response.getCategory() == GiftCraftItemsPayload.Category.TOY
                ? response.getToys() : response.getPapers();
        if (batch != null) {
            catalogItems.addAll(batch);
        }
        renderCatalog();
    }

    private void renderCatalog() {
        List<AbstractElement<?>> cards = new ArrayList<>();
        for (GameObject item : catalogItems) {
            cards.add(catalogCard(item));
        }
        catalog.setEmptyText(category == GiftCraftItemsPayload.Category.TOY
                ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_NO_SUITABLE_TOYS : NewYearI18n.GIFT_GIFT_CRAFT_MENU_NO_SUITABLE_PAPER);
        catalog.renderLoadedChildren(cards);
        boolean more = hasMoreCatalog();
        catalog.updateLazyState(more, catalogItems.isEmpty() && !more);
    }

    private HasRarityElement catalogCard(GameObject item) {
        HasRarityElement card = new HasRarityElement()
                .setItem((HasRarity) item)
                .setLeverMode(true)
                .setSelected(isChosen(item));
        Text quantity = card.getQuantityText();
        if (item instanceof Toy) {
            quantity.setEnabled(false);
        }
        quantity.setEnabled(true);
        quantity.setInteractive(false);
        NewYearTooltips.item(card, item);
        card.registerEvent(MouseLeftClickEvent.class, e -> choose(item));
        return card;
    }

    private boolean isChosen(GameObject item) {
        if (item instanceof Toy) {
            return chosenToy != null && chosenToy.getId().equals(((Toy) item).getId());
        }
        return chosenPaper != null && chosenPaper.getName().equals(item.getName());
    }

    private void choose(GameObject item) {
        if (!canAct() || payload.getStage() != GiftCraftStage.COMPONENTS) {
            return;
        }
        boolean deselect = isChosen(item);
        if (item instanceof Toy) {
            chosenToy = deselect ? null : (Toy) item;
        } else {
            chosenPaper = deselect ? null : (WrappingPaper) item;
        }
        for (HasRarityElement card : catalog.getChildren(HasRarityElement.class)) {
            card.setSelected(isChosen((GameObject) card.getHasRarity()));
        }
        renderSelection();
        controls();
    }

    private GiftAssemblyStep step() {
        if (payload == null || payload.getStage() != GiftCraftStage.ASSEMBLY ||
                payload.isPageComplete()) {
            return null;
        }
        GiftAssemblyStep[] a = GiftAssemblyRecipe.steps(payload.getSelectedWrapping());
        return payload.getCompletedWrappingSteps() <
                a.length ? a[payload.getCompletedWrappingSteps()] : null;
    }

    private boolean canAct() {
        return payload != null && !requestPending && !finished && !cancelSent &&
                !scene.busy() && now() >= cooldownUntil &&
                Enginex.getCurrentScreen() == this &&
                Enginex.getCurrentModal() == null;
    }

    private boolean canContinue() {
        return payload.getStage() == GiftCraftStage.COMPONENTS &&
                chosenPaper != null &&
                chosenToy != null ||
                payload.getStage() == GiftCraftStage.ASSEMBLY &&
                        payload.isPageComplete();
    }

    private boolean isFinalPageComplete() {
        return payload.getStage() == GiftCraftStage.ASSEMBLY &&
                payload.getAssemblyPage() == 2 && payload.isPageComplete();
    }

    private V3 point(double x, double y, double z) {
        return scene.project(x, y, z);
    }

    private void configureGesture() {
        GiftAssemblyStep action = step();
        dragFrom = dragTo = rotationCenter = null;
        if (action == null || action == GiftAssemblyStep.PRESS_FORCE ||
                action == GiftAssemblyStep.STAMP) {
            hideGesture();
            return;
        }
        switch (action) {
            case PLACE_TOY:
                dragFrom = point(GiftAssemblyScene.TOY_SOURCE_X, 3, 0);
                dragTo = point(0, 4, 0);
                break;
            case FILL_SACK:
                dragFrom = point(GiftAssemblyScene.TOY_SOURCE_X, 3, 0);
                dragTo = point(0, 15, 0);
                break;
            case FOLD_LEFT:
                dragFrom = point(11, 1, 0);
                dragTo = point(6, 8, 0);
                break;
            case FOLD_RIGHT:
                dragFrom = point(-11, 1, 0);
                dragTo = point(-6, 8, 0);
                break;
            case FOLD_BACK:
                dragFrom = point(0, 1, -13);
                dragTo = point(0, 10, 0);
                break;
            case FOLD_FRONT:
                dragFrom = point(0, 1, 13);
                dragTo = point(0, 10, 0);
                break;
            case WRAP_RIBBON:
                dragFrom = point(-10, 11, 1);
                dragTo = point(10, 11, 1);
                break;
            case TIE_BOW:
                dragFrom = point(-6, 15, 0);
                dragTo = point(6, 15, 0);
                break;
            case TIGHTEN_LEFT:
                dragFrom = point(-5, 16, 6);
                dragTo = point(-14, 16, 6);
                break;
            case TIGHTEN_RIGHT:
                dragFrom = point(5, 16, 6);
                dragTo = point(14, 16, 6);
                break;
            case CROSS_CORDS:
                dragFrom = point(-6, 17, 6);
                dragTo = point(6, 17, 6);
                break;
            case TIE_KNOT:
                dragFrom = point(6, 17, 6);
                dragTo = point(6, 8, 6);
                break;
            case ALIGN_BOX:
                dragFrom = point(scene.boxX(), 5, scene.boxZ());
                dragTo = point(0, 5, 0);
                break;
            case WRAP_CENTER:
                dragFrom = point(0, 1, 10);
                dragTo = point(0, 7, -5);
                break;
            case TWIST_LEFT:
            case TWIST_RIGHT:
                V3 p = point(action == GiftAssemblyStep.TWIST_LEFT ? -14 : 14,
                        5,
                        0);
                rotationCenter = new V3(Math.max(56, Math.min(404, p.getX())),
                        Math.max(58, Math.min(250, p.getY())));
                dragFrom = new V3(rotationCenter.getX() + Math.cos(angle) * 48,
                        rotationCenter.getY() + Math.sin(angle) * 48);
                break;
        }
        target.setOutlineColor(Palette.YELLOW_LIGHT);
        boolean align = action == GiftAssemblyStep.ALIGN_BOX;
        from.setSize(new V3(align ? 96 : 20, align ? 72 : 20));
        from.setColor(Palette.YELLOW_LIGHT.alpha(align ? 0 : 1));
        from.setOutlineColor(Palette.YELLOW_DARK.alpha(align ? 0 : 1));
        if (align) {
            positionBoxHandle();
        } else {
            positionHandle(dragFrom);
        }
        if (dragTo != null) {
            target.setPos(new V3(dragTo.getX() - 16, dragTo.getY() - 16));
        }
        from.setEnabled(true);
        target.setEnabled(dragTo != null && !align);
        setWrapped(gestureLabel,
                align ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_MOVE_BOX_TO_OUTLINE
                        : rotationCenter != null ? (
                        action == GiftAssemblyStep.TWIST_LEFT
                                ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_ROTATE_CLOCKWISE : NewYearI18n.GIFT_GIFT_CRAFT_MENU_ROTATE_COUNTERCLOCKWISE) : NewYearI18n.GIFT_GIFT_CRAFT_MENU_MOVE_PART_TO_OUTLINE,
                450,
                1);
    }

    private void positionHandle(V3 center) {
        from.setPos(new V3(center.getX() - from.getSizeX() / 2,
                center.getY() - from.getSizeY() / 2));
    }

    private void positionBoxHandle() {
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
        for (double x : new double[]{
                -8.35, 8.35
        })
            for (double y : new double[]{
                    2, 7.6
            })
                for (double z : new double[]{
                        -6.35, 6.35
                }) {
                    V3 corner = point(scene.boxX() + x, y, scene.boxZ() + z);
                    minX = Math.min(minX, corner.getX());
                    maxX = Math.max(maxX, corner.getX());
                    minY = Math.min(minY, corner.getY());
                    maxY = Math.max(maxY, corner.getY());
                }
        from
                .setPos(new V3(minX, minY))
                .setSize(new V3(maxX - minX, maxY - minY));
    }

    private void startDrag() {
        if (!canAct() || step() == null || payload.isPageComplete()) {
            return;
        }
        dragging = true;
        dragIndex = payload.getCompletedWrappingSteps();
        V3 m = mouse();
        if (rotationCenter != null) {
            lastAngle = Math.atan2(m.getY() - rotationCenter.getY(),
                    m.getX() - rotationCenter.getX());
        }
        if (step() == GiftAssemblyStep.ALIGN_BOX) {
            V3 ground = scene.ground(m.getX(), m.getY(), 5);
            boxGrabX = ground.getX() - scene.boxX();
            boxGrabZ = ground.getZ() - scene.boxZ();
        }
    }

    private V3 mouse() {
        ScaledResolution resolution = Enginex
                .getClientApi()
                .resolution();
        double x = Mouse.getX() * resolution.getScaledWidth_double() /
                Math.max(1, Display.getWidth());
        double y = resolution.getScaledHeight_double() -
                Mouse.getY() * resolution.getScaledHeight_double() /
                        Math.max(1, Display.getHeight());
        V3 topLeft = gestureLayer.getAbsolutePos2d();
        V3 scale = gestureLayer.getAbsoluteScale();
        return new V3((x - topLeft.getX()) / scale.getX(),
                (y - topLeft.getY()) / scale.getY());
    }

    private void tick() {
        if (payload == null || finished || Enginex.getCurrentScreen() != this) {
            return;
        }
        if (catalogRequest != null && now() - catalogRequestedAt >= 5000) {
            catalogRequest = null;
            catalogTotal = catalogItems.size();
            renderCatalog();
        }
        GiftAssemblyStep action = step();
        if (!Display.isActive() || Enginex.getCurrentModal() != null) {
            if (dragging) {
                scene.resetToy();
                if (action == GiftAssemblyStep.ALIGN_BOX) {
                    scene.moveBox(9, 3);
                }
                configureGesture();
            }
            dragging = pressureHeld = false;
        }
        if (pressureHeld && !Mouse.isButtonDown(0)) {
            pressureHeld = false;
        }
        updatePressure();
        if (dragging && (action == null ||
                dragIndex != payload.getCompletedWrappingSteps())) {
            dragging = false;
        }
        if (dragging) {
            if (rotationCenter != null) {
                dragTwist(mouse(), action);
            } else {
                dragPart(mouse(), action);
            }
        }
        updateMeter();
        updateLines();
        controls();
        if (canAct() && payload.getStage() == GiftCraftStage.ASSEMBLY &&
                payload.isPageComplete() && !isFinalPageComplete()) {
            send(input(GiftCraftAction.CONTINUE));
        }
    }

    private void dragTwist(V3 mouse, GiftAssemblyStep action) {
        double dx = mouse.getX() - rotationCenter.getX(), dy =
                mouse.getY() - rotationCenter.getY();
        double distance = Math.hypot(dx, dy);
        if (distance > 16 && distance < 140) {
            double nextAngle = Math.atan2(dy, dx), delta =
                    nextAngle - lastAngle;
            if (delta > Math.PI) {
                delta -= Math.PI * 2;
            }
            if (delta < -Math.PI) {
                delta += Math.PI * 2;
            }
            if (Math.abs(delta) < 1.1) {
                double direction =
                        action == GiftAssemblyStep.TWIST_LEFT ? 1 : -1;
                turns = Math.max(0,
                        Math.min(payload
                                        .getAssembly()
                                        .getTwistTurns(),
                                turns + delta * direction / (Math.PI * 2)));
            }
            angle = lastAngle = nextAngle;
            scene.twist(action == GiftAssemblyStep.TWIST_LEFT,
                    turns / payload
                            .getAssembly()
                            .getTwistTurns());
            positionHandle(new V3(rotationCenter.getX() + Math.cos(angle) * 48,
                    rotationCenter.getY() + Math.sin(angle) * 48));
        }
        if (turns >= payload
                .getAssembly()
                .getTwistTurns()) {
            dragging = false;
            GiftCraftActionPayload input = input(GiftCraftAction.COMPLETE_WRAPPING_STEP);
            input.setProgress(turns);
            send(input);
        } else if (!Mouse.isButtonDown(0)) {
            dragging = false;
            setWrapped(feedback, NewYearI18n.GIFT_GIFT_CRAFT_MENU_TWIST_PROGRESS_SAVED, contentWidth, 2);
        }
    }

    private void dragPart(V3 mouse, GiftAssemblyStep action) {
        boolean align = action == GiftAssemblyStep.ALIGN_BOX;
        if (align) {
            V3 ground = scene.ground(mouse.getX(), mouse.getY(), 5);
            scene.moveBox(Math.max(-15, Math.min(15, ground.getX() - boxGrabX)),
                    Math.max(-10, Math.min(10, ground.getZ() - boxGrabZ)));
            positionBoxHandle();
        } else positionHandle(mouse);
        if (action == GiftAssemblyStep.PLACE_TOY ||
                action == GiftAssemblyStep.FILL_SACK) {
            double height = action == GiftAssemblyStep.FILL_SACK ? 14 : 3;
            V3 ground = scene.ground(mouse.getX(), mouse.getY(), height);
            scene.moveToy(ground.getX(), height, ground.getZ());
        }
        boolean hit = align ? GiftAssemblyRecipe.isBoxAligned(scene.boxX(),
                scene.boxZ(),
                payload
                        .getAssembly()
                        .getAlignTolerance())
                : Math.hypot(mouse.getX() - dragTo.getX(),
                mouse.getY() - dragTo.getY()) <= 26;
        target.setOutlineColor(hit ? Palette.GREEN_LIGHT : Palette.YELLOW_LIGHT);
        if (!Mouse.isButtonDown(0)) {
            dragging = false;
            if (hit) {
                GiftCraftActionPayload input = input(GiftCraftAction.COMPLETE_WRAPPING_STEP);
                input.setInputX(scene.boxX());
                input.setInputZ(scene.boxZ());
                send(input);
            } else {
                setWrapped(feedback,
                        align ? NewYearI18n.GIFT_GIFT_CRAFT_MENU_RELEASE_BOX_WHEN_GREEN
                                : NewYearI18n.GIFT_GIFT_CRAFT_MENU_MOVE_PART_TO_AREA,
                        contentWidth,
                        2);
                scene.resetToy();
                if (align) {
                    scene.moveBox(9, 3);
                }
                configureGesture();
            }
        }
    }

    private void controls() {
        if (payload == null) {
            return;
        }
        boolean interactive = canAct();

        next.setEnabled(payload.getStage() == GiftCraftStage.COMPONENTS || isFinalPageComplete());
        next.setActiveInstant(canContinue());
        next.setInteractive(interactive);
        from.setInteractive(interactive);
        GiftAssemblyStep action = step();
        boolean press = action == GiftAssemblyStep.PRESS_FORCE ||
                action == GiftAssemblyStep.STAMP;
        pressButton.setEnabled(press);
        pressButton.setInteractive(interactive);
        if (payload.isPageComplete()) {
            hideGesture();
        }
    }

    private void updatePressure() {
        long frame = System.nanoTime();
        double dt = pressureFrame == 0 ? 0 : Math.max(0,
                Math.min(.1, (frame - pressureFrame) / 1_000_000_000.0));
        pressureFrame = frame;
        if (step() != GiftAssemblyStep.PRESS_FORCE || !canAct() ||
                !Display.isActive()) {
            return;
        }
        if (!Mouse.isButtonDown(0)) {
            pressureHeld = false;
        }
        GiftAssemblySettings settings = payload.getAssembly();
        double velocity = pressureHeld ? settings.getPressureRise() : -settings.getPressureFall();
        double from = localPressure;
        double to = Math.max(0, from + velocity * dt);
        if (to >= settings.getPressureOverload()) {
            localPressure = localPressureWork = 0;
            feedback.setColor(Palette.YELLOW_LIGHT);
            setWrapped(feedback,
                    NewYearI18n.GIFT_GIFT_CRAFT_MENU_PRESSURE_TOO_HIGH,
                    contentWidth,
                    2);
        } else {
            double a = (settings.getPressureMin() - from) / velocity, b =
                    (settings.getPressureMax() - from) / velocity;
            double work = Math.max(0,
                    Math.min(dt, Math.max(a, b)) - Math.max(0, Math.min(a, b)));
            localPressure = to;
            localPressureWork = Math.min(settings.getPressureWorkSeconds(),
                    localPressureWork + work);
            if (localPressureWork >= settings.getPressureWorkSeconds()) {
                localPressure = Math.max(settings.getPressureMin(),
                        Math.min(settings.getPressureMax(), localPressure));
                GiftCraftActionPayload completed = input(GiftCraftAction.COMPLETE_WRAPPING_STEP);
                completed.setPressure(localPressure);
                completed.setProgress(localPressureWork);
                send(completed);
            }
        }
        scene.setPressure(localPressure);
    }

    private void updateMeter() {
        GiftAssemblyStep action = step();
        boolean pressure = payload.getStage() == GiftCraftStage.ASSEMBLY &&
                payload.getSelectedWrapping() == GiftWrapping.PRESS
                && payload.getAssemblyPage() == 1;
        boolean stamp = action == GiftAssemblyStep.STAMP;
        meter.setEnabled(pressure || stamp);
        if (pressure || stamp) {
            GiftAssemblySettings settings = payload.getAssembly();
            double value = localPressure, min = settings.getPressureMin(), max = settings.getPressureMax();
            if (stamp) {
                double phase = ((payload.getStampElapsedMillis() + now() -
                        receivedAt) / 1000.0 /
                        settings.getStampPeriodSeconds()) % 1;
                value = (phase < .5 ? phase * 2 : (1 - phase) * 2) * 100;
                min = settings.getStampMin();
                max = settings.getStampMax();
            }
            meterZone
                    .setPos(new V3(contentWidth * min / 100, 2))
                    .setSize(new V3(contentWidth * (max - min) / 100, 14));
            meterPin.setPos(new V3(contentWidth * Math.min(100, value) / 100, 0));
            progress.setValue(pressure ? SimulatorI18n.of(NewYearI18n.GIFT_GIFT_CRAFT_MENU_PRESS_STATUS, String.format(Locale.US, "%.0f", value), String.format(Locale.US, "%.1f", localPressureWork), String.format(Locale.US, "%.1f", settings.getPressureWorkSeconds())) : NewYearI18n.GIFT_GIFT_CRAFT_MENU_CATCH_GREEN_ZONE);
        } else if (rotationCenter != null) progress.setValue(SimulatorI18n.of(NewYearI18n.GIFT_GIFT_CRAFT_MENU_TWISTED_PERCENT, (int)(turns/payload.getAssembly().getTwistTurns()*100)));
        else {
            progress.setValue("");
        }
    }

    private void updateLines() {
        boolean visible = step() != null && !payload.isPageComplete() &&
                !requestPending && !scene.busy();
        int guide = (int) ((now() / 70) % ring.length);
        for (int i = 0; i < ring.length; i++) {
            ring[i].setEnabled(visible && rotationCenter != null);
            if (rotationCenter != null) {
                double a = -Math.PI / 2 + i * Math.PI * 2 / ring.length *
                        (step() == GiftAssemblyStep.TWIST_RIGHT ? -1 : 1);
                boolean leading = i == guide ||
                        i == (guide + ring.length - 1) % ring.length;
                double size = leading ? 6 : 4;
                ring[i].setSize(new V3(size, size));
                ring[i].setPos(new V3(
                        rotationCenter.getX() + Math.cos(a) * 48 - size / 2,
                        rotationCenter.getY() + Math.sin(a) * 48 - size / 2));
                ring[i].setColor(leading ? Palette.WHITE :
                        i / (double) ring.length < turns / payload
                                .getAssembly()
                                .getTwistTurns()
                                ? Palette.YELLOW_LIGHT : Palette.GRAY_LIGHT);
            }
        }
        for (int i = 0; i < line.length; i++) {
            line[i].setEnabled(visible && dragFrom != null && dragTo != null &&
                    rotationCenter == null &&
                    step() != GiftAssemblyStep.ALIGN_BOX);
            if (dragFrom != null && dragTo != null) {
                double p = (i + 1.0) / (line.length + 1);
                line[i].setPos(new V3(
                        dragFrom.getX() + (dragTo.getX() - dragFrom.getX()) * p,
                        dragFrom.getY() +
                                (dragTo.getY() - dragFrom.getY()) * p));
            }
        }
        if (!visible) {
            from.setEnabled(false);
            target.setEnabled(false);
        } else if (dragFrom != null) {
            from.setEnabled(true);
            target.setEnabled(
                    dragTo != null && step() != GiftAssemblyStep.ALIGN_BOX);
        }
    }

    private void hideGesture() {
        from.setEnabled(false);
        target.setEnabled(false);
        for (Rectangle r : line) {
            r.setEnabled(false);
        }
        for (Rectangle r : ring) {
            r.setEnabled(false);
        }
        gestureLabel.setValue("");
    }

    private GiftCraftActionPayload input(GiftCraftAction a) {
        GiftCraftActionPayload p = new GiftCraftActionPayload(payload.getSessionId(),
                a,
                null,
                null,
                payload.getCompletedWrappingSteps());
        p.setRequestId(UUID.randomUUID());
        return p;
    }

    private void send(GiftCraftActionPayload p) {
        if (requestPending || finished) {
            return;
        }
        requestPending = true;
        pendingId = p.getRequestId();
        pressureHeld = false;
        controls();
        MessageService
                .get()
                .sendJson(NewYearChannel.GIFT_CRAFT_ACTION, p);
    }

    public void finish(GiftCraftFinishedPayload p) {
        if (p == null || p.getGift() == null || finished) {
            return;
        }
        finished = true;
        requestPending = false;
        SoundPlayer.play(NewYearSound.SUCCESS, 0.5f, 1.0f);
        pressureHeld = dragging = false;
        controls();
        craftedModal.show(NewYearI18n.GIFT_GIFT_CRAFT_MENU_GIFT_CREATED, p.getGift());
    }

    @Override
    public void resize(Screen screen, Minecraft mc, int w, int h) {
        if (getRootElement() != null) {
            ScaledResolution resolution = Enginex.getClientApi().resolution();
            getRootElement().setSize(new V3(resolution.getScaledWidth_double(), resolution.getScaledHeight_double())
                    .multiply(resolution.getScaleFactor()));
        }
        super.resize(screen, mc, w, h);
    }

    @Override
    public void open() {
        Animation.stop(getRootElement(), CLOSE_ANIMATION);
        openingLayoutPending = true;
        super.open();
    }

    private void prepareOpeningLayout() {
        if (!openingLayoutPending) {
            return;
        }
        openingLayoutPending = false;
        updateResize(getRootElement(), false);
        resizeModalGui();
        animationOpen();
    }

    private void restart() {
        if (payload == null || !finished) {
            return;
        }
        MessageService.get().sendJson(NewYearChannel.GIFT_CRAFT_ACTION, input(GiftCraftAction.RESTART));
    }

    private void cancel() {
        if (payload != null && !finished && !cancelSent) {
            cancelSent = true;
            pressureHeld = dragging = false;
            MessageService.get().sendJson(NewYearChannel.GIFT_CRAFT_ACTION, input(GiftCraftAction.CANCEL));
        }
    }

    @Override
    public void close() {
        openingLayoutPending = false;
        cancel();
        super.close();
    }

    @Override
    public void close(Screen s) {
        openingLayoutPending = false;
        cancel();
        super.close(s);
    }

}
