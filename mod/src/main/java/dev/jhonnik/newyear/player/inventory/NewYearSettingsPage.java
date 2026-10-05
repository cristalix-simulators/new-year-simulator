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
        rows.add(NewYearTooltips.text(
                row("Что-то там в будущем...",
                        toggle(settings.isEnableSomething(), this.settings::setEnableSomething)),
                "Работает только если куплено в Донат-магазине"
        ));
        return rows;
    }
}
