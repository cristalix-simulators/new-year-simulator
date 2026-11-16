package dev.jhonnik.newyear.player.inventory;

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
        rows.add(group("Визуальные эффекты", NewYearTooltips.text(
                row("Падающий снег", toggle(settings.isFallingSnow(), this.settings::setFallingSnow)),
                "Показывает падающий снег вокруг вас."
        ), NewYearTooltips.text(
                row("Подарки других игроков",
                        toggle(settings.isShowOtherGiftThrows(), this.settings::setShowOtherGiftThrows)),
                "Показывает подарки в руках и их полет.\nРаботает, когда игроки не скрыты."
        )));
        return rows;
    }
}
