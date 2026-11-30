package dev.jhonnik.newyear.wrappingpaper.button;

import dev.jhonnik.newyear.NewYearChannel;
import dev.jhonnik.newyear.ui.CraftStationButtonManager;

import java.util.UUID;

public class WrappingPaperCraftButtonManager extends CraftStationButtonManager<WrappingPaperCraftButtonData, WrappingPaperCraftButton> {

    public WrappingPaperCraftButtonManager() {
        super("wrapping-paper-craft-button-click", NewYearChannel.CLICK_WRAPPING_PAPER_CRAFT_BUTTON);
    }

    @Override
    public String getType() {
        return WrappingPaperCraftButtonData.TYPE;
    }

    @Override
    protected WrappingPaperCraftButton createButton(WrappingPaperCraftButtonData data) {
        return new WrappingPaperCraftButton(data.getId());
    }

    @Override
    protected void applyData(WrappingPaperCraftButton button, WrappingPaperCraftButtonData data) {
        button.applyData(data);
    }

    @Override
    protected UUID idOf(WrappingPaperCraftButtonData data) {
        return data.getId();
    }

    @Override
    protected Object clickPayload(UUID buttonId) {
        return new ClickWrappingPaperCraftButtonPayload(buttonId);
    }

}
