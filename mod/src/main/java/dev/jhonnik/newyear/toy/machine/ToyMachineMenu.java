package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.NewYearSound;
import gg.cristalix.enginex.sound.SoundPlayer;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.ResourceLayout;
import dev.matswuuu.simulator.element.amount.AmountInput;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.number.BigNumber;
import dev.xdark.clientapi.gui.Screen;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.LayoutRescaleEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.*;

public final class ToyMachineMenu extends AbstractMenu {

    private final ToyMachinePossibleToys possibleToys = new ToyMachinePossibleToys();
    private final double contentWidth = possibleToys.getSizeX();
    private final CarvedRectangle panel = new CarvedRectangle().setCarveSize(4)
            .setColor(NewYearMenuTheme.PANEL).setOutlineColor(NewYearMenuTheme.BORDER);
    private final CarvedRectangle lockFooter = new CarvedRectangle()
            .setColor(AbstractMenu.BACKGROUND_COLOR)
            .setSize(new V3(contentWidth + 28, 38))
            .setEnabled(false)
            .addChild(new Text(SimulatorI18n.of(SimulatorI18n.LOOTBOX_LOCK))
                    .setPos(new V3(14, 0))
                    .setOriginAndAlign(Relative.LEFT));
    private final VerticalLayout content = new VerticalLayout().setSpacing(14)
            .setPos(new V3(14, 14));
    private final ResourceLayout balanceLayout = new ResourceLayout();
    private final AmountInput amountInput = new AmountInput();
    private final Button freeSpin = button("", 0, 0, contentWidth, 38)
            .setButtonColorInstant(ButtonColor.GREEN);
    private final Button take = button("", 0, 0, contentWidth, 38)
            .setButtonColorInstant(NewYearMenuTheme.PRIMARY);
    private final ToyMachineResultModal resultModal =
            new ToyMachineResultModal(this::dismissResults);
    private ToyMachineMenuPayload.View view;
    private ToyMachineMenuPayload.Request pending;
    private int maxAmount = 1;
    private int renderedRevision = Integer.MIN_VALUE;
    private boolean renderedBanEnabled;
    private long receivedAt;
    private long lastSendAt;
    private long renderedFreeSeconds = -1;
    private boolean animating;
    private boolean revealed;
    private boolean closed;

    public ToyMachineMenu() {
        enableStack = false;
        setHeader(NewYearI18n.TOY_TOY_MACHINE_MENU_TITLE);
        balanceLayout.setPos(new V3(-14, 0)).setOriginAndAlign(Relative.RIGHT);
        getHeader().getBackgroundCarved().addChild(balanceLayout);

        amountInput.setMin(new BigNumber(1));
        amountInput.setMax(new BigNumber(1));
        amountInput.setSize(new V3(contentWidth, 38));
        amountInput.setAmount(new BigNumber(1));

        content.addChild(
                getBlock(getTitleElement(NewYearI18n.TOY_TOY_MACHINE_MENU_POSSIBLE_TOYS, contentWidth), possibleToys),
                getBlock(getTitleElement("i18n.simulator.shop.quantity_tooltip", contentWidth), amountInput),
                freeSpin,
                take
        );
        content.registerEvent(LayoutRescaleEvent.class, event -> resizePanel());
        panel.addChild(content);
        resizePanel();
        getRootElement().addChild(panel);
        getRootElement().addChild(lockFooter);
        addModal(resultModal);

        UIHintElement toysHint = new UIHintElement("toys").follow(possibleToys)
                .setText(NewYearI18n.TOY_TUTORIAL_TOYS)
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        UIHintElement freeSpinHint = new UIHintElement("free-spin").follow(freeSpin)
                .setText(NewYearI18n.TOY_TUTORIAL_FREE_SPIN)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
        UIHintElement takeHint = new UIHintElement("take").follow(take)
                .setText(NewYearI18n.TOY_TUTORIAL_TAKE)
                .setTextOriginAndAlign(Relative.BOTTOM, Relative.TOP);
        panel.addChild(toysHint, freeSpinHint, takeHint);
        TutorialSequence tutorial = new TutorialSequence("new-year-toy-machine", toysHint, freeSpinHint, takeHint);
        addTutorialSequence(tutorial);
        setInfoSequence(tutorial);

        freeSpin.registerEvent(ButtonLeftActionEvent.class, event -> spinForFree());
        take.registerEvent(ButtonLeftActionEvent.class, event -> take());
        registerEvent(PreRenderEvent.class, event -> {
            possibleToys.tick();
            if (pending != null && !closed
                    && System.nanoTime() - lastSendAt >= 5_000_000_000L) {
                transmit();
            }
            render();
        });
        render();
    }

    private void resizePanel() {
        panel.setSize(new V3(contentWidth + 28, content.getSizeY() + 28));
    }

    private static Button button(String value, double x, double y, double width, double height) {
        return new Button(value).setPos(new V3(x, y))
                .setSize(new V3(width, height)).setButtonColorInstant(NewYearMenuTheme.NEUTRAL);
    }

    public boolean hasSession(UUID sessionId) {
        return view != null && Objects.equals(view.getSessionId(), sessionId);
    }

    public void setView(ToyMachineMenuPayload.View incoming) {
        if (incoming == null || incoming.getSessionId() == null) {
            return;
        }
        boolean fresh = !hasSession(incoming.getSessionId());
        if (fresh) {
            resultModal.hide();
            possibleToys.reset();
            possibleToys.resetScroll();
            pending = null;
            animating = revealed = closed = false;
            renderedRevision = Integer.MIN_VALUE;
            amountInput.setAmount(new BigNumber(1));
            setHeader(incoming.getTitle());
            getHeader().getBackgroundCarved().addChild(balanceLayout);
        }
        boolean reply = pending != null
                && Objects.equals(pending.getRequestId(), incoming.getRequestId());
        ToyMachineMenuPayload.Action completedAction = reply ? pending.getAction() : null;
        if (reply) {
            pending = null;
        }
        if (fresh || incoming.getRevision() >= view.getRevision()) {
            view = incoming;
            receivedAt = System.nanoTime();
            balanceLayout.setResources(view.getBalances());
        }
        if (reply && (completedAction == ToyMachineMenuPayload.Action.TAKE
                || completedAction == ToyMachineMenuPayload.Action.FREE_SPIN)
                && incoming.getError() == null && !incoming.getClaimedSlots().isEmpty()) {
            final List<Toy> results = new ArrayList<>(incoming.getResults());
            Set<String> bannedNames = new HashSet<>();
            for (ToyMachineMenuPayload.Slot slot : incoming.getSlots()) {
                if (slot.isBanned()) {
                    bannedNames.add(slot.getName());
                }
            }
            int skippedCount = incoming.getSkippedCount();
            animating = true;
            possibleToys.animate(incoming.getClaimedSlots(), incoming.getAnimationMillis(), () -> {
                if (closed) {
                    return;
                }
                animating = false;
                revealed = true;
                resultModal.show(results, bannedNames, skippedCount);
                SoundPlayer.play(NewYearSound.SUCCESS, 0.5f, 1.0f);
                render();
            });
        } else if (!animating && !revealed && pending == null) {
            if (completedAction == ToyMachineMenuPayload.Action.SET_BANNED
                    && renderedBanEnabled == view.isBanEnabled()
                    && (renderedRevision == view.getRevision() || renderedRevision + 1 == view.getRevision())) {
                possibleToys.updateBans(view.getSlots());
                renderedRevision = view.getRevision();
            } else {
                refreshToys();
            }
        }
        if ((reply || fresh) && incoming.getError() != null) {
            raiseError(incoming.getError());
        }
        render();
    }

    private void take() {
        int amount = amount();
        if (!idle() || busyRemaining() > 0 || !validAmount(amount) || !canAfford(amount)) {
            return;
        }
        ToyMachineMenuPayload.Request request = request(ToyMachineMenuPayload.Action.TAKE);
        request.setAmount(amount);
        request.setUnitPrice(view.getToyPrice());
        send(request);
    }

    private void spinForFree() {
        if (canSpinForFree()) {
            send(request(ToyMachineMenuPayload.Action.FREE_SPIN));
        }
    }

    private void toggleBan(String toyName) {
        if (!idle() || busyRemaining() > 0 || !view.isBanEnabled()) {
            return;
        }
        for (ToyMachineMenuPayload.Slot slot : view.getSlots()) {
            if (toyName.equals(slot.getName())) {
                ToyMachineMenuPayload.Request request = request(ToyMachineMenuPayload.Action.SET_BANNED);
                request.setToyName(toyName);
                request.setBanned(!slot.isBanned());
                send(request);
                return;
            }
        }
    }

    private boolean canSpinForFree() {
        return idle() && freeSpinAvailable();
    }

    private boolean freeSpinAvailable() {
        return busyRemaining() == 0 && freeSpinRemaining() == 0
                && !view.getSlots().isEmpty() && view.getFreeToySlots() > 0;
    }

    private long freeSpinRemaining() {
        return Math.max(0L, view.getFreeSpinRemainingMillis() - elapsedMillis());
    }

    private void dismissResults() {
        if (closed || !revealed) {
            return;
        }
        revealed = false;
        renderedRevision = Integer.MIN_VALUE;
        refreshToys();
        render();
    }

    private void refreshToys() {
        if (renderedRevision == view.getRevision() && renderedBanEnabled == view.isBanEnabled()) {
            return;
        }
        possibleToys.setSlots(view.getSlots(), view.isBanEnabled(), this::toggleBan);
        lockFooter.setEnabled(view.isBanEnabled());
        renderedRevision = view.getRevision();
        renderedBanEnabled = view.isBanEnabled();
    }

    private void updateMaxAmount() {
        int max = (int) Math.max(1, Math.min(view.getFreeToySlots(), affordable()));
        if (max == maxAmount) {
            return;
        }
        maxAmount = max;
        amountInput.setMax(new BigNumber(max));
        if (amount() > max) {
            amountInput.setAmount(new BigNumber(max));
        }
    }

    private void render() {
        if (view == null) {
            return;
        }
        updateMaxAmount();
        int amount = amount();
        boolean waitingForRoll = pending != null && pending.getAction() != ToyMachineMenuPayload.Action.SET_BANNED;
        boolean available = !waitingForRoll && readyForAction() && busyRemaining() == 0;
        boolean validPurchaseAmount = validAmount(amount);
        BigNumber total = validPurchaseAmount && view.getToyPrice() != null
                ? view.getToyPrice().multiply(amount) : null;
        boolean enoughCoins = total != null && view.getMoney() != null
                && view.getMoney().greaterThanOrEqual(total);
        String action = waitingForRoll ? NewYearI18n.TOY_TOY_MACHINE_MENU_WAITING_RESPONSE
                : animating ? NewYearI18n.TOY_TOY_MACHINE_MENU_DISPENSING
                : revealed ? NewYearI18n.TOY_TOY_MACHINE_MENU_TOYS_RECEIVED
                : busyRemaining() > 0 ? NewYearI18n.TOY_TOY_MACHINE_MENU_WAIT_DISPENSE
                : view.getSlots().isEmpty() ? NewYearI18n.TOY_TOY_MACHINE_MENU_NO_TOYS
                : amount > view.getFreeToySlots() ? NewYearI18n.TOY_TOY_MACHINE_MENU_NO_INVENTORY_SPACE
                : !validPurchaseAmount ? NewYearI18n.TOY_TOY_MACHINE_MENU_ENTER_AMOUNT
                : total == null ? SimulatorI18n.COMMON_UNAVAILABLE
                : !enoughCoins ? SimulatorI18n.of(NewYearI18n.TOY_TOY_MACHINE_MENU_NOT_ENOUGH_COINS, total.getFormatted())
                : SimulatorI18n.of(NewYearI18n.TOY_TOY_MACHINE_MENU_BUY_FOR, amount, total.getFormatted());
        take.setText(action);
        boolean canTake = available && !view.getSlots().isEmpty() && enoughCoins;
        take.setActiveInstant(canTake);
        take.setInteractive(canTake);

        long freeSeconds = (freeSpinRemaining() + 999) / 1000;
        if (freeSeconds != renderedFreeSeconds) {
            freeSpin.setText(freeSeconds == 0
                    ? NewYearI18n.TOY_TOY_MACHINE_MENU_PLAY_FREE
                    : SimulatorI18n.of(NewYearI18n.TOY_TOY_MACHINE_MENU_FREE_SPIN_IN,
                            String.format(Locale.ROOT, "%d:%02d", freeSeconds / 60, freeSeconds % 60)));
            renderedFreeSeconds = freeSeconds;
        }
        boolean canSpin = available && freeSpinAvailable();
        freeSpin.setActiveInstant(canSpin);
        freeSpin.setInteractive(canSpin);
    }

    private int amount() {
        BigNumber value = amountInput.getAmount();
        return value == null ? 0 : value.toInt();
    }

    private boolean validAmount(int amount) {
        return amount >= 1 && amount <= view.getFreeToySlots();
    }

    private ToyMachineMenuPayload.Request request(ToyMachineMenuPayload.Action action) {
        ToyMachineMenuPayload.Request request = new ToyMachineMenuPayload.Request();
        request.setSessionId(view.getSessionId());
        request.setRequestId(UUID.randomUUID());
        request.setRevision(view.getRevision());
        request.setAction(action);
        return request;
    }

    private void send(ToyMachineMenuPayload.Request request) {
        pending = request;
        render();
        transmit();
    }

    private void transmit() {
        lastSendAt = System.nanoTime();
        MessageService.get().sendJson(ToyMachineMenuPayload.ACTION, pending);
    }

    private boolean idle() {
        return pending == null && readyForAction();
    }

    private boolean readyForAction() {
        return view != null && !closed && !animating && !revealed
                && Enginex.getCurrentModal() == null;
    }

    private boolean canAfford(int amount) {
        return view.getToyPrice() != null && view.getMoney() != null
                && view.getMoney().greaterThanOrEqual(view.getToyPrice().multiply(amount));
    }

    private long affordable() {
        if (view.getToyPrice() == null || view.getMoney() == null || !view.getToyPrice().greaterThan(0)) {
            return 0;
        }
        return (long) Math.min(Long.MAX_VALUE, view.getMoney().divide(view.getToyPrice()).floor().toDouble());
    }

    private long elapsedMillis() {
        return Math.max(0, (System.nanoTime() - receivedAt) / 1_000_000);
    }

    private long busyRemaining() {
        return Math.max(0, view.getBusyRemainingMillis() - elapsedMillis());
    }

    private void leave() {
        if (closed || view == null) {
            return;
        }
        closed = true;
        resultModal.hide();
        possibleToys.reset();
        pending = null;
        MessageService.get().sendJson(ToyMachineMenuPayload.ACTION,
                request(ToyMachineMenuPayload.Action.CLOSE));
    }

    @Override
    public void close() {
        leave();
        super.close();
    }

    @Override
    public void close(Screen screen) {
        leave();
        super.close(screen);
    }

}
