package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.sound.NewYearSounds;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.jhonnik.newyear.toy.Toy;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.number.BigNumber;
import dev.xdark.clientapi.gui.Screen;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class ToyMachineMenu extends AbstractMenu {

    private static final double WIDTH = 980;
    private static final int[] AMOUNTS = {
        1, 3, 5
    };
    private final Container body = new Container().setSize(new V3(WIDTH, 536));
    private final CarvedRectangle sidebar = panel(260, 446);
    private final CarvedRectangle background = panel(706, 446)
            .setPos(new V3(274, 0));
    private final ToyMachineScene scene = new ToyMachineScene(this::choose);
    private final Container toolbar = new Container();
    private final CarvedRectangle toolbarBackground = panel(WIDTH, 76);
    private final Container levelBadge = new Container().setSize(new V3(130, 38))
            .setOriginAndAlign(Relative.RIGHT).setPos(new V3(-14, 0));
    private final Text level = label("", 0, 0, .95)
            .setFont(Font.MINECRAFT_FIVE).setOriginAndAlign(Relative.RIGHT);
    private final Text selectedText = new Text().setScale(.9)
            .setOrigin(Relative.RIGHT).setPos(new V3(966, 26));
    private final Button[] modes = new Button[AMOUNTS.length];
    private final Button take = button("", 672, 19, 294, 38);
    private final Text cost = label("", 450, 29, 1);
    private final Text tokens = label("", 14, 52, 1.8);
    private final Text tokenDetails = label("", 14, 108, .95)
            .setLineHeight(24).setColor(NewYearMenuTheme.MUTED);
    private final Button claim = button("", 14, 174, 232, 42);
    private final Text money = label("", 14, 300, 1.5);
    private final Button buy = button("Купить жетоны", 14, 390, 232, 42);
    private final ToyMachineResultModal resultModal =
            new ToyMachineResultModal(this::dismissResults);
    private final ToyMachineTokenPurchaseModal purchaseModal =
            new ToyMachineTokenPurchaseModal(this::buyTokens);
    private final List<Integer> selected = new ArrayList<>();
    private ToyMachineMenuPayload.View view;
    private ToyMachineMenuPayload.Request pending;
    private int amount = 1;
    private int renderedRevision = Integer.MIN_VALUE;
    private long receivedAt;
    private long lastSendAt;
    private boolean animating;
    private boolean revealed;
    private boolean closed;

    public ToyMachineMenu() {
        enableStack = false;
        setHeader("Автомат игрушек");
        scene.setPos(new V3(288, 76));
        take.setButtonColorInstant(NewYearMenuTheme.PRIMARY);
        claim.setButtonColorInstant(NewYearMenuTheme.PRIMARY);
        sidebar.setInteractive(true);
        sidebar.addChild(
                heading("Жетоны", 14, 18), tokens, tokenDetails, claim,
                new Rectangle().setSize(new V3(232, 1)).setPos(new V3(14, 244))
                        .setColor(NewYearMenuTheme.BORDER).setInteractive(false),
                heading("Монеты \uE108", 14, 266), money, buy
        );
        toolbar.addChild(toolbarBackground, label("Количество", 14, 29, 1),
                new Rectangle().setSize(new V3(1, 42)).setPos(new V3(420, 17))
                        .setColor(NewYearMenuTheme.BORDER).setInteractive(false),
                cost, take);
        for (int i = 0; i < AMOUNTS.length; i++) {
            final int count = AMOUNTS[i];
            Button mode = button("×" + count, 146 + i * 86, 19, 78, 38)
                    .setButtonColorInstant(NewYearMenuTheme.SELECTABLE);
            mode.registerEvent(ButtonLeftActionEvent.class, event -> changeAmount(count));
            modes[i] = mode;
            toolbar.addChild(mode);
        }
        body.addChild(sidebar, background,
                heading("Игрушки в автомате", 288, 14),
                label("Выберите игрушки, которые хотите забрать", 288, 44, .85)
                        .setColor(NewYearMenuTheme.MUTED),
                selectedText, scene, toolbar);
        getRootElement().addChild(body);
        levelBadge.addChild(level);
        addModal(resultModal);
        addModal(purchaseModal);
        take.registerEvent(ButtonLeftActionEvent.class, event -> take());
        claim.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (idle() && busyRemaining() == 0 && view.isFreeTokenReady()) {
                send(request(ToyMachineMenuPayload.Action.CLAIM_FREE_TOKEN));
            }
        });
        buy.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (idle() && busyRemaining() == 0) {
                purchaseModal.show(view.getTokenPrice(), view.getMoney(), view.getLevel(),
                        view.getFreeTokens(), view.getPaidTokens(),
                        (int) Math.max(1L, amount - tokens()));
            }
        });
        NewYearTooltips.text(tokenDetails,
                "Бесплатные жетоны подходят всем автоматам." + "\nКупленные жетоны подходят автоматам этого уровня.");
        registerEvent(PreRenderEvent.class, event -> {
            scene.tick();
            if (pending != null && !closed
                    && System.nanoTime() - lastSendAt >= 5_000_000_000L) {
                transmit();
            }
            render();
        });
        layout();
        render();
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
            purchaseModal.hide();
            scene.reset();
            selected.clear();
            pending = null;
            animating = revealed = closed = false;
            renderedRevision = Integer.MIN_VALUE;
            setHeader(incoming.getTitle());
            level.setValue("Уровень " + incoming.getLevel());
            getHeader().getBackgroundCarved().addChild(levelBadge);
            for (AbstractElement<?> child
                    : getHeader().getBackgroundCarved().getChildren()) {
                if (child instanceof Text) {
                    ToyMachineScene.fit((Text) child, WIDTH - 220, 1.1);
                }
            }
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
        }
        purchaseModal.updateWallet(view.getMoney(), view.getFreeTokens(), view.getPaidTokens());
        if (reply && completedAction == ToyMachineMenuPayload.Action.TAKE
                && incoming.getError() == null && !incoming.getResults().isEmpty()) {
            final List<Toy> results = new ArrayList<>(incoming.getResults());
            animating = true;
            scene.animate(incoming.getClaimedSlots(), incoming.getAnimationMillis(), () -> {
                if (closed) {
                    return;
                }
                animating = false;
                revealed = true;
                resultModal.show(results);
                NewYearSounds.play("success", 1.0f);
                layout();
                render();
            });
        } else if (!animating && !revealed && pending == null) {
            refreshBoard();
        }
        if ((reply || fresh) && incoming.getError() != null) {
            raiseError(incoming.getError());
        }
        render();
    }

    private void changeAmount(int count) {
        if (!idle() || amount == count) {
            return;
        }
        amount = count;
        while (selected.size() > amount) {
            selected.remove(selected.size() - 1);
        }
        scene.setSelection(selected);
        render();
    }

    private void choose(int index) {
        if (!idle() || busyRemaining() > 0) {
            return;
        }
        if (selected.contains(index)) {
            selected.remove(Integer.valueOf(index));
        } else if (amount == 1) {
            selected.clear();
            selected.add(index);
        } else if (selected.size() < amount) {
            selected.add(index);
        }
        scene.setSelection(selected);
        render();
    }

    private void take() {
        if (!idle() || busyRemaining() > 0 || selected.size() != amount || tokens() < amount) {
            return;
        }
        ToyMachineMenuPayload.Request request = request(ToyMachineMenuPayload.Action.TAKE);
        request.setAmount(amount);
        request.setSlots(new ArrayList<>(selected));
        send(request);
    }

    private void buyTokens(int count, BigNumber confirmedPrice) {
        if (closed || view == null || pending != null || animating || revealed || count < 1) {
            return;
        }
        ToyMachineMenuPayload.Request request = request(ToyMachineMenuPayload.Action.BUY_TOKEN);
        request.setAmount(count);
        request.setUnitPrice(confirmedPrice);
        send(request);
    }

    private void dismissResults() {
        if (closed || !revealed) {
            return;
        }
        revealed = false;
        selected.clear();
        renderedRevision = Integer.MIN_VALUE;
        refreshBoard();
        render();
    }

    private void refreshBoard() {
        if (renderedRevision == view.getRevision()) {
            return;
        }
        selected.removeIf(index -> view.getSlots().stream()
                .noneMatch(slot -> slot.getIndex() == index));
        scene.setSlots(view.getSlots());
        scene.setSelection(selected);
        renderedRevision = view.getRevision();
        layout();
    }

    private void layout() {
        double height = Math.max(446, scene.getPos().getY() + scene.getSizeY() + 14);
        background.setSizeY(height);
        sidebar.setSizeY(height);
        buy.setPos(new V3(14, height - 56));
        toolbar.setPos(new V3(0, height + 14));
        toolbar.setSize(new V3(WIDTH, 76));
        body.setSizeY(height + 90);
    }

    private void render() {
        for (int i = 0; i < modes.length; i++) {
            modes[i].setActiveInstant(AMOUNTS[i] != amount);
            modes[i].setInteractive(idle());
        }
        if (view == null) {
            return;
        }
        boolean available = idle() && busyRemaining() == 0;
        selectedText.setValue("Выбрано: " + selected.size() + " / " + amount);
        tokens.setValue("\uE054 " + tokens());
        ToyMachineScene.fit(tokens, 232, 1.8);
        tokenDetails.setValue("Бесплатные: " + view.getFreeTokens() + "\nУровень " + view.getLevel() + ": " + view.getPaidTokens());
        ToyMachineScene.fit(tokenDetails, 232, .95);
        money.setValue(view.getMoney().getFormatted());
        ToyMachineScene.fit(money, 232, 1.5);
        cost.setValue("Стоимость: " + amount + " \uE054");
        long remaining = Math.max(0, view.getFreeRemainingMillis() - elapsedMillis());
        claim.setText(view.isFreeTokenReady() ? "Забрать бесплатно"
                : String.format(Locale.US, "Бесплатный · %02d:%02d", remaining / 60000,
                remaining / 1000 % 60));
        ToyMachineScene.fit(claim.getTextElement(), 212, .95);
        claim.setActiveInstant(view.isFreeTokenReady());
        claim.setInteractive(available && view.isFreeTokenReady());
        buy.setInteractive(available);
        String action = pending != null ? "Ожидаем ответ..."
                : animating ? "Достаём игрушки..."
                : revealed ? "Игрушки получены"
                : busyRemaining() > 0 ? "Дождитесь выдачи..."
                : selected.size() < amount ? "Выберите ещё " + (amount - selected.size())
                : tokens() < amount ? "Не хватает жетонов"
                : "Получить ×" + amount + " · " + amount + " \uE054";
        take.setText(action);
        ToyMachineScene.fit(take.getTextElement(), 270, 1.1);
        boolean canTake = available && selected.size() == amount && tokens() >= amount;
        take.setActiveInstant(canTake);
        take.setInteractive(canTake);
        scene.setSelectable(available);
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
        return view != null && pending == null && !closed && !animating && !revealed
                && Enginex.getCurrentModal() == null;
    }

    private long tokens() {
        return (long) view.getFreeTokens() + view.getPaidTokens();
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
        purchaseModal.hide();
        scene.reset();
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

    private static CarvedRectangle panel(double width, double height) {
        return new CarvedRectangle().setSize(new V3(width, height)).setCarveSize(2)
                .setColor(NewYearMenuTheme.PANEL).setOutlineColor(NewYearMenuTheme.BORDER)
                .setInteractive(false);
    }

    private static Text label(String value, double x, double y, double scale) {
        return new Text(value).setPos(new V3(x, y)).setScale(scale);
    }

    private static Text heading(String value, double x, double y) {
        return label(value, x, y, .95).setFont(Font.MINECRAFT_FIVE)
                .setColor(NewYearMenuTheme.TITLE);
    }

    private static Button button(String value, double x, double y, double width, double height) {
        Button button = new Button(value).setPos(new V3(x, y))
                .setSize(new V3(width, height)).setButtonColorInstant(NewYearMenuTheme.NEUTRAL);
        button.getTextElement().setScale(1.05);
        return button;
    }
}
