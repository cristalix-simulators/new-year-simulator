package dev.jhonnik.newyear.player.inventory;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.jhonnik.newyear.tooltip.NewYearTooltips;
import dev.matswuuu.simulator.player.InventoryMenu;
import dev.matswuuu.simulator.player.SettingsPage;
import gg.cristalix.enginex.element.AbstractElement;

import java.util.List;

public class NewYearSettingsPage extends SettingsPage<NewYearPlayerSettings> {

    public NewYearSettingsPage(InventoryMenu menu) {
        super(menu);
    }

    @Override
    protected Class<NewYearPlayerSettings> getSettingsClass() {
        return NewYearPlayerSettings.class;
    }

    @Override
    protected List<AbstractElement<?>> build(NewYearPlayerSettings settings) {
        List<AbstractElement<?>> rows = super.build(settings);
        rows.add(group(NewYearI18n.COMMON_VISUAL_EFFECTS, NewYearTooltips.text(
                row(NewYearI18n.PLAYER_NEW_YEAR_SETTINGS_PAGE_SNOWFALL, toggle(settings.isFallingSnow(), this.settings::setFallingSnow)),
                NewYearI18n.PLAYER_NEW_YEAR_SETTINGS_PAGE_SNOWFALL_DESCRIPTION
        ), NewYearTooltips.text(
                row(NewYearI18n.PLAYER_NEW_YEAR_SETTINGS_PAGE_OTHERS_GIFTS,
                        toggle(settings.isShowOtherGiftThrows(), this.settings::setShowOtherGiftThrows)),
                NewYearI18n.PLAYER_NEW_YEAR_SETTINGS_PAGE_OTHERS_GIFTS_DESCRIPTION
        )));
        return rows;
    }
}
