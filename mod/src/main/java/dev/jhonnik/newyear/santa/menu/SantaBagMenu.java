package dev.jhonnik.newyear.santa.menu;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.xdark.clientapi.gui.Screen;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.*;

public final class SantaBagMenu extends AbstractMenu {

    private final Map<UUID, Gift> gifts = new LinkedHashMap<>();
    private final Map<UUID, Button> slots = new LinkedHashMap<>();
    private final Set<UUID> selected = new LinkedHashSet<>();

    private final VerticalScrollView<GridLayout> scroll =
            new VerticalScrollView<>(GridLayout.class)
                    .setSize(new V3(792, 352));

    private final TitleElement heading =
            getTitleElement(NewYearI18n.SANTA_SANTA_BAG_MENU_YOUR_GIFTS, 792);

    private final Text count = new Text().setPos(new V3(14, 420));
    private final Text progress = new Text()
            .setPos(new V3(806, 420))
            .setOrigin(Relative.TOP_RIGHT);

    private final Text empty = new Text(NewYearI18n.SANTA_SANTA_BAG_MENU_NO_GIFTS)
            .setOriginAndAlign(Relative.CENTER);

    private final Button all = action(NewYearI18n.SANTA_SANTA_BAG_MENU_SELECT_ALL, 14, 180);
    private final Button clear = action(NewYearI18n.SANTA_SANTA_BAG_MENU_DESELECT, 202, 180);
    private final Button handIn = action(NewYearI18n.SANTA_SANTA_BAG_MENU_SUBMIT, 394, 412)
            .setButtonColor(NewYearMenuTheme.PRIMARY);

    private SantaBagMenuPayload payload;
    private UUID pendingRequest;

    public SantaBagMenu() {
        scroll.getLayout().setColumns(8).setSpacing(10);

        Container inventory = new Container()
                .setSize(new V3(792, 352))
                .setPos(new V3(14, 46))
                .addChild(new Wrapper(scroll), empty);

        heading.setPos(new V3(14, 14));

        CarvedRectangle panel = new CarvedRectangle()
                .setSize(new V3(820, 516))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.PANEL)
                .addChild(
                        heading,
                        inventory,
                        count,
                        progress,
                        all,
                        clear,
                        handIn
                );

        all.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (pendingRequest != null || payload == null || !payload.isCanContribute()) {
                return;
            }

            int limit = getFreeBagSlots();

            for (UUID id : gifts.keySet()) {
                if (selected.size() >= limit) {
                    break;
                }

                selected.add(id);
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

        handIn.registerEvent(
                ButtonLeftActionEvent.class,
                event -> confirmSubmission()
        );

        getRootElement().addChild(panel);
        setHeader(NewYearI18n.SANTA_SANTA_BAG_MENU_TITLE);
        getHeader().getBackgroundCarved()
                .setCarveSize(2)
                .setOutline(2);
        TutorialSequence info = new TutorialSequence("new-year-santa-bag");
        addTutorialSequence(info);
        setInfoSequence(info);

    }

    @Override
    public void close(Screen screen) {
        super.close(screen);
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

    private int getFreeBagSlots() {
        return payload == null ? 0 : Math.max(0, payload.getTarget() - payload.getProgress());
    }

    public void handleResult(SantaBagMenuPayload result) {
        if (!matches(result.getRequestId())) {
            return;
        }

        pendingRequest = null;
        payload = result;

        rebuild();
        updateSelection();

        if (result.getError() != null && Enginex.getCurrentScreen() == this) {
            raiseError(result.getError());
        }
    }

    private void rebuild() {
        gifts.clear();

        if (payload.getGifts() != null) {
            for (Gift gift : payload.getGifts()) {
                gifts.put(gift.getId(), gift);
            }
        }

        selected.retainAll(gifts.keySet());
        int limit = getFreeBagSlots();
        Iterator<UUID> iterator = selected.iterator();

        while (selected.size() > limit && iterator.hasNext()) {
            iterator.next();
            iterator.remove();
        }

        scroll.clearChildren();
        slots.clear();

        for (Gift gift : gifts.values()) {
            Button slot = createSlot(gift);
            slots.put(gift.getId(), slot);
            scroll.addChild(slot);
        }

        heading.setTitle(SimulatorI18n.of(NewYearI18n.COMMON_YOUR_GIFTS_COUNT, gifts.size()));
        progress.setValue(SimulatorI18n.of(NewYearI18n.SANTA_SANTA_BAG_MENU_BAG_FILL, payload.getProgress(), payload.getTarget()));

        empty.setEnabled(gifts.isEmpty());
    }

    private Button createSlot(Gift gift) {
        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(64, 64))
                .setPos(new V3(0, 4))
                .setOriginAndAlign(Relative.TOP);

        display.apply(gift);

        Text price = new Text(gift.getFinalPrice().getFormatted())
                .setScale(0.8)
                .setPos(new V3(0, -6))
                .setOriginAndAlign(Relative.BOTTOM);

        Button slot = new Button()
                .setSize(new V3(88, 96))
                .setButtonColor(NewYearMenuTheme.ITEM)
                .setOutlineGradientHeight(1)
                .setOutlineGradientColor(HasRarityElement.fromRarity(gift.getRarity()))
                .addChild(display, price);

        NewYearTooltips.item(slot, gift);

        slot.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (pendingRequest != null || payload == null || !payload.isCanContribute()) {
                return;
            }

            if (selected.contains(gift.getId())) {
                selected.remove(gift.getId());
            } else {
                if (selected.size() >= getFreeBagSlots()) {
                    raiseError(NewYearI18n.SANTA_SANTA_BAG_MENU_BAG_FULL);
                    return;
                }

                selected.add(gift.getId());
            }

            updateSelection();
        });

        return slot;
    }

    private void updateSelection() {
        boolean enabled = pendingRequest == null && payload != null && payload.isCanContribute();

        for (Map.Entry<UUID, Button> entry : slots.entrySet()) {
            boolean chosen = selected.contains(entry.getKey());
            Button slot = entry.getValue();

            slot.setButtonColor(chosen ? NewYearMenuTheme.PRIMARY : NewYearMenuTheme.ITEM);

            slot.setOutline(chosen ? 0 : 2);
            slot.setOutlineGradientHeight(chosen ? 0 : 1);
            slot.setActiveInstant(enabled);
        }

        all.setActiveInstant(enabled && selected.size() < Math.min(gifts.size(), getFreeBagSlots()));
        clear.setActiveInstant(enabled && !selected.isEmpty());
        handIn.setActiveInstant(enabled && !selected.isEmpty());

        count.setValue(SimulatorI18n.of(NewYearI18n.SANTA_SANTA_BAG_MENU_SELECTED_COUNT, selected.size()));

        handIn.setText(
                pendingRequest != null
                        ? NewYearI18n.SANTA_SANTA_BAG_MENU_SUBMITTING
                        : SimulatorI18n.of(NewYearI18n.SANTA_SANTA_BAG_MENU_SUBMIT_COUNT, selected.size())
        );
    }

    private void confirmSubmission() {
        if (pendingRequest != null || payload == null || !payload.isCanContribute() || selected.isEmpty()) {
            return;
        }

        final String worldId = payload.getWorldId();
        final Set<UUID> selection = new LinkedHashSet<>(selected);

        confirm(
                NewYearI18n.SANTA_SANTA_BAG_MENU_SUBMIT_CONFIRM,
                confirmed -> {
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

        try {
            MessageService.get().sendJson(
                    ContributeSantaBagRequest.CHANNEL,
                    new ContributeSantaBagRequest(
                            pendingRequest,
                            payload.getWorldId(),
                            new ArrayList<>(selection)
                    )
            );
        } catch (RuntimeException exception) {
            pendingRequest = null;
            updateSelection();

            raiseError(NewYearI18n.SANTA_SANTA_BAG_MENU_REQUEST_FAILED);
        }
    }

    private static Button action(
            String text,
            double x,
            double width
    ) {
        return new Button(text)
                .setSize(new V3(width, 38))
                .setPos(new V3(x, 464))
                .setButtonColor(NEUTRAL_BUTTON);
    }
}
