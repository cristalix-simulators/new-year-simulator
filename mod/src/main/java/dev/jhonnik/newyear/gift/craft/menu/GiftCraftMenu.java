package dev.jhonnik.newyear.gift.craft.menu;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.jhonnik.newyear.gift.craft.*;
import dev.jhonnik.newyear.sound.NewYearSounds;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.jhonnik.newyear.wrappingpaper.WrappingPaper;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractCanvasMenu;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.MenuManager;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.render.ScaledResolution;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.*;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.input.MouseClickEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

import java.util.*;

public final class GiftCraftMenu extends AbstractCanvasMenu<Container> {

    private static final double WIDTH = 1024, HEIGHT = 556, SX = 282, SY = 146;
    private final Container ui = new Container()
            .setSize(new V3(WIDTH, HEIGHT))
            .setOriginAndAlign(Relative.CENTER);
    private final GiftAssemblyScene scene = new GiftAssemblyScene();
    private final Text pageTitle = new Text("")
            .setPos(new V3(512, 111))
            .setColor(Palette.WHITE)
            .setOrigin(Relative.TOP);
    private final TitleElement leftHeading = sectionTitle("Компоненты",
            36,
            116,
            194);
    private final TitleElement rightHeading = sectionTitle("Текущее действие",
            772,
            116,
            216);
    private final Text selectionStep;
    private final Text instruction;
    private final Text feedback;
    private final Text progress;
    private final Text selectedPaper;
    private final Text selectedToy;
    private final Text selectedPaperTitle;
    private final Text selectedToyTitle;
    private final Text gestureLabel;

    {
        selectionStep = new Text("")
                .setPos(new V3(36, 147))
                .setColor(Palette.WHITE)
                .setColor(
                NewYearMenuTheme.MUTED);
        instruction = new Text("")
                .setPos(new V3(772, 155))
                .setColor(Palette.WHITE)
                .setLineHeight(24);
        feedback = new Text("")
                .setPos(new V3(772, 370))
                .setColor(Palette.WHITE)
                .setLineHeight(24)
                .setColor(Palette.GREEN_LIGHT);
        progress = new Text("")
                .setPos(new V3(772, 267))
                .setColor(Palette.WHITE)
                .setLineHeight(24);
        selectedPaper = new Text("")
                .setPos(new V3(76, 390))
                .setColor(Palette.WHITE)
                .setLineHeight(24);
        selectedToy = new Text("")
                .setPos(new V3(76, 432))
                .setColor(Palette.WHITE)
                .setLineHeight(24);
        selectedPaperTitle = new Text("Бумага")
                .setPos(new V3(36, 376))
                .setColor(Palette.WHITE)
                .setColor(NewYearMenuTheme.MUTED);
        selectedToyTitle = new Text("Игрушка")
                .setPos(new V3(36, 418))
                .setColor(Palette.WHITE)
                .setColor(NewYearMenuTheme.MUTED);
        gestureLabel = new Text("")
                .setPos(new V3(512, 465))
                .setColor(Palette.WHITE)
                .setOrigin(Relative.TOP)
                .setColor(NewYearMenuTheme.TITLE);
    }

    private final CompoundDisplay selectedPaperPreview = new CompoundDisplay()
            .setSize(new V3(30, 30))
            .setPos(new V3(36, 377));
    private final CompoundDisplay selectedToyPreview = new CompoundDisplay()
            .setSize(new V3(30, 30))
            .setPos(new V3(36, 419));
    private final VerticalLayout stages = new VerticalLayout()
            .setSpacing(10)
            .setPos(new V3(36, 154));
    private final VerticalScrollView<VerticalLayout> inventory = new VerticalScrollView<VerticalLayout>(
            VerticalLayout.class).setSize(new V3(184, 186));
    private final Wrapper inventoryWrapper = new Wrapper(inventory);
    private final Button next;
    private final Button back;
    private final Button pressButton;

    {
        next = new Button("Начать сборку")
                .setPos(new V3(772, 479))
                .setSize(new V3(216, 32));
        back = new Button("Назад")
                .setPos(new V3(36, 479))
                .setSize(new V3(194, 32));
        pressButton = new Button("Удерживать пресс")
                .setPos(new V3(772, 318))
                .setSize(new V3(216, 42));
    }

    private final CarvedRectangle from = new CarvedRectangle();
    private final CarvedRectangle target = new CarvedRectangle()
            .setInteractive(false);
    private final CompoundDisplay paperPreview = new CompoundDisplay()
            .setSize(new V3(42, 42))
            .setInteractive(false);
    private final Rectangle meterTrack = new Rectangle()
            .setSize(new V3(216, 12))
            .setPos(new V3(772, 240))
            .setColor(Palette.GRAY_DARK)
            .setInteractive(false);
    private final Rectangle meterZone = new Rectangle()
            .setSize(new V3(64.8, 12))
            .setPos(new V3(858.4, 240))
            .setColor(Palette.GREEN.alpha(.7))
            .setInteractive(false);
    private final Rectangle meterPin = new Rectangle()
            .setSize(new V3(3, 16))
            .setPos(new V3(772, 238))
            .setColor(Palette.YELLOW_LIGHT)
            .setInteractive(false);
    private final Rectangle[] line = new Rectangle[22], ring = new Rectangle[32];
    private final List<Button> inventoryCards = new ArrayList<>();
    private Image background = new Image()
            .setOriginAndAlign(Relative.CENTER)
            .setPos(new V3(0, 0, -2));
    private GiftCraftMenuPayload payload;
    private boolean requestPending, finished, cancelSent, toysTab, dragging, pressureHeld;
    private int dragIndex = -1;
    private double screenWidth = -1, screenHeight = -1;
    private double uiScale = 1, turns, angle = -Math.PI / 2, lastAngle;
    private long receivedAt, cooldownUntil, pressureFrame;
    private double localPressure, localPressureWork;
    private String backgroundPath;
    private UUID pendingId;
    private V3 dragFrom, dragTo, rotationCenter;
    private double boxGrabX, boxGrabZ;

    public GiftCraftMenu() {
        super(new Container());
        enableStack = false;
        setSpacingX(0);
        setSpacingY(0);
        inventory
                .getLayout()
                .setSpacing(6);
        inventory
                .setDisableBarOnInactive(true)
                .setScrollStep(54);
        inventory
                .getBar()
                .setColor(NewYearMenuTheme.PANEL);
        inventory
                .getHandle()
                .setColor(NewYearMenuTheme.BORDER);
        inventoryWrapper.setPos(new V3(36, 171));
        scene
                .setPos(new V3(SX, SY))
                .setSize(new V3(460, 310));
        next.setButtonColorInstant(AbstractMenu.SUCCESS_BUTTON);
        back.setButtonColorInstant(AbstractMenu.DANGER_BUTTON);
        pressButton
                .setButtonColorInstant(ButtonColor.GREEN)
                .setOutline(2);
        from
                .setSize(new V3(20, 20))
                .setColor(Palette.YELLOW_LIGHT)
                .setOutlineColor(Palette.YELLOW_DARK);
        target
                .setSize(new V3(32, 32))
                .setColor(Palette.YELLOW_LIGHT.alpha(.12))
                .setOutlineColor(Palette.YELLOW_LIGHT);
        ui.addChild(panel(24, 100, 220, 362),
                panel(758, 100, 244, 362),
                pageTitle,
                scene,
                stages,
                inventoryWrapper,
                leftHeading,
                rightHeading,
                selectionStep,
                new Rectangle()
                        .setPos(new V3(36, 365))
                        .setSize(new V3(194, 1))
                        .setColor(NewYearMenuTheme.BORDER.alpha(.45))
                        .setInteractive(false),
                selectedPaperPreview,
                selectedToyPreview,
                selectedPaper,
                selectedToy,
                selectedPaperTitle,
                selectedToyTitle,
                instruction,
                feedback,
                progress,
                paperPreview,
                meterTrack,
                meterZone,
                meterPin,
                pressButton,
                gestureLabel,
                from,
                target,
                next,
                back);
        for (int i = 0; i < line.length; i++) {
            line[i] = new Rectangle()
                    .setSize(new V3(3, 3))
                    .setColor(Palette.YELLOW_LIGHT.alpha(.7))
                    .setEnabled(false)
                    .setInteractive(false);
            ui.addChild(line[i]);
        }
        for (int i = 0; i < ring.length; i++) {
            ring[i] = new Rectangle()
                    .setSize(new V3(4, 4))
                    .setColor(Palette.GRAY_LIGHT)
                    .setEnabled(false)
                    .setInteractive(false);
            ui.addChild(ring[i]);
        }
        from.registerEvent(MouseClickEvent.class, e -> {
            if (e.getMouse() == 0) {
                startDrag();
            }
        });
        back.registerEvent(ButtonLeftActionEvent.class, e -> {
            if (canAct()) {
                send(input(GiftCraftAction.BACK));
            }
        });
        next.registerEvent(ButtonLeftActionEvent.class, e -> {
            if (canAct() && canContinue()) {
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
        NewYearTooltips.text(from,
                "Зажмите ЛКМ и выполните движение",
                NewYearTooltips.Style.CHRISTMAS_3);
        NewYearTooltips.item(selectedPaperPreview,
                () -> payload == null ? null : payload.getSelectedPaper());
        NewYearTooltips.item(selectedPaper,
                () -> payload == null ? null : payload.getSelectedPaper());
        NewYearTooltips.item(selectedToyPreview,
                () -> payload == null ? null : payload.getSelectedToy());
        NewYearTooltips.item(selectedToy,
                () -> payload == null ? null : payload.getSelectedToy());
        getRootElement().addChild(background, ui);
        registerEvent(PreRenderEvent.class, e -> tick());
        resize();
        registerTutorial();
    }

    private static TitleElement sectionTitle(String title, double x, double y,
                                             double width) {
        TitleElement heading = AbstractMenu.getTitleElement(title, width / .72);
        heading.setScale(.72);
        heading.setPos(new V3(x, y));
        heading
                .getText()
                .setColor(NewYearMenuTheme.TITLE);
        return heading;
    }

    private static CarvedRectangle panel(double x, double y, double w,
                                         double h) {
        return new CarvedRectangle()
                .setPos(new V3(x, y))
                .setSize(new V3(w, h))
                .setColor(NewYearMenuTheme.PANEL.alpha(.90))
                .setOutlineColor(NewYearMenuTheme.BORDER);
    }

    private static String paperName(WrappingPaper paper) {
        return paper
                .getDisplayName()
                .replace("упаковочная бумага", "бумага");
    }

    private static void setWrapped(Text text, String value, double width,
                                   int maxLines) {
        double scale = text
                .getScale()
                .getX();
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : value.split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (textWidth(candidate, scale) > width && line.length() > 0) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) {
                line.append(' ');
            }
            line.append(word);
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        boolean overflow = lines.size() > maxLines;
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < Math.min(lines.size(), maxLines); i++) {
            String row = lines.get(i);
            if (textWidth(row, scale) > width ||
                    overflow && i == maxLines - 1) {
                while (!row.isEmpty() &&
                        textWidth(row + "...", scale) > width) {
                    row = row.substring(0, row.length() - 1);
                }
                row += "...";
            }
            if (i > 0) {
                result.append('\n');
            }
            result.append(row);
        }
        text.setValue(result.toString());
    }

    private static double textWidth(String value, double scale) {
        return Enginex
                .getClientApi()
                .fontRenderer()
                .getStringWidth(value) * 2 * scale;
    }

    private static long now() {
        return System.nanoTime() / 1_000_000;
    }

    private void registerTutorial() {
        UIHintElement components = wrapTutorialHint("components",
                inventoryWrapper)
                .setText(
                        "@color@Выберите бумагу. Затем выберите подходящую игрушку.")
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        UIHintElement assembly = wrapTutorialHint("assembly", scene)
                .setText(
                        "@color@Работайте с деталями на столе. Справа показано текущее действие.")
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
        UIHintElement confirm = wrapTutorialHint("continue", next)
                .setText(
                        "@color@Этой кнопкой начните сборку. В конце она сохранит подарок.")
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
        TutorialSequence sequence = new TutorialSequence("new-year-gift-craft",
                components,
                assembly,
                confirm);
        addTutorialSequence(sequence);
        setInfoSequence(sequence);
    }

    private UIHintElement wrapTutorialHint(String key,
                                           AbstractElement<?> element) {
        int index = new ArrayList<>(ui.getChildren()).indexOf(element);
        V3 position = element.getPos();
        ui.removeChild(element);
        element.setPos(new V3(0, 0));
        UIHintElement hint = new UIHintElement(key, element);
        hint.setPos(position);
        ui.addChild(index, hint);
        return hint;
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
            toysTab = false;
            cooldownUntil = 0;
            inventory.setScrollProgress(0);
        }
        if (!fresh && changed) {
            cooldownUntil = now() + 500;
        }
        if (old != null && !fresh && value.getCompletedWrappingSteps() >
                old.getCompletedWrappingSteps()) {
            cooldownUntil = now() + 500;
            NewYearSounds.play("paper", 1.0f);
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
        boolean chooseToys = value.getSelectedPaper() != null;
        if (toysTab != chooseToys) {
            toysTab = chooseToys;
            inventory.setScrollProgress(0);
        }
        scene.apply(value, old);
        if (pageChanged) {
            scene.setPressure(0);
        }
        if (value.getAssetBaseUrl() != null && !value
                .getAssetBaseUrl()
                .equals(backgroundPath)) {
            getRootElement().removeChild(background);
            background = SimulatorTexture
                    .image(SimulatorTexture.register(value.getAssetBaseUrl()))
                    .setOriginAndAlign(Relative.CENTER)
                    .setPos(new V3(0, 0, -2));
            backgroundPath = value.getAssetBaseUrl();
            getRootElement().removeChild(ui);
            getRootElement().addChild(background, ui);
            screenWidth = -1;
            resize();
        }
        if (changed || value.getStage() == GiftCraftStage.COMPONENTS) {
            render();
        }
        if (value.getFeedback() != null && !value
                .getFeedback()
                .isEmpty()) {
            feedback.setColor(Palette.YELLOW_LIGHT);
            setWrapped(feedback, value.getFeedback(), 216, 4);
        } else if (changed) feedback.setValue("");
        controls();
    }

    private void render() {
        boolean components = payload.getStage() == GiftCraftStage.COMPONENTS;
        GiftWrapping wrapping = payload.getSelectedWrapping();
        setWrapped(pageTitle,
                components ? (
                        payload.getSelectedPaper() == null ? "Выберите бумагу" :
                                payload.getSelectedToy() == null
                                        ? "Выберите игрушку" : "Можно начинать сборку") : GiftAssemblyRecipe.pageTitle(
                        wrapping,
                        payload.getAssemblyPage()),
                450,
                1);
        leftHeading.setTitle(components ? "Компоненты" : "Этапы сборки");
        selectionStep.setEnabled(components);
        selectionStep.setValue(
                payload.getSelectedPaper() == null ? "1. Выберите бумагу" :
                        payload.getSelectedToy() == null
                                ? "2. Выберите игрушку" : "Компоненты выбраны");
        inventoryWrapper.setEnabled(components);
        stages.setEnabled(!components);
        boolean hasPaper = payload.getSelectedPaper() != null, hasToy =
                payload.getSelectedToy() != null;
        double paperX = hasPaper ? 76 : 36, toyX = hasToy ? 76 : 36;
        selectedPaper.setPos(new V3(paperX, 390));
        selectedToy.setPos(new V3(toyX, 432));
        selectedPaperTitle.setPos(new V3(paperX, 376));
        selectedToyTitle.setPos(new V3(toyX, 418));
        setWrapped(selectedPaper,
                hasPaper ? paperName(payload.getSelectedPaper()) : "Не выбрана",
                hasPaper ? 154 : 194,
                2);
        setWrapped(selectedToy,
                hasToy ? payload
                        .getSelectedToy()
                        .getDisplayName() : "Не выбрана",
                hasToy ? 154 : 194,
                2);
        selectedPaperPreview.reset();
        selectedPaperPreview.setEnabled(hasPaper);
        selectedToyPreview.reset();
        selectedToyPreview.setEnabled(hasToy);
        if (hasPaper) {
            selectedPaperPreview.apply(payload.getSelectedPaper());
        }
        if (hasToy) {
            selectedToyPreview.apply(payload.getSelectedToy());
        }
        next.setText(components ? "Начать сборку" : isFinalPageComplete() ? "Создать подарок" : "Продолжить");
        pressButton.setText(step() ==
                GiftAssemblyStep.STAMP ? "Печать" : "Удерживать пресс");
        String description = components ? (payload.getSelectedPaper() ==
                null ? "Выберите бумагу в списке слева. После этого появятся подходящие игрушки."
                : payload.getSelectedToy() ==
                null ? "Выберите игрушку для подарка. В списке показаны только подходящие варианты."
                : "Все компоненты на месте. Нажмите «Начать сборку», чтобы перейти к упаковке.")
                : isFinalPageComplete() ? "Упаковка закончена. Нажмите «Создать подарок», чтобы положить его в инвентарь."
                : payload.isPageComplete() ? "Готово. Переходим к следующему действию..."
                : GiftAssemblyVisuals
                .instruction(step())
                .replace('\n', ' ');
        setWrapped(instruction, description, 216, 5);
        stages.clearChildren();
        int current = components ? 0 : payload.getAssemblyPage() + 1;
        for (int i = 0; i < 4; i++) {
            boolean done =
                    i < current || i == current && payload.isPageComplete();
            Container row = new Container().setSize(new V3(194, 38));
            String s = done ? "\uE3F2" : Integer.toString(i + 1);
            Text number = new Text(s)
                    .setPos(new V3(0, 0))
                    .setColor(Palette.WHITE)
                    .setColor(done ? Palette.GREEN_LIGHT : i ==
                            current ? Palette.YELLOW_LIGHT : Palette.GRAY_LIGHT);
            Text title = new Text("")
                    .setPos(new V3(20, 0))
                    .setColor(Palette.WHITE)
                    .setLineHeight(25)
                    .setColor(done ? Palette.GREEN_LIGHT : i ==
                            current ? Palette.YELLOW_LIGHT : Palette.GRAY_LIGHT);
            setWrapped(title,
                    i == 0 ? "Компоненты" : GiftAssemblyRecipe.pageTitle(
                            wrapping,
                            i - 1),
                    174,
                    2);
            row.addChild(number, title);
            stages.addChild(row);
        }
        paperPreview.setEnabled(
                components && payload.getSelectedPaper() != null);
        if (components && payload.getSelectedPaper() != null) {
            paperPreview.reset();
            paperPreview.apply(payload.getSelectedPaper());
            V3 point = point(11, 3, 0);
            paperPreview.setPos(new V3(point.getX() - 21, point.getY() - 32));
        }
        renderInventory(false);
        configureGesture();
        controls();
    }

    private void renderInventory(boolean resetScroll) {
        double scroll = resetScroll ? 0 : inventory.getScrollProgress();
        inventory.clearChildren();
        inventoryCards.clear();
        if (payload == null ||
                payload.getStage() != GiftCraftStage.COMPONENTS) {
            return;
        }
        List<? extends GameObject> items = toysTab ? payload.getAvailableToys() : payload.getAvailablePapers();
        if (payload.getSelectedToy() != null) {
            Text chosen = new Text("")
                    .setPos(new V3(0, 5))
                    .setColor(Palette.WHITE)
                    .setLineHeight(25)
                    .setColor(NewYearMenuTheme.MUTED);
            setWrapped(chosen,
                    "Бумага и игрушка выбраны. Для изменения выбора нажмите «Назад».",
                    184,
                    4);
            inventory.addChild(chosen);
            inventory.setScrollProgress(0);
            controls();
            return;
        }
        if (items == null || items.isEmpty()) {
            Text empty = new Text("")
                    .setPos(new V3(0, 5))
                    .setColor(Palette.WHITE)
                    .setLineHeight(24);
            String message = toysTab ? payload.getSelectedPaper() ==
                    null ? "Сначала выберите бумагу"
                    : payload.getSelectedToy() !=
                    null ? "Игрушка выбрана" : "Нет подходящих игрушек" : "Нет подходящей бумаги";
            setWrapped(empty, message, 184, 3);
            inventory.addChild(empty);
        } else for (GameObject item : items) {
            Button card = new Button("")
                    .setPos(new V3(0, 0))
                    .setSize(new V3(184, 54));
            card.addChild(new CompoundDisplay()
                    .setSize(new V3(34, 34))
                    .setPos(new V3(4, 10))
                    .setInteractive(false)
                    .apply(item));
            Text name = new Text("")
                    .setPos(new V3(44, 8))
                    .setColor(Palette.WHITE)
                    .setLineHeight(23)
                    .setInteractive(false);
            setWrapped(name,
                    item instanceof WrappingPaper ? paperName((WrappingPaper) item) : item.getDisplayName(),
                    132,
                    2);
            card.addChild(name);
            String details = item instanceof Toy ? String.format(Locale.US,
                    "Вес: %.2f кг",
                    ((Toy) item).getWeight())
                    : "В наличии: " + ((WrappingPaper) item)
                    .getQuantity()
                    .getFormatted();
            card.addChild(new Text(details)
                    .setPos(new V3(44, 37))
                    .setColor(Palette.WHITE)
                    .setColor(NewYearMenuTheme.MUTED)
                    .setInteractive(false));
            NewYearTooltips.item(card, item);
            card.registerEvent(ButtonLeftActionEvent.class, e -> {
                if (!canAct()) {
                    return;
                }
                GiftCraftActionPayload p = input(item instanceof Toy ? GiftCraftAction.SELECT_TOY : GiftCraftAction.SELECT_PAPER);
                if (item instanceof Toy) {
                    p.setToyId(((Toy) item).getId());
                } else {
                    p.setPaperName(item.getName());
                }
                send(p);
            });
            inventoryCards.add(card);
            inventory.addChild(card);
        }
        inventory.setScrollProgress(scroll);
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
                payload.getSelectedPaper() != null &&
                payload.getSelectedToy() != null ||
                payload.getStage() == GiftCraftStage.ASSEMBLY &&
                        payload.isPageComplete();
    }

    private boolean isFinalPageComplete() {
        return payload.getStage() == GiftCraftStage.ASSEMBLY &&
                payload.getAssemblyPage() == 2 && payload.isPageComplete();
    }

    private V3 point(double x, double y, double z) {
        V3 p = scene.project(x, y, z);
        return new V3(SX + p.getX(), SY + p.getY());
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
                V3 p = point(action == GiftAssemblyStep.TWIST_LEFT ? -12 : 12,
                        5,
                        0);
                rotationCenter = new V3(Math.max(SX + 56,
                        Math.min(SX + 404, p.getX())),
                        Math.max(SY + 58, Math.min(SY + 250, p.getY())));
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
                align ? "Перемещайте коробку до зеленого контура"
                        : rotationCenter != null ? (
                        action == GiftAssemblyStep.TWIST_LEFT
                                ? "Вращайте по часовой стрелке" : "Вращайте против часовой стрелки") : "Перенесите деталь в контур",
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
            V3 ground = scene.ground(m.getX() - SX, m.getY() - SY, 5);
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
        V3 topLeft = ui.getAbsolutePos2d();
        V3 scale = ui.getAbsoluteScale();
        return new V3((x - topLeft.getX()) / scale.getX(),
                (y - topLeft.getY()) / scale.getY());
    }

    private void tick() {
        resize();
        if (payload == null || finished || Enginex.getCurrentScreen() != this) {
            return;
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
            setWrapped(feedback, "Прогресс закручивания сохранен", 216, 4);
        }
    }

    private void dragPart(V3 mouse, GiftAssemblyStep action) {
        boolean align = action == GiftAssemblyStep.ALIGN_BOX;
        if (align) {
            V3 ground = scene.ground(mouse.getX() - SX, mouse.getY() - SY, 5);
            scene.moveBox(Math.max(-15, Math.min(15, ground.getX() - boxGrabX)),
                    Math.max(-10, Math.min(10, ground.getZ() - boxGrabZ)));
            positionBoxHandle();
        } else positionHandle(mouse);
        if (action == GiftAssemblyStep.PLACE_TOY ||
                action == GiftAssemblyStep.FILL_SACK) {
            double height = action == GiftAssemblyStep.FILL_SACK ? 14 : 3;
            V3 ground = scene.ground(mouse.getX() - SX,
                    mouse.getY() - SY,
                    height);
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
                        align ? "Отпустите коробку, когда контур станет зеленым"
                                : "Перенесите деталь в отмеченную область",
                        216,
                        4);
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
        boolean components = payload.getStage() == GiftCraftStage.COMPONENTS;

        next.setActiveInstant(canContinue());
        next.setInteractive(interactive);
        back.setActiveInstant(
                !components || payload.getSelectedPaper() != null ||
                        payload.getSelectedToy() != null);
        back.setInteractive(interactive);
        from.setInteractive(interactive);
        for (Button card : inventoryCards) {
            card.setActiveInstant(toysTab ?
                    payload.getSelectedToy() == null :
                    payload.getSelectedPaper() == null);
            card.setInteractive(interactive);
        }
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
                    "Слишком сильное давление. Попробуйте еще раз",
                    216,
                    4);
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
        meterTrack.setEnabled(pressure || stamp);
        meterZone.setEnabled(pressure || stamp);
        meterPin.setEnabled(pressure || stamp);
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
                    .setPos(new V3(772 + 216 * min / 100, 240))
                    .setSize(new V3(216 * (max - min) / 100, 12));
            meterPin.setPos(new V3(772 + 216 * Math.min(100, value) / 100,
                    238));
            progress.setValue(pressure ? String.format(Locale.US,
                    "Усилие: %.0f%%\nВ зоне: %.1f / %.1f с",
                    value,
                    localPressureWork,
                    settings.getPressureWorkSeconds()) : "Поймайте зеленую зону");
        } else if (rotationCenter != null) progress.setValue("Закручено: " +
                (int) (turns / payload
                        .getAssembly()
                        .getTwistTurns() * 100) + "%");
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
        NewYearSounds.play("success", 1.0f);
        close();
    }

    private static V3 designSize() {
        ScaledResolution resolution = Enginex
                .getClientApi()
                .resolution();
        return new V3(Math.max(1,
                resolution.getScaledWidth_double() * resolution.getScaleFactor()),
                Math.max(1, resolution.getScaledHeight_double() *
                        resolution.getScaleFactor()));
    }

    private void resize() {
        V3 design = designSize();
        double w = design.getX(), h = design.getY();
        if (w == screenWidth && h == screenHeight) {
            return;
        }
        screenWidth = w;
        screenHeight = h;
        uiScale = Math.min(w / WIDTH, h / HEIGHT);
        getRootElement().setSize(design);
        background.setSize(design);
        ui.setScale(new V3(uiScale, uiScale, 1));
    }

    @Override
    public void updateResize(AbstractElement<?> element, boolean modal) {
        if (!modal && element == getRootElement()) {
            resize();
        }
        super.updateResize(element, modal);
    }

    @Override
    public void open() {
        super.open();
        animationOpen();
    }

    @Override
    protected void animationOpen() {
        Animation.stop(getRootElement(), CLOSE_ANIMATION);
        super.animationOpen();
    }

    private void cancel() {
        if (payload != null && !finished && !cancelSent) {
            cancelSent = true;
            pressureHeld = dragging = false;
            MessageService
                    .get()
                    .sendJson(NewYearChannel.GIFT_CRAFT_ACTION,
                            input(GiftCraftAction.CANCEL));
        }
    }

    @Override
    public void close() {
        cancel();
        super.close();
    }

    @Override
    public void close(Screen s) {
        cancel();
        super.close(s);
    }

    @Override
    public void keyTyped(Screen s, char c, int key) {
        if (key == Keyboard.KEY_ESCAPE) {
            MenuManager
                    .get()
                    .clearMenuStack();
            close();
            return;
        }
        super.keyTyped(s, c, key);
    }

}
