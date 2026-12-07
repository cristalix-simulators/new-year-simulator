package dev.jhonnik.newyear.santa.menu;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.santa.SantaBagContribution;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PostTickEvent;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.*;

public final class SantaBagMenu extends AbstractMenu {

    private static final double INSET = 20;
    private static final double GAP = 14;
    private static final double CONTENT = 792;
    private static final double WIDTH = CONTENT + INSET * 2;

    private static final double BAR_HEIGHT = 14;
    private static final double BAR_INSET = 2;
    private static final double BAG_LABEL_HEIGHT = 22;
    private static final double BAG_HEIGHT = INSET + BAG_LABEL_HEIGHT + GAP + BAR_HEIGHT + INSET;
    private static final double SUBMIT_WIDTH = 220;

    private static final double TITLE_HEIGHT = 16;
    private static final double GRID_Y = INSET + TITLE_HEIGHT + GAP;
    private static final double GRID_HEIGHT = 318;
    private static final double GIFTS_HEIGHT = GRID_Y + GRID_HEIGHT + GAP + 38 + INSET;

    private final Map<UUID, Gift> gifts = new LinkedHashMap<>();
    private final Map<UUID, Button> slots = new LinkedHashMap<>();
    private final Set<UUID> selected = new LinkedHashSet<>();
    private final Set<UUID> highlighted = new HashSet<>();

    // плита мешка
    private final Text bagFill = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(1.4)
            .setColor(NewYearMenuTheme.TITLE)
            .setPos(new V3(INSET, INSET));
    private final Text count = new Text()
            .setOrigin(Relative.TOP_RIGHT)
            .setPos(new V3(INSET + CONTENT, INSET + 2));
    private final Rectangle submittedFill = new Rectangle().setInteractive(false);
    private final Rectangle previewFill = new Rectangle().setInteractive(false);
    private final CarvedRectangle bagBar = new CarvedRectangle()
            .setSize(new V3(CONTENT, BAR_HEIGHT))
            .setPos(new V3(INSET, BAG_HEIGHT - INSET - BAR_HEIGHT))
            .setCarveSize(2)
            .setColor(NewYearMenuTheme.CARD)
            .setOutlineColor(NewYearMenuTheme.BORDER)
            .setInteractive(false)
            .addChild(submittedFill, previewFill);
    private final Button handIn = new Button(NewYearI18n.SANTA_SANTA_BAG_MENU_SUBMIT)
            .setButtonColor(NewYearMenuTheme.PRIMARY);

    // подарки
    private final VerticalScrollView<GridLayout> scroll = new VerticalScrollView<>(GridLayout.class);
    private final TitleElement heading = getTitleElement(NewYearI18n.SANTA_SANTA_BAG_MENU_YOUR_GIFTS, CONTENT);
    private final Text empty = new Text(NewYearI18n.SANTA_SANTA_BAG_MENU_NO_GIFTS)
            .setScale(1.2)
            .setOriginAndAlign(Relative.CENTER);
    private final Button all = action(NewYearI18n.SANTA_SANTA_BAG_MENU_SELECT_ALL);
    private final Button clear = action(NewYearI18n.SANTA_SANTA_BAG_MENU_DESELECT);

    private SantaBagMenuPayload payload;
    private UUID pendingRequest;
    private Boolean dragSelect;

    public SantaBagMenu() {
        updateBagProgress();
        updateBagProgressColors();
        bagBar.registerEvent(PreTransformEvent.class, event -> updateBagProgressColors());

        CarvedRectangle bagPanel = new CarvedRectangle()
                .setSize(new V3(WIDTH, BAG_HEIGHT))
                .setCarveSize(4)
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(bagFill, count, bagBar);

        scroll.setSize(new V3(CONTENT - scroll.getBar().getPosX() - scroll.getBar().getSizeX(), GRID_HEIGHT));
        scroll.getLayout().setColumns(8).setSpacing(10);
        scroll.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        scroll.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
        scroll.registerEvent(PostTickEvent.class, event -> updateDragSelection());

        heading.setPos(new V3(INSET, INSET));

        Container inventory = new Container()
                .setSize(new V3(CONTENT, GRID_HEIGHT))
                .setPos(new V3(INSET, GRID_Y))
                .addChild(new Wrapper(scroll), empty);

        double buttonWidth = 188;
        double buttonY = GIFTS_HEIGHT - INSET - 38;
        all.setSize(new V3(buttonWidth, 38)).setPos(new V3(INSET, buttonY));
        clear.setSize(new V3(buttonWidth, 38)).setPos(new V3(INSET + buttonWidth + 10, buttonY));
        handIn.setSize(new V3(SUBMIT_WIDTH, 38)).setPos(new V3(WIDTH - INSET - SUBMIT_WIDTH, buttonY));

        CarvedRectangle giftsPanel = new CarvedRectangle()
                .setSize(new V3(WIDTH, GIFTS_HEIGHT))
                .setCarveSize(4)
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(heading, inventory, all, clear, handIn);

        all.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (pendingRequest != null || payload == null || !payload.isCanContribute()) {
                return;
            }

            long remaining = getRemainingBagPoints() - getSelectedPoints();

            for (Gift gift : gifts.values()) {
                if (remaining <= 0) {
                    break;
                }
                UUID id = gift.getId();
                if (!isReserved(id) && selected.add(id)) {
                    remaining -= getGiftPoints(gift);
                }
            }

            updateSelection();
        });

        clear.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (pendingRequest != null || payload == null || !payload.isCanContribute()) {
                return;
            }

            selected.clear();
            updateSelection();
        });

        handIn.registerEvent(ButtonLeftActionEvent.class, event -> confirmSubmission());

        getRootElement().addChild(giftsPanel, bagPanel);
        setHeader(NewYearI18n.SANTA_SANTA_BAG_MENU_TITLE);

        UIHintElement giftsHint = new UIHintElement("gifts").follow(inventory)
                .setText(NewYearI18n.SANTA_BAG_TUTORIAL_GIFTS)
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        UIHintElement submitHint = new UIHintElement("submit").follow(handIn)
                .setText(NewYearI18n.SANTA_BAG_TUTORIAL_SUBMIT)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
        UIHintElement progressHint = new UIHintElement("progress").follow(bagBar)
                .setText(NewYearI18n.SANTA_BAG_TUTORIAL_PROGRESS)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
        giftsPanel.addChild(giftsHint, submitHint);
        bagPanel.addChild(progressHint);

        TutorialSequence info = new TutorialSequence("new-year-santa-bag", giftsHint, submitHint, progressHint);
        addTutorialSequence(info);
        setInfoSequence(info);
    }

    @Override
    public void close(Screen screen) {
        super.close(screen);
        dragSelect = null;
        selected.clear();
        updateSelection();
    }

    public void setPayload(SantaBagMenuPayload updated) {
        payload = updated;
        pendingRequest = null;
        selected.clear();

        rebuild();
        updateSelection();
    }

    public boolean matches(UUID requestId) {
        return pendingRequest != null && pendingRequest.equals(requestId);
    }

    private int getRemainingBagPoints() {
        return payload == null ? 0 : Math.max(0, payload.getTarget() - payload.getProgress());
    }

    private long getSelectedPoints() {
        return selected.stream()
                .mapToLong(id -> getGiftPoints(gifts.get(id)))
                .sum();
    }

    private int getGiftPoints(Gift gift) {
        return SantaBagContribution.points(payload.getGiftWeights(), gift.getRarity());
    }

    public void handleResult(SantaBagMenuPayload result) {
        if (!matches(result.getRequestId())) {
            return;
        }

        pendingRequest = null;
        payload = result;

        if (result.getAcceptedCount() > 0 && !result.isCanContribute()
                && result.getTarget() > 0 && result.getProgress() >= result.getTarget()) {
            if (Enginex.getCurrentScreen() == this) {
                close();
            }
            return;
        }

        rebuild();
        updateSelection();

        if (result.getError() != null && Enginex.getCurrentScreen() == this) {
            raiseError(result.getError());
        }
    }

    private void rebuild() {
        dragSelect = null;
        gifts.clear();

        if (payload.getGifts() != null) {
            for (Gift gift : payload.getGifts()) {
                gifts.put(gift.getId(), gift);
            }
        }

        selected.retainAll(gifts.keySet());
        selected.removeIf(this::isReserved);
        int remaining = getRemainingBagPoints();
        Iterator<UUID> iterator = selected.iterator();
        while (iterator.hasNext()) {
            Gift gift = gifts.get(iterator.next());
            if (remaining > 0) {
                remaining -= getGiftPoints(gift);
            } else {
                iterator.remove();
            }
        }

        scroll.clearChildren();
        slots.clear();
        highlighted.clear();

        for (Gift gift : gifts.values()) {
            Button slot = createSlot(gift);
            slots.put(gift.getId(), slot);
            scroll.addChild(slot);
        }

        heading.setTitle(SimulatorI18n.of(NewYearI18n.COMMON_YOUR_GIFTS_COUNT, gifts.size()));

        empty.setEnabled(gifts.isEmpty());
    }

    /** Слот подарка: модель, цена, рамка редкости; выбранный — цвет основной кнопки темы. */
    private Button createSlot(Gift gift) {
        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(64, 64))
                .setPos(new V3(0, 4))
                .setOriginAndAlign(Relative.TOP);

        display.apply(gift);

        Text price = new Text(gift.formatPrice())
                .setScale(0.8)
                .setPos(new V3(0, -6))
                .setOriginAndAlign(Relative.BOTTOM);

        Button slot = new Button()
                .setSize(new V3(88, 96))
                .setButtonColor(NewYearMenuTheme.ITEM)
                .setOutlineGradientHeight(1)
                .setOutlineGradientColor(HasRarityElement.fromRarity(gift.getRarity()))
                .addChild(display, price);

        if (isReserved(gift.getId())) {
            NewYearTooltips.itemWithNote(slot, () -> gift, () -> NewYearI18n.SANTA_RESERVED_GIFT);
            slot.addChild(new Text("\uE347")
                    .setOriginAndAlign(Relative.TOP_RIGHT)
                    .setPos(new V3(-5, 5))
                    .setColor(Palette.YELLOW_LIGHT)
                    .setInteractive(false));
        } else {
            NewYearTooltips.item(slot, gift);
        }

        slot.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (pendingRequest != null || payload == null || !payload.isCanContribute()) {
                return;
            }

            UUID id = gift.getId();
            if (isReserved(id)) {
                return;
            }
            boolean select = !selected.contains(id);
            if (isShiftDown()) {
                dragSelect = select;
                applyDragSelection(id);
                return;
            }

            if (select) {
                if (getSelectedPoints() >= getRemainingBagPoints()) {
                    raiseError(NewYearI18n.SANTA_SANTA_BAG_MENU_BAG_FULL);
                    return;
                }
                selected.add(id);
            } else {
                selected.remove(id);
            }

            updateSelection();
        });

        return slot;
    }

    private void updateDragSelection() {
        if (dragSelect == null) {
            return;
        }

        if (!Mouse.isButtonDown(0) || !isShiftDown() || Enginex.getCurrentScreen() != this
                || pendingRequest != null || payload == null || !payload.isCanContribute()) {
            dragSelect = null;
            return;
        }

        for (Map.Entry<UUID, Button> entry : slots.entrySet()) {
            if (entry.getValue().isHoveredOrHasHoveredChild()) {
                applyDragSelection(entry.getKey());
                return;
            }
        }
    }

    private void applyDragSelection(UUID id) {
        if (isReserved(id)) {
            return;
        }
        boolean changed = dragSelect
                ? getSelectedPoints() < getRemainingBagPoints() && selected.add(id)
                : selected.remove(id);
        if (changed) {
            updateSelection();
        }
    }

    private static boolean isShiftDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    private boolean isReserved(UUID id) {
        return payload != null && payload.getReservedGiftIds() != null && payload.getReservedGiftIds().contains(id);
    }

    private void updateSelection() {
        boolean enabled = pendingRequest == null && payload != null && payload.isCanContribute();

        int available = 0;
        for (Map.Entry<UUID, Button> entry : slots.entrySet()) {
            boolean reserved = isReserved(entry.getKey());
            if (!reserved) {
                available++;
            }
            UUID id = entry.getKey();
            boolean chosen = selected.contains(id);
            Button slot = entry.getValue();

            boolean selectionChanged = chosen ? highlighted.add(id) : highlighted.remove(id);
            if (selectionChanged) {
                slot.setButtonColor(chosen ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.ITEM);
            }
            boolean active = enabled && !reserved;
            if (slot.isActive() != active) {
                slot.setActiveInstant(active);
            }
        }

        all.setActiveInstant(enabled && selected.size() < available && getSelectedPoints() < getRemainingBagPoints());
        clear.setActiveInstant(enabled && !selected.isEmpty());
        handIn.setActiveInstant(enabled && !selected.isEmpty());

        count.setValue(SimulatorI18n.of(NewYearI18n.SANTA_SANTA_BAG_MENU_SELECTED_COUNT, selected.size()));
        if (payload != null) {
            int preview = getSelectedContribution();
            bagFill.setValue(preview > 0
                    ? SimulatorI18n.of(NewYearI18n.SANTA_SANTA_BAG_MENU_BAG_FILL_PREVIEW,
                            payload.getProgress(), payload.getTarget(), preview)
                    : SimulatorI18n.of(NewYearI18n.SANTA_SANTA_BAG_MENU_BAG_FILL,
                            payload.getProgress(), payload.getTarget()));
        }

        handIn.setText(pendingRequest != null
                ? NewYearI18n.SANTA_SANTA_BAG_MENU_SUBMITTING
                : NewYearI18n.SANTA_SANTA_BAG_MENU_SUBMIT);

        Text label = handIn.getTextElement();
        label.setScale(Math.min(1, (SUBMIT_WIDTH - 16) / Math.max(1, label.getSizeX())));

        bagFill.setScale(Math.min(1.4, Math.max(1, CONTENT - count.getSizeX() - INSET)
                / Math.max(1, bagFill.getSizeX())));
        updateBagProgress();
    }

    private void updateBagProgressColors() {
        Color fill = handIn.getButtonColor().getDefaultColor();
        if (!fill.equals(submittedFill.getColor())) {
            submittedFill.setColor(fill);
            previewFill.setColor(fill.lerpRGB(Palette.WHITE, 0.22));
        }
    }

    private int getSelectedContribution() {
        return (int) Math.min(getSelectedPoints(), getRemainingBagPoints());
    }

    private void updateBagProgress() {
        int target = payload == null ? 0 : Math.max(0, payload.getTarget());
        int submitted = target == 0 ? 0 : Math.max(0, Math.min(target, payload.getProgress()));
        int preview = getSelectedContribution();

        double innerWidth = CONTENT - BAR_INSET * 2;
        double innerHeight = BAR_HEIGHT - BAR_INSET * 2;
        double unitWidth = target > 0 ? innerWidth / target : 0;
        double submittedWidth = submitted * unitWidth;

        submittedFill.setPos(new V3(BAR_INSET, BAR_INSET))
                .setSize(new V3(submittedWidth, innerHeight))
                .setEnabled(submitted > 0);
        previewFill.setPos(new V3(BAR_INSET + submittedWidth, BAR_INSET))
                .setSize(new V3(preview * unitWidth, innerHeight))
                .setEnabled(preview > 0);
    }

    private void confirmSubmission() {
        if (pendingRequest != null || payload == null || !payload.isCanContribute() || selected.isEmpty()) {
            return;
        }

        final String worldId = payload.getWorldId();
        final Set<UUID> selection = new LinkedHashSet<>(selected);

        confirm(NewYearI18n.SANTA_SANTA_BAG_MENU_SUBMIT_CONFIRM, confirmed -> {
            if (!confirmed
                    || pendingRequest != null
                    || payload == null
                    || !worldId.equals(payload.getWorldId())
                    || !selection.equals(selected)
                    || !payload.isCanContribute()) {
                return;
            }

            submit(selection);
        });
    }

    private void submit(Set<UUID> selection) {
        pendingRequest = UUID.randomUUID();
        updateSelection();

        MessageService.get().sendJson(
                ContributeSantaBagRequest.CHANNEL,
                new ContributeSantaBagRequest(pendingRequest, payload.getWorldId(), new ArrayList<>(selection))
        );
    }

    private static Button action(String text) {
        return new Button(text).setButtonColor(NEUTRAL_BUTTON);
    }
}
