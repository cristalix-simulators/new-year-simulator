package dev.jhonnik.newyear.gift.craft.button;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.ui.CraftStationButtonManager;

import java.util.UUID;

public class GiftCraftButtonManager extends CraftStationButtonManager<GiftCraftButtonData, GiftCraftButton> {

    public GiftCraftButtonManager() {
        super("gift-craft-button-click", NewYearChannel.CLICK_GIFT_CRAFT_BUTTON);
    }

    @Override
    public String getType() {
        return GiftCraftButtonData.TYPE;
    }

    @Override
    protected GiftCraftButton createButton(GiftCraftButtonData data) {
        return new GiftCraftButton(data.getId());
    }

    @Override
    protected void applyData(GiftCraftButton button, GiftCraftButtonData data) {
        button.applyData(data);
    }

    @Override
    protected UUID idOf(GiftCraftButtonData data) {
        return data.getId();
    }

    @Override
    protected Object clickPayload(UUID buttonId) {
        return new ClickGiftCraftButtonPayload(buttonId);
    }

}
