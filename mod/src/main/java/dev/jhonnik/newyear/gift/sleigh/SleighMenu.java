package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.block.BlockElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.WeakHashMap;

public final class SleighMenu extends AbstractMenu {

    private static final double WIDTH = 300;
    private static final double ORDER_WIDTH = WIDTH - 14;
    private final SleighManager manager;
    private final Text wood = muted();
    private final Text hint = muted();
    private final Text status = muted();
    private final Text nextOrder = muted();
    private final ProgressBar fuel = new ProgressBar()
            .setSize(new V3(WIDTH, 24)).setCarveSize(2).setInset(2);
    private final VerticalScrollView<VerticalLayout> orders =
    new VerticalScrollView<>(VerticalLayout.class).setSize(new V3(ORDER_WIDTH, 256));
    private final List<OrderRow> orderRows = new ArrayList<>();
    private boolean ordersInitialized;
    private Button pendingButton;
    private final Map<Button, Boolean> buttonStates = new WeakHashMap<>();
    private final Button refuelOne;
    private final Button refuelTen;
    private final Button normal;
    private final Button contracted;

    public SleighMenu(SleighManager manager) {
        this.manager = manager;
        fuel.setColor(NewYearMenuTheme.CARD);
        fuel.getBar().setColor(Palette.GREEN);
        refuelOne = button(NewYearI18n.SLEIGH_REFUEL_ONE, () -> manager.refuel(1));
        refuelTen = button(NewYearI18n.SLEIGH_REFUEL_TEN, () -> manager.refuel(10));
        normal = button(NewYearI18n.SLEIGH_GIFT_DELIVERY_BUTTON, () -> manager.start(false));
        contracted = button(NewYearI18n.SLEIGH_ORDERS_DELIVERY_BUTTON, () -> manager.start(true));
        normal.setButtonColor(NewYearMenuTheme.PRIMARY);
        contracted.setButtonColor(NewYearMenuTheme.PRIMARY);
        orders.getLayout().setSpacing(8);
        orders.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        orders.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
        normal.setSizeX(WIDTH);
        contracted.setSizeX(WIDTH);
        wood.setClientAutoSkip(WIDTH / 1.6);
        hint.setClientAutoSkip(WIDTH / 1.6);
        nextOrder.setClientAutoSkip(WIDTH / 1.6);
        status.setClientAutoSkip((WIDTH * 2 + 70) / 1.6);
        VerticalLayout preparation = new VerticalLayout().setSpacing(14).addChild(
                panel(NewYearI18n.SLEIGH_PREPARATION, new VerticalLayout().setSpacing(10).addChild(
                fuel, wood, new HorizontalLayout().setSpacing(8).addChild(refuelOne, refuelTen))),
                panel(NewYearI18n.SLEIGH_DEPARTURE, new VerticalLayout().setSpacing(10).addChild(
                hint, normal, contracted)));
        getRootElement().addChild(new HorizontalLayout().setSpacing(14).addChild(
                preparation,
                panel(NewYearI18n.SLEIGH_ORDERS, new VerticalLayout().setSpacing(10).addChild(
                new Wrapper(orders), nextOrder))), status);
        setHeader(NewYearI18n.SLEIGH_MENU_TITLE);
    }

    private static Text muted() {
        return new Text().setScale(0.8).setColor(NewYearMenuTheme.MUTED);
    }

    private static BlockElement<VerticalLayout> panel(String title, VerticalLayout content) {
        BlockElement<VerticalLayout> panel = AbstractMenu.getBlock(title, WIDTH, content);
        panel.setInset(14).setColor(NewYearMenuTheme.PANEL);
        return panel;
    }

    private Button button(String text, Runnable action) {
        Button button = new Button().setText(text).setSize(new V3((WIDTH - 8) / 2, 34))
                .setButtonColor(NewYearMenuTheme.NEUTRAL);
        button.getTextElement().setScale(0.85);
        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (manager.isPending()) {
                return;
            }
            pendingButton = button;
            action.run();
        });
        return button;
    }

    public void render(SleighPayload.View view, boolean pending) {
        if (!pending) {
            pendingButton = null;
        }
        boolean available = !view.isFlying();
        boolean stationAllowed = !view.isRequireNearStation() || view.isNearStation();
        boolean canLaunch = available && stationAllowed;
        boolean hasFuel = view.isUnlimitedFuel() || view.getFuel() > 0;
        boolean canRefuel = available && !view.isUnlimitedFuel() && view.getFuel() < view.getCapacity();
        setActionActive(refuelOne, canRefuel);
        setActionActive(refuelTen, canRefuel);
        fuel.setProgressInstant(view.isUnlimitedFuel() ? 1 : view.getCapacity() <= 0 ? 0
                : Math.max(0, Math.min(1, view.getFuel() / view.getCapacity())));
        fuel.setText(view.isUnlimitedFuel() ? NewYearI18n.SLEIGH_UNLIMITED_FUEL
                : SimulatorI18n.of(NewYearI18n.SLEIGH_FUEL_CAPACITY, String.format(Locale.ROOT, "%.1f", view.getFuel()), String.format(Locale.ROOT, "%.0f", view.getCapacity())));
        wood.setValue(view.isUnlimitedFuel() ? NewYearI18n.SLEIGH_NO_REFUEL_REQUIRED
                : SimulatorI18n.of(NewYearI18n.SLEIGH_WOOD_LEVEL, view.getWoodLevel()));
        String departureHint = view.isUnlimitedFuel() ? NewYearI18n.SLEIGH_FREE_FUEL_DEPARTURE
                : NewYearI18n.SLEIGH_FUEL_DEPARTURE;
        boolean departureAllowed = view.isNight() || view.isGuideDepartureAllowed();
        hint.setValue(!stationAllowed ? NewYearI18n.SLEIGH_APPROACH_STATION
                : departureAllowed ? departureHint
                : NewYearI18n.SLEIGH_NIGHT_DEPARTURE);
        setActionActive(normal, canLaunch && departureAllowed && hasFuel);
        boolean ready = false;
        boolean sameOrders = ordersInitialized && orderRows.size() == view.getOrders().size();
        if (sameOrders) {
            for (int i = 0; i < orderRows.size(); i++) {
                if (!Objects.equals(orderRows.get(i).id, view.getOrders().get(i).getId())) {
                    sameOrders = false;
                    break;
                }
            }
        }
        if (!sameOrders) {
            double progress = orders.getScrollProgress();
            orders.clearChildren();
            orderRows.clear();
            for (SleighPayload.OrderView order : view.getOrders()) {
                OrderRow row = new OrderRow(order);
                orderRows.add(row);
                orders.addChild(row.layout);
            }
            if (orderRows.isEmpty()) {
                orders.addChild(new VerticalLayout().setSpacing(8).addChild(
                        new Text(NewYearI18n.SLEIGH_NO_ORDERS).setColor(Palette.WHITE),
                        muted().setValue(NewYearI18n.SLEIGH_AUTOMATIC_ORDERS)));
            }
            ordersInitialized = true;
            orders.setScrollProgress(progress);
        }
        for (int i = 0; i < orderRows.size(); i++) {
            SleighPayload.OrderView order = view.getOrders().get(i);
            ready |= order.isReady();
            orderRows.get(i).update(order, available);
        }
        setActionActive(contracted, canLaunch && view.isNight() && hasFuel && ready);
        nextOrder.setValue(SimulatorI18n.of(NewYearI18n.SLEIGH_NEXT_ORDER, Math.max(0, view.getNextOrderMillis() / 1000)));
        status.setValue(pending ? NewYearI18n.SLEIGH_ACTION_PENDING : view.getMessage() == null ? "" : view.getMessage());
    }

    void updateCountdown(SleighPayload.View view, long sinceUpdate) {
        long remaining = Math.max(0, view.getNextOrderMillis() - (long) (sinceUpdate * view.getOrderTimerRate()));
        nextOrder.setValue(view.getOrderTimerRate() == 0 ? NewYearI18n.SLEIGH_ORDER_SLOTS_FULL
                : SimulatorI18n.of(NewYearI18n.SLEIGH_NEXT_ORDER, remaining / 1000));
    }

    private void setActionActive(Button button, boolean available) {
        boolean active = available && button != pendingButton;
        if (!Objects.equals(buttonStates.get(button), active)) {
            buttonStates.put(button, active);
            button.setActiveInstant(active);
        }
    }

    private final class OrderRow {

        private final UUID id;
        private final Text name = new Text().setScale(0.9).setColor(Palette.WHITE);
        private final Text details = muted();
        private final Text state = new Text().setScale(0.75);
        private final Button cancel;
        private final VerticalLayout layout;

        private OrderRow(SleighPayload.OrderView order) {
            id = order.getId();
            name.setClientAutoSkip((ORDER_WIDTH - 20) / 1.8);
            cancel = new Button().setText(NewYearI18n.SLEIGH_CANCEL).setSize(new V3(116, 26))
                    .setButtonColor(NewYearMenuTheme.NEUTRAL);
            cancel.registerEvent(ButtonLeftActionEvent.class, event -> {
                if (manager.isPending()) {
                    return;
                }
                pendingButton = cancel;
                manager.cancelOrder(id);
            });
            layout = new VerticalLayout().setSpacing(6).setInset(10)
                    .setColor(NewYearMenuTheme.CARD).addChild(
                    name, new HorizontalLayout().setSpacing(10).addChild(details, state), cancel);
            layout.setSizeX(ORDER_WIDTH);
        }

        private void update(SleighPayload.OrderView order, boolean available) {
            name.setValue(order.getGiftName());
            details.setValue(SimulatorI18n.of(NewYearI18n.SLEIGH_ORDER_BONUS, Math.round(order.getBonus() * 100)));
            state.setValue(order.isReady() ? NewYearI18n.SLEIGH_READY : NewYearI18n.SLEIGH_CRAFT);
            state.setColor(order.isReady() ? Palette.GREEN : Palette.YELLOW_LIGHT);
            setActionActive(cancel, available);
        }
    }
}
