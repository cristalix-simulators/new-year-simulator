package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class GiftDeliveryMenu extends AbstractMenu {

    private final VerticalScrollView<GridLayout> giftScroll = new VerticalScrollView<>(GridLayout.class)
            .setSize(new V3(530, 320));

    private final Text emptyText = new Text("В инвентаре нет подарков").setOriginAndAlign(Relative.CENTER);

    private OpenGiftDeliveryPayload payload;
    private boolean waitingForResult;

    public GiftDeliveryMenu() {
        giftScroll.getLayout()
                .setColumns(5)
                .setSpacing(8);

        CarvedRectangle panel = new CarvedRectangle()
                .setSize(new V3(570, 370))
                .setCarveSize(2)
                .setColor(BACKGROUND_COLOR)
                .addChild(new Wrapper(giftScroll).setPos(new V3(20, 20)), emptyText);

        getRootElement().addChild(panel);
        setHeader("Доставка подарка");
    }

    public void setPayload(OpenGiftDeliveryPayload payload) {
        this.payload = payload;
        this.waitingForResult = false;

        giftScroll.clearChildren();

        List<Gift> gifts = payload == null ? Collections.emptyList() : payload.getGifts();

        if (gifts == null) {
            gifts = Collections.emptyList();
        }

        emptyText.setEnabled(gifts.isEmpty());

        for (Gift gift : gifts) {
            giftScroll.addChild(createGiftButton(gift));
        }
    }

    public void handleResult(GiftDeliveryResultPayload result) {
        waitingForResult = false;

        if (result.isSuccess()) {
            close();
        } else {
            raiseError(result.getMessage());
        }
    }

    private Button createGiftButton(Gift gift) {
        CompoundDisplay display = new CompoundDisplay()
                .setSize(new V3(56, 56))
                .setPos(new V3(0, 10))
                .setOriginAndAlign(Relative.TOP);
        display.apply(gift);

        Text price = new Text("§a" + gift.getFinalPrice().getFormatted())
                .setScale(0.85)
                .setPos(new V3(0, -7))
                .setOriginAndAlign(Relative.BOTTOM);

        Button button = new Button()
                .setSize(new V3(96, 96))
                .setButtonColor(HasRarityElement.COLOR)
                .setOutlineGradientHeight(0.6)
                .setOutlineGradientColor(HasRarityElement.fromRarity(gift.getRarity()))
                .addChild(display, price);

        NewYearTooltips.item(
                button,
                gift
        );

        UUID giftId = gift.getId();
        button.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (waitingForResult || payload == null || payload.getMarkerId() == null) {
                return;
            }

            UUID markerId = payload.getMarkerId();
            confirm(
                    "Сдать подарок «" + gift.getDisplayName()
                            + "» за " + gift.getFinalPrice().getFormatted() + "?",
                    confirmed -> {
                        if (confirmed && payload != null && markerId.equals(payload.getMarkerId())) {
                            submit(giftId);
                        }
                    }
            );
        });

        NewYearTooltips.apply(
                getRootElement(),
                NewYearTooltips.Style.CHRISTMAS_5
        );

        return button;
    }

    private void submit(UUID giftId) {
        if (waitingForResult || payload == null || payload.getMarkerId() == null || giftId == null) {
            return;
        }

        waitingForResult = true;

        MessageService.get().sendJson(
                DeliverGiftPayload.CHANNEL,
                new DeliverGiftPayload(payload.getMarkerId(), giftId)
        );
    }
}