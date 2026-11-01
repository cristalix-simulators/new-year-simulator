package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.matswuuu.simulator.number.BigNumber;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.input.AbstractTextInput;
import gg.cristalix.enginex.element.input.Input;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.InputTextUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.function.BiConsumer;

final class ToyMachineTokenPurchaseModal extends AbstractModal {

    private static final int[] COUNTS = {
        1, 3, 5, 10
    };
    private final BiConsumer<Integer, BigNumber> onPurchase;
    private final Button[] presets = new Button[COUNTS.length];
    private final Text tokens = label("", 28, 54, 1.5);
    private final Text money = label("", 340, 54, 1.3);
    private final Text total = label("", 14, 280, 1.05);
    private final Text error = label("", 14, 312, .85).setColor(Palette.RED_LIGHT);
    private final Text level = new Text().setFont(Font.MINECRAFT_FIVE).setScale(.9)
            .setOriginAndAlign(Relative.RIGHT);
    private final Input input = new Input().setPlaceholder("Количество")
            .setMaxLength(10).setFilter(AbstractTextInput.NUMBERS_FILTER)
            .setColor(NewYearMenuTheme.CARD)
            .setTextColor(Palette.WHITE).setFocusedTextColor(Palette.WHITE);
    private final Button buy = button("Купить", 188, 348, 438, 40);
    private BigNumber price;
    private BigNumber balance;
    private int amount;
    private boolean showing;

    ToyMachineTokenPurchaseModal(BiConsumer<Integer, BigNumber> onPurchase) {
        this.onPurchase = onPurchase;
        disableCloseAnimation();
        Container content = new Container().setSize(new V3(640, 402));
        content.addChild(
                new CarvedRectangle().setSize(new V3(640, 402)).setCarveSize(2)
                        .setColor(NewYearMenuTheme.PANEL)
                        .setOutlineColor(NewYearMenuTheme.BORDER).setInteractive(false),
                new CarvedRectangle().setSize(new V3(612, 92)).setPos(new V3(14, 14))
                        .setColor(NewYearMenuTheme.CARD).setOutline(0).setCarveSize(2)
                        .setInteractive(false),
                label("Ваши жетоны", 28, 28, .95).setColor(NewYearMenuTheme.MUTED),
                label("Баланс монет", 340, 28, .95).setColor(NewYearMenuTheme.MUTED),
                tokens, money,
                new Rectangle().setSize(new V3(1, 62)).setPos(new V3(320, 29))
                        .setColor(NewYearMenuTheme.BORDER).setInteractive(false),
                AbstractMenu.getTitleElement("Количество жетонов", 612)
                        .setPos(new V3(14, 126)),
                label("Своё количество", 14, 224, .9), total, error, buy
        );
        for (int i = 0; i < COUNTS.length; i++) {
            final int count = COUNTS[i];
            Button preset = button(Integer.toString(count), 14 + i * 155, 158, 145, 38)
                    .setButtonColorInstant(NewYearMenuTheme.SELECTABLE);
            preset.registerEvent(ButtonLeftActionEvent.class, event -> {
                if (showing) {
                    setAmount(count);
                }
            });
            presets[i] = preset;
            content.addChild(preset);
        }
        input.setSize(new V3(338, 38)).setPos(new V3(240, 214));
        input.registerEvent(InputTextUpdateEvent.class, event -> readAmount(event.getText()));
        Button minus = button("−", 192, 214, 38, 38);
        Button plus = button("+", 588, 214, 38, 38);
        minus.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (showing) {
                setAmount(Math.max(1, amount - 1));
            }
        });
        plus.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (showing) {
                setAmount(amount < 1 ? 1 : Math.min(Integer.MAX_VALUE, (long) amount + 1));
            }
        });
        Button cancel = button("Отмена", 14, 348, 160, 40);
        cancel.registerEvent(ButtonLeftActionEvent.class, event -> close());
        buy.setButtonColorInstant(NewYearMenuTheme.PRIMARY);
        buy.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (!showing || amount < 1 || balance.lessThan(price.multiply(amount))) {
                return;
            }
            int confirmedAmount = amount;
            BigNumber confirmedPrice = price;
            hide();
            onPurchase.accept(confirmedAmount, confirmedPrice);
        });
        content.addChild(input, minus, plus, cancel);
        root.addChild(content);
        setHeader("Покупка жетонов");
        Container badge = new Container().setSize(new V3(130, 38))
                .setOriginAndAlign(Relative.RIGHT).setPos(new V3(-14, 0));
        badge.addChild(level);
        header.getBackgroundCarved().addChild(badge);
    }

    void show(BigNumber price, BigNumber balance, int machineLevel,
            int freeTokens, int paidTokens, int initialAmount) {
        this.price = price;
        this.balance = balance;
        showing = true;
        level.setValue("Уровень " + machineLevel);
        updateWallet(balance, freeTokens, paidTokens);
        setAmount(Math.max(1, initialAmount));
        open();
    }

    void updateWallet(BigNumber balance, int freeTokens, int paidTokens) {
        if (!showing) {
            return;
        }
        this.balance = balance;
        tokens.setValue("\uE054 " + ((long) freeTokens + paidTokens));
        money.setValue("\uE108 " + balance.getFormatted());
        ToyMachineScene.fit(tokens, 278, 1.5);
        ToyMachineScene.fit(money, 272, 1.3);
        render();
    }

    void hide() {
        showing = false;
        super.closeInstant();
    }

    @Override
    public void close() {
        showing = false;
        super.close();
    }

    private void setAmount(long value) {
        String text = Long.toString(value);
        input.setText(text, false);
        readAmount(text);
    }

    private void readAmount(String value) {
        try {
            long parsed = Long.parseLong(value);
            amount = parsed > 0 && parsed <= Integer.MAX_VALUE ? (int) parsed : 0;
        } catch (NumberFormatException ignored) {
            amount = 0;
        }
        render();
    }

    private void render() {
        if (price == null || balance == null) {
            return;
        }
        boolean valid = amount > 0;
        BigNumber cost = valid ? price.multiply(amount) : BigNumber.ZERO;
        boolean enough = valid && balance.greaterThanOrEqual(cost);
        total.setValue("Стоимость: " + (valid ? amount : 0) + " \uE054 = " + cost.getFormatted() + " \uE108");
        ToyMachineScene.fit(total, 612, 1.05);
        error.setValue(!valid ? "Введите целое количество от 1"
                : !enough ? "Недостаточно монет" : "");
        buy.setText("Купить за " + cost.getFormatted() + " \uE108");
        ToyMachineScene.fit(buy.getTextElement(), 410, 1.1);
        buy.setActiveInstant(enough);
        buy.setInteractive(showing && enough);
        for (int i = 0; i < presets.length; i++) {
            presets[i].setActiveInstant(amount != COUNTS[i]);
        }
    }

    private static Text label(String value, double x, double y, double scale) {
        return new Text(value).setPos(new V3(x, y)).setScale(scale);
    }

    private static Button button(String value, double x, double y, double w, double h) {
        Button button = new Button(value).setPos(new V3(x, y)).setSize(new V3(w, h))
                .setButtonColorInstant(NewYearMenuTheme.NEUTRAL);
        button.getTextElement().setScale(1.1);
        return button;
    }
}
