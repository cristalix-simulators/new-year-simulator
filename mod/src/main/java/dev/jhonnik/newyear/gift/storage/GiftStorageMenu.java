package dev.jhonnik.newyear.gift.storage;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.confirmation.ConfirmEvent;
import dev.matswuuu.simulator.element.confirmation.ConfirmationElement;
import dev.matswuuu.simulator.element.confirmation.ConfirmationModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import dev.xdark.clientapi.gui.Screen;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.HoverEvent;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.ButtonRightActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.NonNull;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.*;

public class GiftStorageMenu extends AbstractMenu {

    private static final double INSET = 14;
    private static final V3 PANEL_SIZE = new V3(838, 620);
    private static final double CONTENT_WIDTH = PANEL_SIZE.getX() - INSET * 2;
    private static final V3 SLOT_SIZE = new V3(92, 92);
    private static final V3 SCROLL_SIZE = new V3(CONTENT_WIDTH - 14, 430);

    private final Text storageCountText = new Text();
    private final Text inventoryCountText = new Text();

    private final Text selectedText = new Text()
            .setColor(NewYearMenuTheme.MUTED)
            .setOriginAndAlign(Relative.LEFT);

    private final Text deletionText = new Text()
            .setColor(NewYearMenuTheme.MUTED)
            .setOriginAndAlign(Relative.RIGHT);

    private final Text emptyText = new Text("Склад пуст")
            .setScale(1.25)
            .setOriginAndAlign(Relative.CENTER);

    private final VerticalScrollView<GridLayout> giftScroll =
            new VerticalScrollView<>(GridLayout.class)
                    .setSize(SCROLL_SIZE);

    private final Button takeButton = new Button()
            .setSize(new V3(CONTENT_WIDTH, 38))
            .setButtonColor(NewYearMenuTheme.PRIMARY);

    private final Set<UUID> selectedGiftIds = new LinkedHashSet<>();
    private final Set<UUID> deletionGiftIds = new LinkedHashSet<>();
    private final Map<UUID, Button> giftButtons = new HashMap<>();

    private final ConfirmationModal deleteConfirmationModal;

    private GiftStoragePayload payload;

    public GiftStorageMenu() {
        giftScroll.getLayout()
                .setColumns(8)
                .setSpacing(8);

        ConfirmationElement confirmation = new ConfirmationElement();
        confirmation.setMessage("Удалить выбранные подарки безвозвратно?");

        confirmation.registerEvent(ConfirmEvent.class, event -> {
            if (event.isConfirmed()) {
                deleteSelected();
            }
        });

        deleteConfirmationModal = new ConfirmationModal(confirmation);
        addModal(deleteConfirmationModal);

        takeButton.registerEvent(
                ButtonLeftActionEvent.class,
                event -> submitAction()
        );

        Container counters = new Container().setSize(new V3(CONTENT_WIDTH, 24));

        storageCountText
                .setPos(new V3(0, 0))
                .setOriginAndAlign(Relative.LEFT);

        inventoryCountText
                .setPos(new V3(0, 0))
                .setOriginAndAlign(Relative.RIGHT);

        counters.addChild(storageCountText, inventoryCountText);

        Container selectionHints = new Container()
                .setSize(new V3(CONTENT_WIDTH, 20))
                .addChild(selectedText, deletionText);

        Container scrollArea = new Container()
                .setSize(SCROLL_SIZE)
                .addChild(new Wrapper(giftScroll), emptyText);

        UIHintElement giftsHint = new UIHintElement("gifts", scrollArea)
                .setText("@color@Нажмите §r\uE3FE @color@ЛКМ на подарок, чтобы выбрать его для переноса в инвентарь.\n\n" + "@color@Нажмите §r\uE3FF @color@ПКМ, чтобы выбрать подарок для удаления. " + "Для переноса нужны свободные места в инвентаре")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        VerticalLayout content = new VerticalLayout()
                .setSpacing(10)
                .setPos(new V3(INSET, INSET))
                .addChild(counters, selectionHints, giftsHint);

        takeButton.setOriginAndAlign(Relative.BOTTOM);

        UIHintElement actionHint = new UIHintElement("action", takeButton)
                .setText("@color@Нажмите §r\uE3FE @color@ЛКМ, чтобы забрать выбранные подарки. " + "Если выбраны подарки для удаления, кнопка предложит подтвердить удаление")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        actionHint
                .setOverrideOrigin(Relative.BOTTOM)
                .setOverrideAlign(Relative.BOTTOM)
                .setPos(new V3(0, -INSET))
                .setOriginAndAlign(Relative.BOTTOM);

        CarvedRectangle panel = new CarvedRectangle()
                .setSize(PANEL_SIZE)
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.PANEL)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .addChild(content, actionHint);

        getRootElement().addChild(panel);
        setHeader("Склад подарков");
        getHeader().getBackgroundCarved()
                .setCarveSize(2)
                .setOutline(2);

        TutorialSequence sequence = new TutorialSequence("new-year-gift-storage");
        sequence.addHint(giftsHint, actionHint);
        NewYearTooltips.text(takeButton,
                () -> getActionTooltip(deletionGiftIds.size(), getFreeInventorySlots(), selectedGiftIds.size()));

        NewYearTooltips.text(
                storageCountText,
                "Склад подарков\n§7Количество подарков на складе и его вместимость."
        );

        NewYearTooltips.text(
                inventoryCountText,
                "Инвентарь подарков\n§7Занятые места и максимальное количество подарков."
        );

        NewYearTooltips.text(
                selectedText,
                "Выбор подарков\n§7\uE3FE — выбрать подарок для переноса в инвентарь."
        );

        NewYearTooltips.text(
                deletionText,
                "Удаление подарков\n§7\uE3FF — отметить подарок для удаления."
        );

        addTutorialSequence(sequence);
        setInfoSequence(sequence);
    }

    @Override
    public void close(Screen screen) {
        super.close(screen);
        selectedGiftIds.clear();
        deletionGiftIds.clear();
        giftButtons.keySet().forEach(this::updateGiftButton);
        updateTakeButton();
    }

    public void setPayload(GiftStoragePayload payload) {
        this.payload = payload;

        Set<UUID> availableIds = new HashSet<>();

        if (payload != null && payload.getGifts() != null) {
            payload.getGifts().forEach(gift -> availableIds.add(gift.getId()));
        }

        selectedGiftIds.retainAll(availableIds);
        deletionGiftIds.retainAll(availableIds);
        trimSelectedGiftsToInventoryCapacity();

        render();
    }

    private void render() {
        giftScroll.clearChildren();
        giftButtons.clear();

        if (payload == null) {
            storageCountText.setValue("Склад: §f0 / 100");
            inventoryCountText.setValue("Инвентарь: §f0 / 3");
            emptyText.setEnabled(true);
            updateTakeButton();
            return;
        }

        Collection<Gift> gifts = payload.getGifts() == null
                ? Collections.emptySet()
                : payload.getGifts();

        storageCountText.setValue(
                "Склад: §f" + gifts.size() + "§7 / §f" + payload.getStorageCapacity()
        );

        inventoryCountText.setValue(
                "Инвентарь: §f" + payload.getInventoryCount() + "§7 / §f" + payload.getInventoryLimit()
        );

        emptyText.setEnabled(gifts.isEmpty());

        for (Gift gift : gifts) {
            Button slot = createGiftSlot(gift);

            giftButtons.put(gift.getId(), slot);
            giftScroll.addChild(slot);
        }

        updateTakeButton();
    }

    private Button createGiftSlot(Gift gift) {
        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(56, 56))
                .setPos(new V3(0, 10))
                .setOriginAndAlign(Relative.TOP);

        display.apply(gift);

        Text price = new Text("§a" + gift.getFinalPrice().getFormatted())
                .setScale(0.85)
                .setPos(new V3(0, -6))
                .setOriginAndAlign(Relative.BOTTOM);

        Button slot = new Button()
                .setSize(SLOT_SIZE)
                .setButtonColor(getGiftButtonColor(gift.getId()))
                .setOutlineGradientHeight(0.6)
                .setOutlineGradientColor(HasRarityElement.fromRarity(gift.getRarity()))
                .addChild(display, price);

        NewYearTooltips.item(
                slot,
                gift
        );

        slot.registerEvent(
                ButtonLeftActionEvent.class,
                event -> toggleGiftSelection(gift.getId())
        );

        slot.registerEvent(
                ButtonRightActionEvent.class,
                event -> toggleGiftDeletion(gift.getId())
        );

        slot.registerEvent(HoverEvent.class, event -> {
            if (!event.isHover()) {
                return;
            }
            if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) && !Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)) {
                return;
            }

            if (Mouse.isButtonDown(1)) {
                toggleGiftDeletion(gift.getId());
            } else if (Mouse.isButtonDown(0)) {
                if (!selectedGiftIds.contains(gift.getId()) && selectedGiftIds.size() >= getFreeInventorySlots()) {
                    return;
                }

                toggleGiftSelection(gift.getId());
            }
        });

        return slot;
    }

    private void toggleGiftSelection(UUID giftId) {
        if (!deletionGiftIds.isEmpty()) {
            return;
        }

        if (selectedGiftIds.contains(giftId)) {
            selectedGiftIds.remove(giftId);
        } else {
            if (selectedGiftIds.size() >= getFreeInventorySlots()) {
                raiseError("§cВ инвентаре подарков нет свободных слотов");
                return;
            }

            selectedGiftIds.add(giftId);
        }

        updateGiftButton(giftId);
        updateTakeButton();
    }

    private void toggleGiftDeletion(UUID giftId) {
        if (!selectedGiftIds.isEmpty()) {
            return;
        }

        if (deletionGiftIds.contains(giftId)) {
            deletionGiftIds.remove(giftId);
        } else {
            deletionGiftIds.add(giftId);
        }

        updateGiftButton(giftId);
        updateTakeButton();
    }

    private ButtonColor getGiftButtonColor(UUID giftId) {
        if (deletionGiftIds.contains(giftId)) {
            return ButtonColor.RED_62;
        }

        if (selectedGiftIds.contains(giftId)) {
            return NewYearMenuTheme.PRIMARY;
        }

        return NewYearMenuTheme.SELECTABLE;
    }

    private void updateGiftButton(UUID giftId) {
        Button button = giftButtons.get(giftId);

        if (button != null) {
            button.setButtonColorInstant(getGiftButtonColor(giftId));
        }
    }

    private int getFreeInventorySlots() {
        if (payload == null) {
            return 0;
        }

        return Math.max(
                0,
                payload.getInventoryLimit() - payload.getInventoryCount()
        );
    }

    private void trimSelectedGiftsToInventoryCapacity() {
        int maxSelected = getFreeInventorySlots();
        Iterator<UUID> iterator = selectedGiftIds.iterator();

        while (selectedGiftIds.size() > maxSelected && iterator.hasNext()) {
            iterator.next();
            iterator.remove();
        }
    }

    private void updateTakeButton() {
        int selectedCount = selectedGiftIds.size();
        int deletionCount = deletionGiftIds.size();
        int freeInventorySlots = getFreeInventorySlots();
        selectedText.setValue(
                "\uE3FE §7Выбрать" + (selectedCount == 0
                        ? ""
                        : ": §b" + selectedCount)
        );

        deletionText.setValue(
                "\uE3FF §7Удалить" + (deletionCount == 0
                        ? ""
                        : ": §c" + deletionCount)
        );

        if (payload == null) {
            takeButton.setText("Загрузка...");
            takeButton.setButtonColorInstant(NewYearMenuTheme.NEUTRAL);
            takeButton.setActiveInstant(false);
            return;
        }

        if (deletionCount > 0) {
            takeButton.setText("Удалить выбранные: " + deletionCount);
            takeButton.setButtonColorInstant(ButtonColor.RED);
            takeButton.setActiveInstant(true);
            return;
        }

        if (freeInventorySlots == 0) {
            takeButton.setText("Инвентарь подарков заполнен");
            takeButton.setButtonColorInstant(NewYearMenuTheme.NEUTRAL);
            takeButton.setActiveInstant(false);
            return;
        }

        if (selectedCount == 0) {
            takeButton.setText("Выберите подарки");
            takeButton.setButtonColorInstant(NewYearMenuTheme.NEUTRAL);
            takeButton.setActiveInstant(false);
            return;
        }

        takeButton.setText("Взять выбранные: " + selectedCount + " §7(мест: " + freeInventorySlots + ")");
        takeButton.setButtonColorInstant(NewYearMenuTheme.PRIMARY);
        takeButton.setActiveInstant(true);
    }

    private @NonNull String getActionTooltip(int deletionCount, int freeInventorySlots, int selectedCount) {
        String actionTooltip;

        if (payload == null) {
            actionTooltip = "Склад подарков\n§7Данные загружаются.";
        } else if (deletionCount > 0) {
            actionTooltip = "Удалить подарки\n§7Выбрано: §f" + deletionCount + "\n§cУдаление безвозвратное; потребуется подтверждение.";
        } else if (freeInventorySlots == 0) {
            actionTooltip = "Инвентарь заполнен\n§7Освободите место для подарков.";
        } else if (selectedCount == 0) {
            actionTooltip = "Забрать подарки\n§7Сначала выберите подарки левой кнопкой мыши.";
        } else {
            actionTooltip = "Забрать подарки\n§7Выбрано: §f" + selectedCount + "\n§7Свободных мест: §f" + freeInventorySlots;
        }
        return actionTooltip;
    }

    private void submitAction() {
        if (!takeButton.isActive()) {
            return;
        }

        if (!deletionGiftIds.isEmpty()) {
            deleteConfirmationModal.open();
            return;
        }

        withdrawSelected();
    }

    private void withdrawSelected() {
        if (selectedGiftIds.isEmpty() || !takeButton.isActive()) {
            return;
        }

        takeButton.setActiveInstant(false);
        takeButton.setText("Перемещаем...");

        MessageService.get().sendJson(
                NewYearChannel.WITHDRAW_GIFTS_FROM_STORAGE,
                new WithdrawGiftsFromStoragePayload(
                        new HashSet<>(selectedGiftIds)
                )
        );
    }

    private void deleteSelected() {
        if (deletionGiftIds.isEmpty() || !takeButton.isActive()) {
            return;
        }

        takeButton.setActiveInstant(false);
        takeButton.setText("Удаляем...");

        MessageService.get().sendJson(
                NewYearChannel.DELETE_GIFTS_FROM_STORAGE,
                new DeleteGiftsFromStoragePayload(
                        new HashSet<>(deletionGiftIds)
                )
        );
    }
}
